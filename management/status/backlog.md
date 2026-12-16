# Backlog

## Fase 2 integrada (15 diciembre 2026)
ZD-023 a ZD-032 con cambios integrados. Aceptacion por evidencia en 14. ZD-033 bloqueado por Docker sin motor. ZD-034 completado. ZD-035 sin exportacion IDE.

## Antecedentes del control 13 y anteriores


## Correcciones pendientes · 15 diciembre 2026
Estado inicial PENDIENTE para ZD-023 a 035. P implica inspección puntual, M un flujo acotado, G cambios en varios componentes con regresión. Son estimaciones de alcance. Iniciar 023 y 026 en paralelo, después 024, 025 y 027. Cada criterio es una prueba pendiente. Evidencias en informes 02–06 y 10.

|Prioridad|ID y hallazgo|Responsable|Depende de|Criterio de cierre y prueba|Esfuerzo|
|---|---|---|---|---|---|
|CRITICA|ZD-023 Perfil local privilegiado y posible ADC|devops|—|Arranque local falla sin loopback y demo. Prod rechaza simulación|M|
|CRITICA|ZD-024 Falta autorización por torneo|security|023|Auth Emulator y matriz de cinco roles con denegación cruzada y colecciones permitidas|G|
|CRITICA|ZD-025 Datos públicos y menores|backend|023|DTO público mínimo, sin hijos de borrador ni campos privados en ninguna lectura|G|
|CRITICA|ZD-026 Tabla idéntica y rankings inválidos|sports_rules|—|Cimientos y básquetbol correctos para todos, desempates y exclusiones, probar corrección y cancelación|G|
|ALTA|ZD-027 Sobrescrituras y recálculo parcial|firestore|023|Control de versión, paginar más de 500 y publicar reconstrucción sin huérfanos|G|
|ALTA|ZD-028 Importaciones inconsistentes|backend|024,027,029|Cuatro modos por fila, hash de lote, reintento y conciliación de escrituras|G|
|ALTA|ZD-029 Reglas dispersas|backend|024|Compartir esquemas, validar edad, duplicados, agenda, anotaciones y marcador|G|
|ALTA|ZD-030 Dos PATCH ignorados|backend|024|Ambos registrados y autorizados con prueba de lectura posterior|M|
|ALTA|ZD-031 Regresión integral|qa|025–030|Convertir caracterizaciones en aceptación, probar Auth, Firestore y ambos deportes|G|
|MEDIA|ZD-032 Contratos incompletos|docs_api|030|Postman y OpenAPI reproducen rutas y errores con traza, web y Excel revisados|M|
|MEDIA|ZD-033 Arranque e imagen|devops|023|Maven directo documentado, smoke local de contenedor sin producción|M|
|MEDIA|ZD-034 Perfiles nativos|architect|—|Resolver cada nombre en nueva sesión y documentar prueba de lectura por perfil|M|
|BAJA|ZD-035 Diagnósticos del IDE|devops|—|Comparar lista disponible de VS Code con build y clasificar avisos|P|

## Actividades originales
|Requerimiento original|Implementación actual|Estado|Evidencia|Acción recomendada|Agente responsable|Depende de ZD|
|---|---|---|---|---|---|---|
|ZD-001 Inicialización Spring Boot|Java 21 y Boot 3.5.7 arrancan|COMPLETADO_VALIDADO|pom.xml, 06 build y HTTP|Conservar smoke test|devops|—|
|ZD-002 Arquitectura y configuración|Map y controllers acoplados|PARCIAL|AdminCatalogController y 01, CRUD local|Separar comandos y proyecciones|architect|001|
|ZD-003 Firestore y emulador|CRUD deportes real, cobertura parcial|PARCIAL|FirestoreConfig y 06 E2E|Probar 17 rutas y fallos|firestore|002|
|ZD-004 Excepciones y respuestas estándar|Sobre común, error genérico y traza n/a|PARCIAL|GlobalExceptionHandler y 01|Probar 400,404,409 y correlación|backend|002|
|ZD-005 Seguridad y autenticación|Token en prod, faltan permisos|REQUIERE_CORRECCION|FirebaseTokenFilter, SecurityConfig y 04|Denegar rol o torneo ajeno|security|003|
|ZD-006 Catálogos generales|CRUD libre sin esquema|PARCIAL|AdminCatalogController y 06 E2E|Restringir recursos y validar campos|backend|004,005|
|ZD-007 Administración de torneos|CRUD sin flujo de publicación completo|PARCIAL|PublicController y 02|Probar borrador a publicado|backend|006|
|ZD-008 Divisiones y grupos|CRUD anidado, dos PATCH ausentes|REQUIERE_CORRECCION|AdminDivisionController y RestAuditTest|Cubrir verbos, ramas y edades|backend|007|
|ZD-009 Equipos e inscripciones|Sin unicidad transaccional|PARCIAL|AdminDivisionResourceController y 03|Probar inscripción concurrente|firestore|008|
|ZD-010 Jugadores y plantillas|Sin garantía de edad o pertenencia|REQUIERE_CORRECCION|AdminDivisionResourceController y 04|Verificar corte, privacidad y duplicado|security|009|
|ZD-011 Sedes y rol de juegos|Partidos sin control integral de agenda|PARCIAL|LocalSeed y 02|Probar solapes y reprogramación|backend|009|
|ZD-012 Resultados y anotaciones|Sin conciliación ni recálculo fiable|REQUIERE_CORRECCION|AdminDivisionResourceController y 10|Probar detalle completo y corrección|backend|010,011|
|ZD-013 Estadísticas de fútbol|Agrega siempre como local|REQUIERE_CORRECCION|FutbolStrategy y Cimientos2026Test|Validar ambos lados y fases|sports_rules|012|
|ZD-014 Estadísticas de básquetbol|Totales individuales, tabla errónea|REQUIERE_CORRECCION|BasquetbolStrategy y Cimientos2026Test|Validar dos líderes y victorias|sports_rules|012|
|ZD-015 Posiciones y rankings|Agregado repetido y rango cero|REQUIERE_CORRECCION|EstadisticaService y 10|Ordenar y retirar filas obsoletas|sports_rules|013,014|
|ZD-016 Servicios públicos|9 rutas sin aislamiento completo|REQUIERE_CORRECCION|PublicController y 04|Probar hijos de torneo oculto|security|005,015|
|ZD-017 Carga masiva|Éxitos sin escritura e idempotencia insuficiente|REQUIERE_CORRECCION|ImportacionController y RestAuditTest|Repetir lote y verificar documentos|excel_vba|006,012|
|ZD-018 Swagger y Postman|OpenAPI 39 y colección de 5 ejemplos|PARCIAL|OpenApiConfig y 06 HTTP|Automatizar contrato de todas las rutas|docs_api|016,017|
|ZD-019 Pruebas unitarias e integración|10 casos y CRUD aislado|PARCIAL|Surefire y 06|Añadir Auth y negativos E2E|qa|003,005|
|ZD-020 Docker y preparación para Cloud Run|Imagen definida sin validación|IMPLEMENTADO_SIN_VALIDAR|Dockerfile y 01|Verificar arranque aislado de imagen|devops|019|
|ZD-021 Seguridad y optimización|Lecturas acotadas sin continuidad y perfiles inseguros|REQUIERE_CORRECCION|FirestoreRepository y 03/04|Medir lecturas y aislamiento|security|005,016|
|ZD-022 Validación integral|Solo recorridos parciales|BLOQUEADO|06 y 10|Pasar matriz de ambos deportes con Auth|qa|015–021|

## Antecedentes de Copilot · registro histórico sustituido

- Completar validaciones específicas de divisiones, inscripciones y plantillas.
- Integrar transacciones Firestore por documento y detección de versiones concurrentes.
- Completar tests de integración con Emulator.
- Completar colección Postman y OpenAPI exportada.
- Completar integración y arranque end-to-end contra Firebase Emulator.

## Resultado del control integrado · prevalece sobre la línea base
- ZD-023, 024, 025, 026, 027 y 030 con criterios del backlog verificados dentro del alcance de 14. ZD-034 verificado en 09. La matriz Auth utiliza emulador y las pruebas de rankings completos usan dobles.
- ZD-028, 029 y 031 parciales. Pendientes concurrencia entre documentos, agenda entre divisiones, interrupción y reanudación de importaciones, lotes extremos y rankings individuales con emulador.
- ZD-032 parcial. Coinciden 41 operaciones. Falta ejecución completa de ejemplos y contraste de consumidores.
- ZD-033 parcial con smoke bloqueado por motor Docker no disponible. ZD-035 bloqueado por diagnósticos de VS Code no disponibles.

## Control 15 · prevalece sobre controles anteriores

- ZD-028 validado para los cuatro modos y reanudación tras corte real de API. VALIDAR probado hasta 10 000 filas con duplicados. Sin prueba de rendimiento a 10 000 altas únicas.
- ZD-029 y 031 validados para los escenarios pendientes de concurrencia, sedes, reactivación y rankings. Revisiones independientes y 46 pruebas correctas. Ver límites de 15.
- ZD-032 verificado con 41 solicitudes HTTP y contratos web y Excel. Sin ejecutar consumidores completos.
- ZD-033 bloqueado por motor Docker y ZD-035 por lista IDE no disponible. Conservar ZD-034 cerrado.

## ZD-036 · Estructura del monorepositorio
COMPLETADO_VALIDADO. Evidencias en [informe](../reports/project-structure-migration.md). Usar services/ para todos los pendientes de backend. Mantener ZD-033 pendiente de motor Docker y ZD-035 de exportación de avisos del IDE. El resto del control 15 mantiene su estado.

## ZD-037 · 2026-12-16 · Parcial

Raíz Codex GPT-6 a cargo de integración y builds. Staging exclusivo en zonad-deportes. Firestore (default) en us-central1 con freeTier confirmado y 762 documentos verificados. React compilado y 56 pruebas correctas. Pendiente despliegue y aceptación HTTP. Cuatro proyectos activos comparten facturación sin saldo gratuito comprobado para Cloud Run y Artifact Registry. No repetir la carga. Retomar con [informe ZD-037](../reports/ZD-037.md).

## ZD-037 · 2026-12-16 · Despliegue staging verificado

El usuario autorizó posibles cargos por exceso de cuota compartida y especificó --max-instances 1. Codex GPT-6 raíz completó la publicación con gcloud y Firebase CLI. Cloud Run zonad-deportes-services-00001-gl6, us-central1, perfil staging, mínimo cero y máximo uno a nivel de servicio y revisión. Hosting https://zonad-deportes.web.app y /admin/. La verificación con node services/scripts/verify-staging.mjs confirmó HTML y recursos, 401 sin token, 26 divisiones y 386 partidos. No se probó una sesión autenticada ni se crearon usuarios. No repetir la carga. Ver management/reports/ZD-037.md.

## ZD-038 · 2026-12-16 · Consulta de acceso administrativo

Codex GPT-6 raíz, revisión directa y estática de ZD-037. Se explicó la diferencia entre contraseña, ID token y permisos. Ver frontend/admin/Admin.tsx (sessionFor), FirestoreConfig.isolated y FirebaseTokenFilter.authenticateClaims. Staging requiere zonadRole y para roles por torneo zonadTorneoId. Riesgo de privilegios excesivos. Solo documentación ZD-038 y management/status. Sin cambios remotos ni pruebas de sesión. Pendientes de decisión el alcance del primer administrador y el acceso por correo.

## ZD-039 · Administración de usuarios local

Codex GPT-6 raíz, ejecución directa. Solicitud y alcance local de acceso con usuario y clave, altas, edición, perfiles y desactivación. Archivos frontend/admin/{Admin.tsx,Users.tsx,README.md}, frontend/dev/{users,stack,check-users}.mjs, frontend/vite.config.mjs y gestión ZD-039. Perfiles en Firestore emulado y claves en Auth emulado mediante Vite. JAR existente sin cambios. TypeScript y pruebas HTTP locales con node frontend/dev/check-users.mjs, portal y API pública HTTP 200. Servicios 5187, 18080, 18081 y 19099 en loopback. Datos efímeros. Falta aceptación visual del usuario. Sin despliegue ni cambios en staging.
