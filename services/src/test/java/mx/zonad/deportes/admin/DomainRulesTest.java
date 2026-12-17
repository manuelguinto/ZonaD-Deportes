package mx.zonad.deportes.admin;

import mx.zonad.deportes.estadistica.EstadisticaService;
import mx.zonad.deportes.exception.BusinessException;
import mx.zonad.deportes.repository.FirestoreRepository;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockHttpServletRequest;

import java.util.*;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class DomainRulesTest {
    private static final String BASE = "torneos/t/divisiones/d";
    private final FirestoreRepository repo = mock(FirestoreRepository.class);
    @org.junit.jupiter.api.BeforeEach
    void transaction() {
        when(repo.atomic(org.mockito.Mockito.any())).thenAnswer(i ->
                i.<java.util.function.Function<FirestoreRepository,Object>>getArgument(0).apply(repo));
    }

    private void document(String path, Map<String,Object> data) {
        when(repo.findById(path)).thenReturn(Optional.of(data));
    }

    private void validate(String collection, Map<String,Object> data) {
        DomainRules.validate(repo, BASE + "/" + collection, "new", data);
    }

    @Test
    void edadAlCorteYDuplicadoEnOtraInscripcion() {
        document(BASE, Map.of("edadMinima", 10, "edadMaxima", 11, "fechaCorteEdad", "2026-05-01"));
        document(BASE + "/inscripciones/a", Map.of());
        document("jugadores/j", Map.of("fechaNacimiento", "2016-05-02"));
        Map<String,Object> player = Map.of("jugadorId", "j", "inscripcionId", "a");
        assertThrows(BusinessException.class, () -> validate("plantillas", player));
        document(BASE + "/datos-privados/j", Map.of("fechaNacimiento", "2016-05-01"));
        validate("plantillas", player);
        when(repo.listAll(BASE + "/plantillas")).thenReturn(List.of(Map.of("id", "old", "jugadorId", "j",
                "inscripcionId", "b")));
        assertEquals(409, assertThrows(BusinessException.class, () -> validate("plantillas", player)).getStatus().value());
    }

    private Map<String,Object> game() {
        document(BASE, Map.of("deporteId", "FUTBOL"));
        for (String team : List.of("a", "b")) document(BASE + "/inscripciones/" + team, Map.of());
        return new HashMap<>(Map.of("estadoPartido", "PROGRAMADO", "equipoLocalInscripcionId", "a",
                "equipoVisitanteInscripcionId", "b", "fechaHoraInicio", "2026-05-01T12:00:00Z",
                "fechaHoraFin", "2026-05-01T13:00:00Z"));
    }

    @Test
    void permiteCrucesPeroExigeDuracionPositiva() {
        var row = game();
        when(repo.listAll(BASE + "/partidos")).thenReturn(List.of(Map.copyOf(row)));
        row.put("fechaHoraInicio", "2026-05-01T06:30:00-06:00");
        row.put("fechaHoraFin", "2026-05-01T08:00:00-06:00");
        validate("partidos", row);
        row.put("fechaHoraInicio", "2026-05-01T08:00:00-06:00");
        assertThrows(BusinessException.class, () -> validate("partidos", row));
        row.put("fechaHoraInicio", "2026-05-01T07:00:00-06:00");
        validate("partidos", row);
        row.put("marcadorLocal", 0);
        assertThrows(BusinessException.class, () -> validate("partidos", row));
    }

    @Test
    void detalleCompletoCuentaAutogolAlRivalYRechazaFracciones() {
        var row = game();
        row.putAll(Map.of("estadoPartido", "FINALIZADO", "resultadoConfirmado", true,
                "marcadorLocal", 0, "marcadorVisitante", 1));
        validate("partidos", row);
        row.put("detalleAnotacionesCompleto", true);
        assertThrows(BusinessException.class, () -> validate("partidos", row));
        when(repo.listAll(BASE + "/plantillas")).thenReturn(List.of(Map.of("jugadorId", "j", "inscripcionId", "a")));
        when(repo.listAll(BASE + "/anotaciones")).thenReturn(List.of(Map.of("partidoId", "new", "jugadorId", "j",
                "inscripcionId", "a", "tipoAnotacion", "AUTOGOL", "cantidad", 1)));
        validate("partidos", row);
        row.put("marcadorVisitante", 1.9);
        assertThrows(BusinessException.class, () -> validate("partidos", row));
    }

    @Test
    void patchValidaDocumentoFusionadoYCancelarRecalculaConVersion() {
        var game = game();
        game.put("version", 7L);
        String path = BASE + "/partidos/p";
        document(path, game);
        var stats = mock(EstadisticaService.class);
        var controller = new AdminDivisionResourceController(repo, stats);
        var request = new MockHttpServletRequest();
        assertThrows(BusinessException.class, () -> controller.update("t", "d", "partidos", "p",
                Map.of("equipoLocalInscripcionId", "b"), request));
        verify(repo, never()).update(anyString(), anyMap());
        verifyNoInteractions(stats);
        controller.cancelar("t", "d", "p", request);
        verify(repo).update(path, Map.of("version", 7L, "estadoPartido", "CANCELADO", "resultadoConfirmado", false));
        verify(stats).recalcular("t", "d");
    }

    @Test void mismoEquipoEnOtraDivisionConInscripcionDistinta() {
        var row = game();
        String divisions = BASE.substring(0, BASE.lastIndexOf('/'));
        var other = new HashMap<>(row);
        other.put("equipoLocalInscripcionId","local2");
        other.put("equipoVisitanteInscripcionId","visita2");
        document(BASE+"/inscripciones/a",Map.of("equipoId","club"));
        document(divisions+"/otra/inscripciones/local2",Map.of("equipoId","club"));
        when(repo.listAll(divisions)).thenReturn(List.of(Map.of("id","otra","activo",true)));
        when(repo.listAll(divisions+"/otra/partidos")).thenReturn(List.of(other));
        assertDoesNotThrow(()->validate("partidos",row));
        verify(repo,never()).listAll(divisions);
        verify(repo,never()).listAll(divisions+"/otra/partidos");
    }

    @Test void corregirOEliminarNoAlteraElMarcadorConfirmado() {
        document(BASE,Map.of("deporteId","FUTBOL"));
        document(BASE+"/partidos/p",Map.of("detalleAnotacionesCompleto",true,"marcadorLocal",2,"marcadorVisitante",0,
            "equipoLocalInscripcionId","a","equipoVisitanteInscripcionId","b","estadoPartido","FINALIZADO"));
        document(BASE+"/anotaciones/x",Map.of("partidoId","p","jugadorId","j","inscripcionId","a","tipoAnotacion","GOL","cantidad",2));
        when(repo.listAll(BASE+"/plantillas")).thenReturn(List.of(Map.of("jugadorId","j","inscripcionId","a")));
        DomainRules.update(repo,BASE+"/anotaciones","x",Map.of("cantidad",1));
        DomainRules.update(repo,BASE+"/anotaciones","x",Map.of("activo",false));
        verify(repo,times(2)).markDetailIncomplete(BASE+"/partidos/p");
        verify(repo,never()).update(eq(BASE+"/partidos/p"),anyMap());
    }
}
