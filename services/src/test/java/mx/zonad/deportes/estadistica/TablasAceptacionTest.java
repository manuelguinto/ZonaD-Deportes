package mx.zonad.deportes.estadistica;

import mx.zonad.deportes.repository.FirestoreRepository;
import org.junit.jupiter.api.Test;

import java.util.*;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

/** ZD-031. Oráculo por inscripción, separado de las estrategias y de Firestore. */
class TablasAceptacionTest {
    private static final String BASE = "torneos/cimientos-2026/divisiones/hormiguitas";
    private static final List<String> EQUIPOS = List.of("A", "B", "C", "Mogotes", "Embarcadero", "Cayaco");
    private final FirestoreRepository repo = mock(FirestoreRepository.class);
    private final EstadisticaService motor = new EstadisticaService(repo,
            new DeporteStrategyFactory(List.of(new FutbolStrategy(), new BasquetbolStrategy())));
    private final Map<String, Map<String, Object>> vista = new HashMap<>();

    private Map<String, Object> partido(String id, String local, String visita, int a, int b) {
        return new HashMap<>(Map.of("id", id, "codigoPartido", id, "estadoPartido", "FINALIZADO",
                "resultadoConfirmado", true, "equipoLocalInscripcionId", local,
                "equipoVisitanteInscripcionId", visita, "marcadorLocal", a, "marcadorVisitante", b));
    }

    private void preparar(String deporte, List<Map<String, Object>> partidos) {
        when(repo.atomic(any())).thenAnswer(i -> i.<java.util.function.Function<FirestoreRepository,Object>>getArgument(0).apply(repo));
        when(repo.findById(BASE)).thenReturn(Optional.of(Map.of("codigoDeporte", deporte)));
        when(repo.listAll(BASE + "/inscripciones")).thenReturn(EQUIPOS.stream()
                .map(id -> Map.<String, Object>of("id", id, "equipoId", "club-" + id)).toList());
        when(repo.listAll(BASE + "/partidos")).thenReturn(partidos);
        doAnswer(inv -> {
            vista.clear();
            Map<String, Map<String, Object>> datos = inv.getArgument(1);
            vista.putAll(datos);
            return null;
        }).when(repo).replaceStatistics(eq(BASE), anyMap());
    }

    private Map<String, Integer> comprobar(String unidad, int[][] esperado) {
        motor.recalcular("cimientos-2026", "hormiguitas");
        var orden = new HashMap<String, Integer>();
        var campos = List.of("partidosJugados", "partidosGanados", "partidosEmpatados",
                "partidosPerdidos", unidad + "Favor", unidad + "Contra",
                unidad.equals("goles") ? "diferenciaGoles" : "diferenciaPuntos", "puntosClasificacion");
        for (int i = 0; i < EQUIPOS.size(); i++) {
            String id = EQUIPOS.get(i);
            var fila = vista.get(BASE + "/posiciones/" + id);
            assertNotNull(fila, id);
            assertEquals("club-" + id, fila.get("equipoId"));
            assertArrayEquals(esperado[i], campos.stream().mapToInt(k -> ((Number) fila.get(k)).intValue())
                    .toArray(), id + " " + campos);
            orden.put(id, ((Number) fila.get("posicion")).intValue());
        }
        assertEquals(Set.of(1, 2, 3, 4, 5, 6), new HashSet<>(orden.values()));
        return orden;
    }

    @Test void futbolConservaElDesempateAunqueCambieElOrdenDeLectura() {
        var partidos = new ArrayList<>(List.of(partido("1", "C", "Mogotes", 3, 1),
                partido("2", "Embarcadero", "C", 2, 2), partido("3", "C", "Cayaco", 1, 0)));
        preparar("FUTBOL", partidos);
        int[][] filas = {
                {0,0,0,0,0,0,0,0}, {0,0,0,0,0,0,0,0}, {3,2,1,0,6,3,3,7},
                {1,0,0,1,1,3,-2,0}, {1,0,1,0,2,2,0,1}, {1,0,0,1,0,1,-1,0}
        };
        var orden = comprobar("goles", filas);
        assertEquals(1, orden.get("C"));
        assertEquals(2, orden.get("Embarcadero"));
        Collections.reverse(partidos);
        assertEquals(orden, comprobar("goles", filas));
    }

    @Test void basquetbolIgnoraElResultadoSinConfirmarEnAmbosLados() {
        var pendiente = partido("4", "A", "B", 90, 80);
        pendiente.put("resultadoConfirmado", false);
        preparar("BASQUETBOL", List.of(partido("1", "C", "Mogotes", 20, 15),
                partido("2", "Embarcadero", "C", 12, 18), partido("3", "C", "Cayaco", 22, 24), pendiente));
        comprobar("puntos", new int[][] {
                {0,0,0,0,0,0,0,0}, {0,0,0,0,0,0,0,0}, {3,2,0,1,60,51,9,5},
                {1,0,0,1,15,20,-5,1}, {1,0,0,1,12,18,-6,1}, {1,1,0,0,24,22,2,2}
        });
    }
}
