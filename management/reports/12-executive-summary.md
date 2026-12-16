# Dictamen de adopción
Auditoría ZD-000 · 15 diciembre 2026. Backend ejecutable localmente. Liberación bloqueada. De 22 actividades originales, 1 COMPLETADO_VALIDADO, 9 PARCIAL, 10 REQUIERE_CORRECCION, 1 IMPLEMENTADO_SIN_VALIDAR y 1 BLOQUEADO. La aceptación exige cumplir el requisito completo con evidencia reproducible, incluidos permisos, reglas, persistencia y casos negativos aplicables. Solo la inicialización se acredita con build, arranque y respuesta HTTP. Una tarea no equivale a una fracción del producto. No se estima porcentaje funcional.

## Qué se verificó
1. Copilot dejó un monolito Spring Boot, seis controladores, CRUD genérico, persistencia SDK, autenticación condicionada al perfil, importación y un motor Strategy parcial. Hay documentación, Dockerfile, OpenAPI y ejemplos Postman.
2. El JAR arranca y persiste en Firestore Emulator. No hubo despliegue.
3. Spring MVC y OpenAPI coinciden en 39 pares de método y ruta, 30 administrativos y 9 públicos. Dos PATCH adicionales se ignoran.
4. Seis operaciones del catálogo deportes funcionaron en el recorrido local. Cero rutas acreditan todos los criterios funcionales y de seguridad.
5. 33 presentan brechas específicas (16 parciales, 16 defectuosas y una simulada). Seis quedan sin validar integralmente. El grupo de seis operaciones ejercitadas en la prueba local mide otro concepto.
6. Hay 16 rutas compatibles por nombre y una divergencia datos-privados frente a datosPrivados. No hay 17 esquemas validados.
7. Se confirmó alta, lectura, lista, PUT, PATCH, baja lógica y relecturas del documento en el emulador.
8. Firebase verifica tokens en el código de producción. No se demostró con Auth Emulator. Faltan controles de rol y torneo. En test se aceptó administración sin token.
9. Los lotes pueden informar éxito sin escritura y aceptar la misma clave con otro contenido. No se acredita idempotencia.
10. Coyuca C da siete puntos inicialmente pero también los recibe un equipo sin jugar. Una corrección da seis en vez de nueve. En básquetbol la fórmula da 20 puntos y 7 canastas, con clasificación incorrecta. Se conservan anotaciones canceladas.
11. De 2 a 10 pruebas superadas. Líneas 9.0% a 35.6%, ramas 9.0% a 36.1%. Algunas pruebas caracterizan defectos.
12. El Wrapper falla en Scriptblock.Create por ConstrainedLanguage. Maven 3.9.16 y Java 21.0.5 compilan limpio sin tocar políticas. Los 16 diagnósticos del editor no se han confirmado.
13. Bloquean la liberación los perfiles inseguros, acceso entre torneos, privacidad y tablas incorrectas.
14. CAE tiene 14 perfiles locales y orquestación por sesión. El inventario 07 enumera los 14.
15. Se adaptaron architect, backend, devops, docs_api, docs_react, excel_vba, frontend, migration, qa, security y ux_ui. Se añadieron firestore y sports_rules.
16. Se ejecutaron cuatro subagentes reales por tarea, backend, firestore, sports_rules y qa. Carga nativa individual pendiente.
17. El orquestador repartió, integró y contrastó los resultados. La CLI reconoce multi_agent_v2 activo.
18. Gemini CLI presente. Se conservó el protocolo, sin conectar el ejecutor externo por falta de aislamiento y autorización de envío.
19. El criterio de avance y los 22 dictámenes constan en [11](11-gap-analysis.md).
20. Empezar por ZD-023 y 026 en paralelo, después aislar permisos y datos. Cerrar con regresión integral.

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

## Comparativa de requisitos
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
