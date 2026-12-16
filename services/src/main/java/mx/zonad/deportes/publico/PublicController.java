package mx.zonad.deportes.publico;

import jakarta.servlet.http.HttpServletRequest;
import mx.zonad.deportes.common.ApiResponse;
import mx.zonad.deportes.common.Anuncio;
import mx.zonad.deportes.exception.BusinessException;
import mx.zonad.deportes.repository.FirestoreRepository;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/v1/public")
public class PublicController {
    private final FirestoreRepository repository;
    public PublicController(FirestoreRepository repository) { this.repository = repository; }

    @GetMapping("/deportes")
    public ApiResponse<List<PublicView>> deportes(@RequestParam(defaultValue = "100") int limite,
            HttpServletRequest request) {
        return list("deportes", "deportes", limite, request);
    }

    @GetMapping("/categorias")
    public ApiResponse<List<PublicView>> categorias(@RequestParam(defaultValue = "100") int limite,
            HttpServletRequest request) {
        return list("categorias", "categorias", limite, request);
    }

    @GetMapping("/torneos")
    public ApiResponse<List<PublicView>> torneos(@RequestParam(defaultValue = "100") int limite,
            HttpServletRequest request) {
        return list("torneos", "torneos", limite, request);
    }

    @GetMapping("/torneos/{torneoId}")
    public ApiResponse<PublicView> torneo(@PathVariable String torneoId, HttpServletRequest request) {
        return detail("torneos/" + torneoId, "torneos", request);
    }

    @GetMapping("/torneos/{torneoId}/anuncios")
    public ApiResponse<List<Anuncio>> anuncios(@PathVariable String torneoId, HttpServletRequest request) {
        FirestoreRepository.requireId(torneoId);
        String path = "torneos/" + torneoId;
        requireVisible(path, "torneos");
        var rows = repository.listAll(path + "/anuncios").stream()
                .filter(PublicController::active).map(Anuncio::from)
                .sorted(java.util.Comparator.comparing(Anuncio::fecha).reversed().thenComparing(Anuncio::id))
                .toList();
        return ApiResponse.ok("Consulta realizada", rows, trace(request));
    }

    @GetMapping("/torneos/{torneoId}/divisiones")
    public ApiResponse<List<PublicView>> divisiones(@PathVariable String torneoId,
            @RequestParam(defaultValue = "100") int limite, HttpServletRequest request) {
        return list(divisions(torneoId), "divisiones", limite, request);
    }

    @GetMapping("/torneos/{torneoId}/divisiones/{divisionId}")
    public ApiResponse<PublicView> division(@PathVariable String torneoId,
            @PathVariable String divisionId, HttpServletRequest request) {
        return detail(divisions(torneoId) + "/" + divisionId, "divisiones", request);
    }

    @GetMapping("/torneos/{torneoId}/divisiones/{divisionId}/{collection}")
    public ApiResponse<List<PublicView>> divisionCollection(@PathVariable String torneoId,
            @PathVariable String divisionId, @PathVariable String collection,
            @RequestParam(defaultValue = "100") int limite, HttpServletRequest request) {
        if (!PublicView.RESOURCES.contains(collection))
            throw new BusinessException("RUTA_INVALIDA", "Coleccion no disponible publicamente", HttpStatus.NOT_FOUND);
        return list(divisionPath(torneoId, divisionId) + "/" + collection, collection, limite, request);
    }

    @GetMapping("/torneos/{torneoId}/divisiones/{divisionId}/partidos/{partidoId}")
    public ApiResponse<PublicView> partido(@PathVariable String torneoId,
            @PathVariable String divisionId, @PathVariable String partidoId, HttpServletRequest request) {
        return detail(divisionPath(torneoId, divisionId) + "/partidos/" + partidoId, "partidos", request);
    }

    @GetMapping("/torneos/{torneoId}/divisiones/{divisionId}/resumen")
    public ApiResponse<Map<String, Object>> resumen(@PathVariable String torneoId,
            @PathVariable String divisionId, HttpServletRequest request) {
        String base = divisionPath(torneoId, divisionId);
        return ApiResponse.ok("Resumen realizado", Map.of(
                "equipos", count(base + "/inscripciones"),
                "partidos", count(base + "/partidos"),
                "posiciones", count(base + "/posiciones")), trace(request));
    }

    private String divisions(String torneoId) {
        String path = "torneos/" + torneoId;
        requireVisible(path, "torneos");
        return path + "/divisiones";
    }

    private String divisionPath(String torneoId, String divisionId) {
        String path = divisions(torneoId) + "/" + divisionId;
        requireVisible(path, "divisiones");
        return path;
    }

    private long count(String path) {
        return repository.listAll(path).stream().filter(PublicController::active).count();
    }

    private ApiResponse<List<PublicView>> list(String path, String collection, int limit, HttpServletRequest request) {
        var rows = repository.list(path, null, null, limit).stream()
                .filter(row -> visible(collection, row)).map(row -> PublicView.from(collection, row)).toList();
        return ApiResponse.ok("Consulta realizada", rows, trace(request));
    }

    private ApiResponse<PublicView> detail(String path, String collection, HttpServletRequest request) {
        var row = requireVisible(path, collection);
        return ApiResponse.ok("Consulta realizada", PublicView.from(collection, row), trace(request));
    }

    private Map<String, Object> requireVisible(String path, String collection) {
        return repository.findById(path).filter(row -> visible(collection, row))
                .orElseThrow(() -> new BusinessException("NO_ENCONTRADO", "Recurso no encontrado", HttpStatus.NOT_FOUND));
    }

    private static boolean visible(String collection, Map<String, Object> row) {
        return active(row) && (!"torneos".equals(collection) || Boolean.TRUE.equals(row.get("publicado")));
    }

    private static boolean active(Map<String, Object> row) {
        return Boolean.TRUE.equals(row.get("activo"));
    }

    private String trace(HttpServletRequest request) {
        Object value = request.getAttribute("traceId");
        return value == null ? "desconocido" : value.toString();
    }
}
