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

    static Map<String,Object> registerPlayer(FirestoreRepository repo,String tournament,String division,Map<String,Object> input) {
        FirestoreRepository.requireId(tournament);
        FirestoreRepository.requireId(division);
        String name=text(input,"nombre").strip(), entry=ref(input,"inscripcionId");
        int number=number(input,"dorsal");
        if(name.length()>100 || number>999) throw invalid("nombre o dorsal");
        String root="torneos/"+tournament, base=root+"/divisiones/"+division;
        return repo.atomic(tx -> {
            require(tx,root);
            var category=require(tx,base);
            var registration=require(tx,base+"/inscripciones/"+entry);
            require(tx,"equipos/"+ref(registration,"equipoId"));
            for(var member:tx.listAll(base+"/plantillas"))
                if(active(member)&&entry.equals(member.get("inscripcionId"))&&member.get("dorsal") instanceof Number n&&n.intValue()==number)
                    throw new BusinessException("DUPLICADO","Ese número ya está ocupado en el equipo.",HttpStatus.CONFLICT);
            LocalDate birth=null;
            if(category.get("edadMinima")!=null||category.get("edadMaxima")!=null){
                try {
                    birth=LocalDate.parse(text(input,"fechaNacimiento"));
                    age(category,birth);
                } catch(DateTimeParseException e){throw invalid("fecha de nacimiento");}
            }
            String player=UUID.randomUUID().toString();
            var roster=new HashMap<String,Object>(Map.of("jugadorId",player,"inscripcionId",entry,"dorsal",number));
            if(input.get("autorizadoPublicacionNombre") instanceof Boolean publish)
                roster.put("autorizadoPublicacionNombre",publish);
            tx.guardTournament(root);
            tx.createAt("jugadores",player,Map.of("nombre",name));
            if(birth!=null)tx.createAt(base+"/datos-privados",player,Map.of("fechaNacimiento",birth.toString()));
            return tx.createAt(base+"/plantillas",player,roster);
        });
    }

    private static void guard(FirestoreRepository tx, String path) {
        if (path.startsWith("torneos/"))
            tx.guardTournament(path.substring(0, path.indexOf('/', 8)));
    }

    static Map<String,Object> update(FirestoreRepository repo, String path, String id, Map<String,Object> changes) {
        return repo.atomic(tx -> updateInTransaction(tx, path, id, changes));
    }

    static Map<String,Object> changeVenue(FirestoreRepository repo,String path,String id,Map<String,Object> body) {
        FirestoreRepository.requireId(id);
        if(!Set.of("sedeId","version").containsAll(body.keySet())) throw invalid("campos de sede");
        String venue=ref(body,"sedeId");
        return repo.atomic(tx -> {
            var match=tx.findById(path+"/"+id).orElseThrow(()->invalid("partido"));
            if(!Set.of("PROGRAMADO","REPROGRAMADO","PENDIENTE").contains(text(match,"estadoPartido")))
                throw invalid("partido programado");
            require(tx,"sedes/"+venue);
            guard(tx,path);
            return tx.update(path+"/"+id,body);
        });
    }

    private static Map<String,Object> updateInTransaction(FirestoreRepository repo, String path, String id, Map<String,Object> changes) {
        FirestoreRepository.requireId(id);
        var previous = repo.findById(path + "/" + id).orElseThrow(() ->
                new BusinessException("NO_ENCONTRADO", "Registro inexistente", HttpStatus.NOT_FOUND));
        var merged = new HashMap<>(previous);
        merged.putAll(changes);
        if (path.endsWith("/anotaciones") && !Objects.equals(previous.get("partidoId"), merged.get("partidoId")))
            throw invalid("partidoId");
        var incomplete = new ArrayList<String>();
        validate(repo, path, id, merged, incomplete);
        var patch = new HashMap<>(changes);
        if (previous.containsKey("version")) patch.putIfAbsent("version", previous.get("version"));
        guard(repo, path);
        var saved = repo.update(path + "/" + id, patch);
        incomplete.forEach(repo::markDetailIncomplete);
        return saved;
    }

    public static void validate(FirestoreRepository repo, String path, String id, Map<String,Object> row) {
        validate(repo,path,id,row,null);
    }

    private static void validate(FirestoreRepository repo, String path, String id, Map<String,Object> row, List<String> incomplete) {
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
                case "sedes" -> {
                    String venue=text(row,"nombre").strip();
                    if(venue.length()>100) throw invalid("nombre de sede");
                    if(active(row) && repo.listAll(path).stream().anyMatch(other -> active(other)
                            && !id.equals(other.get("id")) && other.get("nombre") instanceof String name
                            && venue.equalsIgnoreCase(name.strip())))
                        throw new BusinessException("DUPLICADO","Ya existe una sede activa con ese nombre.",HttpStatus.CONFLICT);
                }
                case "equipos", "deportes", "categorias", "torneos", "grupos" -> {
                    if (!row.containsKey("codigo")) text(row, "nombre");
                }
                case "divisiones" -> {
                    sport(repo, row);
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
                    if (!reconcile(repo, base, match, game, sport(repo, require(repo, base)), id, row)) {
                        if (incomplete == null) throw invalid("detalle y marcador");
                        incomplete.add(base + "/partidos/" + match);
                    }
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
        if (row.get("sedeId") != null) {
            String venue=ref(row,"sedeId");
            if (repo.findById("sedes/"+venue).filter(DomainRules::active).isEmpty()
                    && repo.findById(base+"/partidos/"+id).filter(old -> venue.equals(old.get("sedeId"))).isEmpty())
                throw invalid("sede inexistente o inactiva");
        }
        if ("CANCELADO".equals(state) || !active(row)) return;
        var division = require(repo, base);
        String home = ref(row, LOCAL), away = ref(row, VISITA);
        if (home.equals(away)) throw invalid("equipos");
        for (String team : List.of(home, away)) require(repo, base + "/inscripciones/" + team);
        if (row.get("fechaHoraInicio") != null || row.get("fechaHoraFin") != null || planned && !"PENDIENTE".equals(state))
            validateTime(row);
        if (confirmed || score) {
            int a = number(row, "marcadorLocal"), b = number(row, "marcadorVisitante");
            var strategy = sport(repo, division);
            if (confirmed && a == b && !strategy.admiteEmpate(division))
                throw invalid("empate");
            if (Boolean.TRUE.equals(row.get("detalleAnotacionesCompleto")))
                if (!reconcile(repo, base, id, row, strategy, null, null)) throw invalid("detalle y marcador");
        } else if (Boolean.TRUE.equals(row.get("detalleAnotacionesCompleto"))) throw invalid("marcador");
    }

    private static void validateTime(Map<String,Object> row) {
        Instant start = OffsetDateTime.parse(text(row, "fechaHoraInicio")).toInstant();
        if (row.get("fechaHoraFin") != null &&
                !OffsetDateTime.parse(text(row, "fechaHoraFin")).toInstant().isAfter(start))
            throw invalid("fechaHoraFin");
    }

    private static boolean reconcile(FirestoreRepository repo, String base, String match, Map<String,Object> game,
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
        return !Boolean.TRUE.equals(game.get("detalleAnotacionesCompleto"))
                || home == number(game, "marcadorLocal") && away == number(game, "marcadorVisitante");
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
