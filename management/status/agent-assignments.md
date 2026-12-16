# Asignaciones ZD-000

## Fase 2 integrada (15 diciembre 2026)
Codex heredado. devops 023, security 024, backend 025, sports_rules 026, firestore 029, qa 031, docs_api 032. Raiz 027, 028, 030, integracion, build y E2E. Ver 14.

## Antecedentes del control 13 y anteriores

Motor Codex y modelo heredado de sesión en todos los encargos. Ejecución local para proteger código y datos. Sin invocaciones de Gemini. Registro consolidado en 09.

|Responsable real|Archivos y actividad|Resultado revisado|
|---|---|---|
|Raíz|PM, arquitectura, DevOps, clientes, revisión, migración y documentación|Respaldo, CLI, dos builds, integración, 01/06–09/11–12 y estado|
|backend|02, 05 y RestAuditTest. Contratos REST y Excel|39 rutas, 4 casos aprobados|
|firestore|03 y 04. Persistencia y seguridad|Matriz 17 y riesgos de autorización|
|sports_rules|10 y Cimientos2026Test|4 casos aprobados con defectos caracterizados|
|qa|Lectura independiente de pruebas y Surefire|Confirmó 10 casos y límites de MockMvc|

Asignación futura por actividad en backlog. security revisará permisos, frontend y docs_react contrastarán los portales con docs_api y ux_ui, excel_vba los lotes. No se implementaron clientes.

## Control 15
Raíz Codex con modelo heredado responsable de ZD-028, 029, compilación y E2E. firestore revisó la coordinación entre documentos. qa contrastó Surefire y continuidad. docs_api implementó ZD-032 en scripts/phase2-clients.mjs y Postman. Sin delegación en cadena ni llamadas externas.

## ZD-036
Codex con modelo heredado. Raíz responsable exclusiva de movimientos, configuración común, rutas de scripts, integración y builds. migration (map36) y devops (ops36) en lectura, docs_api (docs36) para manuales técnicos tras el movimiento y qa (qa36) para contraste independiente. Máximo cuatro hilos incluida la raíz. Sin motores externos.

## ZD-037 · 2026-12-16 · Parcial

Raíz Codex GPT-6 a cargo de integración y builds. Staging exclusivo en zonad-deportes. Firestore (default) en us-central1 con freeTier confirmado y 762 documentos verificados. React compilado y 56 pruebas correctas. Pendiente despliegue y aceptación HTTP. Cuatro proyectos activos comparten facturación sin saldo gratuito comprobado para Cloud Run y Artifact Registry. No repetir la carga. Retomar con [informe ZD-037](../reports/ZD-037.md).

## ZD-037 · 2026-12-16 · Despliegue staging verificado

El usuario autorizó posibles cargos por exceso de cuota compartida y especificó --max-instances 1. Codex GPT-6 raíz completó la publicación con gcloud y Firebase CLI. Cloud Run zonad-deportes-services-00001-gl6, us-central1, perfil staging, mínimo cero y máximo uno a nivel de servicio y revisión. Hosting https://zonad-deportes.web.app y /admin/. La verificación con node services/scripts/verify-staging.mjs confirmó HTML y recursos, 401 sin token, 26 divisiones y 386 partidos. No se probó una sesión autenticada ni se crearon usuarios. No repetir la carga. Ver management/reports/ZD-037.md.

## ZD-038 · 2026-12-16 · Consulta de acceso administrativo

Codex GPT-6 raíz, revisión directa y estática de ZD-037. Se explicó la diferencia entre contraseña, ID token y permisos. Ver frontend/admin/Admin.tsx (sessionFor), FirestoreConfig.isolated y FirebaseTokenFilter.authenticateClaims. Staging requiere zonadRole y para roles por torneo zonadTorneoId. Riesgo de privilegios excesivos. Solo documentación ZD-038 y management/status. Sin cambios remotos ni pruebas de sesión. Pendientes de decisión el alcance del primer administrador y el acceso por correo.

## ZD-039 · Administración de usuarios local

Codex GPT-6 raíz, ejecución directa. Solicitud y alcance local de acceso con usuario y clave, altas, edición, perfiles y desactivación. Archivos frontend/admin/{Admin.tsx,Users.tsx,README.md}, frontend/dev/{users,stack,check-users}.mjs, frontend/vite.config.mjs y gestión ZD-039. Perfiles en Firestore emulado y claves en Auth emulado mediante Vite. JAR existente sin cambios. TypeScript y pruebas HTTP locales con node frontend/dev/check-users.mjs, portal y API pública HTTP 200. Servicios 5187, 18080, 18081 y 19099 en loopback. Datos efímeros. Falta aceptación visual del usuario. Sin despliegue ni cambios en staging.
