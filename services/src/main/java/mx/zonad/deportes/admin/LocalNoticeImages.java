package mx.zonad.deportes.admin;

import jakarta.servlet.http.HttpServletRequest;
import mx.zonad.deportes.exception.BusinessException;
import mx.zonad.deportes.repository.FirestoreRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Profile;
import org.springframework.core.env.Environment;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;

import javax.imageio.ImageIO;
import javax.imageio.stream.MemoryCacheImageInputStream;
import java.io.*;
import java.nio.file.*;
import java.util.*;

@Component
@Profile("test")
final class LocalNoticeImages {
    static final int LIMIT = 5 * 1024 * 1024;
    private final Path root;
    private final FirestoreRepository repository;

    @Autowired
    LocalNoticeImages(FirestoreRepository repository, Environment env) {
        this(repository, directory(env));
    }

    static Path directory(Environment env) {
        // FirestoreConfig verifica también el perfil único, el proyecto y el entorno del SDK.
        if (!Arrays.equals(env.getActiveProfiles(), new String[]{"test"})
                || !env.getProperty("GCLOUD_PROJECT", "").equals("demo-zonad-audit")
                || !env.getProperty("FIRESTORE_EMULATOR_HOST", "").matches("(127\\.0\\.0\\.1|\\[::1\\]):[1-9][0-9]{0,4}"))
            return null;
        Path cwd = Path.of("").toAbsolutePath();
        if (cwd.endsWith("services")) cwd = cwd.getParent();
        return cwd.resolve("management/local-backup/notice-images");
    }

    LocalNoticeImages(FirestoreRepository repository, Path root) {
        this.root = root;
        this.repository = repository;
    }

    static BusinessException missing() {
        return new BusinessException("NO_ENCONTRADO", "Imagen no encontrada", HttpStatus.NOT_FOUND);
    }

    void check(HttpServletRequest request, String tournament) {
        if (root == null || !Set.of("127.0.0.1", "::1", "0:0:0:0:0:0:0:1").contains(request.getRemoteAddr())
                || !tournament.matches("[A-Za-z0-9_-]{1,1500}")) throw missing();
        FirestoreRepository.requireId(tournament);
    }

    private Path file(String tournament, String id) {
        if (!id.matches("[a-f0-9]{8}-(?:[a-f0-9]{4}-){3}[a-f0-9]{12}")) throw missing();
        // Nombre opaco para evitar rutas de usuario y colisiones por mayúsculas en Windows.
        String scope = UUID.nameUUIDFromBytes(tournament.getBytes(java.nio.charset.StandardCharsets.UTF_8)).toString();
        return root.resolve(scope + "-" + id);
    }

    void requireFiles(HttpServletRequest request, String tournament, Set<String> ids) {
        check(request, tournament);
        for (String id : ids)
            if (!Files.isRegularFile(file(tournament, id), LinkOption.NOFOLLOW_LINKS)) throw missing();
    }

    static BusinessException invalid() {
        return new BusinessException("SOLICITUD_INVALIDA",
                "Usa PNG o JPEG de hasta 5 MiB, 4096 px por lado y 8 megapíxeles", HttpStatus.BAD_REQUEST);
    }

    // Decodificar y recodificar descarta metadatos y cualquier contenido adjunto.
    static byte[] normalize(HttpServletRequest request) throws IOException {
        String format = switch (Objects.toString(request.getContentType(), "").toLowerCase(Locale.ROOT)) {
            case "image/png" -> "png";
            case "image/jpeg" -> "jpeg";
            default -> throw invalid();
        };
        if (request.getContentLengthLong() > LIMIT) throw invalid();
        byte[] input = request.getInputStream().readNBytes(LIMIT + 1);
        if (input.length > LIMIT) throw invalid();
        try (var stream = new MemoryCacheImageInputStream(new ByteArrayInputStream(input))) {
            var reader = ImageIO.getImageReadersByFormatName(format).next();
            try {
                reader.setInput(stream, true, true);
                int w = reader.getWidth(0), h = reader.getHeight(0);
                if (w < 1 || h < 1 || w > 4096 || h > 4096 || w * h > 8_000_000) throw invalid();
                var output = new ByteArrayOutputStream();
                if (!ImageIO.write(reader.read(0), format, output) || output.size() > LIMIT) throw invalid();
                return output.toByteArray();
            } finally {
                reader.dispose();
            }
        } catch (IOException | IllegalArgumentException e) {
            throw invalid();
        }
    }

    synchronized String upload(HttpServletRequest request, String tournament) throws IOException {
        check(request, tournament);
        AdminDivisionController.active(repository, "torneos/" + tournament);
        byte[] bytes = normalize(request);
        String id = UUID.randomUUID().toString();
        Files.createDirectories(root);
        Files.write(file(tournament, id), bytes, StandardOpenOption.CREATE_NEW);
        return id;
    }

    private Set<String> referenced(String tournament) {
        Set<String> result = new HashSet<>();
        for (var row : repository.listAll("torneos/" + tournament + "/anuncios"))
            if (Boolean.TRUE.equals(row.get("activo")) && row.get("mensaje") instanceof String message)
                result.addAll(NoticeSanitizer.imageIds(message, tournament));
        return result;
    }

    synchronized byte[] read(HttpServletRequest request, String tournament, String id, boolean published) throws IOException {
        requireFiles(request, tournament, Set.of(id));
        var row = AdminDivisionController.active(repository, "torneos/" + tournament);
        if (published && (!Boolean.TRUE.equals(row.get("publicado")) || !referenced(tournament).contains(id)))
            throw missing();
        return Files.readAllBytes(file(tournament, id));
    }

    synchronized void delete(HttpServletRequest request, String tournament, String id) throws IOException {
        requireFiles(request, tournament, Set.of(id));
        AdminDivisionController.active(repository, "torneos/" + tournament);
        if (referenced(tournament).contains(id))
            throw new BusinessException("CONFLICTO", "Imagen en uso", HttpStatus.CONFLICT);
        Files.delete(file(tournament, id));
    }

    void cleanup(String tournament, String previous, Set<String> current) {
        if (root == null) return;
        try {
            Set<String> removed = new HashSet<>(NoticeSanitizer.imageIds(previous, tournament));
            removed.removeAll(current);
            if (removed.isEmpty()) return;
            removed.removeAll(referenced(tournament));
            for (String id : removed) Files.deleteIfExists(file(tournament, id));
        } catch (IOException | RuntimeException ex) {
            // El aviso ya se confirmó. No inducir un segundo envío por un fallo de limpieza.
            org.slf4j.LoggerFactory.getLogger(getClass()).warn("Limpieza de imágenes de avisos pendiente");
        }
    }
}
