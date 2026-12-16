package mx.zonad.deportes.exception;

import jakarta.servlet.http.HttpServletRequest;
import mx.zonad.deportes.common.ApiError;
import mx.zonad.deportes.common.ApiResponse;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

import java.util.List;

@RestControllerAdvice
public class GlobalExceptionHandler {
    @ExceptionHandler(BusinessException.class)
    public ResponseEntity<ApiResponse<Void>> handle(BusinessException ex, HttpServletRequest request) {
        return ResponseEntity.status(ex.getStatus()).body(ApiResponse.error(
                ex.getCode(), ex.getMessage(), List.of(), trace(request)));
    }

    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<ApiResponse<Void>> validation(MethodArgumentNotValidException ex, HttpServletRequest request) {
        List<ApiError> errors = ex.getBindingResult().getFieldErrors().stream()
                .map(e -> new ApiError(null, e.getField(), "VALIDACION_INVALIDA", e.getDefaultMessage()))
                .toList();
        return ResponseEntity.badRequest().body(ApiResponse.error(
                "SOLICITUD_INVALIDA", "Los datos enviados no son válidos", errors, trace(request)));
    }

    @ExceptionHandler({org.springframework.http.converter.HttpMessageNotReadableException.class,
            org.springframework.web.method.annotation.MethodArgumentTypeMismatchException.class})
    public ResponseEntity<ApiResponse<Void>> malformed(Exception ex, HttpServletRequest request) {
        return ResponseEntity.badRequest().body(ApiResponse.error(
                "SOLICITUD_INVALIDA", "Revise el formato de la solicitud", List.of(), trace(request)));
    }

    @ExceptionHandler(Exception.class)
    public ResponseEntity<ApiResponse<Void>> unexpected(Exception ex, HttpServletRequest request) {
        Throwable cause = ex;
        while (cause.getCause() != null) cause = cause.getCause();
        org.slf4j.LoggerFactory.getLogger(GlobalExceptionHandler.class).error(
                "trace={} error={} origin={}", trace(request), cause.getClass().getName(),
                java.util.Arrays.stream(cause.getStackTrace()).limit(5).toList());
        return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(ApiResponse.error(
                "ERROR_INTERNO", "Ocurrió un error interno", List.of(), trace(request)));
    }

    private String trace(HttpServletRequest request) {
        Object trace = request.getAttribute("traceId");
        return trace == null ? "desconocido" : trace.toString();
    }
}
