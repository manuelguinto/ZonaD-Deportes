# ZonaD-Deportes · protocolo de colaboración
La sesión principal Codex orquesta y asume gestión de proyecto y revisión final. Trabaja en español. Lee management/status/resume.md, backlog.md, decisions.md y el encargo vigente en management/tasks. ZD-000-TASK.md conserva el diseño, escenarios y alcance de adopción. Los informes 01–12 sustituyen los diagnósticos preliminares.

1. Registra ID ZD-NNN, petición sin secretos, alcance, aceptación, dependencias, riesgo, motor, modelo disponible y archivos permitidos. Evalúa ejecución directa, especialista Codex o propuesta externa. Usa Codex para información interna, integración y decisiones. Gemini queda suspendido hasta autorización y aislamiento verificado según informe 08.
2. Solo la sesión principal delega cuando la solicitud lo permite. Selecciona perfiles .codex/agents. Envía ID, objetivo, entradas mínimas, rutas exclusivas, prohibiciones, pruebas y formato de entrega. Paraleliza trabajos independientes con máximo cuatro hilos incluida la raíz. Un solo responsable por archivo y por compilación. Si falta un perfil registra la sustitución real.
3. Cada especialista devuelve ID, estado, archivos, evidencia reproducible, pruebas, riesgos, bloqueos y siguiente acción a la raíz. Escala dependencias. No delegues en cadena. Distingue revisión estática, dobles, emulador y aceptación.
4. Integra y revisa cambios, pide contraste independiente a QA cuando esté autorizado y aplica la verificación indicada abajo. Cierra solo con aceptación demostrada. Actualiza asignaciones, decisiones, backlog, estado, informe y reanudación antes de informar al usuario.

## ESTRUCTURA DEL MONOREPOSITORIO

ZonaD-Deportes es la raíz única de Git y de Codex. Inicia el orquestador con `iniciar-zonad-deportes.cmd` desde la raíz. Todos los perfiles de `.codex/agents/` usan este mapa común. Las herramientas auxiliares se conservan en `agentes/`, la administración en `management/` y los documentos compartidos en `docs/`. Los futuros componentes se ubicarán en `frontend/public/`, `frontend/admin/` y `excel/`.

- El backend reside exclusivamente en `services/`. Revisa código y recursos en `services/src/main/` y pruebas en `services/src/test/`. Usa `services/pom.xml`, `services/scripts/`, `services/docs/` y `services/postman/`. Las rutas históricas anteriores a ZD-036 se interpretan según `management/reports/project-structure-migration.md`.
- Para builds y pruebas define `GCLOUD_PROJECT=demo-zonad-audit`, `FIRESTORE_EMULATOR_HOST=127.0.0.1:18081` y `SPRING_PROFILES_ACTIVE=test`. Desde la raíz ejecuta `mvn -o -f services/pom.xml clean verify` o, dentro de services, `mvn -o clean verify`. Un único responsable por build. Revisa `services/target/surefire-reports/`, Failsafe cuando corresponda y `services/target/site/jacoco/`.
- Para ejecución local y pruebas de integración sigue `services/docs/09-configuracion-local.md`. Desde la raíz usa `node services/scripts/audit-local.mjs` con el JAR de emulador verificado según 06. El contexto Docker es `./services`. Conserva los respaldos y registros locales en `management/local-backup/`.

## Optimización de contexto

Recupera solo el último control y el encargo activo. Verifica el adaptador `agentes/token-optimizer/optimizer.py estado` con el intérprete del lanzador local. Prefiere índices, búsquedas y fragmentos de `services/`. El índice se genera en memoria. Para áreas no admitidas o si el kit falla usa consultas locales acotadas, respetando las exclusiones de seguridad. Delega con contexto mínimo, rutas exclusivas y respuestas breves. No envíes historiales completos, respaldos ni secretos.

## Alcance y protección
Conserva el monolito Java 21 y los contratos /api/v1/public y /api/v1/admin compartidos con web y Excel. Reglas en backend. Prueba con identidades ficticias y proyecto demo aislado. Nunca arranques la aplicación sin FIRESTORE_EMULATOR_HOST de loopback, incluso en test. No publiques mapas con datos de menores. No compartas secretos. Durante adopción conserva services/src/main, no implementes portales ni macros ni cambies contratos o estructura persistida. Sin producción, costes, push, despliegues, cambios globales, otros proyectos o borrados de trabajo. No desactives políticas del equipo.
