package mx.zonad.deportes.estadistica;

import jakarta.servlet.http.HttpServletRequest;
import mx.zonad.deportes.common.ApiResponse;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/admin/torneos/{torneoId}/divisiones/{divisionId}/estadisticas")
public class EstadisticaController {
    private final EstadisticaService service;
    public EstadisticaController(EstadisticaService service) { this.service = service; }

    @PostMapping("/recalcular")
    public ApiResponse<java.util.Map<String, Object>> recalcular(@PathVariable String torneoId,
            @PathVariable String divisionId, HttpServletRequest request) {
        return ApiResponse.ok("Estadísticas recalculadas",
                service.recalcular(torneoId, divisionId), trace(request));
    }

    @GetMapping("/validar")
    public ApiResponse<java.util.Map<String, Object>> validar(@PathVariable String torneoId,
            @PathVariable String divisionId, HttpServletRequest request) {
        java.util.Map<String, Object> result = new java.util.LinkedHashMap<>();
        result.put("torneoId", torneoId);
        result.put("divisionId", divisionId);
        result.put("valida", service.validar(torneoId, divisionId));
        return ApiResponse.ok("Validación completada", result, trace(request));
    }
    private String trace(HttpServletRequest request) {
        Object value = request.getAttribute("traceId");
        return value == null ? "desconocido" : value.toString();
    }
}
