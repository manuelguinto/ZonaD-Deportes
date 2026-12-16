package mx.zonad.deportes.importacion;

import jakarta.servlet.http.HttpServletRequest;
import mx.zonad.deportes.common.ApiError;
import mx.zonad.deportes.common.ApiResponse;
import mx.zonad.deportes.exception.BusinessException;
import mx.zonad.deportes.repository.FirestoreRepository;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.time.Instant;
import java.util.*;

@RestController
@RequestMapping("/api/v1/admin")
public class ImportacionController {
    private final FirestoreRepository repository;
    public ImportacionController(FirestoreRepository repository) { this.repository = repository; }

    @PostMapping("/importaciones/{tipo}")
    public ApiResponse<Map<String, Object>> importarGlobal(@PathVariable String tipo,
            @RequestBody Map<String, Object> body, HttpServletRequest request) {
        return importar(null, tipo, body, request);
    }

    @PostMapping("/torneos/{torneoId}/importaciones/{tipo}")
    public ApiResponse<Map<String, Object>> importarTorneo(@PathVariable String torneoId,
            @PathVariable String tipo, @RequestBody Map<String, Object> body, HttpServletRequest request) {
        return importar(torneoId, tipo, body, request);
    }

    @GetMapping("/torneos/{torneoId}/importaciones/{importacionId}")
    public ApiResponse<Map<String, Object>> get(@PathVariable String torneoId,
            @PathVariable String importacionId, HttpServletRequest request) {
        return repository.findById("torneos/" + torneoId + "/importaciones/" + importacionId)
                .map(data -> ApiResponse.ok("Consulta realizada", data, trace(request)))
                .orElseThrow(() -> new BusinessException("NO_ENCONTRADO", "Importación no encontrada", HttpStatus.NOT_FOUND));
    }

    @GetMapping("/torneos/{torneoId}/importaciones/{importacionId}/errores")
    public ApiResponse<List<ApiError>> errores(@PathVariable String torneoId,
            @PathVariable String importacionId, HttpServletRequest request) {
        Map<String, Object> importacion = repository.findById(
                "torneos/" + torneoId + "/importaciones/" + importacionId)
                .orElseThrow(() -> new BusinessException("NO_ENCONTRADO", "Importación no encontrada", HttpStatus.NOT_FOUND));
        return ApiResponse.ok("Consulta realizada", errors(importacion), trace(request));
    }

    private ApiResponse<Map<String, Object>> importar(String torneoId, String tipo,
            Map<String, Object> body, HttpServletRequest request) {
        String clave = text(body.get("claveLote"));
        if (clave == null || clave.isBlank())
            throw new BusinessException("CLAVE_LOTE_REQUERIDA", "La clave de lote es obligatoria", HttpStatus.BAD_REQUEST);
        Object registrosObject = body.get("registros");
        if (!(registrosObject instanceof List<?> registros))
            throw new BusinessException("REGISTROS_INVALIDOS", "Se requiere un arreglo de registros", HttpStatus.BAD_REQUEST);
        if (registros.size() > 10000)
            throw new BusinessException("LOTE_DEMASIADO_GRANDE", "Máximo 10000 registros por lote", HttpStatus.BAD_REQUEST);
        String modo = text(body.getOrDefault("modo", "VALIDAR"));
        if (!Set.of("VALIDAR","INSERTAR","ACTUALIZAR","UPSERT").contains(modo))
            throw new BusinessException("MODO_INVALIDO", "Modo de importación no válido", HttpStatus.BAD_REQUEST);
        boolean dry = "VALIDAR".equals(modo);
        if (registros.isEmpty()) throw invalid("registros");
        FirestoreRepository.requireId(clave);
        boolean global = torneoId == null;
        if (!(global ? GLOBAL : LOCAL).containsKey(tipo)) throw invalid("tipo");
        String root = global ? "" : "torneos/" + torneoId + "/";
        String history = root + "importaciones/" + clave;
        String hash;
        try {
            hash = hash(JSON.writeValueAsString(List.of(tipo, modo, registros)));
        } catch (com.fasterxml.jackson.core.JsonProcessingException ex) { throw invalid("registros"); }
        Map<String,Object> summary = new LinkedHashMap<>();
        if (!dry) summary.putAll(repository.findById(history).orElse(Map.of()));
        if (!summary.isEmpty()) {
            if (!hash.equals(summary.get("hashContenido")))
                throw new BusinessException("LOTE_DISTINTO","Clave de lote en uso",HttpStatus.CONFLICT);
            if (!"EN_PROCESO".equals(summary.get("estado")))
                return ApiResponse.ok("Importacion anterior",summary,trace(request));
        } else {
            summary.put("id",clave);
            summary.put("claveLote",clave);
            summary.put("modo",modo);
            summary.put("hashContenido",hash);
            summary.put("tipoImportacion",tipo);
            summary.put("nombreArchivo",body.getOrDefault("nombreArchivo","excel.xlsx"));
            summary.put("usuarioId",request.getUserPrincipal()==null?"test":request.getUserPrincipal().getName());
            summary.put("fechaInicio",Instant.now().toString());
            summary.put("totalRegistros",registros.size());
            summary.put("estado","EN_PROCESO");
        }
        var errors = new ArrayList<>(errors(summary));
        Set<String> seen = new HashSet<>();
        Set<String> divisions = new TreeSet<>();
        int start = ((Number)summary.getOrDefault("procesados",0)).intValue();
        int failed = ((Number)summary.getOrDefault("registrosConError",0)).intValue();
        int block = global && registros.stream().noneMatch(r -> r instanceof Map<?,?> m && m.containsKey("codigo")) ? 100 : 1;
        for (int from = 0; from < registros.size(); from += block) {
            int end = Math.min(from+block,registros.size());
            Map<String,Map<String,Object>> writes = new LinkedHashMap<>(), before = new HashMap<>();
            for (int i=from; i<end; i++) {
                int line = i+1;
                try {
                    if (!(registros.get(i) instanceof Map<?,?> raw)) throw invalid("registro");
                    Map<String,Object> row = new HashMap<>();
                    raw.forEach((k,v) -> row.put(k.toString(),v));
                    if (row.remove("fila") instanceof Number n && n.intValue()>0) line=n.intValue();
                    String collection = "resultados".equals(tipo) ? "partidos" : tipo;
                    String folder = root;
                    String division = null;
                    if (!global && !"divisiones".equals(tipo)) {
                        division = identifier(row.get("codigoDivision"));
                        folder += "divisiones/"+division+"/";
                    }
                    String key = (global?GLOBAL:LOCAL).get(tipo);
                    String id = identifier(row.getOrDefault(key,row.getOrDefault("id",row.get("codigo"))));
                    String path = folder+collection+"/"+id;
                    if (!seen.add(path)) throw invalid("duplicado");
                    if (i<start) continue;
                    var old = repository.findById(path);
                    if ("INSERTAR".equals(modo) && old.isPresent()) throw invalid("existente");
                    if (("ACTUALIZAR".equals(modo) || "resultados".equals(tipo)) && old.isEmpty()) throw invalid("inexistente");
                    if ("resultados".equals(tipo)) {
                        if (!row.keySet().containsAll(Set.of("marcadorLocal","marcadorVisitante"))) throw invalid("marcador");
                        row.keySet().retainAll(Set.of("marcadorLocal","marcadorVisitante","version"));
                        row.put("estadoPartido","FINALIZADO");
                        row.put("resultadoConfirmado",true);
                    }
                    var merged = new HashMap<>(old.orElse(Map.of()));
                    long version = ((Number)merged.getOrDefault("version",0)).longValue();
                    if (row.containsKey("version") && !Long.toString(version).equals(text(row.get("version")))) throw invalid("version");
                    merged.putAll(row);
                    merged.put("id",id);
                    merged.put("version",version+1);
                    merged.putIfAbsent("activo",true);
                    merged.put("fechaActualizacion",Instant.now().toString());
                    merged.put("fechaCreacion",old.map(m->m.get("fechaCreacion")).orElse(merged.get("fechaActualizacion")));
                    mx.zonad.deportes.admin.DomainRules.validate(repository,folder+collection,id,merged);
                    writes.put(path,merged);
                    old.ifPresent(value -> before.put(path,value));
                    if (division!=null) divisions.add(division);
                } catch (BusinessException ex) {
                    if (i<start) continue;
                    failed++;
                    if (errors.size()<1000) errors.add(new ApiError(line,"FILA_INVALIDA".equals(ex.getCode())?ex.getMessage():"registro",ex.getCode(),ex.getMessage()));
                }
            }
            if (end<=start || (dry && end<registros.size())) continue;
            summary.put("procesados",end);
            summary.put("registrosConError",failed);
            summary.put("registrosExitosos",end-failed);
            summary.put("registrosAplicados",dry?0:end-failed);
            summary.put("resumenErrores",errors.stream().map(e->JSON.convertValue(e,Map.class)).toList());
            summary.put("erroresTruncados",failed>errors.size());
            if (!dry) {
                var affected = new TreeSet<String>(divisions);
                if (summary.get("divisionesAfectadas") instanceof List<?> previous)
                    previous.forEach(v->affected.add(v.toString()));
                summary.put("divisionesAfectadas",List.copyOf(affected));
                repository.importBlock(history,from,summary,writes,before,tx -> {
                    if (writes.isEmpty() || global) return;
                    writes.forEach((path, data) -> {
                        int slash = path.lastIndexOf('/');
                        mx.zonad.deportes.admin.DomainRules.validate(tx,path.substring(0,slash),path.substring(slash+1),data);
                    });
                    tx.guardTournament("torneos/"+torneoId);
                });
            }
        }
        if (!dry && statistics!=null && summary.get("divisionesAfectadas") instanceof List<?> affected)
            for (var division:affected) statistics.recalcular(torneoId,division.toString());
        summary.put("estado",failed==0?"COMPLETADA":"COMPLETADA_CON_ERRORES");
        summary.put("fechaFin",Instant.now().toString());
        if (!dry) repository.importBlock(history,registros.size(),summary,Map.of(),Map.of(),tx -> {});
        return ApiResponse.ok("Importacion procesada",summary,trace(request));
    }

    @org.springframework.beans.factory.annotation.Autowired
    private mx.zonad.deportes.estadistica.EstadisticaService statistics;
    private static final com.fasterxml.jackson.databind.ObjectMapper JSON = new com.fasterxml.jackson.databind.ObjectMapper()
            .enable(com.fasterxml.jackson.databind.SerializationFeature.ORDER_MAP_ENTRIES_BY_KEYS);
    private static final Map<String,String> GLOBAL = Map.of("jugadores","codigoJugador","equipos","codigoEquipo",
            "deportes","codigoDeporte","categorias","codigoCategoria","sedes","codigoSede","torneos","codigoTorneo");
    private static final Map<String,String> LOCAL = Map.of("divisiones","codigoDivision","grupos","codigoGrupo",
            "inscripciones","codigoInscripcion","plantillas","codigoPlantilla","partidos","codigoPartido",
            "resultados","codigoPartido","anotaciones","codigoAnotacion");
    private static BusinessException invalid(String field) {
        return new BusinessException("FILA_INVALIDA",field,HttpStatus.BAD_REQUEST);
    }
    private static String identifier(Object value) {
        if (!(value instanceof String id)) throw invalid("codigo");
        FirestoreRepository.requireId(id);
        return id;
    }
    private static List<ApiError> errors(Map<String,Object> summary) {
        if (!(summary.get("resumenErrores") instanceof List<?> values)) return List.of();
        return values.stream().map(v->JSON.convertValue(v,ApiError.class)).toList();
    }

    private String hash(String content) {
        try {
            byte[] digest = MessageDigest.getInstance("SHA-256").digest(content.getBytes(StandardCharsets.UTF_8));
            StringBuilder hex = new StringBuilder();
            for (byte value : digest) hex.append(String.format("%02x", value));
            return hex.toString();
        } catch (NoSuchAlgorithmException e) { throw new IllegalStateException(e); }
    }
    private String trace(HttpServletRequest request) {
        Object value = request.getAttribute("traceId");
        return value == null ? "desconocido" : value.toString();
    }
    private static String text(Object value) { return value == null ? null : value.toString(); }
}
