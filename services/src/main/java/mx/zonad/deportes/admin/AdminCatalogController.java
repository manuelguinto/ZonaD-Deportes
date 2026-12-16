package mx.zonad.deportes.admin;

import jakarta.servlet.http.HttpServletRequest;
import mx.zonad.deportes.common.ApiResponse;
import mx.zonad.deportes.exception.BusinessException;
import mx.zonad.deportes.repository.FirestoreRepository;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.Map;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/admin")
public class AdminCatalogController {
    private final FirestoreRepository repository;

    public AdminCatalogController(FirestoreRepository repository) { this.repository = repository; }

    @GetMapping("/{collection}")
    public ApiResponse<java.util.List<Map<String, Object>>> list(@PathVariable String collection,
            @RequestParam(defaultValue = "100") int limite, @RequestParam(required = false) String cursor, HttpServletRequest request) {
        return ApiResponse.ok("Consulta realizada", repository.list(collection, cursor, null, limite), trace(request));
    }

    @GetMapping("/{collection}/{id}")
    public ApiResponse<Map<String, Object>> get(@PathVariable String collection, @PathVariable String id,
            HttpServletRequest request) {
        return repository.findById(collection + "/" + id)
                .map(data -> ApiResponse.ok("Consulta realizada", data, trace(request)))
                .orElseThrow(() -> new BusinessException("NO_ENCONTRADO", "Recurso no encontrado", HttpStatus.NOT_FOUND));
    }

    @PostMapping("/{collection}")
    public ResponseEntity<ApiResponse<Map<String, Object>>> create(@PathVariable String collection,
            @RequestBody Map<String, Object> body, HttpServletRequest request) {
        String id = asString(body.get("id"));
        if (id == null || id.isBlank()) id = UUID.randomUUID().toString();
        Map<String, Object> saved = DomainRules.create(repository, collection, id, body);
        return ResponseEntity.status(HttpStatus.CREATED).body(ApiResponse.created(
                "Registro guardado correctamente", saved, trace(request)));
    }

    @PutMapping("/{collection}/{id}")
    public ApiResponse<Map<String, Object>> update(@PathVariable String collection, @PathVariable String id,
            @RequestBody Map<String, Object> body, HttpServletRequest request) {
        return ApiResponse.ok("Registro actualizado", DomainRules.update(repository, collection, id, body), trace(request));
    }

    @PatchMapping("/{collection}/{id}")
    public ApiResponse<Map<String, Object>> patch(@PathVariable String collection, @PathVariable String id,
            @RequestBody Map<String, Object> body, HttpServletRequest request) {
        return update(collection, id, body, request);
    }

    @DeleteMapping("/{collection}/{id}")
    public ApiResponse<Map<String, Object>> delete(@PathVariable String collection, @PathVariable String id,
            HttpServletRequest request) {
        return ApiResponse.ok("Registro dado de baja", repository.softDelete(collection + "/" + id), trace(request));
    }

    private String trace(HttpServletRequest request) {
        Object value = request.getAttribute("traceId");
        return value == null ? "desconocido" : value.toString();
    }
    private static String asString(Object value) { return value == null ? null : value.toString(); }
}
