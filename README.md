# ZonaD-Deportes

ZonaD-Deportes gestiona torneos municipales y ofrece información deportiva para consulta pública. El backend concentra las reglas, los permisos por torneo y los cálculos de fútbol y básquetbol. Los clientes consumirán las mismas rutas REST bajo `/api/v1/public` y `/api/v1/admin`.

## Mapa del monorepositorio

|Ubicación|Responsabilidad|
|---|---|
|[services](services/README.md)|Monolito modular Java 21, Spring Boot, Maven, Firebase Auth y Firestore. Incluye pruebas, OpenAPI y Postman.|
|[docs](docs/)|[Diccionario](docs/03-diccionario-datos.md), [reglas deportivas](docs/05-reglas-negocio.md) e [integración con Excel](docs/07-carga-masiva-excel.md).|
|[frontend/public](frontend/public/README.md) y [frontend/admin](frontend/admin/README.md)|Portales previstos con React, TypeScript y Tailwind CSS.|
|[excel](excel/README.md)|Herramienta administrativa prevista con XLSM y VBA.|
|[management](management/status/resume.md)|Tareas, decisiones, validaciones y punto de continuidad. Los respaldos locales quedan fuera de Git.|
|[AGENTS.md](AGENTS.md), `.codex/` y `agentes/`|Orquestación de Codex, perfiles especializados y Token Optimizer.|

## Inicio

En Windows ejecuta `iniciar-zonad-deportes.cmd` para abrir Codex en la raíz. El [manual del backend](services/README.md) y la [guía local](services/docs/09-configuracion-local.md) detallan los requisitos y los emuladores.

Desde la raíz en PowerShell, con las dependencias de Maven en caché, ejecuta la verificación aislada.

```powershell
$env:GCLOUD_PROJECT="demo-zonad-audit"
$env:FIRESTORE_EMULATOR_HOST="127.0.0.1:18081"
$env:SPRING_PROFILES_ACTIVE="test"
mvn -o -f services/pom.xml clean verify
node services/scripts/audit-local.mjs
```

Para construir la imagen local con el motor Docker disponible, usa `docker build -t zonad-deportes-services ./services`. No incluyas credenciales en el contexto.

## Estado

La Fase 2 se centra en estabilizar el backend. Los portales y Excel tienen únicamente una ubicación reservada. Consulta el [backlog](management/status/backlog.md), el [contrato REST](services/docs/04-servicios-rest.md) y el [informe de traslado](management/reports/project-structure-migration.md). En los informes anteriores a ZD-036, las rutas del backend partían de la raíz.
