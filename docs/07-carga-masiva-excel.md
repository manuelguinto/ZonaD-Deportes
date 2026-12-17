# Carga masiva Excel

Los lotes usan `claveLote`, `modo`, `nombreArchivo` y `registros`. Modos: VALIDAR, INSERTAR,
ACTUALIZAR y UPSERT. VALIDAR no modifica datos. Se genera SHA-256 del contenido y se registra
la importación. Se rechazan claves existentes con hash distinto. Los errores incluyen fila y campo.

## Recuperación de una carga

VALIDAR no guarda historial. Para reanudar una escritura conserva la clave de lote, tipo, modo, contenido y orden originales. En importaciones de torneo consulta GET /api/v1/admin/torneos/{torneoId}/importaciones/{importacionId}. Un comprobante EN_PROCESO contiene procesados y hashContenido. No cambies el lote mientras haya una solicitud en curso.

Si una interrupción dejó un bloqueo y el servidor responde 409 CONFLICTO_VERSION, consulta el comprobante y compara el hash y el avance antes de reintentar con espera creciente y un límite de intentos. Si el comprobante está completo, concilia registrosAplicados y registrosConError. Si la respuesta indica LOTE_DISTINTO, no repitas automáticamente la solicitud. Investiga la discrepancia de contenido.

El resumen informa erroresTruncados cuando hay más de 1 000 errores. Conserva la numeración de filas de origen y valida por bloques más pequeños para aislar los errores restantes. Los modos de escritura pueden aplicar filas válidas en un lote con errores.

## CSV de resultados y anotadores

Desde Administración, selecciona Carga masiva y el torneo. El administrador general puede elegir cualquier torneo y el administrador de torneo puede importar en el suyo. Elige la hoja y sube su CSV UTF-8, separado por comas, con encabezado. El límite es de 10 MiB y 10 000 filas de datos. Se admiten BOM, comas y comillas escapadas dentro de campos entrecomillados. Los números de fila corresponden al CSV, incluido el encabezado.

Resultados

```csv
torneo,deporte,categoria,local,visitante,fecha,hora,marcadorLocal,marcadorVisitante
```

Anotadores

```csv
torneo,deporte,categoria,local,visitante,fecha,hora,equipo,dorsal,jugador,tipoAnotacion,cantidad
```

La categoría es la división con su rama, igual que en el calendario. Se usa la fecha AAAA-MM-DD y la hora HH:mm del torneo. Se recomienda importar los resultados antes de las anotaciones. Solo se actualizan partidos existentes. El marcador se guarda como final. La cantidad sustituye el total del mismo jugador y tipo en el partido, sin eliminar otros registros. Los tipos son GOL, GOL_PENAL y AUTOGOL para fútbol, TIRO_LIBRE, DOBLE y TRIPLE para básquetbol. Al cargar resultados, una discrepancia con anotadores genera una advertencia por fila en data.advertencias. Al confirmar se usa el marcador del CSV, se conservan las anotaciones y el detalle discrepante queda incompleto. Las estadísticas individuales siguen contando las anotaciones hasta corregirlas. Al cargar anotadores se permiten detalles parciales que no superen el resultado, salvo cuando el partido exige el detalle completo.

Revisa nombres y dorsales contra la plantilla. Con la opción de alta, el administrador general puede crear una ficha deportiva nueva por dorsal faltante y equipo dentro de la división. Si la persona ya tiene ficha en otra división, inscríbela desde Jugadores antes de importar para reutilizarla. Las categorías con límite de edad requieren inscripción previa. Evita datos personales innecesarios.

Pulsa Validar CSV. Si hay errores, corrige el libro, vuelve a exportar y valida el nuevo archivo. Revisa la muestra, las altas y las correcciones antes de pulsar Importar. El sistema usa POST /api/v1/admin/torneos/{torneoId}/carga-csv/{resultados|anotadores} con el archivo como cuerpo text/csv. Solo se confirma al repetir la solicitud con X-Revision-CSV y las mismas opciones. La revisión depende del usuario, registros y versiones leídas.

Los errores de validación inicial impiden escribir el archivo completo. Cada bloque es transaccional, con hasta 398 escrituras de datos, un control y un comprobante. Si se interrumpe una operación de varios bloques, los ya confirmados se conservan. Valida de nuevo el mismo archivo para aplicar los cambios restantes. Si todos coinciden y se interrumpió el cálculo, pulsa Recalcular estadísticas. La carga no elimina registros ausentes del CSV.

