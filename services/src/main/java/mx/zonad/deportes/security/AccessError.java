package mx.zonad.deportes.security;

import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import mx.zonad.deportes.common.ApiResponse;

import java.io.IOException;
import java.util.List;

final class AccessError {
    private static final ObjectMapper JSON = new ObjectMapper().findAndRegisterModules()
            .disable(com.fasterxml.jackson.databind.SerializationFeature.WRITE_DATES_AS_TIMESTAMPS);

    private AccessError() {}

    static void send(HttpServletRequest request, HttpServletResponse response, int status) throws IOException {
        response.setStatus(status);
        response.setContentType("application/json");
        response.setCharacterEncoding("UTF-8");
        String code = status == 401 ? "NO_AUTENTICADO" : "ACCESO_DENEGADO";
        JSON.writeValue(response.getOutputStream(), ApiResponse.error(code, "Acceso denegado", List.of(),
                String.valueOf(request.getAttribute("traceId"))));
    }
}
