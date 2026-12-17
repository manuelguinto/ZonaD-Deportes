package mx.zonad.deportes.security;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.servlet.HandlerInterceptor;
import org.springframework.web.servlet.HandlerMapping;

import java.util.Map;
import java.util.Set;

/** Evaluate the route selected by MVC, including the generic catalog routes. */
final class TournamentAccess implements HandlerInterceptor {
    private static final Set<String> GLOBAL = Set.of("deportes", "categorias", "equipos", "jugadores", "sedes", "torneos");
    private static final Set<String> TOURNAMENT = Set.of("divisiones", "administradores", "importaciones");
    private static final Set<String> DIVISION = Set.of("grupos", "inscripciones", "plantillas", "partidos",
            "anotaciones", "posiciones", "lideres", "datos-privados");
    private static final String MATCH = "/api/v1/admin/torneos/{torneoId}/divisiones/{divisionId}/partidos/{partidoId}/";

    @Override
    public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler) throws java.io.IOException {
        var auth = SecurityContextHolder.getContext().getAuthentication();
        Object variables = request.getAttribute(HandlerMapping.URI_TEMPLATE_VARIABLES_ATTRIBUTE);
        Object pattern = request.getAttribute(HandlerMapping.BEST_MATCHING_PATTERN_ATTRIBUTE);
        if (variables instanceof Map<?, ?> path && pattern instanceof String route
                && allowed(auth, path, route, request.getMethod())) return true;
        AccessError.send(request, response, 403);
        return false;
    }

    static boolean allowed(Authentication auth, Map<?, ?> path, String route, String method) {
        if (auth == null || !auth.isAuthenticated() || path.values().stream().anyMatch(value ->
                !(value instanceof String id) || id.isBlank() || id.contains("/") || id.equals(".") || id.equals("..")))
            return false;
        Object tournament = path.get("torneoId");
        Object collection = path.get("collection");
        if (collection != null) {
            var permitted = tournament == null ? GLOBAL : path.containsKey("divisionId") ? DIVISION : TOURNAMENT;
            if (!permitted.contains(collection)) return false;
            if (Set.of("importaciones", "posiciones", "lideres").contains(collection)
                    && !Set.of("GET", "HEAD").contains(method)) return false;
            if ("torneos".equals(collection)) tournament = path.get("id");
        }
        if (hasRole(auth, "SUPER_ADMIN")) return true;
        if ("sedes".equals(collection) && auth.getDetails() instanceof String assigned && !assigned.isBlank())
            return hasRole(auth,"ADMIN_TORNEO") || hasRole(auth,"CAPTURISTA");
        if (tournament == null || !tournament.equals(auth.getDetails()) || "administradores".equals(collection))
            return false;
        if (hasRole(auth, "ADMIN_TORNEO")) return true;
        if (route.startsWith("/api/v1/admin/torneos/{torneoId}/anuncios")) return false;
        if ("datos-privados".equals(collection) || "importaciones".equals(collection)
                || path.containsKey("tipo") || path.containsKey("importacionId")) return false;
        boolean read = "GET".equals(method) || "HEAD".equals(method);
        if (hasRole(auth, "CONSULTA_ADMIN")) return read;
        if (!hasRole(auth, "CAPTURISTA")) return false;
        return read || ("PUT".equals(method) && (route.equals(MATCH + "resultado") || route.equals(MATCH + "anotaciones")))
                || ("PATCH".equals(method) && (route.equals(MATCH + "finalizar") || route.equals(MATCH + "sede")));
    }

    private static boolean hasRole(Authentication auth, String role) {
        return auth.getAuthorities().stream().anyMatch(a -> ("ROLE_" + role).equals(a.getAuthority()));
    }
}
