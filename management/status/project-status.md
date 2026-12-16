# Estado del proyecto

## Fase 2 integrada (15 diciembre 2026)
Fase 2 autorizada y en curso. Compilacion limpia sin conexion correcta, 43 pruebas aprobadas. JaCoCo 661/1078 lineas y 415/841 ramas. Ver informe 14.

## Antecedentes del control 13 y anteriores


Auditoría ZD-000 · 15 diciembre 2026. Backend ejecutable localmente. Liberación bloqueada. De 22 actividades originales, 1 COMPLETADO_VALIDADO, 9 PARCIAL, 10 REQUIERE_CORRECCION, 1 IMPLEMENTADO_SIN_VALIDAR y 1 BLOQUEADO. La aceptación exige cumplir el requisito completo con evidencia reproducible, incluidos permisos, reglas, persistencia y casos negativos aplicables. Solo la inicialización se acredita con build, arranque y respuesta HTTP. Una tarea no equivale a una fracción del producto. No se estima porcentaje funcional.

10 pruebas Surefire correctas. 39 rutas. Seis operaciones de catálogo verificadas con emulador. Sin aceptación completa de seguridad y dominio. Ver [resumen](../reports/12-executive-summary.md) y [continuidad](resume.md).

## Antecedentes de Copilot · registro histórico sustituido

Fecha: 2026-12-15

| ID | Estado | Resultado |
|---|---|---|
| ZD-001 a ZD-005 | COMPLETADA | Inicialización, arquitectura, Firestore, respuestas y seguridad base implementadas |
| ZD-006 a ZD-012 | COMPLETADA | Catálogos, torneos, división, grupos, recursos anidados y servicios especiales disponibles |
| ZD-013 a ZD-018 | COMPLETADA | Estrategias, recálculo, público, importaciones, Swagger/Postman y Docker preparados |
| ZD-019 | COMPLETADA | Pruebas unitarias deportivas ejecutadas; 2 pruebas aprobadas |
| ZD-020 | COMPLETADA | JAR y Dockerfile multietapa generados |
| ZD-021 a ZD-022 | EN_PROGRESO | Revisión de seguridad y prueba integral con emulador requieren Firebase CLI/entorno externo |

## Resultado integrado
E2E de Auth y Firestore superado para los escenarios de 14. QA independiente confirmó las cifras de Surefire y JaCoCo y revisó las aserciones y logs. La raíz observó directamente la salida de Node. Quedan límites detallados en el backlog. Fase abierta, sin aprobación productiva.

## Control 15 · resultado vigente
46 pruebas correctas, cobertura de 62,1 % de líneas y 52,2 % de ramas. Auth y Firestore aislados, 40 de 40 filas recuperadas tras interrupción, 41 solicitudes Postman verificadas. Fase abierta por ZD-033 y 035. Informe 15 y último control del backlog.

## ZD-036 · 15 diciembre 2026
COMPLETADO_VALIDADO. Monorepositorio con backend en services, 74 archivos trasladados, sin modificaciones de Java. Maven desde ambas ubicaciones, 46 pruebas aprobadas, cobertura sin cambios y 41 operaciones verificadas. Continúa la Fase 2. Docker local y avisos del IDE siguen sujetos a ZD-033 y ZD-035. Ver [informe de migración](../reports/project-structure-migration.md).

## ZD-037 · 2026-12-16 · Parcial

Raíz Codex GPT-6 a cargo de integración y builds. Staging exclusivo en zonad-deportes. Firestore (default) en us-central1 con freeTier confirmado y 762 documentos verificados. React compilado y 56 pruebas correctas. Pendiente despliegue y aceptación HTTP. Cuatro proyectos activos comparten facturación sin saldo gratuito comprobado para Cloud Run y Artifact Registry. No repetir la carga. Retomar con [informe ZD-037](../reports/ZD-037.md).

## ZD-037 · 2026-12-16 · Despliegue staging verificado

El usuario autorizó posibles cargos por exceso de cuota compartida y especificó --max-instances 1. Codex GPT-6 raíz completó la publicación con gcloud y Firebase CLI. Cloud Run zonad-deportes-services-00001-gl6, us-central1, perfil staging, mínimo cero y máximo uno a nivel de servicio y revisión. Hosting https://zonad-deportes.web.app y /admin/. La verificación con node services/scripts/verify-staging.mjs confirmó HTML y recursos, 401 sin token, 26 divisiones y 386 partidos. No se probó una sesión autenticada ni se crearon usuarios. No repetir la carga. Ver management/reports/ZD-037.md.

## ZD-038 · 2026-12-16 · Consulta de acceso administrativo

Codex GPT-6 raíz, revisión directa y estática de ZD-037. Se explicó la diferencia entre contraseña, ID token y permisos. Ver frontend/admin/Admin.tsx (sessionFor), FirestoreConfig.isolated y FirebaseTokenFilter.authenticateClaims. Staging requiere zonadRole y para roles por torneo zonadTorneoId. Riesgo de privilegios excesivos. Solo documentación ZD-038 y management/status. Sin cambios remotos ni pruebas de sesión. Pendientes de decisión el alcance del primer administrador y el acceso por correo.

## ZD-039 · Administración de usuarios local

Codex GPT-6 raíz, ejecución directa. Solicitud y alcance local de acceso con usuario y clave, altas, edición, perfiles y desactivación. Archivos frontend/admin/{Admin.tsx,Users.tsx,README.md}, frontend/dev/{users,stack,check-users}.mjs, frontend/vite.config.mjs y gestión ZD-039. Perfiles en Firestore emulado y claves en Auth emulado mediante Vite. JAR existente sin cambios. TypeScript y pruebas HTTP locales con node frontend/dev/check-users.mjs, portal y API pública HTTP 200. Servicios 5187, 18080, 18081 y 19099 en loopback. Datos efímeros. Falta aceptación visual del usuario. Sin despliegue ni cambios en staging.
