# Carga masiva Excel

Los lotes usan `claveLote`, `modo`, `nombreArchivo` y `registros`. Modos: VALIDAR, INSERTAR,
ACTUALIZAR y UPSERT. VALIDAR no modifica datos. Se genera SHA-256 del contenido y se registra
la importación. Se rechazan claves existentes con hash distinto. Los errores incluyen fila y campo.

## Recuperación de una carga

VALIDAR no guarda historial. Para reanudar una escritura conserva la clave de lote, tipo, modo, contenido y orden originales. En importaciones de torneo consulta GET /api/v1/admin/torneos/{torneoId}/importaciones/{importacionId}. Un comprobante EN_PROCESO contiene procesados y hashContenido. No cambies el lote mientras haya una solicitud en curso.

Si una interrupción dejó un bloqueo y el servidor responde 409 CONFLICTO_VERSION, consulta el comprobante y compara el hash y el avance antes de reintentar con espera creciente y un límite de intentos. Si el comprobante está completo, concilia registrosAplicados y registrosConError. Si la respuesta indica LOTE_DISTINTO, no repitas automáticamente la solicitud. Investiga la discrepancia de contenido.

El resumen informa erroresTruncados cuando hay más de 1 000 errores. Conserva la numeración de filas de origen y valida por bloques más pequeños para aislar los errores restantes. Los modos de escritura pueden aplicar filas válidas en un lote con errores.
