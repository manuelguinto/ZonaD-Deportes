# Continuidad de ZonaD-Deportes · ZD-036

La raíz de Git y Codex es ZonaD-Deportes. La reorganización se completó. El backend está exclusivamente en services/. Leer AGENTS.md, el último control del backlog y el encargo vigente. Ver [migración](../reports/project-structure-migration.md) solo para evidencia, rutas antiguas o recuperación. Mantener las autorizaciones de ZD-023-FASE2 para los pendientes de Fase 2. No repetir el traslado ni controles ya aprobados.

La línea base sigue en 46 pruebas correctas y 41 operaciones. Los emuladores se cerraron. Retomar ZD-033 cuando exista motor Docker local y ZD-035 cuando se disponga de los diagnósticos de VS Code. Desde la raíz, utilizar mvn -o -f services/pom.xml clean verify y node services/scripts/audit-local.mjs con entorno demo, perfil test y Firestore de loopback según AGENTS.md. Token Optimizer admite services/src y excluye target y respaldos. No publicar ni ejecutar contra producción.

Git seguía sin commits ni archivos en el índice al cerrar el control. Preservar las modificaciones sin seguimiento. Respaldo previo en management/local-backup/ZD-036-20261215-205508/.

## ZD-037 · 2026-12-16 · Parcial

Raíz Codex GPT-6 a cargo de integración y builds. Staging exclusivo en zonad-deportes. Firestore (default) en us-central1 con freeTier confirmado y 762 documentos verificados. React compilado y 56 pruebas correctas. Pendiente despliegue y aceptación HTTP. Cuatro proyectos activos comparten facturación sin saldo gratuito comprobado para Cloud Run y Artifact Registry. No repetir la carga. Retomar con [informe ZD-037](../reports/ZD-037.md).

## ZD-037 · 2026-12-16 · Despliegue staging verificado

El usuario autorizó posibles cargos por exceso de cuota compartida y especificó --max-instances 1. Codex GPT-6 raíz completó la publicación con gcloud y Firebase CLI. Cloud Run zonad-deportes-services-00001-gl6, us-central1, perfil staging, mínimo cero y máximo uno a nivel de servicio y revisión. Hosting https://zonad-deportes.web.app y /admin/. La verificación con node services/scripts/verify-staging.mjs confirmó HTML y recursos, 401 sin token, 26 divisiones y 386 partidos. No se probó una sesión autenticada ni se crearon usuarios. No repetir la carga. Ver management/reports/ZD-037.md.

## ZD-038 · 2026-12-16 · Consulta de acceso administrativo

Codex GPT-6 raíz, revisión directa y estática de ZD-037. Se explicó la diferencia entre contraseña, ID token y permisos. Ver frontend/admin/Admin.tsx (sessionFor), FirestoreConfig.isolated y FirebaseTokenFilter.authenticateClaims. Staging requiere zonadRole y para roles por torneo zonadTorneoId. Riesgo de privilegios excesivos. Solo documentación ZD-038 y management/status. Sin cambios remotos ni pruebas de sesión. Pendientes de decisión el alcance del primer administrador y el acceso por correo.

## ZD-039 · Administración de usuarios local

Codex GPT-6 raíz, ejecución directa. Solicitud y alcance local de acceso con usuario y clave, altas, edición, perfiles y desactivación. Archivos frontend/admin/{Admin.tsx,Users.tsx,README.md}, frontend/dev/{users,stack,check-users}.mjs, frontend/vite.config.mjs y gestión ZD-039. Perfiles en Firestore emulado y claves en Auth emulado mediante Vite. JAR existente sin cambios. TypeScript y pruebas HTTP locales con node frontend/dev/check-users.mjs, portal y API pública HTTP 200. Servicios 5187, 18080, 18081 y 19099 en loopback. Datos efímeros. Falta aceptación visual del usuario. Sin despliegue ni cambios en staging.
