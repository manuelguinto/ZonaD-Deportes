package mx.zonad.deportes.publico;

import jakarta.servlet.http.HttpServletRequest;
import mx.zonad.deportes.common.ApiResponse;
import mx.zonad.deportes.common.Anuncio;
import mx.zonad.deportes.exception.BusinessException;
import mx.zonad.deportes.repository.FirestoreRepository;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/v1/public")
public class PublicController {
    private final FirestoreRepository repository;
    private final boolean localPreview;

    public PublicController(FirestoreRepository repository) { this(repository,false); }

    @org.springframework.beans.factory.annotation.Autowired
    public PublicController(FirestoreRepository repository, org.springframework.core.env.Environment environment) {
        this(repository,!mx.zonad.deportes.config.FirestoreConfig.isolated(environment));
    }

    PublicController(FirestoreRepository repository, boolean localPreview) {
        this.repository = repository;
        this.localPreview = localPreview;
    }

    private boolean showName(Map<String,Object> member) {
        return Boolean.TRUE.equals(member.getOrDefault("autorizadoPublicacionNombre",localPreview));
    }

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
        String base = divisionPath(torneoId, divisionId);
        if ("lideres".equals(collection)) return leaders(base, limite, request);
        return list(base + "/" + collection, collection, limite, request);
    }

    private ApiResponse<List<PublicView>> leaders(String base, int limit, HttpServletRequest request) {
        var rows = repository.list(base + "/lideres", null, null, limit).stream()
                .filter(PublicController::active).toList();
        return playerRows(base,"lideres",rows,request);
    }

    @GetMapping("/torneos/{torneoId}/divisiones/{divisionId}/partidos/{partidoId}/anotadores")
    public ApiResponse<List<PublicView>> scorers(@PathVariable String torneoId, @PathVariable String divisionId,
            @PathVariable String partidoId, HttpServletRequest request) {
        String base = divisionPath(torneoId,divisionId);
        var game = requireVisible(base+"/partidos/"+partidoId,"partidos");
        if (!Boolean.TRUE.equals(game.get("resultadoConfirmado")) || !"FINALIZADO".equals(game.get("estadoPartido")))
            return ApiResponse.ok("Sin resultado confirmado",List.of(),trace(request));
        record Key(String player,String team,boolean ownGoal) {}
        var totals = new java.util.LinkedHashMap<Key,Long>();
        for (var event : repository.matchEvents(base,partidoId)) {
            if (!active(event) || !partidoId.equals(event.get("partidoId"))
                    || !(event.get("jugadorId") instanceof String player)
                    || !(event.get("inscripcionId") instanceof String team)
                    || !(event.get("cantidad") instanceof Number count) || count.longValue() <= 0
                    || !(event.get("tipoAnotacion") instanceof String kind)) continue;
            if (!team.equals(game.get("equipoLocalInscripcionId")) && !team.equals(game.get("equipoVisitanteInscripcionId"))) continue;
            int value = switch(kind) {
                case "GOL","GOL_PENAL","AUTOGOL","TIRO_LIBRE" -> 1;
                case "DOBLE" -> 2;
                case "TRIPLE" -> 3;
                default -> 0;
            };
            if (value > 0) totals.merge(new Key(player,team,"AUTOGOL".equals(kind)),count.longValue()*value,Long::sum);
        }
        var rows = totals.entrySet().stream().sorted(Map.Entry.<Key,Long>comparingByValue().reversed())
                .map(e -> Map.<String,Object>of("jugadorId",e.getKey().player(),"inscripcionId",e.getKey().team(),
                        "tipoAnotacion",e.getKey().ownGoal()?"AUTOGOL":"TOTAL","totalPuntos",e.getValue())).toList();
        return playerRows(base,"anotaciones",rows,request);
    }

    private ApiResponse<List<PublicView>> playerRows(String base,String collection,List<Map<String,Object>> rows,
                                                    HttpServletRequest request) {
        var roster = new HashMap<Object,Map<String,Object>>();
        if (!rows.isEmpty()) for (var member : repository.listAll(base + "/plantillas"))
            if (active(member) && member.get("jugadorId") instanceof String id) roster.put(id,member);
        var players = new HashSet<String>();
        var teams = new HashSet<String>();
        for (var row : rows) {
            if (row.get("equipoId") instanceof String team) teams.add(team);
            var member = roster.get(row.get("jugadorId"));
            if (member != null && member.get("inscripcionId") instanceof String entry && entry.equals(row.get("inscripcionId"))
                    && showName(member))
                players.add((String)row.get("jugadorId"));
        }
        var names = repository.catalogNames("jugadores",players);
        var clubs = repository.catalogNames("equipos",teams);
        var result = rows.stream().map(row -> {
            var view = PublicView.from(collection,row);
            var member = roster.get(row.get("jugadorId"));
            if (member != null && member.get("inscripcionId") instanceof String entry && entry.equals(row.get("inscripcionId"))) {
                if (member.get("dorsal") instanceof Number n) view.fields().put("dorsal",n);
                if (showName(member) && names.containsKey(row.get("jugadorId")))
                    view.fields().put("nombreJugador",names.get(row.get("jugadorId")));
            }
            if (row.get("equipoId") instanceof String team && clubs.containsKey(team))
                view.fields().put("nombreEquipo",clubs.get(team));
            return view;
        }).toList();
        return ApiResponse.ok("Consulta realizada",result,trace(request));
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
        if ("partidos".equals(collection)) venueNames(rows);
        return ApiResponse.ok("Consulta realizada", rows, trace(request));
    }

    private void venueNames(List<PublicView> games) {
        var ids = new HashSet<String>();
        for (var game : games) if (game.fields().get("sedeId") instanceof String id && !id.isBlank() && !id.contains("/")) ids.add(id);
        if (ids.isEmpty()) return;
        var names = repository.catalogNames("sedes",ids);
        for (var game : games) if (game.fields().get("sedeId") instanceof String id && names.containsKey(id))
            game.fields().put("nombreSede",names.get(id));
    }

    private ApiResponse<PublicView> detail(String path, String collection, HttpServletRequest request) {
        var row = requireVisible(path, collection);
        var view = PublicView.from(collection,row);
        if ("partidos".equals(collection)) venueNames(List.of(view));
        return ApiResponse.ok("Consulta realizada", view, trace(request));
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
