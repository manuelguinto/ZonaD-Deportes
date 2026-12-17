package mx.zonad.deportes;

import mx.zonad.deportes.admin.AdminCatalogController;
import mx.zonad.deportes.admin.AdminDivisionController;
import mx.zonad.deportes.admin.AdminDivisionResourceController;
import mx.zonad.deportes.estadistica.EstadisticaController;
import mx.zonad.deportes.estadistica.EstadisticaService;
import mx.zonad.deportes.importacion.ImportacionController;
import mx.zonad.deportes.publico.PublicController;
import mx.zonad.deportes.repository.FirestoreRepository;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.servlet.mvc.method.annotation.RequestMappingHandlerMapping;

import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

// Caracterización de la línea base. Cambiar las expectativas cuando se reparen los defectos.
class RestAuditTest {
    private final FirestoreRepository repo = mock(FirestoreRepository.class);
    private final ImportacionController imports = new ImportacionController(repo);
    private final MockHttpServletRequest request = new MockHttpServletRequest();

    @Test
    void rutasRegistradasEnMvc() {
        var mvc = MockMvcBuilders.standaloneSetup(new PublicController(repo), new mx.zonad.deportes.publico.VisitsController(repo), new AdminCatalogController(repo),
                new AdminDivisionController(repo), new AdminDivisionResourceController(repo), imports,
                new EstadisticaController(mock(EstadisticaService.class))).build();
        var mappings = mvc.getDispatcherServlet().getWebApplicationContext()
                .getBean(RequestMappingHandlerMapping.class).getHandlerMethods();
        Set<String> routes = mappings.keySet().stream().flatMap(mapping -> mapping.getPatternValues().stream()
                .flatMap(pattern -> mapping.getMethodsCondition().getMethods().stream()
                        .map(method -> method + " " + pattern))).collect(Collectors.toSet());
        assertEquals(49, routes.size());
        assertTrue(routes.contains("PATCH /api/v1/admin/torneos/{torneoId}/divisiones/{divisionId}/partidos/{partidoId}/sede"));
        assertTrue(routes.contains("DELETE /api/v1/admin/torneos/{torneoId}/anuncios/{id}"));
        assertTrue(routes.contains("POST /api/v1/public/visitas"));
        assertEquals(11, routes.stream().filter(r -> r.startsWith("GET /api/v1/public/")).count());
        assertTrue(routes.contains("GET /api/v1/public/torneos/{torneoId}/divisiones/{divisionId}/partidos/{partidoId}/anotadores"));
        assertTrue(routes.contains("GET /api/v1/public/torneos/{torneoId}/anuncios"));
        assertTrue(routes.contains("POST /api/v1/admin/torneos/{torneoId}/anuncios"));
        assertTrue(routes.contains("GET /api/v1/admin/torneos/{torneoId}/anuncios"));
        assertTrue(routes.contains("PUT /api/v1/admin/torneos/{torneoId}/anuncios/{id}"));
        for (String prefix : List.of("", "/divisiones/{divisionId}")) {
            String path = " /api/v1/admin/torneos/{torneoId}" + prefix + "/{collection}/{id}";
            assertTrue(routes.contains("PUT" + path));
            assertTrue(routes.contains("PATCH" + path));
        }
    }

    private Map<String, Object> lote(String modo, int goles) {
        return Map.of("claveLote", "prueba", "modo", modo, "registros", List.of(Map.of(
                "fila", 2, "codigoDivision", "hormiguitas", "codigoPartido", "p1",
                "marcadorLocal", goles, "marcadorVisitante", 1)));
    }


    @Test void validarNoPersisteYCuentaPorFila() {
        var result = imports.importarTorneo("cimientos","resultados",lote("VALIDAR",-1),request);
        assertEquals(0,result.data().get("registrosExitosos"));
        assertEquals(1,result.data().get("registrosConError"));
        verify(repo, never()).importBlock(any(),anyInt(),any(),any(),any(),any());
    }

    @Test void repeticionRecuperaComprobanteYDetectaConflicto() {
        var body = lote("UPSERT",2);
        var initial = imports.importarTorneo("cimientos","resultados",body,request);
        when(repo.findById("torneos/cimientos/importaciones/prueba")).thenReturn(java.util.Optional.of(initial.data()));
        clearInvocations(repo);
        assertEquals(initial.data(),imports.importarTorneo("cimientos","resultados",body,request).data());
        assertThrows(mx.zonad.deportes.exception.BusinessException.class,
            ()->imports.importarTorneo("cimientos","resultados",lote("UPSERT",3),request));
        verify(repo,never()).importBlock(any(),anyInt(),any(),any(),any(),any());
    }

    @Test void limiteDeFilasYSinEscrituraAlValidar() {
        var row = Map.of("codigoEquipo","equipo", "nombre","Ejemplo");
        var rows = java.util.Collections.nCopies(10000,row);
        var result = imports.importarGlobal("equipos",Map.of("claveLote","limite","registros",rows),request);
        assertEquals(9999,result.data().get("registrosConError"));
        assertEquals(0,result.data().get("registrosAplicados"));
        assertEquals(true,result.data().get("erroresTruncados"));
        for (int n : List.of(0,10001))
            assertThrows(mx.zonad.deportes.exception.BusinessException.class, () ->
                imports.importarGlobal("equipos",Map.of("claveLote","x","registros",java.util.Collections.nCopies(n,row)),request));
        verify(repo,never()).importBlock(any(),anyInt(),any(),any(),any(),any());
    }

    @Test void reanudaSinReescribirBloqueConfirmado() {
        var rows = java.util.stream.IntStream.range(0,101)
            .mapToObj(i -> Map.of("codigoEquipo","e"+i,"nombre","Equipo "+i)).toList();
        Map<String,Object> body = Map.of("claveLote","pausa","modo","INSERTAR","registros",rows);
        var saved = new java.util.HashMap<String,Object>();
        var paths = new java.util.HashSet<String>();
        var stop = new java.util.concurrent.atomic.AtomicBoolean(true);
        when(repo.findById("importaciones/pausa")).thenAnswer(i -> saved.isEmpty() ?
            java.util.Optional.empty() : java.util.Optional.of(Map.copyOf(saved)));
        doAnswer(i -> {
            if (i.<Integer>getArgument(1)==100 && stop.getAndSet(false)) throw new IllegalStateException("interrupcion");
            i.<Map<String,?>>getArgument(3).keySet().forEach(path -> assertTrue(paths.add(path)));
            saved.putAll(i.getArgument(2));
            return null;
        }).when(repo).importBlock(any(),anyInt(),any(),any(),any(),any());
        assertThrows(IllegalStateException.class,()->imports.importarGlobal("equipos",body,request));
        assertEquals(100,paths.size());
        assertEquals("EN_PROCESO",saved.get("estado"));
        assertEquals(101,imports.importarGlobal("equipos",body,request).data().get("registrosAplicados"));
        assertEquals(101,paths.size());
        assertEquals("COMPLETADA",saved.get("estado"));
    }
}
