package mx.zonad.deportes.estadistica;

import java.util.*;
import static mx.zonad.deportes.estadistica.DeporteStrategy.*;
import static mx.zonad.deportes.estadistica.EstadisticaService.id;

final class RankingJugadoresService {
    record Canastas(int local, int visita) {}
    private final Map<String, Map<String, Object>> jugadores = new TreeMap<>();
    private final Map<String, String> plantilla = new HashMap<>();
    private final DeporteStrategy deporte;
    private final Map<String, Object> division;

    RankingJugadoresService(Map<String, Object> division, DeporteStrategy deporte, List<Map<String, Object>> altas) {
        this.division = division;
        this.deporte = deporte;
        for (var alta : altas) {
            String jugador = id(alta.get("jugadorId"));
            if (plantilla.put(jugador, id(alta.get("inscripcionId"))) != null)
                throw new IllegalArgumentException("Jugador duplicado");
        }
    }

    Canastas procesar(List<Map<String, Object>> anotaciones, String local, String visita, int a, int b, boolean completo) {
        int golesLocal = 0, golesVisita = 0, canastasLocal = 0, canastasVisita = 0;
        for (var anotacion : anotaciones) {
            String tipo = Objects.toString(anotacion.get("tipoAnotacion"), "");
            int valor = deporte.valor(tipo);
            if (valor == 0) continue;
            Object equipo = anotacion.get("inscripcionId");
            Object jugador = anotacion.get("jugadorId");
            boolean esLocal = local.equals(equipo);
            if (valor < 0 || !esLocal && !visita.equals(equipo) || !equipo.equals(plantilla.get(jugador))) {
                if (completo) throw new IllegalArgumentException("Anotacion invalida");
                continue;
            }
            int cantidad = entero(anotacion.get("cantidad"));
            if (cantidad == 0) continue;
            int puntos = Math.multiplyExact(cantidad, valor);
            boolean autogol = "AUTOGOL".equals(tipo);
            if (esLocal != autogol) golesLocal = Math.addExact(golesLocal, puntos);
            else golesVisita = Math.addExact(golesVisita, puntos);
            if (autogol) continue;
            var fila = jugadores.computeIfAbsent(id(jugador), clave -> new LinkedHashMap<>(Map.of(
                    "jugadorId", clave, "inscripcionId", equipo, "goles", 0, "tirosLibres", 0,
                    "dobles", 0, "triples", 0, "totalCanastas", 0, "totalPuntos", 0)));
            if (division.containsKey("categoriaId")) fila.put("categoriaId", division.get("categoriaId"));
            if ("FUTBOL".equals(deporte.codigo())) {
                sumar(fila, "goles", cantidad);
            } else {
                sumar(fila, valor == 1 ? "tirosLibres" : valor == 2 ? "dobles" : "triples", cantidad);
                sumar(fila, "totalPuntos", puntos);
                if (valor > 1) {
                    sumar(fila, "totalCanastas", cantidad);
                    if (esLocal) canastasLocal = Math.addExact(canastasLocal, cantidad);
                    else canastasVisita = Math.addExact(canastasVisita, cantidad);
                }
            }
        }
        if (completo && (golesLocal != a || golesVisita != b))
            throw new IllegalArgumentException("Detalle inconsistente");
        return new Canastas(canastasLocal, canastasVisita);
    }

    Map<String, Map<String, Object>> ordenar() {
        if ("FUTBOL".equals(deporte.codigo())) {
            asignar("goles", "posicionRanking");
        } else {
            asignar("totalPuntos", "posicionPuntos");
            asignar("totalCanastas", "posicionCanastas");
            String campo = "CANASTAS".equals(division.get("metricaLiderAnotacion")) ? "posicionCanastas" : "posicionPuntos";
            jugadores.values().forEach(fila -> fila.put("posicionRanking", fila.get(campo)));
        }
        return jugadores;
    }

    private void asignar(String campo, String destino) {
        var orden = TablaPosicionesService.descendente(campo).thenComparing(m -> (String) m.get("jugadorId"));
        int lugar = 0;
        for (var fila : jugadores.values().stream().sorted(orden).toList()) fila.put(destino, ++lugar);
    }
}
