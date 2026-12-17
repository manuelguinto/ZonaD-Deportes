package mx.zonad.deportes.security;

import mx.zonad.deportes.admin.AdminCatalogController;
import mx.zonad.deportes.admin.AdminDivisionController;
import mx.zonad.deportes.admin.AdminDivisionResourceController;
import mx.zonad.deportes.repository.FirestoreRepository;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.mock.env.MockEnvironment;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;
import java.util.Map;
import java.util.Optional;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class TournamentAccessTest {
    private static final String ADMIN = "/api/v1/admin/";
    private static final String DIV = ADMIN + "torneos/A/divisiones";
    private final FirestoreRepository repo = mock(FirestoreRepository.class);
    @org.junit.jupiter.api.BeforeEach
    void transaction() {
        when(repo.atomic(org.mockito.Mockito.any())).thenAnswer(i ->
                i.<java.util.function.Function<FirestoreRepository,Object>>getArgument(0).apply(repo));
    }
    private final MockEnvironment env = new MockEnvironment().withProperty("zonad.security.emulator", "true");

    private MockMvc mvc(String profile) {
        env.setActiveProfiles(profile);
        return MockMvcBuilders.standaloneSetup(new AdminCatalogController(repo), new AdminDivisionController(repo),
                        new AdminDivisionResourceController(repo, mock(mx.zonad.deportes.estadistica.EstadisticaService.class)))
                .addFilters(new FirebaseTokenFilter(env)).addInterceptors(new TournamentAccess()).build();
    }

    @Test
    void anunciosRestringidosAlAdministradorDelTorneo() throws Exception {
        var api = mvc("test");
        String path = ADMIN + "torneos/A/anuncios";
        for (String role : new String[]{"CAPTURISTA", "CONSULTA_ADMIN", "PUBLICO", "ADMIN_TORNEO"}) {
            for (var operation : java.util.List.of(post(path), get(path), put(path + "/n"), delete(path + "/n")))
                api.perform(operation.header("X-Test-Role", role)
                    .header("X-Test-Torneo", role.equals("ADMIN_TORNEO") ? "B" : "A"))
                    .andExpect(status().isForbidden());
        }
        verifyNoInteractions(repo);
        when(repo.findById("torneos/A")).thenReturn(Optional.of(Map.of("activo", true)));
        when(repo.createAt(org.mockito.Mockito.eq("torneos/A/anuncios"), org.mockito.Mockito.anyString(),
                org.mockito.Mockito.anyMap())).thenAnswer(i -> {
            var row = new java.util.HashMap<>(i.<Map<String,Object>>getArgument(2));
            row.put("id", i.getArgument(1));
            java.time.Instant.parse((String) row.get("fechaPublicacion"));
            org.junit.jupiter.api.Assertions.assertEquals("Aviso", row.get("titulo"));
            return row;
        });
        for (String role : new String[]{"SUPER_ADMIN", "ADMIN_TORNEO"}) {
            api.perform(post(path).header("X-Test-Role", role).header("X-Test-Torneo", "A")
                    .contentType("application/json").content("""
                    {"titulo":" Aviso ","mensaje":"Texto","fechaPublicacion":"falsa"}
                    """)).andExpect(status().isCreated());
        }
    }

    @AfterEach
    void clear() {
        SecurityContextHolder.clearContext();
    }

    @Test
    void noImplicitAdminOrTestHeadersOutsideIsolatedTest() throws Exception {
        mvc("test").perform(get(DIV)).andExpect(status().isUnauthorized());
        mvc("local").perform(get(DIV).header("X-Test-Role", "SUPER_ADMIN")).andExpect(status().isUnauthorized());
        env.setProperty("FIREBASE_AUTH_EMULATOR_HOST", "127.0.0.1:9099");
        mvc("test").perform(get(DIV).header("X-Test-Role", "SUPER_ADMIN")).andExpect(status().isUnauthorized());
        verifyNoInteractions(repo);
    }

    @Test
    void crossTournamentAndUnknownResourcesAreDeniedBeforeReads() throws Exception {
        var api = mvc("test");
        for (String role : new String[]{"ADMIN_TORNEO", "CAPTURISTA", "CONSULTA_ADMIN", "PUBLICO"}) {
            for (String path : new String[]{DIV, ADMIN + "torneos/A", DIV + "/D/partidos"}) {
                api.perform(get(path).header("X-Test-Role", role).header("X-Test-Torneo", "B"))
                        .andExpect(status().isForbidden());
            }
        }
        api.perform(get(ADMIN + "desconocida").header("X-Test-Role", "SUPER_ADMIN")).andExpect(status().isForbidden());
        api.perform(get(DIV).header("X-Test-Role", "PUBLICO").header("X-Test-Torneo", "A"))
                .andExpect(status().isForbidden());
        api.perform(get(DIV).header("X-Test-Role", "ADMIN_TORNEO")).andExpect(status().isForbidden());
        verifyNoInteractions(repo);
    }

    @Test
    void scopedReadsAndCaptureActions() throws Exception {
        var api = mvc("test");
        for (String role : new String[]{"SUPER_ADMIN", "ADMIN_TORNEO", "CAPTURISTA", "CONSULTA_ADMIN"}) {
            api.perform(get(DIV).header("X-Test-Role", role).header("X-Test-Torneo", "A")).andExpect(status().isOk());
        }
        String finish = DIV + "/D/partidos/P/finalizar";
        String base = "torneos/A/divisiones/D";
        when(repo.findById(base)).thenReturn(Optional.of(Map.of("deporteId","FUTBOL","activo",true)));
        for (String id : new String[]{"uno","dos"})
            when(repo.findById(base+"/inscripciones/"+id)).thenReturn(Optional.of(Map.of("activo",true,"id",id)));
        when(repo.findById(base+"/partidos/P")).thenReturn(Optional.of(Map.of(
                "equipoLocalInscripcionId","uno","equipoVisitanteInscripcionId","dos",
                "marcadorLocal",2,"marcadorVisitante",1,"activo",true)));
        api.perform(patch(finish).header("X-Test-Role", "CONSULTA_ADMIN").header("X-Test-Torneo", "A"))
                .andExpect(status().isForbidden());
        api.perform(patch(ADMIN + "torneos/A/finalizar").header("X-Test-Role", "CAPTURISTA").header("X-Test-Torneo", "A"))
                .andExpect(status().isForbidden());
        api.perform(patch(finish).header("X-Test-Role", "CAPTURISTA").header("X-Test-Torneo", "A"))
                .andExpect(status().isOk());
    }
}
