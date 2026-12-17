package mx.zonad.deportes.publico;

import mx.zonad.deportes.common.TraceIdFilter;
import mx.zonad.deportes.exception.GlobalExceptionHandler;
import mx.zonad.deportes.repository.FirestoreRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import java.util.List;
import java.util.Map;
import java.util.Optional;

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.not;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

class PublicPrivacyTest {
    private static final String ROOT = "/api/v1/public/";
    private static final String BASE = "torneos/t/divisiones/d";
    private final FirestoreRepository repo = mock(FirestoreRepository.class);
    private final MockMvc mvc = MockMvcBuilders.standaloneSetup(new PublicController(repo))
            .setControllerAdvice(new GlobalExceptionHandler()).addFilters(new TraceIdFilter()).build();

    private void published() {
        when(repo.findById("torneos/t")).thenReturn(Optional.of(Map.of("publicado", true, "activo", true)));
        when(repo.findById(BASE)).thenReturn(Optional.of(Map.of("activo", true)));
    }

    @ParameterizedTest
    @ValueSource(strings = {"", "/divisiones", "/divisiones/d", "/divisiones/d/plantillas",
            "/divisiones/d/partidos/p", "/divisiones/d/resumen"})
    void draftStopsAtTournament(String suffix) throws Exception {
        when(repo.findById("torneos/t")).thenReturn(Optional.of(Map.of("publicado", false, "activo", true)));
        mvc.perform(get(ROOT + "torneos/t" + suffix).header("X-Trace-Id", "trace-1"))
                .andExpect(status().isNotFound()).andExpect(jsonPath("$.traceId").value("trace-1"));
        verify(repo).findById("torneos/t");
        verifyNoMoreInteractions(repo);
    }

    @Test
    void inactiveAncestorsAndMatchesAreHidden() throws Exception {
        published();
        when(repo.findById(BASE + "/partidos/p")).thenReturn(Optional.of(Map.of("activo", false)));
        mvc.perform(get(ROOT + BASE + "/partidos/p")).andExpect(status().isNotFound());
        when(repo.findById(BASE)).thenReturn(Optional.of(Map.of("activo", false)));
        mvc.perform(get(ROOT + BASE + "/resumen")).andExpect(status().isNotFound());
        verify(repo, never()).listAll(anyString());
        when(repo.findById("torneos/t")).thenReturn(Optional.of(Map.of("publicado", true)));
        mvc.perform(get(ROOT + BASE)).andExpect(status().isNotFound());
    }

    @ParameterizedTest
    @ValueSource(strings = {"plantillas", "anotaciones", "lideres"})
    void playerDataIsNeverCopiedFromDivisionRows(String collection) throws Exception {
        published();
        when(repo.list(BASE + "/" + collection, null, null, 100)).thenReturn(List.of(
                Map.of("activo", true, "id", "privado", "jugadorId", "privado", "nombrePublico", "privado",
                        "autorizadoPublicacionNombre", true, "inscripcionId", "A", "dorsal", List.of("privado"),
                        "tipoAnotacion", Map.of("nombres", "privado"), "goles", Map.of("edad", "privado")),
                Map.of("activo", false, "inscripcionId", "privado")));
        mvc.perform(get(ROOT + BASE + "/" + collection).header("X-Trace-Id", "trace-2"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.traceId").value("trace-2"))
                .andExpect(jsonPath("$.data.length()").value(1))
                .andExpect(jsonPath("$.data[0].inscripcionId").value("A"))
                .andExpect(jsonPath("$.data[0].autorizadoPublicacionNombre").doesNotExist())
                .andExpect(content().string(not(containsString("privado"))));
    }

    @Test
    void tournamentListAndMatchDetailUseScalarFieldsOnly() throws Exception {
        published();
        when(repo.list("torneos", null, null, 100)).thenReturn(List.of(
                Map.of("activo", true, "publicado", true, "nombre", "T", "contacto", "privado"),
                Map.of("activo", false, "publicado", true), Map.of("activo", true, "publicado", false)));
        mvc.perform(get(ROOT + "torneos")).andExpect(status().isOk())
                .andExpect(jsonPath("$.data.length()").value(1)).andExpect(jsonPath("$.data[0].nombre").value("T"))
                .andExpect(content().string(not(containsString("privado"))));
        when(repo.findById(BASE + "/partidos/p")).thenReturn(Optional.of(
                Map.of("activo", true, "jornada", 2, "detalle", "privado", "sedeId", List.of("privado"))));
        mvc.perform(get(ROOT + BASE + "/partidos/p")).andExpect(status().isOk())
                .andExpect(jsonPath("$.data.jornada").value(2))
                .andExpect(content().string(not(containsString("privado"))));
    }

    @Test
    void summaryExcludesInactiveAndUnknownRows() throws Exception {
        published();
        when(repo.listAll(BASE + "/partidos")).thenReturn(List.of(
                Map.of("activo", true), Map.of("activo", false), Map.of()));
        mvc.perform(get(ROOT + BASE + "/resumen")).andExpect(status().isOk())
                .andExpect(jsonPath("$.data.partidos").value(1));
        mvc.perform(get(ROOT + BASE + "/datosPrivados")).andExpect(status().isNotFound());
    }

    @Test void leadersUseOnlyAuthorizedRosterNames() throws Exception {
        published();
        when(repo.list(BASE+"/lideres",null,null,100)).thenReturn(List.of(
            Map.of("activo",true,"jugadorId","privado1","equipoId","club","inscripcionId","a"),
            Map.of("activo",true,"jugadorId","privado2","equipoId","club","inscripcionId","a")));
        when(repo.listAll(BASE+"/plantillas")).thenReturn(List.of(
            Map.of("activo",true,"jugadorId","privado1","inscripcionId","a","autorizadoPublicacionNombre",true),
            Map.of("activo",true,"jugadorId","privado2","inscripcionId","a","dorsal",8)));
        when(repo.catalogNames("jugadores",java.util.Set.of("privado1"))).thenReturn(Map.of("privado1","Ana Demo"));
        when(repo.catalogNames("equipos",java.util.Set.of("club"))).thenReturn(Map.of("club","Norte"));
        mvc.perform(get(ROOT+BASE+"/lideres")).andExpect(status().isOk())
            .andExpect(jsonPath("$.data[0].nombreJugador").value("Ana Demo"))
            .andExpect(jsonPath("$.data[0].nombreEquipo").value("Norte"))
            .andExpect(jsonPath("$.data[1].nombreJugador").doesNotExist())
            .andExpect(jsonPath("$.data[1].dorsal").value(8))
            .andExpect(content().string(not(containsString("privado"))));
    }

    @Test void localPreviewResolvesLegacyPlayersAndRespectsHiddenNames() throws Exception {
        published();
        when(repo.list(BASE+"/lideres",null,null,100)).thenReturn(List.of(
            Map.of("activo",true,"jugadorId","j1","inscripcionId","a"),
            Map.of("activo",true,"jugadorId","j2","inscripcionId","a")));
        when(repo.listAll(BASE+"/plantillas")).thenReturn(List.of(
            Map.of("activo",true,"jugadorId","j1","inscripcionId","a","dorsal",10),
            Map.of("activo",true,"jugadorId","j2","inscripcionId","a","autorizadoPublicacionNombre",false)));
        when(repo.catalogNames("jugadores",java.util.Set.of("j1"))).thenReturn(Map.of("j1","Ana Demo"));
        MockMvcBuilders.standaloneSetup(new PublicController(repo,true)).addFilters(new TraceIdFilter()).build()
            .perform(get(ROOT+BASE+"/lideres")).andExpect(status().isOk())
            .andExpect(jsonPath("$.data[0].nombreJugador").value("Ana Demo"))
            .andExpect(jsonPath("$.data[1].nombreJugador").doesNotExist());
    }

    @Test void scorersOnlyForSelectedGame() throws Exception {
        published();
        when(repo.findById(BASE+"/partidos/p")).thenReturn(Optional.of(Map.of("activo",true,"resultadoConfirmado",true,
            "estadoPartido","FINALIZADO","equipoLocalInscripcionId","a","equipoVisitanteInscripcionId","b")));
        when(repo.matchEvents(BASE,"p")).thenReturn(List.of(
            event("p","a","privado1","GOL",2,true),event("p","a","privado1","GOL_PENAL",1,true),
            event("otro","a","privado1","GOL",7,true),event("p","a","privado1","GOL",9,false),
            event("p","b","privado2","GOL",2,true)));
        when(repo.listAll(BASE+"/plantillas")).thenReturn(List.of(
            Map.of("activo",true,"jugadorId","privado1","inscripcionId","a","autorizadoPublicacionNombre",true),
            Map.of("activo",true,"jugadorId","privado2","inscripcionId","b","dorsal",8)));
        when(repo.catalogNames("jugadores",java.util.Set.of("privado1"))).thenReturn(Map.of("privado1","Ana Demo"));
        mvc.perform(get(ROOT+BASE+"/partidos/p/anotadores")).andExpect(status().isOk())
            .andExpect(jsonPath("$.data.length()").value(2))
            .andExpect(jsonPath("$.data[0].nombreJugador").value("Ana Demo"))
            .andExpect(jsonPath("$.data[0].totalPuntos").value(3))
            .andExpect(jsonPath("$.data[1].inscripcionId").value("b"))
            .andExpect(jsonPath("$.data[1].dorsal").value(8))
            .andExpect(content().string(not(containsString("privado"))));
    }

    private Map<String,Object> event(String game,String team,String player,String kind,int count,boolean active) {
        return Map.of("partidoId",game,"inscripcionId",team,"jugadorId",player,"activo",active,"tipoAnotacion",kind,"cantidad",count);
    }
}
