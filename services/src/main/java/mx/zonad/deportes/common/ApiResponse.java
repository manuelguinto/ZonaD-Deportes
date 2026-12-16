package mx.zonad.deportes.common;

import java.time.Instant;
import java.util.List;

public record ApiResponse<T>(
        boolean success,
        String code,
        String message,
        T data,
        List<ApiError> errors,
        Instant timestamp,
        String traceId) {

    public static <T> ApiResponse<T> ok(String message, T data, String traceId) {
        return new ApiResponse<>(true, "OPERACION_EXITOSA", message, data, List.of(), Instant.now(), traceId);
    }

    public static <T> ApiResponse<T> created(String message, T data, String traceId) {
        return new ApiResponse<>(true, "REGISTRO_CREADO", message, data, List.of(), Instant.now(), traceId);
    }

    public static <T> ApiResponse<T> error(String code, String message, List<ApiError> errors, String traceId) {
        return new ApiResponse<>(false, code, message, null, errors, Instant.now(), traceId);
    }
}
