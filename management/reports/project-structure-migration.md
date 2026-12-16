# ZD-036 · Migración del backend a services

15 de diciembre de 2026. La implementación Java, sus recursos, contratos y pruebas se conservaron. La raíz Git y Codex sigue en `C:\ZONAD\municipales\ZonaD-Deportes`. No se creó un repositorio anidado ni se hicieron commits o push. El traslado es independiente de los pendientes de la Fase 2.

## Antes del movimiento

La rama main no tenía commits, la referencia origin/main aparecía ausente y el índice contenía cero archivos. Git enumeró 122 archivos sin seguimiento y solo dos árboles ignorados, target y management/local-backup. El destino services ya existía vacío. No había aplicación ni emuladores escuchando en los puertos revisados. Ningún agente anterior seguía editando. Los especialistas de migración e infraestructura trabajaron en lectura. La raíz fue la única responsable del traslado.

Se revisaron nombres, enlaces y patrones de secretos sin publicar contenidos. El entorno de ejemplo de Postman tenía el token vacío. Se respaldaron los 122 archivos de proyecto, incluyendo cambios locales, configuraciones y material histórico, en `management/local-backup/ZD-036-20261215-205508/estado.zip`. Se excluyeron .git, respaldos anteriores, dependencias y salidas regenerables. Se verificó la lectura de cada entrada contra SHA-256. Huella del ZIP:

```text
066ae2974a34a7f9008a6f7a3908f6819690a608c06492d569a930dc6c7ccaee
```

Windows denegó renombrar el árbol src completo. La raíz trasladó cada archivo por separado, sin sobrescribir destinos. Antes de editar rutas se comprobaron 122 de 122 huellas. Se retiraron únicamente directorios vacíos y, después del primer build satisfactorio, el antiguo target. Cada artefacto anterior se contrastó con su manifiesto y con la existencia de su equivalente regenerado. Las pruebas previas se conservaron mediante sus métricas y el inventario de target.

## Correspondencia de ubicaciones

|Componente|Ubicación anterior|Ubicación nueva|Estado|Validación|
|---|---|---|---|---|
|Java y recursos|src/|services/src/|44 archivos idénticos|SHA-256 y QA|
|Maven|.mvn/, pom.xml, mvnw, mvnw.cmd|services/|4 archivos idénticos|Dos builds con Maven directo|
|Docker|Dockerfile y .dockerignore|services/|Contexto acotado|Inspección estática|
|Entorno y Firebase|.env.example, firebase.json, firestore.rules, firestore.indexes.json|services/|4 archivos idénticos|Perfiles y emuladores locales|
|Postman|postman/|services/postman/|2 JSON idénticos|41 ejemplos HTTP|
|Automatización REST|scripts/|services/scripts/|7 scripts|Node desde dos directorios y PowerShell con dobles|
|Manuales y OpenAPI|docs/|services/docs/|10 archivos|01, 02, 04, 06, 08 a 12 y openapi.json|
|Manual de servicios|README.md|services/README.md|Adaptado|Nuevo README general en raíz|
|Artefactos|target/|services/target/|Regenerados|JAR, Surefire y JaCoCo|
|Proyecto común|.git/, .codex/, agentes/, management/, imagenes/, AGENTS.md, .gitignore, iniciar-zonad-deportes.cmd|Raíz|Conservado|Git, TOML, lanzador y optimizador|
|Reglas y consumidores|docs/03, 05, 07|docs/|Conservado|Diccionario, reglas y Excel son compartidos|
|Aplicaciones futuras|No existían|frontend/public/, frontend/admin/, excel/|Reservadas|Solo README por componente|

Total de 74 archivos reubicados y 48 archivos iniciales conservados en su ubicación. Se reconstruyeron cuatro árboles completos, con 30 directorios incluyendo sus descendientes (26 de src, 2 de .mvn, postman y scripts). Se creó services/docs para la parte técnica. Los siete scripts eran del backend. No había scripts generales ni verificar-token-optimizer.cmd que conservar en scripts o en la raíz. La herramienta real sigue en agentes/token-optimizer.

Los informes anteriores a ZD-036 conservan las rutas históricas. Para localizar sus referencias al código, Maven, Postman, artefactos y scripts del backend, anteponer services/. No aplicar ese cambio a management, al kit ni a los tres documentos compartidos.

## Comparación reproducible

|Indicador|Antes|Después|Diferencia|Resultado|
|---|---:|---:|---:|---|
|Java principal|31|31|0|Idéntico|
|Java de prueba|9|9|0|Idéntico|
|Controllers / Services / Repositories por sufijo|6 / 3 / 1|6 / 3 / 1|0|Idéntico|
|Clases con sufijo DTO|0|0|0|Se conservan ApiError, ApiResponse, PageResult y la proyección PublicView|
|Recursos de Spring / clases en config|4 / 4|4 / 4|0|Cuatro YAML empaquetados|
|Suites / pruebas|9 / 46|9 / 46|0|Sin fallos, errores ni omisiones|
|Líneas JaCoCo|706/1137|706/1137|0|62,1 %|
|Ramas JaCoCo|471/903|471/903|0|52,2 %|
|Operaciones públicas / administrativas|9 / 32|9 / 32|0|41 pares de método y ruta idénticos|
|Archivos de backend fuera de su destino|74|0|−74|Sin duplicados activos|

De los 74 archivos trasladados, 66 mantienen exactamente los bytes originales. Los ajustes se limitaron a .dockerignore, README, scripts/audit-local.mjs, scripts/run-local.ps1 y los manuales 04, 09, 10 y 11. El manifiesto antes.json identifica cada archivo por ruta original, destino y huella. despues.json registra el estado final. Se conservan target-original.json, indicadores-antes.json, indicadores-services.json, indicadores-root.json y rest.txt junto al ZIP.

## Validación operativa

- Maven directo sin conexión desde services y desde la raíz. Ambos registros maven-services.log y maven-root.log terminaron con BUILD SUCCESS. JAR en `services/target/zonad-deportes-services-1.0.0.jar`, informes en `services/target/surefire-reports/` y `services/target/site/jacoco/index.html`. Failsafe no está configurado. No se modificó el Wrapper por su limitación histórica en PowerShell.
- El script Node usa import.meta.url para resolver el JAR, Postman y el directorio de evidencias. Las rutas explícitas del JAR se resuelven desde la invocación. La aplicación y el emulador se ejecutan con services como directorio. El script PowerShell usa PSScriptRoot y restaura el directorio anterior. Sus dos ramas se probaron desde frontend con dobles de los comandos Maven y Firebase. La ejecución real de Java y los emuladores se hizo con Node.
- base-http.log y continuidad-http.log registran el proyecto demo-zonad-audit en loopback, Auth y Firestore, Spring Boot test, Actuator UP, Swagger UI, OpenAPI, permisos, CRUD, versiones, cuatro modos, 501 filas, posiciones y rankings de ambos deportes, concurrencia y comprobantes. Pasaron las 41 solicitudes Postman y la recuperación tras terminar la API después de tres filas, con 40 de 40 filas sin reescritura. Se cerraron los puertos 18080, 18081 y 19099. QA verificó manifiesto, métricas y registros independientemente.
- Los 13 perfiles leen AGENTS.md. No había rutas obsoletas en sus TOML ni en config.toml. El mapa central se actualizó una sola vez. El lanzador se llamó desde services con --version y devolvió codex-cli 0.177.4, con advertencias preexistentes sobre alias temporales. La extensión Maven instalada de VS Code declara workspaceContains:**/pom.xml y el patrón **/pom.xml. Se comprobó la coincidencia de services/pom.xml, sin comprobar la interfaz del IDE. No había configuración local de VS Code, Compose ni CI que reescribir.
- Token Optimizer 1.3.0 encontró FirestoreRepository en dos archivos Java y leyó un fragmento de ZonaDDeportesApplication. Rechazó services/target. Usa SQLite en memoria y reconstruye solo el conjunto solicitado. No hubo índices persistentes que purgar. Se mantuvieron las exclusiones privadas y se añadió local-backup.
- Dockerfile multietapa con Maven y Temurin 21, copia de pom.xml y src, JRE 21, JAR, usuario 10001 y puerto 8080. Las variables se proporcionan al ejecutar, con proyecto demo y emuladores aislados para desarrollo. El contexto no incluye el resto del repositorio. Docker Desktop no ofreció la tubería dockerDesktopLinuxEngine. No se construyó ni se publicó una imagen. Continúan ZD-033 y ZD-035.

## Comandos actuales

Desde la raíz en PowerShell, con dependencias en caché y los requisitos de [ejecución local](../../services/docs/09-configuracion-local.md):

```powershell
$env:GCLOUD_PROJECT="demo-zonad-audit"
$env:FIRESTORE_EMULATOR_HOST="127.0.0.1:18081"
$env:SPRING_PROFILES_ACTIVE="test"
mvn -o -f services/pom.xml clean verify
node services/scripts/audit-local.mjs
$env:ZONAD_CONTINUITY="1"
node services/scripts/audit-local.mjs
```

Dentro de services se usan `mvn -o clean verify` y `node scripts/audit-local.mjs`. En dos consolas locales independientes desde la raíz, ejecutar primero `.\services\scripts\run-local.ps1 -WithEmulator` y después `.\services\scripts\run-local.ps1`. Con motor Docker disponible usar `docker build -t zonad-deportes-services ./services` desde la raíz o `docker build -t zonad-deportes-services .` dentro de services.

## Recuperación

1. Pausar agentes y procesos del proyecto. Preservar por separado cualquier modificación posterior. No usar git reset, pues no hay commit inicial.
2. Comprobar el ZIP con Get-FileHash y estado.sha256. Extraer con Expand-Archive en un directorio nuevo y vacío bajo management/local-backup. Verificar los 122 SHA-256 según antes.json usando las rutas originales.
3. Para recuperar un archivo, contrastar su versión actual con despues.json. Copiar desde la extracción solo los archivos necesarios, conservando cualquier versión divergente. Para revertir el traslado completo, emplear la correspondencia inversa de antes.json, retirando primero los destinos activos a una ubicación de resguardo para no duplicar el backend. Conservar .git y los respaldos locales.
4. Restaurar las instrucciones y rutas de la versión elegida. Regenerar target con Maven en el directorio que contiene el POM. Repetir la comparación de pruebas y rutas contra los indicadores originales.
