# 05 · Carga masiva desde Excel

**Dictamen ALTA · No autorizar cargas reales.** Los dos POST aceptan objetos JSON con registros, pero un mensaje de éxito no garantiza aplicación de filas. El análisis cubre `ImportacionController`, `FirestoreRepository`, `AdminDivisionResourceController`, `docs/07-carga-masiva-excel.md` y las llamadas al repositorio con dobles de prueba. No se ejecutó Excel ni se probaron aquí garantías del SDK.

## Ejemplo reproducible con datos ficticios

Solicitud a `POST /api/v1/admin/torneos/cimientos/importaciones/resultados` para un entorno de prueba aislado.

```json
{
  "claveLote": "prueba",
  "modo": "INSERTAR",
  "registros": [
    {"fila": 2, "codigoDivision": "hormiguitas", "codigoPartido": "p1", "marcadorLocal": 3, "marcadorVisitante": 1}
  ]
}
```

`RestAuditTest` caracteriza tres anomalías. Se repite la solicitud y luego se cambia el marcador local a 5 con la misma clave. El controlador solicita tres escrituras en la misma ruta y acepta el hash distinto. Otra prueba verifica la escritura del resumen en VALIDAR y el éxito declarado de una carga global de equipos sin batch de dominio. Una tercera usa fila 0 y marcador -1, obteniendo −1 registros exitosos por dos errores en una fila. Estas expectativas describen defectos para sustituir al corregirlos. El informe 06 registra la ejecución.

|Modo|Comportamiento actual|Criterio pendiente|
|---|---|---|
|VALIDAR (predeterminado)|Omite el batch de dominio. Escribe el resumen mediante createAt y actualiza fechaFin. Puede reemplazar un registro anterior.|Validación sin escrituras, incluyendo el historial si se exige cero modificaciones.|
|INSERTAR|set con merge por ruta|Rechazar existentes de forma atómica.|
|ACTUALIZAR|Mismo merge, puede crear|Exigir documento previo y proteger su versión.|
|UPSERT|Mismo merge, sin reglas por recurso|Resolver códigos externos, validar referencias y distinguir alta de modificación.|

## Hallazgos por etapa

|Control|Evidencia y efecto|
|---|---|
|Contrato y cobertura|Se exige clave no vacía y lista de máximo 10 000. Se acepta lista vacía. El tipo solo se guarda en el resumen. En la ruta global `procesarRegistros` retorna de inmediato. Por torneo únicamente se escribe en partidos, incluso si se solicitó otro tipo y se incluyen ambos códigos.|
|Códigos y duplicados|codigoDivision y codigoPartido se tratan como ID internos sin comprobar correspondencia, existencia ni formato. Faltantes se omiten en silencio. Dos filas con la misma ruta se pisan en el mapa y prevalece la última. Se almacena la fila completa, incluso metadatos de Excel.|
|Validación y errores|Se comprueba objeto, fila numérica menor a 1 y par de marcadores numéricos no negativos si aparece alguno. Falta exigir enteros, verificar campos obligatorios, equipos, edades y conflictos. Fila opcional, se infiere índice + 2 para algunos errores. El campo puede ser nulo o genérico (marcador).|
|Errores parciales|Un solo error bloquea todas las escrituras de dominio aunque se cuenten éxitos. Se restan incidencias en vez de filas distintas. El GET de errores conserva solo instancias ApiError, por lo que pierde elementos deserializados como mapas por getData. Verificar además la serialización del record con emulador.|
|Idempotencia y reintento|SHA-256 sobre toString de registros depende del orden de las claves. Nunca se consulta el hash anterior, en contradicción con docs/07. Repetir una fila idéntica conserva la ruta, pero vuelve a escribir, renueva el historial y puede revertir cambios intermedios.|
|Lotes y auditoría|Un único WriteBatch sin fragmentación ni control de bytes. El resumen completo con errores puede crecer fuera de capacidad. Se registra después del batch en dos operaciones independientes sin recuperación de fallos intermedios. usuarioId fijo pendiente-firebase. Falta el modo en el historial. No hay GET especializado global.|
|Reglas y recálculo|No invoca un servicio compartido ni EstadisticaService. A diferencia del PUT individual, no fuerza FINALIZADO ni resultadoConfirmado. En ambos falta recálculo automático.|

## Siguiente validación

1. Definir contrato por tipo y modo, DTO por fila con correlación estable y reglas compartidas con el alta individual. Distinguir filas recibidas, válidas, omitidas y aplicadas.
2. Reservar clave por ámbito y tipo con hash canónico del pedido y modo. Para el mismo contenido devolver el resultado previo. Para contenido distinto rechazar el conflicto. Probar concurrencia, caída tras un bloque y reanudación sin repetir efectos.
3. Probar en emulador los cuatro modos con documentos nuevos y existentes, errores múltiples por fila, duplicados, referencias inválidas y lotes de 0, 1, 10 000 y 10 001 filas. Leer de vuelta documentos, errores y resumen. Exigir cero cambios al validar y recalcular una sola vez por división afectada tras aplicar cambios confirmados.
