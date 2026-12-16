# Decisiones técnicas

## Fase 2 integrada (15 diciembre 2026)
La autorizacion expresa posterior al control 13 permite modificar src/main. Mantener demo y loopback, sin produccion. Usar roles firmados con alcance por torneo, vistas escalares y reemplazo transaccional de estadisticas.

## Antecedentes del control 13 y anteriores


## 15 diciembre 2026
- Preservar el código de producción y sus contratos para medir la línea base. Respaldo e inventario en 01.
- Usar Maven directo por política PowerShell. Ejecutar integración solo con proyecto demo y loopback. El perfil test simula autenticación.
- Mantener ZD-001 a 022 y abrir 023 a 035. No cerrar defectos por pasar pruebas de caracterización.
- Adaptar perfiles por proyecto y dejar Gemini sin conexión hasta comprobar controles. Ver 07–09.
- La tabla de 11 y el backlog vigente prevalecen sobre los informes iniciales.

## Antecedentes de Copilot · registro histórico sustituido

- MVP REST con mapas para Firestore permite extensibilidad sin acoplar DTO a documentos.
- Perfil local omite Firebase en autenticación y usa `X-Test-Role`.
- Producción exige Firebase ID Tokens y ADC.
- Re-cálculo completo por división es el mecanismo inicial.
- Datos demostrativos requieren perfil local y variable de emulador.

## Control 15
Aplicar Token Optimizer a las rutas admitidas y extractos mínimos al resto. Diferir la escritura común de torneo hasta después de las lecturas transaccionales. Conservar los contratos y recuperar por comprobante sin repetir filas. Alcance de la agenda entre divisiones de un mismo torneo. Ver informe 15.

## ZD-036
Un solo repositorio y una raíz operativa para Codex. Maven y Firebase residen en services. Postman y OpenAPI acompañan al backend porque se verifican con sus pruebas. Diccionario, reglas compartidas y carga de Excel permanecen en docs. La raíz conserva el lanzador, los perfiles, el kit, los respaldos e informes históricos. Las rutas comunes se mantienen en AGENTS.md. Los informes históricos no se reescriben.

## ZD-037 · 2026-12-16 · Parcial

Raíz Codex GPT-6 a cargo de integración y builds. Staging exclusivo en zonad-deportes. Firestore (default) en us-central1 con freeTier confirmado y 762 documentos verificados. React compilado y 56 pruebas correctas. Pendiente despliegue y aceptación HTTP. Cuatro proyectos activos comparten facturación sin saldo gratuito comprobado para Cloud Run y Artifact Registry. No repetir la carga. Retomar con [informe ZD-037](../reports/ZD-037.md).

## ZD-037 · 2026-12-16 · Despliegue staging verificado

El usuario autorizó posibles cargos por exceso de cuota compartida y especificó --max-instances 1. Codex GPT-6 raíz completó la publicación con gcloud y Firebase CLI. Cloud Run zonad-deportes-services-00001-gl6, us-central1, perfil staging, mínimo cero y máximo uno a nivel de servicio y revisión. Hosting https://zonad-deportes.web.app y /admin/. La verificación con node services/scripts/verify-staging.mjs confirmó HTML y recursos, 401 sin token, 26 divisiones y 386 partidos. No se probó una sesión autenticada ni se crearon usuarios. No repetir la carga. Ver management/reports/ZD-037.md.

## ZD-038 · 2026-12-16 · Consulta de acceso administrativo

Codex GPT-6 raíz, revisión directa y estática de ZD-037. Se explicó la diferencia entre contraseña, ID token y permisos. Ver frontend/admin/Admin.tsx (sessionFor), FirestoreConfig.isolated y FirebaseTokenFilter.authenticateClaims. Staging requiere zonadRole y para roles por torneo zonadTorneoId. Riesgo de privilegios excesivos. Solo documentación ZD-038 y management/status. Sin cambios remotos ni pruebas de sesión. Pendientes de decisión el alcance del primer administrador y el acceso por correo.

## ZD-039 · Administración de usuarios local

Codex GPT-6 raíz, ejecución directa. Solicitud y alcance local de acceso con usuario y clave, altas, edición, perfiles y desactivación. Archivos frontend/admin/{Admin.tsx,Users.tsx,README.md}, frontend/dev/{users,stack,check-users}.mjs, frontend/vite.config.mjs y gestión ZD-039. Perfiles en Firestore emulado y claves en Auth emulado mediante Vite. JAR existente sin cambios. TypeScript y pruebas HTTP locales con node frontend/dev/check-users.mjs, portal y API pública HTTP 200. Servicios 5187, 18080, 18081 y 19099 en loopback. Datos efímeros. Falta aceptación visual del usuario. Sin despliegue ni cambios en staging.
