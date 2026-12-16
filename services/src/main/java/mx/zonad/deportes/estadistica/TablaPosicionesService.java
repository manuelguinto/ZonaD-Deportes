package mx.zonad.deportes.estadistica;

import java.util.*;
import static mx.zonad.deportes.estadistica.DeporteStrategy.*;
import static mx.zonad.deportes.estadistica.EstadisticaService.id;

final class TablaPosicionesService {
    private final Map<String, Map<String, Object>> filas = new TreeMap<>();
    private final Map<String, Object> division;
    private final DeporteStrategy deporte;

    TablaPosicionesService(Map<String, Object> division, DeporteStrategy deporte,
                           List<Map<String, Object>> inscripciones) {
        this.division = division;
        this.deporte = deporte;
        Set<String> equipos = new HashSet<>();
        for (var inscripcion : inscripciones) {
            String clave = id(inscripcion.get("id"));
            var fila = deporte.nuevaFila();
            fila.put("inscripcionId", clave);
            String equipo = id(inscripcion.get("equipoId"));
            if (!equipos.add(equipo)) throw new IllegalArgumentException("Equipo duplicado");
            fila.put("equipoId", equipo);
            fila.put("grupoId", inscripcion.get("grupoId"));
            filas.put(clave, fila);
        }
    }

    boolean participa(String clave) { return filas.containsKey(clave); }
    Object equipo(String clave) { return filas.get(clave).get("equipoId"); }

    boolean regular(Map<String, Object> partido) {
        return !"ELIMINACION_DIRECTA".equals(division.get("formatoCompetencia")) && faseRegular(partido);
    }

    static boolean faseRegular(Map<String, Object> partido) {
        return Set.of("REGULAR", "GRUPO", "GRUPOS", "FASE_GRUPOS", "TODOS_CONTRA_TODOS")
                .contains(Objects.toString(partido.get("fase"), "REGULAR"));
    }

    void registrar(Map<String, Object> partido, String local, String visita, int a, int b,
                   RankingJugadoresService.Canastas canastas) {
        var uno = filas.get(local);
        var dos = filas.get(visita);
        Object grupo = uno.get("grupoId");
        if (!Objects.equals(grupo, dos.get("grupoId")) || partido.get("grupoId") != null
                && !Objects.equals(grupo, partido.get("grupoId"))) throw new IllegalArgumentException("Grupo invalido");
        deporte.acumular(uno, a, b, division);
        deporte.acumular(dos, b, a, division);
        if ("BASQUETBOL".equals(deporte.codigo())) {
            canastas(uno, canastas.local(), canastas.visita());
            canastas(dos, canastas.visita(), canastas.local());
        }
    }

    private void canastas(Map<String, Object> fila, int favor, int contra) {
        sumar(fila, "canastasFavor", favor);
        sumar(fila, "canastasContra", contra);
        sumar(fila, "diferenciaCanastas", favor - contra);
    }

    Map<String, Map<String, Object>> ordenar() {
        int corte = entero(division.getOrDefault("numeroEquiposClasificados", 0));
        var orden = descendente("puntosClasificacion");
        Object criterios = division.getOrDefault("criteriosDesempate", List.of(deporte.diferencia(), deporte.unidad() + "Favor"));
        if (!(criterios instanceof List<?> lista)) throw new IllegalArgumentException();
        for (Object criterio : lista) {
            String campo = switch (String.valueOf(criterio)) {
                case "DG", "DP", "DIFERENCIA_GOLES", "DIFERENCIA_PUNTOS" -> deporte.diferencia();
                case "GF", "PF", "GOLES_FAVOR", "PUNTOS_FAVOR" -> deporte.unidad() + "Favor";
                case "PG", "VICTORIAS", "PARTIDOS_GANADOS" -> "partidosGanados";
                case "DIFERENCIA_CANASTAS" -> "diferenciaCanastas";
                case "CANASTAS_FAVOR" -> "canastasFavor";
                default -> String.valueOf(criterio);
            };
            if (!deporte.nuevaFila().containsKey(campo)) throw new IllegalArgumentException("Criterio invalido");
            var desempate = descendente(campo);
            if (campo.endsWith("Contra") || campo.equals("partidosPerdidos")) desempate = desempate.reversed();
            orden = orden.thenComparing(desempate);
        }
        Map<Object, Integer> grupos = new HashMap<>();
        for (var fila : filas.values().stream().sorted(orden.thenComparing(m -> (String) m.get("inscripcionId"))).toList()) {
            int lugar = grupos.merge(fila.get("grupoId"), 1, Integer::sum);
            fila.put("posicion", lugar);
            if (corte > 0) fila.put("clasificado", lugar <= corte && (int) fila.get("partidosJugados") > 0);
        }
        return filas;
    }

    static Comparator<Map<String, Object>> descendente(String campo) {
        return Comparator.<Map<String, Object>>comparingInt(m -> (int) m.get(campo)).reversed();
    }
}
