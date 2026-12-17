package mx.zonad.deportes;

import mx.zonad.deportes.admin.AdminDivisionController;
import mx.zonad.deportes.exception.GlobalExceptionHandler;
import mx.zonad.deportes.publico.PublicController;
import mx.zonad.deportes.repository.FirestoreRepository;
import org.junit.jupiter.api.Test;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import java.util.*;

import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

class AnunciosTest {
    private final FirestoreRepository repo = mock(FirestoreRepository.class);
    private final String path = "/api/v1/public/torneos/A/anuncios";

    @Test
    void exigeTorneoVisibleYProyectaSoloAnunciosActivosEnOrden() throws Exception {
        var mvc = MockMvcBuilders.standaloneSetup(new PublicController(repo))
                .setControllerAdvice(new GlobalExceptionHandler()).build();
        when(repo.findById("torneos/A")).thenReturn(Optional.of(Map.of("activo", true, "publicado", false)));
        mvc.perform(get(path)).andExpect(status().isNotFound());
        verify(repo, never()).listAll(anyString());
        when(repo.findById("torneos/A")).thenReturn(Optional.of(Map.of("activo", true, "publicado", true)));
        when(repo.listAll("torneos/A/anuncios")).thenReturn(List.of(
                Map.of("id","1","activo",true,"titulo","Uno","mensaje","A","fechaPublicacion","2026-01-01T00:00:00Z"),
                Map.of("activo",false),
                Map.of("id","2","activo",true,"titulo","Dos","mensaje","B","fechaPublicacion","2026-01-01T00:00:00.001Z","interno",true)));
        mvc.perform(get(path)).andExpect(status().isOk()).andExpect(jsonPath("$.data.length()").value(2))
                .andExpect(jsonPath("$.data[0].id").value("2")).andExpect(jsonPath("$.data[0].interno").doesNotExist());
    }

    @Test
    void rechazaTextoInvalidoAntesDePersistir() throws Exception {
        var mvc = MockMvcBuilders.standaloneSetup(new AdminDivisionController(repo))
                .setControllerAdvice(new GlobalExceptionHandler()).build();
        for (String body : List.of("{}", "{\"titulo\":123,\"mensaje\":\"x\"}",
                "{\"titulo\":\" \",\"mensaje\":\"x\"}",
                "{\"titulo\":\"" + "x".repeat(121) + "\",\"mensaje\":\"x\"}",
                "{\"titulo\":\"x\",\"mensaje\":\"" + "x".repeat(24001) + "\"}")) {
            mvc.perform(post(path.replace("public","admin")).contentType("application/json").content(body))
                    .andExpect(status().isBadRequest());
        }
        verifyNoInteractions(repo);
    }
}
