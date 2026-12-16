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
}
