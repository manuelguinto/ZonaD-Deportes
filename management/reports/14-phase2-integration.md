# Fase 2 · Integración de backend · 15 diciembre 2026

La autorización expresa posterior al control 13 habilitó cambios en src/main y archivos necesarios del proyecto. Sigue vigente el aislamiento local. La raíz integra y es la única responsable de compilación. Git local sin commits ni referencia remota disponible. No se añadió nada al índice.

## Cambios y pruebas

|ID|Responsabilidad|Evidencia reproducible|
|---|---|---|
|023|devops|ProfileIsolationTest valida el destino antes de crear clientes. LocalSeed conserva registros existentes e incorpora inscripciones de los seis equipos.|
|024|security|TournamentAccessTest prueba rutas genéricas y acciones de partido. El alcance procede de role y torneoId del token. La raíz denegó escrituras genéricas sobre vistas y comprobantes.|
|025|backend|PublicPrivacyTest comprueba bloqueo de borradores, selección de campos escalares y exclusión de datos privados. Sin identidad individual en proyecciones de jugadores.|
|026|sports_rules y QA|Cimientos2026Test y TablasAceptacionTest comprueban posiciones por participante, correcciones, cancelaciones y exclusiones. Dobles en memoria y Mockito.|
|027|raíz|Creación exclusiva, comparación de versión y control de actualización concurrente. Paginación por identificador. Lectura de fuentes y reemplazo de posiciones y líderes en una transacción.|
|028|raíz|RestAuditTest cubre ausencia de escrituras al validar y recuperación por hash. Transacciones con comprobante y avance. Se procesan filas deportivas individualmente para considerar las ya guardadas.|
|029|firestore|DomainRulesTest prueba datos fusionados, agenda, edad, marcadores y recálculo. Reglas compartidas por CRUD e importación.|
|030|raíz|RestAuditTest comprueba registro MVC de PUT y PATCH.|
|031|QA independiente|Pruebas nuevas de ambos deportes y revisión de permisos, recálculo e importaciones.|
|032|docs_api y raíz|Colección Postman y docs/04-servicios-rest.md. La coincidencia de rutas no garantiza validez de todos los ejemplos.|
|033|devops y raíz|README con Maven directo. Docker sin conexión a dockerDesktopLinuxEngine. Smoke pendiente.|
|034 y 035|control 13|Perfiles verificados. Sin exportación de diagnósticos ni ventana activa del proyecto en VS Code.|

## Riesgos que requieren más evidencia

- La agenda se contrasta dentro de una división. La validación previa de unicidad entre documentos puede competir con otras altas.
- Cada mutación administrativa y la reconstrucción posterior son operaciones separadas. Si falla la segunda, validar fuentes y volver a recalcular. La publicación de la vista es atómica dentro de los límites de una transacción.
- VALIDAR consulta el estado persistido. Probar duplicados por campos de negocio dentro de una simulación, lotes de 10 000 y recuperación por interrupción. El resumen conserva como máximo 1 000 errores y avisa mediante erroresTruncados.
- Revisar la matriz de permisos con responsables del torneo. Se adoptó el principio de mínimo privilegio para operaciones no detalladas en la misión.

## Verificación final del código integrado

mvn -o clean verify con perfil test, proyecto demo-zonad-audit y FIRESTORE_EMULATOR_HOST=127.0.0.1:18081. BUILD SUCCESS en 1 min 59 s. Nueve suites Surefire, 43 pruebas sin errores, fallos ni omisiones. JaCoCo sobre 35 clases con 661 de 1 078 líneas (61,3 %) y 415 de 841 ramas (49,3 %). Excluye el E2E posterior. Evidencia local en management/local-backup/phase2-verify.log, target/surefire-reports y target/site/jacoco/jacoco.csv.

node scripts/audit-local.mjs finalizó el recorrido con el JAR integrado. El SDK configura las credenciales del emulador al fijar setEmulatorHost. Las dos variantes anteriores con credenciales explícitas fallaron en la primera escritura. Se retiraron. Se corrigió también la marca BOM de Postman. La especificación obtenida en /v3/api-docs se conserva en docs/openapi.json.

- Firebase Auth Emulator emitió tokens ficticios. La prueba aceptó al administrador global, comprobó lectura y escritura del gestor propio, denegaciones cruzadas, límites para capturista y consulta, y rechazo de PUBLICO y de cabecera simulada sin token.
- Firestore Emulator confirmó CRUD, versiones 1 a 4, rechazo de duplicado y versión vencida, actualización parcial y relectura de división y grupo. La división de un torneo oculto devolvió 404.
- Importaciones globales de equipos pasaron los cuatro modos, repetición sin cambio de versión y 409 por contenido distinto.
- Ambas disciplinas pasaron alta, rechazo de marcador fraccionario, victoria local, corrección a victoria visitante y cancelación con tabla en cero.
- Se reconstruyeron 501 posiciones, se leyó una página de 500 y la restante por cursor. Tras retirar una inscripción la posición anterior devolvió 404.
- Las 41 combinaciones de método y ruta Postman coincidieron con OpenAPI. Queda la ejecución individual de los ejemplos. Se verificó el cierre de los tres puertos de escucha.

El segundo contraste de QA confirmó las métricas y revisó los logs y el script. La raíz observó la salida correcta de Node hasta la última aserción. La consola no se archivó por separado. Quedan pruebas concurrentes, recuperación de bloques y rankings individuales completos en emulador.
