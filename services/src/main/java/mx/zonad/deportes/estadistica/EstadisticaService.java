package mx.zonad.deportes.estadistica;

import mx.zonad.deportes.exception.BusinessException;
import mx.zonad.deportes.repository.FirestoreRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import java.time.Instant;
import java.util.*;
import java.util.stream.Collectors;
import java.util.stream.Stream;

import static mx.zonad.deportes.estadistica.DeporteStrategy.entero;

@Service
public class EstadisticaService {
    private final FirestoreRepository repository;
    private final DeporteStrategyFactory factory;

    public EstadisticaService(FirestoreRepository repository, DeporteStrategyFactory factory) {
        this.repository = repository;
        this.factory = factory;
    }

    public Map<String, Object> recalcular(String torneoId, String divisionId) {
        return repository.atomic(repo -> new EstadisticaService(repo, factory).publicar(torneoId, divisionId));
    }

    private Map<String,Object> publicar(String torneoId, String divisionId) {
        String base = "torneos/" + torneoId + "/divisiones/" + divisionId;
        var calculo = calcular(base);
        long anterior = Stream.of("posiciones", "lideres")
                .flatMap(tipo -> repository.listAll(base + "/" + tipo).stream())
                .map(m -> m.get("versionCalculo")).filter(Number.class::isInstance)
                .mapToLong(v -> ((Number) v).longValue()).max().orElse(0);
        String fecha = Instant.now().toString();
        calculo.filas.values().forEach(fila -> {
            fila.put("activo", true);
            fila.put("fechaCalculo", fecha);
            fila.put("versionCalculo", Math.incrementExact(anterior));
        });
        repository.replaceStatistics(base, calculo.filas);
        return Map.of("rankingJugadores", calculo.jugadores, "partidosProcesados", calculo.partidos);
    }

    public boolean validar(String torneoId, String divisionId) {
        try {
            calcular("torneos/" + torneoId + "/divisiones/" + divisionId);
            return true;
        } catch (BusinessException e) {
            if (e.getStatus() == HttpStatus.UNPROCESSABLE_ENTITY) return false;
            throw e;
        }
    }

    private record Calculo(Map<String, Map<String, Object>> filas, int jugadores, int partidos) {}

    private Calculo calcular(String base) {
        var division = repository.findById(base).orElseThrow(() ->
                new BusinessException("NO_ENCONTRADO", "Division no encontrada", HttpStatus.NOT_FOUND));
        try {
            var deporte = deporte(division);
            var tabla = new TablaPosicionesService(division, deporte, activos(base + "/inscripciones"));
            var ranking = new RankingJugadoresService(division, deporte, activos(base + "/plantillas"));
            var anotaciones = activos(base + "/anotaciones").stream()
                    .collect(Collectors.groupingBy(a -> Objects.toString(a.get("partidoId"), "")));
            int partidos = 0;
            for (var partido : activos(base + "/partidos")) {
                if (!Boolean.TRUE.equals(partido.get("resultadoConfirmado"))
                        || !"FINALIZADO".equals(partido.get("estadoPartido"))) continue;
                String local = id(partido.get("equipoLocalInscripcionId"));
                String visita = id(partido.get("equipoVisitanteInscripcionId"));
                if (local.equals(visita)) throw new IllegalArgumentException();
                if (!tabla.participa(local) || !tabla.participa(visita)) continue;
                int a = entero(partido.get("marcadorLocal"));
                int b = entero(partido.get("marcadorVisitante"));
                boolean regular = tabla.regular(partido);
                if (a == b && ("BASQUETBOL".equals(deporte.codigo())
                        || regular && Boolean.FALSE.equals(division.get("permiteEmpate")))) continue;
                String clave = id(partido.getOrDefault("id", partido.get("codigoPartido")));
                var detalle = ranking.procesar(anotaciones.getOrDefault(clave, List.of()), local, visita,
                        a, b, Boolean.TRUE.equals(partido.get("detalleAnotacionesCompleto")));
                if (regular) tabla.registrar(partido, local, visita, a, b, detalle);
                partidos++;
            }
            Map<String, Map<String, Object>> filas = new LinkedHashMap<>();
            tabla.ordenar().forEach((id, fila) -> filas.put(base + "/posiciones/" + id, fila));
            var lideres = ranking.ordenar();
            lideres.forEach((id, fila) -> {
                fila.put("equipoId", tabla.equipo((String) fila.get("inscripcionId")));
                filas.put(base + "/lideres/" + id, fila);
            });
            return new Calculo(filas, lideres.size(), partidos);
        } catch (IllegalArgumentException | ArithmeticException e) {
            throw new BusinessException("ESTADISTICAS_INVALIDAS",
                    "Revise las reglas, participantes, marcadores y anotaciones", HttpStatus.UNPROCESSABLE_ENTITY);
        }
    }

    private DeporteStrategy deporte(Map<String, Object> division) {
        if (division.get("codigoDeporte") instanceof String codigo && !codigo.isBlank()) return factory.get(codigo);
        if (division.get("deporteId") == null) throw new BusinessException("DIVISION_SIN_DEPORTE",
                "La division no tiene deporte asociado", HttpStatus.UNPROCESSABLE_ENTITY);
        String deporte = id(division.get("deporteId"));
        return factory.get(repository.findById("deportes/" + deporte)
                .map(doc -> Objects.toString(doc.get("codigo"), deporte)).orElse(deporte));
    }

    private List<Map<String, Object>> activos(String ruta) {
        return repository.listAll(ruta).stream().filter(m -> Boolean.TRUE.equals(m.getOrDefault("activo", true))).toList();
    }

    static String id(Object valor) {
        if (valor instanceof String id && !id.isBlank() && !id.contains("/") && !id.equals(".") && !id.equals("..")) return id;
        throw new IllegalArgumentException("Identificador invalido");
    }
}
