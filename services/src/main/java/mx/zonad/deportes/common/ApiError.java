package mx.zonad.deportes.common;

public record ApiError(Integer fila, String campo, String codigo, String mensaje) {}
