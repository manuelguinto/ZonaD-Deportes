# Servicios REST de ZonaD

La colección local de Postman contiene 41 pares de método y ruta de negocio bajo `/api/v1`. Son ejemplos independientes. Selecciona cada petición por separado, pues algunas eliminan registros, publican torneos o cambian resultados.

| Ámbito | Operaciones | Ejemplo de recurso |
|---|---:|---|
| Público | 9 | partidos |
| Catálogo administrativo | 6 | equipos |
| Torneo | 8 | divisiones, publicar y finalizar |
| División | 12 | grupos y acciones de partido |
| Estadísticas | 2 | validar y recalcular |
| Importaciones | 4 | equipos globales y divisiones por torneo, consulta y errores |

## Preparación local

1. Usa únicamente emuladores Auth y Firestore en loopback con un proyecto demo. Importa ambos JSON de [services/postman](../postman/) y selecciona ZonaD Local. Ajusta `baseUrl` al puerto HTTP local. En el recorrido del informe 06 corresponde a `http://127.0.0.1:18080` si ese es el puerto asignado a Spring.
2. Las consultas públicas omiten autenticación. Para administración usa en `firebaseIdToken` el ID token temporal del emulador de un usuario ficticio autorizado para la operación y el torneo. Postman envía `Authorization: Bearer {{firebaseIdToken}}`. Mantén el valor privado y fuera de las exportaciones.
3. Ajusta los identificadores de colección a registros demo existentes. Para anotar un gol, usa un jugador de la plantilla de la inscripción local del partido de fútbol. En actualizaciones sustituye la versión ilustrativa por la versión leída. Comprueba cada cambio con GET.
4. Las listas administrativas aceptan `limite` y `cursor`. Cuando `data.hasMore` sea verdadero, envía `data.nextCursor` como cursor de la siguiente consulta.

## Web y Excel

Lee el estado HTTP antes del cuerpo. Una respuesta 401 puede carecer de JSON. Renueva la identidad en 401 y revisa permisos y torneo en 403. Corrige campos en 400, comprueba identificadores y publicación en 404 y vuelve a leer antes de resolver un conflicto 409. Registra la cabecera `X-Trace-Id` para investigar errores internos sin almacenar credenciales.

El sobre de la API contiene `success`, `code`, `message`, `data`, `errors`, `timestamp` y `traceId`. Ejemplo sintético de validación HTTP 400

```json
{"success":false,"code":"SOLICITUD_INVALIDA","message":"Los datos enviados no son válidos","data":null,"errors":[{"fila":null,"campo":"nombre","codigo":"VALIDACION_INVALIDA","mensaje":"Campo requerido"}],"timestamp":"2026-12-15T12:00:00Z","traceId":"demo-001"}
```

Para Excel prueba primero `VALIDAR`. Revisa `registrosConError` en el resumen y concilia cada error por fila, campo y código antes de escribir. Los modos de escritura son `INSERTAR`, `ACTUALIZAR` y `UPSERT`. Al reintentar conserva la misma clave de lote, modo, tipo, registros y orden. Usa una clave nueva al modificar el contenido o el modo.

