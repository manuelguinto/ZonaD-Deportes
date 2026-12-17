package mx.zonad.deportes.admin;

import jakarta.servlet.http.HttpServletRequest;
import mx.zonad.deportes.common.ApiResponse;
import mx.zonad.deportes.exception.BusinessException;
import mx.zonad.deportes.repository.FirestoreRepository;
import mx.zonad.deportes.estadistica.EstadisticaService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.Map;
import java.util.HashMap;
import java.util.HashSet;
import org.springframework.security.core.context.SecurityContextHolder;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/admin/torneos/{torneoId}/divisiones/{divisionId}")
public class AdminDivisionResourceController {
    private final FirestoreRepository repository;
    private final EstadisticaService statistics;
    public AdminDivisionResourceController(FirestoreRepository repository) {
        this(repository, DomainRules.statistics(repository));
    }

    @Autowired
    public AdminDivisionResourceController(FirestoreRepository repository, EstadisticaService statistics) {
        this.repository = repository;
        this.statistics = statistics;
    }

    private Map<String,Object> save(String tournament, String division, String collection, String id,
                                    Map<String,Object> body, boolean create) {
        String path = base(tournament, division, collection);
        Map<String,Object> saved;
        if (create) {
            saved = DomainRules.create(repository, path, id, body);
        } else {
            saved = DomainRules.update(repository, path, id, body);
        }
        if (java.util.Set.of("partidos","anotaciones","plantillas","inscripciones").contains(collection))
            statistics.recalcular(tournament, division);
        return saved;
    }

    private String base(String torneoId, String divisionId, String collection) {
        return "torneos/" + torneoId + "/divisiones/" + divisionId + "/" + collection;
    }

    @GetMapping("/{collection}")
    public ApiResponse<java.util.List<Map<String, Object>>> list(@PathVariable String torneoId,
            @PathVariable String divisionId, @PathVariable String collection,
            @RequestParam(defaultValue = "100") int limite, @RequestParam(required = false) String cursor, HttpServletRequest request) {
        if (!allowed(collection)) throw new BusinessException("RUTA_INVALIDA", "Colección no válida", HttpStatus.NOT_FOUND);
        var rows = repository.list(base(torneoId, divisionId, collection), cursor, null, limite);
        var auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth != null && auth.getAuthorities().stream().anyMatch(a -> "ROLE_ADMIN_TORNEO".equals(a.getAuthority())
                        || ("inscripciones".equals(collection) && "ROLE_CAPTURISTA".equals(a.getAuthority())))
                && ("inscripciones".equals(collection) || "plantillas".equals(collection))) {
            boolean roster = "plantillas".equals(collection);
            String field = roster ? "jugadorId" : "equipoId";
            var ids = new HashSet<String>();
            for (var row : rows) if (row.get(field) instanceof String id) ids.add(id);
            var names = repository.catalogNames(roster ? "jugadores" : "equipos", ids);
            rows = rows.stream().map(row -> {
                Map<String,Object> copy = new HashMap<>(row);
                if (row.get(field) instanceof String id && names.containsKey(id)) copy.put("nombre",names.get(id));
                return copy;
            }).toList();
        }
        return ApiResponse.ok("Consulta realizada", rows, trace(request));
    }

    @GetMapping("/{collection}/{id}")
    public ApiResponse<Map<String, Object>> get(@PathVariable String torneoId, @PathVariable String divisionId,
            @PathVariable String collection, @PathVariable String id, HttpServletRequest request) {
        if (!allowed(collection)) throw new BusinessException("RUTA_INVALIDA", "Colección no válida", HttpStatus.NOT_FOUND);
        return repository.findById(base(torneoId, divisionId, collection) + "/" + id)
                .map(data -> ApiResponse.ok("Consulta realizada", data, trace(request)))
                .orElseThrow(() -> new BusinessException("NO_ENCONTRADO", "Recurso no encontrado", HttpStatus.NOT_FOUND));
    }

    @PostMapping("/{collection}")
    public ResponseEntity<ApiResponse<Map<String, Object>>> create(@PathVariable String torneoId,
            @PathVariable String divisionId, @PathVariable String collection, @RequestBody Map<String, Object> body,
            HttpServletRequest request) {
        if (!allowed(collection)) throw new BusinessException("RUTA_INVALIDA", "Colección no válida", HttpStatus.NOT_FOUND);
        if ("plantillas".equals(collection) && !body.containsKey("jugadorId") && body.containsKey("nombre")) {
            var member = DomainRules.registerPlayer(repository, torneoId, divisionId, body);
            return ResponseEntity.status(HttpStatus.CREATED).body(ApiResponse.created("Jugador inscrito", member, trace(request)));
        }
        String id = text(body.get("id"));
        if (id == null || id.isBlank()) id = UUID.randomUUID().toString();
        Map<String, Object> saved = save(torneoId, divisionId, collection, id, body, true);
        return ResponseEntity.status(HttpStatus.CREATED).body(ApiResponse.created("Registro guardado correctamente", saved, trace(request)));
    }

    @RequestMapping(path = "/{collection}/{id}", method = {RequestMethod.PUT, RequestMethod.PATCH})
    public ApiResponse<Map<String, Object>> update(@PathVariable String torneoId, @PathVariable String divisionId,
            @PathVariable String collection, @PathVariable String id, @RequestBody Map<String, Object> body,
            HttpServletRequest request) {
        if (!allowed(collection)) throw new BusinessException("RUTA_INVALIDA", "Colección no válida", HttpStatus.NOT_FOUND);
        return ApiResponse.ok("Registro actualizado",
                save(torneoId, divisionId, collection, id, body, false), trace(request));
    }

    @DeleteMapping("/{collection}/{id}")
    public ApiResponse<Map<String, Object>> delete(@PathVariable String torneoId, @PathVariable String divisionId,
            @PathVariable String collection, @PathVariable String id, HttpServletRequest request) {
        if (!allowed(collection)) throw new BusinessException("RUTA_INVALIDA", "Colección no válida", HttpStatus.NOT_FOUND);
        return ApiResponse.ok("Registro dado de baja",
                save(torneoId, divisionId, collection, id, Map.of("activo", false), false), trace(request));
    }

    @PatchMapping("/partidos/{partidoId}/sede")
    public ApiResponse<Map<String,Object>> venue(@PathVariable String torneoId, @PathVariable String divisionId,
            @PathVariable String partidoId, @RequestBody Map<String,Object> body, HttpServletRequest request) {
        var saved = DomainRules.changeVenue(repository,base(torneoId,divisionId,"partidos"),partidoId,body);
        return ApiResponse.ok("Sede actualizada",saved,trace(request));
    }

    @PutMapping("/partidos/{partidoId}/resultado")
    public ApiResponse<Map<String, Object>> resultado(@PathVariable String torneoId, @PathVariable String divisionId,
            @PathVariable String partidoId, @RequestBody Map<String, Object> body, HttpServletRequest request) {
        if (!java.util.Set.of("marcadorLocal","marcadorVisitante","penalesLocal","penalesVisitante",
                "detalleAnotacionesCompleto","version","ganadorInscripcionId").containsAll(body.keySet()))
            throw new BusinessException("CAMPO_INVALIDO","Solo se permite el resultado",HttpStatus.BAD_REQUEST);
        Object local = body.get("marcadorLocal");
        Object visitante = body.get("marcadorVisitante");
        if (!(local instanceof Number) || !(visitante instanceof Number))
            throw new BusinessException("MARCADOR_INVALIDO", "Los marcadores deben ser numéricos", HttpStatus.BAD_REQUEST);
        if (((Number) local).intValue() < 0 || ((Number) visitante).intValue() < 0)
            throw new BusinessException("MARCADOR_NEGATIVO", "El marcador no puede ser negativo", HttpStatus.BAD_REQUEST);
        body = new java.util.HashMap<>(body);
        body.put("resultadoConfirmado", true);
        body.put("estadoPartido", "FINALIZADO");
        Map<String, Object> saved = save(torneoId, divisionId, "partidos", partidoId, body, false);
        return ApiResponse.ok("Resultado registrado", saved, trace(request));
    }

    @PutMapping("/partidos/{partidoId}/anotaciones")
    public ApiResponse<Map<String, Object>> anotaciones(@PathVariable String torneoId,
            @PathVariable String divisionId, @PathVariable String partidoId,
            @RequestBody Map<String, Object> body, HttpServletRequest request) {
        body = new java.util.HashMap<>(body);
        if (!partidoId.equals(body.getOrDefault("partidoId", partidoId)))
            throw new BusinessException("PARTIDO_INVALIDO", "El partido debe coincidir con la ruta", HttpStatus.BAD_REQUEST);
        body.put("partidoId", partidoId);
        String id = text(body.get("id"));
        if (id == null || id.isBlank()) id = UUID.randomUUID().toString();
        Map<String, Object> saved = save(torneoId, divisionId, "anotaciones", id, body, true);
        return ApiResponse.ok("Anotaciones registradas", saved, trace(request));
    }

    @PatchMapping("/partidos/{partidoId}/finalizar")
    public ApiResponse<Map<String, Object>> finalizar(@PathVariable String torneoId,
            @PathVariable String divisionId, @PathVariable String partidoId,
            HttpServletRequest request) {
        Map<String, Object> saved = save(torneoId, divisionId, "partidos", partidoId,
                Map.of("estadoPartido", "FINALIZADO", "resultadoConfirmado", true), false);
        return ApiResponse.ok("Partido finalizado", saved, trace(request));
    }

    @PatchMapping("/partidos/{partidoId}/reprogramar")
    public ApiResponse<Map<String, Object>> reprogramar(@PathVariable String torneoId,
            @PathVariable String divisionId, @PathVariable String partidoId,
            @RequestBody Map<String, Object> body, HttpServletRequest request) {
        body = new java.util.HashMap<>(body);
        body.put("estadoPartido", "REPROGRAMADO");
        body.put("resultadoConfirmado", false);
        body.put("detalleAnotacionesCompleto", false);
        body.put("marcadorLocal", null);
        body.put("marcadorVisitante", null);
        Map<String, Object> saved = save(torneoId, divisionId, "partidos", partidoId, body, false);
        return ApiResponse.ok("Partido reprogramado", saved, trace(request));
    }

    @PatchMapping("/partidos/{partidoId}/cancelar")
    public ApiResponse<Map<String, Object>> cancelar(@PathVariable String torneoId,
            @PathVariable String divisionId, @PathVariable String partidoId,
            HttpServletRequest request) {
        Map<String, Object> saved = save(torneoId, divisionId, "partidos", partidoId,
                Map.of("estadoPartido", "CANCELADO", "resultadoConfirmado", false), false);
        return ApiResponse.ok("Partido cancelado", saved, trace(request));
    }

    @PatchMapping("/partidos/{partidoId}/reabrir")
    public ApiResponse<Map<String, Object>> reabrir(@PathVariable String torneoId,
            @PathVariable String divisionId, @PathVariable String partidoId,
            HttpServletRequest request) {
        Map<String, Object> saved = save(torneoId, divisionId, "partidos", partidoId,
                Map.of("estadoPartido", "EN_CURSO", "resultadoConfirmado", false), false);
        return ApiResponse.ok("Partido reabierto", saved, trace(request));
    }

    private boolean allowed(String collection) {
        return java.util.Set.of("grupos","inscripciones","plantillas","partidos","anotaciones",
                "posiciones","lideres","datos-privados").contains(collection);
    }

    private String trace(HttpServletRequest request) {
        Object value = request.getAttribute("traceId");
        return value == null ? "desconocido" : value.toString();
    }

    private static String text(Object value) { return value == null ? null : value.toString(); }
}
