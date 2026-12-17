package mx.zonad.deportes.admin;

import mx.zonad.deportes.exception.GlobalExceptionHandler;
import mx.zonad.deportes.repository.FirestoreRepository;
import org.junit.jupiter.api.*;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.mock.env.MockEnvironment;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.nio.file.Path;
import java.util.*;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

class NoticeImagesTest {
    private static final String BASE = "/api/v1/admin/torneos/A/anuncios";
    private static final String FILES = BASE + "/imagenes";
    private static final String DATE = "2026-12-01T00:00:00Z";
    private final FirestoreRepository repo = mock(FirestoreRepository.class);
    private final Map<String,Object> tournament = new HashMap<>(Map.of("activo", true, "publicado", false));
    private final Map<String,Object> notice = new HashMap<>(Map.of("activo",true,"id","n","titulo","Prueba",
            "mensaje","Anterior","fechaPublicacion",DATE));
    private final List<Map<String,Object>> rows = new ArrayList<>(List.of(notice));
    private MockMvc mvc;

    @BeforeEach
    void setup(@TempDir Path root) {
        var images = new LocalNoticeImages(repo, root);
        var admin = new AdminDivisionController(repo);
        admin.localImages(images);
        mvc = MockMvcBuilders.standaloneSetup(admin, new NoticeImageController(images))
                .setControllerAdvice(new GlobalExceptionHandler()).build();
        when(repo.findById("torneos/A")).thenReturn(Optional.of(tournament));
        when(repo.listAll("torneos/A/anuncios")).thenReturn(rows);
        when(repo.findById("torneos/A/anuncios/n")).thenReturn(Optional.of(notice));
        when(repo.atomic(any())).thenAnswer(i ->
                i.<java.util.function.Function<FirestoreRepository,Object>>getArgument(0).apply(repo));
        when(repo.update(eq("torneos/A/anuncios/n"), anyMap())).thenAnswer(i -> {
            notice.putAll(i.<Map<String,Object>>getArgument(1));
            return notice;
        });
    }

    private byte[] picture(String format, int width) throws Exception {
        var out = new ByteArrayOutputStream();
        assertTrue(ImageIO.write(new BufferedImage(width, 2, BufferedImage.TYPE_INT_RGB), format, out));
        return out.toByteArray();
    }

    private String upload(String format) throws Exception {
        var response = mvc.perform(post(FILES).contentType("image/" + format).content(picture(format, 2)))
                .andExpect(status().isCreated()).andReturn().getResponse();
        return com.jayway.jsonpath.JsonPath.read(response.getContentAsString(), "$.data.url");
    }

    @Test void profileAndNetwork() {
        var env = new MockEnvironment().withProperty("GCLOUD_PROJECT","demo-zonad-audit")
                .withProperty("FIRESTORE_EMULATOR_HOST","127.0.0.1:18081");
        env.setActiveProfiles("test");
        assertNotNull(LocalNoticeImages.directory(env));
        env.setActiveProfiles("local");
        assertNull(LocalNoticeImages.directory(env));
        env.setActiveProfiles("test");
        env.setProperty("FIRESTORE_EMULATOR_HOST", "example.invalid:18081");
        assertNull(LocalNoticeImages.directory(env));
    }

    @Test void invalidFiles() throws Exception {
        for (byte[] bad : List.of(new byte[0], new byte[5 * 1024 * 1024 + 1], picture("jpeg", 2), picture("png",4097)))
            mvc.perform(post(FILES).contentType("image/png").content(bad)).andExpect(status().isBadRequest());
        mvc.perform(post(FILES).contentType("image/svg+xml").content("<svg/>")).andExpect(status().isBadRequest());
        mvc.perform(post(FILES).with(r -> { r.setRemoteAddr("192.0.2.1"); return r; }))
                .andExpect(status().isNotFound());
    }

    @Test void privatePreviewThenRemoval() throws Exception {
        String url = upload("jpeg");
        String preview = url.replace("/public/", "/admin/");
        mvc.perform(get(preview)).andExpect(status().isOk()).andExpect(content().contentType("image/jpeg"));
        mvc.perform(get(preview.replace("/A/", "/a/"))).andExpect(status().isNotFound());
        tournament.put("publicado", true);
        mvc.perform(get(url)).andExpect(status().isNotFound());
        mvc.perform(delete(preview)).andExpect(status().isOk());
        mvc.perform(get(preview)).andExpect(status().isNotFound());
    }

    private void edit(String body) throws Exception {
        mvc.perform(put(BASE + "/n").contentType("application/json").content(body))
                .andExpect(status().isOk()).andExpect(jsonPath("$.data.fechaPublicacion").value(DATE));
    }

    @Test void retirarAvisoLoOcultaEImpideEditarElRegistro() throws Exception {
        mvc.perform(delete(BASE + "/n")).andExpect(status().isOk());
        mvc.perform(get(BASE)).andExpect(jsonPath("$.data").isEmpty());
        mvc.perform(delete(BASE + "/n")).andExpect(status().isNotFound());
        mvc.perform(put(BASE + "/n").contentType("application/json")
                .content("{\"titulo\":\"Prueba\",\"mensaje\":\"Texto\"}")).andExpect(status().isNotFound());
    }

    @Test void editAndRemoveLastReference() throws Exception {
        mvc.perform(get(BASE)).andExpect(status().isOk()).andExpect(jsonPath("$.data[0].mensaje").value("Anterior"));
        String url = upload("png");
        String preview = url.replace("/public/", "/admin/");
        String body = """
                {"titulo":"Cartel","mensaje":"<div data-zd=\\"aviso\\"><p>Evento</p><img src='%s' alt='Cartel'></div>"}
                """.formatted(url);
        edit(body);
        mvc.perform(get(url)).andExpect(status().isNotFound());
        tournament.put("publicado", true);
        mvc.perform(get(url)).andExpect(status().isOk()).andExpect(content().contentType("image/png"));
        mvc.perform(delete(preview)).andExpect(status().isConflict());
        rows.add(new HashMap<>(notice));
        String text = "{\"titulo\":\"Cartel\",\"mensaje\":\"Texto\"}";
        edit(text);
        mvc.perform(get(url)).andExpect(status().isOk());
        rows.removeLast();
        edit(body);
        edit(text);
        mvc.perform(get(preview)).andExpect(status().isNotFound());
        mvc.perform(put(BASE + "/n").contentType("application/json").content(body)).andExpect(status().isNotFound());
    }
}
