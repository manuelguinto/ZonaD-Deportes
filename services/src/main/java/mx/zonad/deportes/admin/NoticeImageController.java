package mx.zonad.deportes.admin;

import jakarta.servlet.http.HttpServletRequest;
import mx.zonad.deportes.common.ApiResponse;
import org.springframework.context.annotation.Profile;
import org.springframework.http.*;
import org.springframework.web.bind.annotation.*;

import java.io.IOException;
import java.util.Map;
import java.util.Objects;

@RestController
@Profile("test")
public class NoticeImageController {
    private static final String BASE = "/torneos/{torneoId}/anuncios/imagenes";
    private static final String ADMIN = "/api/v1/admin" + BASE;
    private static final String PUBLIC = "/api/v1/public" + BASE;
    private final LocalNoticeImages images;

    NoticeImageController(LocalNoticeImages images) { this.images = images; }

    @PostMapping(ADMIN)
    public ResponseEntity<ApiResponse<Map<String,String>>> upload(@PathVariable String torneoId,
            HttpServletRequest request) throws IOException {
        String id = images.upload(request, torneoId);
        var data = Map.of("id", id, "url", PUBLIC.replace("{torneoId}", torneoId) + "/" + id);
        return ResponseEntity.status(HttpStatus.CREATED).body(ApiResponse.created("Imagen guardada", data,
                Objects.toString(request.getAttribute("traceId"), "desconocido")));
    }

    @GetMapping(ADMIN + "/{id}")
    public ResponseEntity<byte[]> preview(@PathVariable String torneoId, @PathVariable String id,
            HttpServletRequest request) throws IOException {
        return response(images.read(request, torneoId, id, false));
    }

    @GetMapping(PUBLIC + "/{id}")
    public ResponseEntity<byte[]> published(@PathVariable String torneoId, @PathVariable String id,
            HttpServletRequest request) throws IOException {
        return response(images.read(request, torneoId, id, true));
    }

    private ResponseEntity<byte[]> response(byte[] bytes) {
        MediaType type = bytes[0] == (byte) 0x89 ? MediaType.IMAGE_PNG : MediaType.IMAGE_JPEG;
        return ResponseEntity.ok().cacheControl(CacheControl.noStore()).header("X-Content-Type-Options", "nosniff")
                .contentType(type).body(bytes);
    }

    @DeleteMapping(ADMIN + "/{id}")
    public ApiResponse<Map<String,String>> remove(@PathVariable String torneoId, @PathVariable String id,
            HttpServletRequest request) throws IOException {
        images.delete(request, torneoId, id);
        return ApiResponse.ok("Imagen eliminada", Map.of("id", id),
                Objects.toString(request.getAttribute("traceId"), "desconocido"));
    }
}
