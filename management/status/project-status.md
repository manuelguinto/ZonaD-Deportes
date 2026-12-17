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

## ZD-040 · Vista guiada de administración local

Codex GPT-6 raíz, ejecución directa. Alcance de altas y asociaciones por nombre, gestión de torneos, programación y resultados sin pedir claves internas. Archivos frontend/admin/{Admin.tsx,Guide.tsx,guide.css,README.md}, frontend/dev/users.mjs y gestión ZD-040. Se reutiliza la división para asociar torneo, deporte y categoría con la API existente. ZD-039 activo. TypeScript y Vite correctos. Pruebas en Edge sobre emuladores con fútbol y básquetbol, alta, edición, baja, edad, equipos, dorsal, calendario, marcador 1–0 y anotación comprobados por API. Resultados a 375 px sin desborde horizontal. Capturista con 8 equipos y 2 sedes vinculadas. Reproducción local en management/local-backup/zd040.cjs con los servicios de ZD-039 activos. Riesgo de altas parciales por operaciones REST separadas. Pendientes aceptación del usuario y estrategia de voleibol en el motor. Sin despliegue ni cambios Java.

## ZD-041 · Avisos y despliegue React en staging

Codex GPT-6 raíz, ejecución directa. Retirar Avanzado y publicar avisos de torneo para todos o un deporte. Rutas frontend/admin/{Admin,Guide,Notices}.tsx, README administrativo, frontend/public/{News,main}.tsx, frontend/notices.ts, dist y gestión ZD-041. El API existente autoriza SUPER_ADMIN y ADMIN_TORNEO del torneo. React filtra por etiqueta del título antes de paginar. Es segmentación visual, los avisos son públicos. Edge local verificó publicación y visibilidad al cambiar deporte. Revisión automática rechazó repetir login por riesgo de salida de datos ficticios. Verificación pública aislada correcta. npm.cmd --prefix frontend run build y firebase.cmd deploy --only hosting --project zonad-deportes correctos, 29 archivos. node services/scripts/verify-staging.mjs confirmó ambos portales, 401, 26 divisiones y 386 partidos. Hash del JAR coincide con ZD-037, sin despliegue de servicios. Pendiente validar ingreso real con correo, clave y permisos en staging. Sin cambios de cuentas ni permisos. Usuarios solo local.

## ZD-042 · Contador del portal público local

Codex GPT-6 raíz, ejecución directa. Número por navegador y visita por sesión de pestaña. frontend/public/{main.tsx,Visits.tsx,portal.css}, frontend/dev/visits.mjs, frontend/vite.config.mjs, gestión ZD-042 y management/local-backup/visitas.sqlite. Node 22 con SQLite experimental y claves aleatorias resumidas. TypeScript correcto. Edge local con management/local-backup/zd042.cjs conservó 3/3 al recargar y cambiar deporte, 3/4 en otra pestaña y 4/5 en perfil nuevo. Incluye pruebas. No identifica personas. Sin despliegue. Pendiente aceptación local.

## ZD-043 · Contador publicado en staging

Codex GPT-6 raíz, ejecución directa. Despliegue React y servicio de visitas compartido. Archivos frontend/public/{main,Visits}.tsx, services/src/main/java/mx/zonad/deportes/publico/VisitsController.java, RestAuditTest.java, dist, gestión y respaldos ZD-043. POST /api/v1/public/visitas usa claves aleatorias resumidas y transacción en zonad/deportes/visitasPortal, máximo 20 solicitudes por segundo por instancia. No identifica personas. Posibles costes de Firestore y construcción. JAR local bloqueado, clean verify offline en copia de src y pom en management/local-backup/ZD-043-services con demo y emulador loopback. 56 pruebas sin fallos. zd043-test.mjs validó inválidos, concurrencia y nueva sesión en emulador. npm build correcto. Cloud Build 89506b29-dd53-4394-b650-e78d579dde56, Cloud Run zonad-deportes-services-00002-xrr us-central1 al 100 %, máximo uno. Hosting desplegado 29 archivos. zd043-http.mjs registró una visita sintética en dos solicitudes 200 idénticas. verify-staging.mjs pasó con 386 partidos y 401 sin token. Bundle remoto idéntico. No se migraron datos locales. La API local ya iniciada conserva su JAR anterior.

## ZD-044 · Botones de deporte en el portal local

Codex GPT-6 raíz, ejecución directa local sobre ZD-043. Sustituir el desplegable por botones visibles de fútbol y básquetbol con estado aria-pressed. frontend/public/main.tsx, frontend/public/portal.css, gestión ZD-044 y prueba management/local-backup/zd044.cjs. TypeScript correcto. Edge en 127.0.0.1:5187 confirmó cambio de categorías en ambos sentidos y botones contiguos sin desborde a 320, 375, 610, 681, 801, 901, 991 y 1280 px. Solo aparecen deportes disponibles. Sin cambios de servicios ni nube.

## ZD-045 · Botones de deporte publicados en staging

Codex GPT-6 raíz, ejecución directa. Publicar React de ZD-044 con frontend/dist, frontend/firebase.json, prueba management/local-backup/zd045.cjs y gestión ZD-045. npm.cmd --prefix frontend run build y firebase.cmd deploy --only hosting --project zonad-deportes correctos, 29 archivos. Edge en https://zonad-deportes.web.app confirmó botones juntos entre 320 y 1280 px en ocho anchos y categorías de ambos deportes. Solo GET para evitar sumar visitas. node services/scripts/verify-staging.mjs confirmó ambos portales, 401 sin credenciales y 386 partidos. Sin cambios en Cloud Run.

## ZD-046 · Plantilla XLSM y exportación CSV

Codex GPT-6 raíz, ejecución directa con artifact-tool y Excel 16 para VBA. excel/ZonaD-Cimientos-2026.xlsm, management/local-backup/ZD-046 y gestión. Calendario de frontend/dev/municipales.mjs con 386 partidos, 26 divisiones, 226 inscripciones y 41 equipos. Resultados, Anotadores, Programación y Listas. Los cuatro botones exportan UTF-8. Excel abrió el XLSM en lectura y ejecutó GuardarCSV con 0-0, acentos y comillas, fecha y hora, 226 filas de catálogo y 386 resultados sintéticos. Rechazó una captura parcial. Sin cambios de seguridad ni despliegue. CSV por nombres, fecha y hora para futuro importador. Los filtros no limitan la exportación.

## ZD-047 · Calendario como origen del XLSM

Codex GPT-6 raíz, ejecución directa. excel/ZonaD-Cimientos-2026-v2.xlsm, management/local-backup/ZD-047 y gestión. Se preservó ZD-046. Programación con 386 partidos, fechas y horas de Excel. Traer partidos sincroniza activos por encuentro y conserva capturas. Otro anotador agrega una fila. Se omiten filas de anotadores sin datos. Excel 16 y verify.mjs --final verificaron datos, validaciones, cambio de hora y orden, 0-1, dos anotadores, 386 partidos exportados y bloqueo ante baja con captura o texto en fecha. Si el cruce se repite, conservar fecha y hora para evitar ambigüedad. CSV en texto ISO. Sin nube.

## ZD-048 · Carga masiva de resultados y anotadores

Codex GPT-6 raíz, ejecución directa local. Lectura acotada del patrón de CAE-2.0, sin modificaciones. Portal guiado con validación por archivo y confirmación, índices en memoria, transacciones de hasta 400 escrituras, corrección y reintentos por coincidencia. Altas de jugadores opcionales para administrador general sin restricciones de edad. Archivos frontend/admin/{Guide,BulkImport}.tsx, frontend/vite.config.mjs, services/pom.xml, importacion/Sports*.java, repository/FirestoreRepository.java, SportsCsvTest.java, services/scripts/verify-sports-csv.mjs, services/docs/openapi.json, docs/07-carga-masiva-excel.md, gestión y respaldos ZD-048. Riesgo de aplicación parcial si se interrumpe entre bloques. Revalidar y recalcular si corresponde. Ejecución aislada de clean verify offline con copia de services/src y pom (JAR original ocupado) en management/local-backup/ZD-048/services, 61 pruebas correctas y JaCoCo. TypeScript y Vite correctos. Edge validó CSV de ZD-046 en 5187. API local 18084 con emuladores 18081 y 19099, Vite con ZONAD_LOCAL_API_PORT=18084. Tras reiniciar con el stack normal recompilar el JAR actualizado en services/target. Sin despliegue.

## ZD-049 · 2026-12-16 · Exportación de resultados XLSM

Codex GPT-6 raíz, ejecución directa local con Excel VBA. Alcance y archivos permitidos en excel/ZonaD-Cimientos-2026-v3.xlsm, management/local-backup/ZD-049 y seguimiento management. V2 intacta. Aceptación comprobada con test.vbs y verify.mjs --final en esa carpeta. Datos idénticos, CSV mixto con fútbol 0–0 y básquetbol 2–1, 199 empates y un parcial omitidos. Riesgo de importar empates de básquetbol mitigado mediante CSV separado de revisión opcional. Con las capturas actuales hay 201 empates y cero finales. Prueba directa de GuardarCSV en Excel sin interacción con diálogo. Sin cambios en servicios ni nube.

## ZD-049 · Actualización definitiva de empates

Por petición del usuario se sustituye el criterio anterior. Usar excel/ZonaD-Cimientos-2026-v4.xlsm. Exportación normal de 201 empates comprobada con test4.vbs en Excel, datos idénticos con verify.mjs. Se omiten marcadores incompletos. Cambios locales en Guide.tsx, LocalSeed, DomainRules, SportsPlan, DeporteStrategy, EstadisticaService y Cimientos2026Test. Básquetbol admite empates incluso con el indicador histórico en falso, sin modificar puntos. TypeScript correcto y clean verify aislado con 62 pruebas correctas. Sin reinicio de API, importación real ni despliegue.

## ZD-050 · Validación de empates en React local

Codex GPT-6 raíz, ejecución directa. Sustitución de la API local de ZD-048 en 18084 por el JAR verificado de ZD-049 con perfil test y emuladores existentes. Alcance management/local-backup/ZD-050 y seguimiento management. Edge en 127.0.0.1:5187/admin/ mediante node management/local-backup/ZD-050/ui.cjs mostró Importar 201 filas para el CSV final de ZD-049. Sin confirmar importación ni desplegar. Riesgo de volver a la versión anterior si se usa un JAR antiguo al reiniciar.

## ZD-051 · Validación de fútbol local

Codex GPT-6 raíz, ejecución directa. Fila 2 Pony Zumpango contra Lomas con marcador 1–0 y anotaciones por 2–0. Sin decidir resultado ni modificar registros. Original de 45 filas intacto. Copia excel/Resultados_Futbol_30.csv excluye ese partido y 14 de básquetbol. Validación local en React con management/local-backup/ZD-051/ui.cjs y filter.py, 30 filas de siete categorías sin errores ni correcciones. Falta confirmar el marcador real. Sin importación ni despliegue.

## ZD-052 · Advertencias de anotadores en resultados

Codex GPT-6 raíz local. Opción 2 en SportsPlan y SportsCsvController, frontend/admin/BulkImport.tsx, OpenAPI, docs/07 y verify-sports-csv.mjs. Se conserva el detalle, marcado incompleto en discrepancia. Riesgo de estadísticas individuales distintas hasta corregir anotadores. Verificación de 62 pruebas Java, TypeScript, emulador aislado 18085/18086 con aplicación, reintento y corrección, CSV OK. API local actualizada 18084 con JAR de management/local-backup/ZD-052. Validación Edge ui.cjs en 5187 sobre original de 45 filas, 1 aviso y 39 cambios posibles incluidos 8 reemplazos. Sin aplicación del archivo del usuario ni despliegue.

## ZD-053 · Tabla general por puntos y avisos con formato

Codex GPT-6 raíz local, React. frontend/public/{api.ts,main.tsx,standings.ts,News.tsx}, frontend/admin/{Notices,NoticeEditor}.tsx, frontend/{NoticeBody.tsx,noticeBody.css}. Tabla general consecutiva por puntos y desempate de división. Avisos en mensaje de hasta 2000 caracteres con formato, reconstrucción de etiquetas admitidas y enlaces HTTP(S), texto anterior preservado. Riesgo de ver etiquetas en clientes antiguos. TypeScript y Vite correctos. Edge local con management/local-backup/ZD-053/ui.cjs verificó 13 posiciones Femenil, 4 del grupo A, negrita, código HTML, exclusión de script y enlace no permitido, vista pública con respuestas simuladas. Sin publicación real ni nube.

## ZD-054 · Avisos enriquecidos, aceptación local

Raíz Codex GPT-6, Token Optimizer 1.3.0, frontend, seguridad, arquitectura y QA. Editor HTML y visual, ocho plantillas, vistas, edición y carga de imágenes locales con jsoup y DOMPurify. Conserva el contrato de mensaje y destinatarios. 70 pruebas Maven y 22 comprobaciones de navegador, TypeScript, Vite y flujo real de imágenes y edición en emulador aprobados. Muestra Gran inauguración - Cimientos 2026 visible en 5187 con API local 18084 desde management/local-backup/ZD-054/local.jar. Sin producción. Pendiente futuro de almacenamiento privado y limpieza distribuida si se autoriza Cloud. Ver management/reports/ZD-054.md, ZD-054-qa.md y docs/avisos.md.
