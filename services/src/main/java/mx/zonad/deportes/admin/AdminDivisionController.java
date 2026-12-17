package mx.zonad.deportes.admin;

import jakarta.servlet.http.HttpServletRequest;
import mx.zonad.deportes.common.ApiResponse;
import mx.zonad.deportes.common.Anuncio;
import mx.zonad.deportes.exception.BusinessException;
import mx.zonad.deportes.repository.FirestoreRepository;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.Map;
import java.util.List;
import java.util.Set;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/admin/torneos/{torneoId}")
public class AdminDivisionController {
    private final FirestoreRepository repository;
    private LocalNoticeImages images;

    @org.springframework.beans.factory.annotation.Autowired(required = false)
    void localImages(LocalNoticeImages images) { this.images = images; }

    public AdminDivisionController(FirestoreRepository repository) { this.repository = repository; }

    @GetMapping("/anuncios")
    public ApiResponse<List<Anuncio>> anuncios(@PathVariable String torneoId, HttpServletRequest request) {
        FirestoreRepository.requireId(torneoId);
        String path = "torneos/" + torneoId;
        active(repository, path);
        var rows = repository.listAll(path + "/anuncios").stream()
                .filter(row -> Boolean.TRUE.equals(row.get("activo"))).map(Anuncio::from)
                .sorted(java.util.Comparator.comparing(Anuncio::fecha).reversed().thenComparing(Anuncio::id))
                .toList();
        return ApiResponse.ok("Consulta realizada", rows, trace(request));
    }

    @PutMapping("/anuncios/{id}")
    public ApiResponse<Anuncio> editarAnuncio(@PathVariable String torneoId, @PathVariable String id,
            @RequestBody Map<String, Object> body, HttpServletRequest request) {
        FirestoreRepository.requireId(id);
        return ApiResponse.ok("Anuncio actualizado", guardar(torneoId, id, body, request), trace(request));
    }

    @DeleteMapping("/anuncios/{id}")
    public ApiResponse<Map<String,String>> retirarAnuncio(@PathVariable String torneoId, @PathVariable String id,
            HttpServletRequest request) {
        FirestoreRepository.requireId(torneoId);
        FirestoreRepository.requireId(id);
        String tournament = "torneos/" + torneoId;
        String path = tournament + "/anuncios/" + id;
        synchronized (images == null ? new Object() : images) {
            String previous = repository.atomic(tx -> {
                active(tx, tournament);
                var notice = active(tx, path);
                tx.update(path, Map.of("activo", false));
                return (String) notice.get("mensaje");
            });
            if (images != null) images.cleanup(torneoId, previous, Set.of());
        }
        return ApiResponse.ok("Aviso eliminado", Map.of("id", id), trace(request));
    }

    @PostMapping("/anuncios")
    public ResponseEntity<ApiResponse<Anuncio>> publicarAnuncio(@PathVariable String torneoId,
            @RequestBody Map<String, Object> body, HttpServletRequest request) {
        Anuncio anuncio = guardar(torneoId, null, body, request);
        return ResponseEntity.status(HttpStatus.CREATED).body(ApiResponse.created(
                "Anuncio guardado", anuncio, trace(request)));
    }

    static Map<String,Object> active(FirestoreRepository repo, String path) {
        return repo.findById(path).filter(row -> Boolean.TRUE.equals(row.get("activo")))
                .orElseThrow(() -> new BusinessException("NO_ENCONTRADO", "Recurso no encontrado", HttpStatus.NOT_FOUND));
    }

    private record Saved(Anuncio notice, String previous) {}

    private Anuncio guardar(String torneoId, String existing, Map<String,Object> body, HttpServletRequest request) {
        FirestoreRepository.requireId(torneoId);
        String titulo = campoAnuncio(body, "titulo", 120);
        String mensaje = NoticeSanitizer.sanitize(campoAnuncio(body, "mensaje", 24000), torneoId);
        Set<String> ids = NoticeSanitizer.imageIds(mensaje, torneoId);
        String path = "torneos/" + torneoId;
        String id = existing == null ? UUID.randomUUID().toString() : existing;
        // El adaptador local serializa guardado y retirada de archivos en una sola JVM.
        synchronized (images == null ? new Object() : images) {
            if (!ids.isEmpty()) {
                if (images == null) throw new BusinessException("SOLICITUD_INVALIDA",
                        "Almacenamiento de imágenes no disponible", HttpStatus.BAD_REQUEST);
                images.requireFiles(request, torneoId, ids);
            }
            Saved saved = repository.atomic(tx -> {
                active(tx, path);
                if (existing == null)
                    return new Saved(Anuncio.from(tx.createAt(path + "/anuncios", id, Map.of("titulo", titulo,
                            "mensaje", mensaje, "fechaPublicacion", java.time.Instant.now().toString()))), null);
                String doc = path + "/anuncios/" + id;
                String previous = (String) active(tx, doc).get("mensaje");
                return new Saved(Anuncio.from(tx.update(doc, Map.of("titulo", titulo, "mensaje", mensaje))), previous);
            });
            if (images != null && saved.previous() != null)
                images.cleanup(torneoId, saved.previous(), ids);
            return saved.notice();
        }
    }

    private static String campoAnuncio(Map<String, Object> body, String key, int max) {
        if (!(body.get(key) instanceof String value) || value.isBlank() || value.strip().length() > max)
            throw new BusinessException("SOLICITUD_INVALIDA", key + " requiere entre 1 y " + max + " caracteres",
                    HttpStatus.BAD_REQUEST);
        return value.strip();
    }

    @GetMapping("/{collection}")
    public ApiResponse<java.util.List<Map<String, Object>>> list(@PathVariable String torneoId,
            @PathVariable String collection, @RequestParam(defaultValue = "100") int limite, @RequestParam(required = false) String cursor, HttpServletRequest request) {
        if (!isCollection(collection)) throw new BusinessException("RUTA_INVALIDA", "Colección no válida", HttpStatus.NOT_FOUND);
        return ApiResponse.ok("Consulta realizada", repository.list("torneos/" + torneoId + "/" + collection, cursor, null, limite), trace(request));
    }

    @GetMapping("/{collection}/{id}")
    public ApiResponse<Map<String, Object>> get(@PathVariable String torneoId, @PathVariable String collection,
            @PathVariable String id, HttpServletRequest request) {
        if (!isCollection(collection)) throw new BusinessException("RUTA_INVALIDA", "Colección no válida", HttpStatus.NOT_FOUND);
        return repository.findById("torneos/" + torneoId + "/" + collection + "/" + id)
                .map(data -> ApiResponse.ok("Consulta realizada", data, trace(request)))
                .orElseThrow(() -> new BusinessException("NO_ENCONTRADO", "Recurso no encontrado", HttpStatus.NOT_FOUND));
    }

    @PostMapping("/{collection}")
    public ResponseEntity<ApiResponse<Map<String, Object>>> create(@PathVariable String torneoId,
            @PathVariable String collection, @RequestBody Map<String, Object> body, HttpServletRequest request) {
        if (!isCollection(collection)) throw new BusinessException("RUTA_INVALIDA", "Colección no válida", HttpStatus.NOT_FOUND);
        String id = text(body.get("id"));
        if (id == null || id.isBlank()) id = UUID.randomUUID().toString();
        Map<String, Object> saved = DomainRules.create(repository, "torneos/" + torneoId + "/" + collection, id, body);
        return ResponseEntity.status(HttpStatus.CREATED).body(ApiResponse.created("Registro guardado correctamente", saved, trace(request)));
    }

    @RequestMapping(path = "/{collection}/{id}", method = {RequestMethod.PUT, RequestMethod.PATCH})
    public ApiResponse<Map<String, Object>> update(@PathVariable String torneoId, @PathVariable String collection,
            @PathVariable String id, @RequestBody Map<String, Object> body, HttpServletRequest request) {
        if (!isCollection(collection)) throw new BusinessException("RUTA_INVALIDA", "Colección no válida", HttpStatus.NOT_FOUND);
        return ApiResponse.ok("Registro actualizado",
                DomainRules.update(repository, "torneos/" + torneoId + "/" + collection, id, body), trace(request));
    }

    @DeleteMapping("/{collection}/{id}")
    public ApiResponse<Map<String, Object>> delete(@PathVariable String torneoId, @PathVariable String collection,
            @PathVariable String id, HttpServletRequest request) {
        if (!isCollection(collection)) throw new BusinessException("RUTA_INVALIDA", "Colección no válida", HttpStatus.NOT_FOUND);
        return ApiResponse.ok("Registro dado de baja",
                repository.softDelete("torneos/" + torneoId + "/" + collection + "/" + id), trace(request));
    }

    @PatchMapping("/publicar")
    public ApiResponse<Map<String, Object>> publicar(@PathVariable String torneoId, HttpServletRequest request) {
        return ApiResponse.ok("Torneo publicado", repository.update("torneos/" + torneoId, Map.of("publicado", true, "estadoTorneo", "PROGRAMADO")), trace(request));
    }

    @PatchMapping("/finalizar")
    public ApiResponse<Map<String, Object>> finalizar(@PathVariable String torneoId, HttpServletRequest request) {
        return ApiResponse.ok("Torneo finalizado", repository.update("torneos/" + torneoId, Map.of("estadoTorneo", "FINALIZADO", "activo", true)), trace(request));
    }

    private boolean isCollection(String collection) {
        return java.util.Set.of("divisiones","administradores","importaciones").contains(collection);
    }
    private String trace(HttpServletRequest request) {
        Object value = request.getAttribute("traceId");
        return value == null ? "desconocido" : value.toString();
    }
    private static String text(Object value) { return value == null ? null : value.toString(); }
}
