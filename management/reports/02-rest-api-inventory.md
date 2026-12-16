# 02 · Inventario REST de la línea base

Se cuentan pares de verbo y patrón MVC de negocio. Un parámetro de colección permite varias operaciones de dominio y se cuenta una vez. No se incluyen métodos HTTP implícitos, Swagger, errores de Spring ni Actuator. Se revisaron los seis controllers bajo `src/main/java/mx/zonad/deportes`, sus llamadas y el registro MVC aislado de `RestAuditTest.rutasRegistradasEnMvc`. No había pruebas originales de rutas. El registro verifica qué métodos se publican, sin acreditar autorización, corrección funcional ni lectura posterior en Firestore. Las dos filas «sin registro» son anotaciones declaradas, excluidas del conteo.

## Lectura de la tabla

- R es `FirestoreRepository`. M es `Map<String,Object>`, L es lista de M. Salida indica el tipo de `data` dentro de `ApiResponse`. Los ID de ruta son cadenas. El 201 se usa en las altas genéricas. Las listas reciben límite entero con valor predeterminado 100 y rango efectivo 1–500. No se expone cursor.
- A corresponde a Bearer de Firebase con simulación si `zonad.security.emulator` está habilitado. Cualquier autenticado cumple la regla de `SecurityConfig`, sin verificar rol ni torneo. P corresponde a consulta anónima. Ver informe 04.
- T = `torneos/{torneoId}`, D = `T/divisiones/{divisionId}`. C0 = raíz libre sin lista permitida. C1 = divisiones, administradores o importaciones. C2 = grupos, inscripciones, plantillas, partidos, anotaciones, posiciones, lideres o datos-privados. CP = C2 salvo datos-privados. Los filtros de actividad en listas públicas admiten documentos sin campo activo y se aplican después de leer el límite.
- MVC identifica el alcance de la prueba de registro. Lote incluye además caracterización de llamadas directas con repositorio simulado. La columna de pruebas registra las comprobaciones de este inventario. Ver 06 y 10 para pruebas adicionales.
- Criterio por ruta principal. SIMULADO devuelve éxito prefijado. DEFECTUOSO tiene un fallo específico deducible del código o reproducido. PARCIAL carece de controles o de una parte de la operación. IMPLEMENTADO_SIN_VALIDAR indica que existe una lectura básica sin aceptación integral. Los problemas transversales de seguridad se aplican aun si hay una clasificación distinta. PENDIENTE se usa abajo para capacidades sin ruta. IMPLEMENTADO_Y_VALIDADO requiere comprobar contrato, permisos, reglas y datos con persistencia aislada cuando corresponda.

## Operaciones

De 41 anotaciones, 39 pares efectivos (30 administrativos y 9 públicos). 16 PARCIAL, 16 DEFECTUOSO, 6 IMPLEMENTADO_SIN_VALIDAR, 1 SIMULADO. Cero con aceptación integral.

|Método HTTP|Endpoint|Descripción|Controller|Service|Repository|Colección Firestore|Autenticación requerida|Roles autorizados|DTO entrada|DTO salida|Validaciones|Pruebas existentes|Estado funcional|Observaciones|
|---|---|---|---|---|---|---|---|---|---|---|---|---|---|---|
|GET|/api/v1/admin/{collection}|Listar|AdminCatalogController|—|R|C0|A|Cualquiera|limite|L|Sin lista|MVC y E2E deportes (06)|PARCIAL|Sin cursor ni filtro de bajas|
|GET|/api/v1/admin/{collection}/{id}|Consultar|AdminCatalogController|—|R|C0|A|Cualquiera|—|M|Sin lista, 404|MVC y E2E deportes (06)|PARCIAL|Colección libre|
|POST|/api/v1/admin/{collection}|Crear|AdminCatalogController|—|R|C0|A|Cualquiera|M|M|Sin lista, ID o UUID|MVC y E2E deportes (06)|DEFECTUOSO|set reemplaza un ID existente|
|PUT|/api/v1/admin/{collection}/{id}|Actualizar|AdminCatalogController|—|R|C0|A|Cualquiera|M|M|Sin lista, existencia|MVC y E2E deportes (06)|PARCIAL|Mezcla sin esquema ni versión condicional|
|PATCH|/api/v1/admin/{collection}/{id}|Actualizar|AdminCatalogController|—|R|C0|A|Cualquiera|M|M|Sin lista, existencia|MVC y E2E deportes (06)|PARCIAL|Mezcla sin esquema ni versión condicional|
|DELETE|/api/v1/admin/{collection}/{id}|Baja lógica|AdminCatalogController|—|R|C0|A|Cualquiera|—|M|Sin lista, existencia|MVC y E2E deportes (06)|PARCIAL|activo=false sin integridad referencial|
|GET|/api/v1/admin/torneos/{torneoId}/{collection}|Listar|AdminDivisionController|—|R|T/C1|A|Cualquiera|limite|L|Lista C1|MVC|PARCIAL|Sin cursor ni filtro de bajas|
|GET|/api/v1/admin/torneos/{torneoId}/{collection}/{id}|Consultar|AdminDivisionController|—|R|T/C1|A|Cualquiera|—|M|Lista C1, 404|MVC|IMPLEMENTADO_SIN_VALIDAR|Sin proyección|
|POST|/api/v1/admin/torneos/{torneoId}/{collection}|Crear|AdminDivisionController|—|R|T/C1|A|Cualquiera|M|M|Lista C1, ID o UUID|MVC|DEFECTUOSO|set reemplaza un ID existente|
|PUT|/api/v1/admin/torneos/{torneoId}/{collection}/{id}|Actualizar|AdminDivisionController|—|R|T/C1|A|Cualquiera|M|M|Lista C1, existencia|MVC|PARCIAL|Mezcla sin esquema ni versión condicional|
|PATCH|/api/v1/admin/torneos/{torneoId}/{collection}/{id}|Actualizar|AdminDivisionController|—|R|T/C1|A|Cualquiera|M|M|—|MVC ausencia|DEFECTUOSO|Sin registro por doble anotación junto con PUT|
|DELETE|/api/v1/admin/torneos/{torneoId}/{collection}/{id}|Baja lógica|AdminDivisionController|—|R|T/C1|A|Cualquiera|—|M|Lista C1, existencia|MVC|PARCIAL|activo=false sin integridad referencial|
|GET|/api/v1/admin/torneos/{torneoId}/divisiones/{divisionId}/{collection}|Listar|AdminDivisionResourceController|—|R|D/C2|A|Cualquiera|limite|L|Lista C2|MVC|PARCIAL|Sin cursor ni filtro de bajas|
|GET|/api/v1/admin/torneos/{torneoId}/divisiones/{divisionId}/{collection}/{id}|Consultar|AdminDivisionResourceController|—|R|D/C2|A|Cualquiera|—|M|Lista C2, 404|MVC|IMPLEMENTADO_SIN_VALIDAR|Sin proyección|
|POST|/api/v1/admin/torneos/{torneoId}/divisiones/{divisionId}/{collection}|Crear|AdminDivisionResourceController|—|R|D/C2|A|Cualquiera|M|M|Lista C2, ID o UUID|MVC|DEFECTUOSO|set reemplaza un ID existente|
|PUT|/api/v1/admin/torneos/{torneoId}/divisiones/{divisionId}/{collection}/{id}|Actualizar|AdminDivisionResourceController|—|R|D/C2|A|Cualquiera|M|M|Lista C2, existencia|MVC|PARCIAL|Mezcla sin esquema ni versión condicional|
|PATCH|/api/v1/admin/torneos/{torneoId}/divisiones/{divisionId}/{collection}/{id}|Actualizar|AdminDivisionResourceController|—|R|D/C2|A|Cualquiera|M|M|—|MVC ausencia|DEFECTUOSO|Sin registro por doble anotación junto con PUT|
|DELETE|/api/v1/admin/torneos/{torneoId}/divisiones/{divisionId}/{collection}/{id}|Baja lógica|AdminDivisionResourceController|—|R|D/C2|A|Cualquiera|—|M|Lista C2, existencia|MVC|PARCIAL|activo=false sin integridad referencial|
|PATCH|/api/v1/admin/torneos/{torneoId}/publicar|publicar|AdminDivisionController|—|R|torneos|A|Cualquiera|—|M|Existencia|MVC|PARCIAL|Fuerza PROGRAMADO|
|PATCH|/api/v1/admin/torneos/{torneoId}/finalizar|finalizar|AdminDivisionController|—|R|torneos|A|Cualquiera|—|M|Existencia|MVC|PARCIAL|Fuerza activo=true|
|PUT|/api/v1/admin/torneos/{torneoId}/divisiones/{divisionId}/partidos/{partidoId}/resultado|Capturar resultado|AdminDivisionResourceController|—|R|D/partidos|A|Cualquiera|M|M|Número con intValue ≥ 0|MVC|DEFECTUOSO|Acepta fracciones y confirma sin recalcular|
|PUT|/api/v1/admin/torneos/{torneoId}/divisiones/{divisionId}/partidos/{partidoId}/anotaciones|Capturar detalle|AdminDivisionResourceController|—|R|D/anotaciones|A|Cualquiera|M|M|ID o UUID|MVC|DEFECTUOSO|Repetir sin ID duplica. Respeta partidoId divergente|
|PATCH|/api/v1/admin/torneos/{torneoId}/divisiones/{divisionId}/partidos/{partidoId}/finalizar|finalizar|AdminDivisionResourceController|—|R|D/partidos|A|Cualquiera|—|M|Existencia|MVC|DEFECTUOSO|Confirma sin exigir marcador|
|PATCH|/api/v1/admin/torneos/{torneoId}/divisiones/{divisionId}/partidos/{partidoId}/reprogramar|reprogramar|AdminDivisionResourceController|—|R|D/partidos|A|Cualquiera|M|M|Existencia|MVC|PARCIAL|Sin conflictos ni depuración de confirmación|
|PATCH|/api/v1/admin/torneos/{torneoId}/divisiones/{divisionId}/partidos/{partidoId}/cancelar|cancelar|AdminDivisionResourceController|—|R|D/partidos|A|Cualquiera|—|M|Existencia|MVC|PARCIAL|Desconfirma sin recalcular|
|PATCH|/api/v1/admin/torneos/{torneoId}/divisiones/{divisionId}/partidos/{partidoId}/reabrir|reabrir|AdminDivisionResourceController|—|R|D/partidos|A|Cualquiera|—|M|Existencia|MVC|PARCIAL|Desconfirma sin recalcular|
|POST|/api/v1/admin/torneos/{torneoId}/divisiones/{divisionId}/estadisticas/recalcular|Calcular|EstadisticaController|EstadisticaService|R|T/divisiones y D/{partidos,inscripciones,anotaciones,posiciones,lideres}|A|Cualquiera|—|M|División y deporte|MVC|DEFECTUOSO|Posición cero, máximo 500 por origen|
|GET|/api/v1/admin/torneos/{torneoId}/divisiones/{divisionId}/estadisticas/validar|Validar|EstadisticaController|—|—|—|A|Cualquiera|—|M|Ninguna|MVC|SIMULADO|valida=true constante|
|POST|/api/v1/admin/importaciones/{tipo}|Importar|ImportacionController|—|R|importaciones|A|Cualquiera|M|M|Clave, modo, lista ≤10000, fila y marcador|MVC + lote|DEFECTUOSO|Solo resumen|
|POST|/api/v1/admin/torneos/{torneoId}/importaciones/{tipo}|Importar|ImportacionController|—|R|T/importaciones y D/partidos|A|Cualquiera|M|M|Clave, modo, lista ≤10000, fila y marcador|MVC + lote|DEFECTUOSO|Tipo ignorado, modos de escritura equivalentes|
|GET|/api/v1/admin/torneos/{torneoId}/importaciones/{importacionId}|Consultar carga|ImportacionController|—|R|T/importaciones|A|Cualquiera|—|M|404|MVC|IMPLEMENTADO_SIN_VALIDAR|Por clave del lote|
|GET|/api/v1/admin/torneos/{torneoId}/importaciones/{importacionId}/errores|Consultar errores|ImportacionController|—|R|T/importaciones|A|Cualquiera|—|Lista ApiError|404|MVC|DEFECTUOSO|Descarta mapas recuperados|
|GET|/api/v1/public/deportes|Listar deportes|PublicController|—|R|deportes|P|Todos|limite|L|Actividad|MVC|IMPLEMENTADO_SIN_VALIDAR|Filtro posterior al límite|
|GET|/api/v1/public/categorias|Listar categorias|PublicController|—|R|categorias|P|Todos|limite|L|Actividad|MVC|IMPLEMENTADO_SIN_VALIDAR|Filtro posterior al límite|
|GET|/api/v1/public/torneos|Listar torneos|PublicController|—|R|torneos|P|Todos|limite|L|Actividad y publicación|MVC|IMPLEMENTADO_SIN_VALIDAR|Filtro posterior al límite|
|GET|/api/v1/public/torneos/{torneoId}|Consultar torneo|PublicController|—|R|torneos|P|Todos|—|M|Publicado y 404|MVC|DEFECTUOSO|Permite bajas publicadas|
|GET|/api/v1/public/torneos/{torneoId}/divisiones|Listar divisiones|PublicController|—|R|T/divisiones|P|Todos|limite|L|Actividad|MVC|DEFECTUOSO|Omite publicación del torneo|
|GET|/api/v1/public/torneos/{torneoId}/divisiones/{divisionId}|Consultar división|PublicController|—|R|T/divisiones|P|Todos|—|M|404|MVC|DEFECTUOSO|Omite publicación del torneo|
|GET|/api/v1/public/torneos/{torneoId}/divisiones/{divisionId}/{collection}|Listar recursos|PublicController|—|R|D/CP|P|Todos|limite|L|CP y actividad|MVC|DEFECTUOSO|Omite publicación del torneo, expone plantillas completas|
|GET|/api/v1/public/torneos/{torneoId}/divisiones/{divisionId}/partidos/{partidoId}|Consultar partido|PublicController|—|R|D/partidos|P|Todos|—|M|404|MVC|DEFECTUOSO|Omite publicación del torneo|
|GET|/api/v1/public/torneos/{torneoId}/divisiones/{divisionId}/resumen|Resumir división|PublicController|—|R|D/{inscripciones,partidos,posiciones}|P|Todos|—|M|Ninguna|MVC|DEFECTUOSO|Omite publicación del torneo, cuenta hasta 500 por colección|

## Cobertura de requisitos

|Área|Disponible|Brecha|
|---|---|---|
|Consulta de torneos, deportes y categorías|Listados y detalle de torneo|PENDIENTE resumen global del torneo. El resumen existente es por división.|
|Divisiones, grupos, equipos y jugadores|Divisiones y grupos, inscripciones y plantillas por CP|PENDIENTE consulta segura de equipos y jugadores autorizados con datos públicos seleccionados. Una plantilla completa puede contener información privada.|
|Jornadas, roles y resultados|Listar partidos y ver un partido permite leer horarios y marcador si existen|PENDIENTE consulta por jornada, calendario con sedes y resultados oficiales filtrados.|
|Posiciones y líderes|CP sirve documentos precalculados|PENDIENTE clasificación ordenada y separación de goleadores, canastas y puntos.|
|Administración de catálogos y torneos|C0 incluye deportes, categorías, equipos, jugadores, sedes y torneos. Hay acciones de publicación y cierre.|PARCIAL por escritura sin esquema ni reglas de transición.|
|Divisiones, grupos, inscripciones, plantillas y partidos|C1 y C2, con acciones adicionales sobre partidos|PARCIAL por ausencia de controles de edad, pertenencia, duplicidad y conflictos.|
|Resultados y anotaciones|Dos PUT específicos además del CRUD|DEFECTUOSO por falta de conciliación y actualización automática de estadísticas.|
|Usuarios y privilegios|Documentos arbitrarios en C0 y administradores en C1|PENDIENTE gestión de cuentas, roles y autorización por torneo.|
|Recálculo y carga masiva|Controllers específicos|Ver informes 10 y 05.|

La coincidencia de rutas genéricas y específicas merece pruebas de contrato. Por ejemplo, GET de una importación concreta tiene ruta literal más específica que la lectura C1, pero el CRUD sigue permitiendo alterar el historial. Conviene restringir colecciones y campos, centralizar autorización y validaciones, probar ambos verbos de actualización y cubrir cada flujo con escritura, lectura y casos negativos en emuladores.

