package mx.zonad.deportes.estadistica;

import mx.zonad.deportes.importacion.ImportacionController;
import mx.zonad.deportes.repository.FirestoreRepository;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockHttpServletRequest;

import java.util.*;

import static org.junit.jupiter.api.Assertions.*;

/** Aceptación del cálculo con repositorio en memoria. */
class Cimientos2026Test {
    private static final String TORNEO = "cimientos-2026";
    private static final String C = "Coyuca C";
    private final Registro registro = new Registro();
    private final EstadisticaService motor = new EstadisticaService(registro,
            new DeporteStrategyFactory(List.of(new FutbolStrategy(), new BasquetbolStrategy())));

    // Doble de repositorio sin conexiones. Solo reproduce escrituras por ruta y merge superficial.
    static class Registro extends FirestoreRepository {
        final Map<String, Map<String, Object>> docs = new HashMap<>();
        @Override public <T> T atomic(java.util.function.Function<FirestoreRepository,T> op) { return op.apply(this); }

        Registro() { super(null, new org.springframework.mock.env.MockEnvironment().withProperty("spring.profiles.active", "test")); }

        @Override public Optional<Map<String, Object>> findById(String ruta) {
            return Optional.ofNullable(docs.get(ruta));
        }

        @Override public List<Map<String, Object>> list(String ruta, String cursor, String estado, int limite) {
            return docs.entrySet().stream().filter(e -> e.getKey().startsWith(ruta + "/"))
                    .map(Map.Entry::getValue).limit(limite).toList();
        }

        @Override public List<Map<String, Object>> listAll(String ruta) {
            return list(ruta, null, null, Integer.MAX_VALUE);
        }

        @Override public void replaceStatistics(String ruta, Map<String, Map<String, Object>> lote) {
            docs.keySet().removeIf(key -> key.startsWith(ruta + "/posiciones/") || key.startsWith(ruta + "/lideres/"));
            docs.putAll(lote);
        }



        @Override public Map<String, Object> update(String ruta, Map<String, Object> cambios) {
            var doc = docs.computeIfAbsent(ruta, k -> new HashMap<>());
            doc.putAll(cambios);
            return doc;
        }

        @Override public Map<String, Object> createAt(String ruta, String id, Map<String, Object> datos) {
            docs.put(ruta + "/" + id, new HashMap<>(datos));
            return datos;
        }
    }

    private String base;
    private String division;

    private void iniciar(String deporte, int a, int b, int c, int d, int e, int f) {
        division = deporte + "-Hormiguitas";
        base = "torneos/" + TORNEO + "/divisiones/" + division;
        registro.update(base, Map.of("codigoDeporte", deporte));
        for (String jugador : List.of("J1", "J2"))
            registro.update(base + "/plantillas/" + jugador, Map.of("jugadorId", jugador, "inscripcionId", C));
        for (String equipo : List.of("Coyuca A", "Coyuca B", C, "Mogotes", "Embarcadero", "Cayaco"))
            registro.update(base + "/inscripciones/" + equipo, Map.of("id", equipo, "equipoId", equipo));
        partido("1", "20T11:00", C, "Mogotes", a, b);
        partido("2", "22T08:00", "Embarcadero", C, c, d);
        partido("3", "24T09:00", C, "Cayaco", e, f);
    }

    private void partido(String id, String fecha, String local, String visita, int a, int b) {
        registro.update(base + "/partidos/" + id, Map.of(
                "codigoPartido", id, "codigoDivision", division, "fechaHoraInicio", "2026-12-" + fecha + ":00-06:00",
                "sedeId", "Campo 3 Cimientos", "equipoLocalInscripcionId", local,
                "equipoVisitanteInscripcionId", visita, "marcadorLocal", a, "marcadorVisitante", b,
                "estadoPartido", "FINALIZADO", "resultadoConfirmado", true));
    }

    private void anotar(String partido, String jugador, String tipo, int cantidad) {
        registro.update(base + "/anotaciones/" + partido + jugador + tipo, Map.of(
                "partidoId", partido, "jugadorId", jugador, "inscripcionId", C,
                "tipoAnotacion", tipo, "cantidad", cantidad));
    }

    private Map<String, Object> recalcular() {
        motor.recalcular(TORNEO, division);
        return registro.docs.get(base + "/posiciones/" + C);
    }

    @Test void futbolLocalYCorreccionVisitante() {
        iniciar("FUTBOL", 3, 1, 2, 2, 1, 0);
        var tabla = recalcular();
        assertEquals(List.of(3, 2, 1, 0, 6, 3, 3, 7), List.of("partidosJugados", "partidosGanados",
                "partidosEmpatados", "partidosPerdidos", "golesFavor", "golesContra",
                "diferenciaGoles", "puntosClasificacion").stream().map(tabla::get).toList());
        assertEquals(0, registro.docs.get(base + "/posiciones/Coyuca A").get("puntosClasificacion"));
        verificarTabla("diferenciaGoles", 7, 0, 0, 0, 1, 0);
        registro.update(base + "/partidos/2", Map.of("marcadorVisitante", 3));
        assertEquals(9, recalcular().get("puntosClasificacion"));
        assertEquals(9, recalcular().get("puntosClasificacion"));
        assertEquals(6, registro.list(base + "/posiciones", null, null, 500).size());
        registro.update(base + "/partidos/2", Map.of("estadoPartido", "CANCELADO", "resultadoConfirmado", false));
        assertEquals(2, recalcular().get("partidosJugados"));
        assertEquals(6, recalcular().get("puntosClasificacion"));
    }

    @Test void golesYRankingTrasCancelar() {
        iniciar("FUTBOL", 3, 1, 2, 2, 1, 0);
        anotar("1", "J1", "GOL", 2);
        anotar("1", "J1", "GOL_PENAL", 1);
        anotar("2", "J1", "AUTOGOL", 1);
        anotar("2", "J1", "PENAL_DESEMPATE", 1);
        anotar("3", "J2", "GOL", 1);
        recalcular();
        var lider = registro.docs.get(base + "/lideres/J1");
        assertEquals(3, lider.get("goles"));
        assertEquals(1, lider.get("posicionRanking"));
        registro.update(base + "/partidos/1", Map.of("estadoPartido", "CANCELADO", "resultadoConfirmado", false));
        recalcular();
        assertFalse(registro.docs.containsKey(base + "/lideres/J1"));
        assertEquals(1, registro.docs.get(base + "/lideres/J2").get("posicionRanking"));
    }

    @Test void basquetbolAdmiteEmpatesInclusoEnCategoriasAnteriores() {
        iniciar("BASQUETBOL", 1, 1, 0, 0, 22, 24);
        assertTrue(new BasquetbolStrategy().admiteEmpate(Map.of("permiteEmpate", false)));
        var tabla = recalcular();
        assertEquals(3, tabla.get("partidosJugados"));
        assertEquals(2, tabla.get("partidosEmpatados"));
    }

    @Test void basquetbolPuntosCanastasYCorreccion() {
        iniciar("BASQUETBOL", 20, 15, 12, 18, 22, 24);
        anotar("1", "J1", "TIRO_LIBRE", 4);
        anotar("1", "J1", "DOBLE", 5);
        anotar("1", "J1", "TRIPLE", 2);
        anotar("2", "J2", "DOBLE", 9);
        var tabla = recalcular();
        assertEquals(2, tabla.get("partidosGanados"));
        assertEquals(60, tabla.get("puntosFavor"));
        assertEquals(51, tabla.get("puntosContra"));
        assertEquals(16, tabla.get("canastasFavor"));
        verificarTabla("diferenciaPuntos", 5, 0, 0, 1, 1, 2);
        var j1 = registro.docs.get(base + "/lideres/J1");
        var j2 = registro.docs.get(base + "/lideres/J2");
        assertEquals(20, j1.get("totalPuntos"));
        assertEquals(7, j1.get("totalCanastas"));
        assertEquals(18, j2.get("totalPuntos"));
        assertEquals(9, j2.get("totalCanastas"));
        assertEquals(2, j2.get("posicionRanking"));
        assertEquals(1, j1.get("posicionPuntos"));
        assertEquals(1, j2.get("posicionCanastas"));
        registro.update(base + "/partidos/3", Map.of("marcadorLocal", 26));
        assertEquals(3, recalcular().get("partidosGanados"));
        registro.update(base + "/partidos/2", Map.of("estadoPartido", "CANCELADO", "resultadoConfirmado", false));
        assertEquals(2, recalcular().get("partidosGanados"));
        assertEquals(2, recalcular().get("partidosJugados"));
        assertEquals(6, registro.list(base + "/posiciones", null, null, 500).size());
        assertFalse(registro.docs.containsKey(base + "/lideres/J2"));
    }

    private void verificarTabla(String diferencia, Integer... puntos) {
        var filas = registro.listAll(base + "/posiciones");
        assertEquals(List.of(puntos), List.of(C, "Coyuca A", "Coyuca B", "Mogotes", "Embarcadero", "Cayaco")
                .stream().map(id -> registro.docs.get(base + "/posiciones/" + id).get("puntosClasificacion")).toList());
        assertEquals(0, filas.stream().mapToInt(f -> (int) f.get(diferencia)).sum());
        assertEquals(filas.stream().mapToInt(f -> (int) f.get("partidosGanados")).sum(),
                filas.stream().mapToInt(f -> (int) f.get("partidosPerdidos")).sum());
        assertEquals(List.of(1,2,3,4,5,6), filas.stream().map(f -> (int) f.get("posicion")).sorted().toList());
    }

    @Test void gruposDesempateCorteYExclusiones() {
        iniciar("FUTBOL", 3, 1, 2, 2, 1, 0);
        registro.update(base, Map.of("puntosVictoria", 5, "numeroEquiposClasificados", 1,
                "criteriosDesempate", List.of("GF", "DG")));
        for (var equipo : registro.listAll(base + "/inscripciones"))
            equipo.put("grupoId", List.of("Coyuca A", "Coyuca B").contains(equipo.get("id")) ? "A" : "B");
        registro.update(base + "/partidos/2", Map.of("fase", "FINAL"));
        registro.update(base + "/partidos/3", Map.of("activo", false));
        partido("4", "24T10:00", "Coyuca A", "Coyuca B", 2, 2);
        assertEquals(5, recalcular().get("puntosClasificacion"));
        assertEquals(true, registro.docs.get(base + "/posiciones/" + C).get("clasificado"));
        assertEquals(1, registro.docs.get(base + "/posiciones/Coyuca A").get("posicion"));
        assertEquals(2, registro.docs.get(base + "/posiciones/Coyuca B").get("posicion"));
        registro.update(base + "/partidos/1", Map.of("estadoPartido", "EN_CURSO"));
        assertEquals(0, recalcular().get("partidosJugados"));
    }

    @Test void detalleCompletoYPlantillaSeCompruebanAntesDePublicar() {
        iniciar("FUTBOL", 3, 1, 2, 2, 1, 0);
        recalcular();
        registro.update(base + "/partidos/1", Map.of("detalleAnotacionesCompleto", true));
        anotar("1", "J1", "GOL", 3);
        assertFalse(motor.validar(TORNEO, division));
        assertThrows(mx.zonad.deportes.exception.BusinessException.class, this::recalcular);
        assertFalse(registro.docs.containsKey(base + "/lideres/J1"));
        anotar("1", "J2", "AUTOGOL", 1);
        assertTrue(motor.validar(TORNEO, division));
        assertEquals(2L, recalcular().get("versionCalculo"));
        registro.update(base + "/plantillas/J1", Map.of("activo", false));
        assertFalse(motor.validar(TORNEO, division));
    }

}
