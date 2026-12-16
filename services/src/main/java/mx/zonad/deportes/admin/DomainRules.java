package mx.zonad.deportes.admin;

import mx.zonad.deportes.estadistica.*;
import mx.zonad.deportes.exception.BusinessException;
import mx.zonad.deportes.repository.FirestoreRepository;
import org.springframework.http.HttpStatus;

import java.time.*;
import java.time.format.DateTimeParseException;
import java.util.*;

/** Aplica las mismas reglas al documento completo de REST y de importaciones. */
public final class DomainRules {
    private static final String LOCAL = "equipoLocalInscripcionId";
    private static final String VISITA = "equipoVisitanteInscripcionId";
    private static final DeporteStrategyFactory SPORTS =
            new DeporteStrategyFactory(List.of(new FutbolStrategy(), new BasquetbolStrategy()));

    private DomainRules() {}

    static EstadisticaService statistics(FirestoreRepository repo) {
        return new EstadisticaService(repo, SPORTS);
    }

    static Map<String,Object> create(FirestoreRepository repo, String path, String id, Map<String,Object> data) {
        return repo.atomic(tx -> {
            validate(tx, path, id, data);
            guard(tx, path);
            return tx.createAt(path, id, data);
        });
    }

    private static void guard(FirestoreRepository tx, String path) {
        if (path.startsWith("torneos/"))
            tx.guardTournament(path.substring(0, path.indexOf('/', 8)));
    }

    static Map<String,Object> update(FirestoreRepository repo, String path, String id, Map<String,Object> changes) {
        return repo.atomic(tx -> updateInTransaction(tx, path, id, changes));
    }

    private static Map<String,Object> updateInTransaction(FirestoreRepository repo, String path, String id, Map<String,Object> changes) {
        FirestoreRepository.requireId(id);
        var previous = repo.findById(path + "/" + id).orElseThrow(() ->
                new BusinessException("NO_ENCONTRADO", "Registro inexistente", HttpStatus.NOT_FOUND));
        var merged = new HashMap<>(previous);
        merged.putAll(changes);
        if (path.endsWith("/anotaciones") && !Objects.equals(previous.get("partidoId"), merged.get("partidoId")))
            throw invalid("partidoId");
        validate(repo, path, id, merged);
        var patch = new HashMap<>(changes);
        if (previous.containsKey("version")) patch.putIfAbsent("version", previous.get("version"));
        guard(repo, path);
        return repo.update(path + "/" + id, patch);
    }

    public static void validate(FirestoreRepository repo, String path, String id, Map<String,Object> row) {
        FirestoreRepository.requireId(id);
        if (row.containsKey("id") && !id.equals(row.get("id"))) throw invalid("id");
        for (String field : List.of("activo", "publicado", "resultadoConfirmado", "detalleAnotacionesCompleto", "permiteEmpate"))
            if (row.containsKey(field) && !(row.get(field) instanceof Boolean)) throw invalid(field);
        if (row.containsKey("nombre")) text(row, "nombre");
        int last = path.lastIndexOf('/');
        String collection = path.substring(last + 1);
        String base = path.substring(0, Math.max(0, last));
        try {
            if (row.containsKey("codigo") && active(row)) unique(repo, path, id, "codigo", text(row, "codigo"));
            switch (collection) {
                case "equipos", "deportes", "categorias", "sedes", "torneos", "grupos" -> {
                    if (!row.containsKey("codigo")) text(row, "nombre");
                }
                case "divisiones" -> {
                    sport(repo, row);
                    String divisionPath = path + "/" + id;
                    if (active(row) && repo.findById(divisionPath).filter(previous -> !active(previous)).isPresent()) {
                        for (var game : repo.listAll(divisionPath + "/partidos")) {
                            if (!active(game) || "CANCELADO".equals(game.get("estadoPartido"))
                                    || game.get("fechaHoraInicio") == null) continue;
                            schedule(repo, divisionPath, ref(game,"id"), game, Set.of(ref(game,LOCAL),ref(game,VISITA)));
                        }
                    }
                    if (row.containsKey("rama") && !Set.of("MIXTA", "VARONIL", "FEMENIL")
                            .contains(text(row, "rama"))) throw invalid("rama");
                    for (var field : List.of("puntosVictoria", "puntosEmpate", "puntosDerrota"))
                        if (row.containsKey(field)) number(row, field);
                    age(row, null);
                }
                case "inscripciones" -> {
                    require(repo, base);
                    String team = ref(row, "equipoId");
                    require(repo, "equipos/" + team);
                    if (row.get("grupoId") != null) require(repo, base + "/grupos/" + ref(row, "grupoId"));
                    if (active(row)) unique(repo, path, id, "equipoId", team);
                }
                case "plantillas" -> {
                    var division = require(repo, base);
                    String player = ref(row, "jugadorId");
                    require(repo, base + "/inscripciones/" + ref(row, "inscripcionId"));
                    var person = require(repo, "jugadores/" + player);
                    if (active(row)) unique(repo, path, id, "jugadorId", player);
                    if (division.get("edadMinima") != null || division.get("edadMaxima") != null) {
                        var birth = repo.findById(base + "/datos-privados/" + player).filter(DomainRules::active)
                                .orElse(person);
                        age(division, LocalDate.parse(text(birth, "fechaNacimiento")));
                    }
                }
                case "partidos" -> match(repo, base, id, row);
                case "anotaciones" -> {
                    String match = ref(row, "partidoId");
                    var game = require(repo, base + "/partidos/" + match);
                    if ("CANCELADO".equals(game.get("estadoPartido")) && active(row)) throw invalid("partidoId");
                    if (active(row) && row.containsKey("claveOrigen"))
                        unique(repo, path, id, "claveOrigen", text(row, "claveOrigen"));
                    reconcile(repo, base, match, game, sport(repo, require(repo, base)), id, row);
                }
                case "posiciones", "lideres" -> throw invalid("vista calculada");
                default -> { }
            }
        } catch (DateTimeParseException | ArithmeticException e) {
            throw invalid("fecha o cantidad");
        }
    }

    private static void age(Map<String,Object> division, LocalDate birth) {
        if (division.get("edadMinima") == null && division.get("edadMaxima") == null) return;
        int min = division.get("edadMinima") == null ? 0 : number(division, "edadMinima");
        int max = division.get("edadMaxima") == null ? Integer.MAX_VALUE : number(division, "edadMaxima");
        LocalDate cutoff = LocalDate.parse(text(division, "fechaCorteEdad"));
        if (min > max) throw invalid("rango de edades");
        if (birth != null) {
            int age = Period.between(birth, cutoff).getYears();
            if (birth.isAfter(cutoff) || age < min || age > max) throw invalid("edad a fecha de corte");
        }
    }

    private static DeporteStrategy sport(FirestoreRepository repo, Map<String,Object> division) {
        if (division.get("codigoDeporte") != null) return SPORTS.get(text(division, "codigoDeporte"));
        String sport = ref(division, "deporteId");
        return SPORTS.get(repo.findById("deportes/" + sport).map(d -> text(d, "codigo")).orElse(sport));
    }

    private static void match(FirestoreRepository repo, String base, String id, Map<String,Object> row) {
        String state = text(row, "estadoPartido");
        if (!Set.of("PROGRAMADO", "REPROGRAMADO", "CANCELADO", "EN_CURSO", "FINALIZADO", "SUSPENDIDO", "PENDIENTE")
                .contains(state)) throw invalid("estadoPartido");
        boolean confirmed = Boolean.TRUE.equals(row.get("resultadoConfirmado"));
        if (confirmed != "FINALIZADO".equals(state)) throw invalid("resultadoConfirmado");
        boolean planned = Set.of("PROGRAMADO", "REPROGRAMADO", "PENDIENTE").contains(state);
        boolean score = row.get("marcadorLocal") != null || row.get("marcadorVisitante") != null;
        if (planned && score) throw invalid("marcador de partido pendiente");
        if ("CANCELADO".equals(state) || !active(row)) return;
        var division = require(repo, base);
        String home = ref(row, LOCAL), away = ref(row, VISITA);
        if (home.equals(away)) throw invalid("equipos");
        for (String team : List.of(home, away)) require(repo, base + "/inscripciones/" + team);
        if (row.get("sedeId") != null) require(repo, "sedes/" + ref(row, "sedeId"));
        if (row.get("fechaHoraInicio") != null || row.get("fechaHoraFin") != null || planned && !"PENDIENTE".equals(state))
            schedule(repo, base, id, row, Set.of(home, away));
        if (confirmed || score) {
            int a = number(row, "marcadorLocal"), b = number(row, "marcadorVisitante");
            var strategy = sport(repo, division);
            if (confirmed && a == b && ("BASQUETBOL".equals(strategy.codigo()) || Boolean.FALSE.equals(division.get("permiteEmpate"))))
                throw invalid("empate");
            if (Boolean.TRUE.equals(row.get("detalleAnotacionesCompleto")))
                reconcile(repo, base, id, row, strategy, null, null);
        } else if (Boolean.TRUE.equals(row.get("detalleAnotacionesCompleto"))) throw invalid("marcador");
    }

    private record Slot(Instant start, Instant end) {
        static Slot read(Map<String,Object> row) {
            Instant from = OffsetDateTime.parse(text(row, "fechaHoraInicio")).toInstant();
            Instant to = row.get("fechaHoraFin") == null ? from.plusNanos(1)
                    : OffsetDateTime.parse(text(row, "fechaHoraFin")).toInstant();
            if (!to.isAfter(from)) throw invalid("fechaHoraFin");
            return new Slot(from, to);
        }
    }

    private static void schedule(FirestoreRepository repo, String base, String id, Map<String,Object> row, Set<String> teams) {
        Slot slot = Slot.read(row);
        String divisions = base.substring(0, base.lastIndexOf('/'));
        // Las inscripciones son locales a cada division. Comparar equipos por su identificador global.
        Set<String> clubs = new HashSet<>();
        for (String registration : teams)
            repo.findById(base + "/inscripciones/" + registration)
                    .map(item -> item.get("equipoId")).filter(String.class::isInstance)
                    .map(String.class::cast).ifPresent(clubs::add);
        for (var division : repo.listAll(divisions)) {
            String sibling = divisions + "/" + division.get("id");
            if (!active(division) || sibling.equals(base)) continue;
            for (var game : repo.listAll(sibling + "/partidos")) {
                if (!active(game) || "CANCELADO".equals(game.get("estadoPartido"))
                        || game.get("fechaHoraInicio")==null) continue;
                Slot existing = Slot.read(game);
                if (!slot.start.isBefore(existing.end) || !existing.start.isBefore(slot.end)) continue;
                boolean sameVenue = row.get("sedeId") != null && row.get("sedeId").equals(game.get("sedeId"));
                if (sameVenue || List.of(LOCAL,VISITA).stream().anyMatch(side ->
                        repo.findById(sibling + "/inscripciones/" + ref(game,side))
                            .map(member -> member.get("equipoId")).filter(clubs::contains).isPresent()))
                    throw new BusinessException("CONFLICTO_AGENDA", "Equipo o sede ocupado en otra division", HttpStatus.CONFLICT);
            }
        }
        for (var other : repo.listAll(base + "/partidos")) {
            if (!active(other) || id.equals(other.get("id")) || "CANCELADO".equals(other.get("estadoPartido"))
                    || other.get("fechaHoraInicio") == null) continue;
            Slot existing = Slot.read(other);
            if (slot.start.isBefore(existing.end) && existing.start.isBefore(slot.end)
                    && (row.get("sedeId") != null && row.get("sedeId").equals(other.get("sedeId"))
                    || teams.stream().anyMatch(t -> t.equals(other.get(LOCAL)) || t.equals(other.get(VISITA)))))
                throw new BusinessException("CONFLICTO_AGENDA", "Equipo o sede con horario ocupado", HttpStatus.CONFLICT);
        }
    }

    private static void reconcile(FirestoreRepository repo, String base, String match, Map<String,Object> game,
                                  DeporteStrategy sport, String editedId, Map<String,Object> change) {
        var details = new ArrayList<Map<String,Object>>();
        for (var item : repo.listAll(base + "/anotaciones"))
            if (match.equals(item.get("partidoId")) && active(item) && (editedId == null || !editedId.equals(item.get("id"))))
                details.add(item);
        if (change != null && active(change)) details.add(change);
        var roster = repo.listAll(base + "/plantillas").stream().filter(DomainRules::active).toList();
        int home = 0, away = 0;
        for (var detail : details) {
            String team = ref(detail, "inscripcionId"), player = ref(detail, "jugadorId");
            boolean local = team.equals(game.get(LOCAL));
            if (!local && !team.equals(game.get(VISITA)) || roster.stream().noneMatch(member ->
                    player.equals(member.get("jugadorId")) && team.equals(member.get("inscripcionId"))))
                throw invalid("pertenencia del jugador");
            String kind = text(detail, "tipoAnotacion");
            int value = sport.valor(kind), quantity = number(detail, "cantidad");
            if (value < 0 || quantity == 0) throw invalid("anotacion");
            int points = Math.multiplyExact(quantity, value);
            if (detail.containsKey("valorUnitario") && number(detail, "valorUnitario") != value
                    || detail.containsKey("totalPuntos") && number(detail, "totalPuntos") != points)
                throw invalid("valor de anotacion");
            if (local != "AUTOGOL".equals(kind)) home = Math.addExact(home, points);
            else away = Math.addExact(away, points);
        }
        if (Boolean.TRUE.equals(game.get("detalleAnotacionesCompleto"))
                && (home != number(game, "marcadorLocal") || away != number(game, "marcadorVisitante")))
            throw invalid("detalle y marcador");
    }

    private static boolean active(Map<String,Object> row) {
        return Boolean.TRUE.equals(row.getOrDefault("activo", true));
    }

    private static void unique(FirestoreRepository repo, String path, String id, String key, String value) {
        if (repo.listAll(path).stream().anyMatch(other -> active(other) && !id.equals(other.get("id"))
                && value.equals(other.get(key)))) throw new BusinessException("DUPLICADO", "Ya existe " + key, HttpStatus.CONFLICT);
    }

    private static Map<String,Object> require(FirestoreRepository repo, String path) {
        return repo.findById(path).filter(DomainRules::active).orElseThrow(() -> invalid("referencia inexistente o inactiva"));
    }

    private static String text(Map<String,Object> row, String key) {
        if (row.get(key) instanceof String s && !s.isBlank()) return s;
        throw invalid(key);
    }

    private static String ref(Map<String,Object> row, String key) {
        String id = text(row, key);
        FirestoreRepository.requireId(id);
        return id;
    }

    private static int number(Map<String,Object> row, String key) {
        try { return DeporteStrategy.entero(row.get(key)); }
        catch (IllegalArgumentException e) { throw invalid(key); }
    }

    private static BusinessException invalid(String field) {
        return new BusinessException("DATOS_INVALIDOS", "Revise " + field, HttpStatus.BAD_REQUEST);
    }
}
