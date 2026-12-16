package mx.zonad.deportes.publico;

import com.fasterxml.jackson.annotation.JsonValue;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Set;

/** JSON plano. Ninguna referencia al documento original sobrevive a la proyeccion. */
record PublicView(@JsonValue Map<String, Object> fields) {
    static final Set<String> RESOURCES = Set.of("grupos", "inscripciones", "plantillas",
            "partidos", "anotaciones", "posiciones", "lideres");

    private static final Map<String, Set<String>> FIELDS = Map.ofEntries(
            Map.entry("deportes", Set.of("id", "codigo", "nombre", "tipoEstadistica", "permiteEmpate", "activo")),
            Map.entry("categorias", Set.of("id", "codigo", "nombre", "edadMinima", "edadMaxima", "activo")),
            Map.entry("torneos", Set.of("id", "codigo", "nombre", "descripcion", "logoUrl", "bannerUrl",
                    "fechaInicio", "fechaFin", "zonaHoraria", "estadoTorneo", "municipio", "estadoGeografico",
                    "pais", "publicado", "activo")),
            Map.entry("divisiones", Set.of("id", "codigo", "nombre", "deporteId", "categoriaId", "rama",
                    "formatoCompetencia", "puntosVictoria", "puntosEmpate", "puntosDerrota", "permiteEmpate",
                    "metricaLiderAnotacion", "numeroEquiposClasificados", "activo")),
            Map.entry("grupos", Set.of("id", "codigo", "nombre", "activo")),
            Map.entry("inscripciones", Set.of("id", "equipoId", "grupoId", "activo")),
            Map.entry("partidos", Set.of("id", "codigo", "grupoId", "jornada", "fase", "fechaHoraInicio",
                    "fechaHoraFin", "sedeId", "equipoLocalInscripcionId", "equipoVisitanteInscripcionId",
                    "marcadorLocal", "marcadorVisitante", "penalesLocal", "penalesVisitante",
                    "ganadorInscripcionId", "estadoPartido", "resultadoConfirmado", "activo")),
            Map.entry("posiciones", Set.of("inscripcionId", "equipoId", "grupoId", "posicion", "clasificado",
                    "partidosJugados", "partidosGanados", "partidosEmpatados", "partidosPerdidos",
                    "puntosClasificacion", "golesFavor", "golesContra", "diferenciaGoles", "puntosFavor",
                    "puntosContra", "diferenciaPuntos", "canastasFavor", "canastasContra", "diferenciaCanastas")),
            // El ID del documento puede identificar al menor. La fila tampoco acredita consentimiento.
            Map.entry("plantillas", Set.of("inscripcionId", "dorsal", "posicion")),
            Map.entry("anotaciones", Set.of("partidoId", "inscripcionId", "tipoAnotacion", "cantidad",
                    "valorUnitario", "totalPuntos", "periodo", "minuto")),
            Map.entry("lideres", Set.of("inscripcionId", "equipoId", "categoriaId", "goles", "tirosLibres",
                    "dobles", "triples", "totalCanastas", "totalPuntos", "posicionRanking", "posicionPuntos",
                    "posicionCanastas")));

    static PublicView from(String collection, Map<String, Object> source) {
        var projection = new LinkedHashMap<String, Object>();
        for (String field : FIELDS.get(collection)) {
            Object value = source.get(field);
            if (value instanceof String || value instanceof Number || value instanceof Boolean
                    || value == null && source.containsKey(field)) {
                projection.put(field, value);
            }
        }
        return new PublicView(projection);
    }
}
