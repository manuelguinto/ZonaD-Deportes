# Auditoría de seguridad

15 de diciembre de 2026 · Inspección estática de src/main/java/mx/zonad/deportes, perfiles de src/main/resources, Dockerfile, scripts y archivos Firebase. El informe [06](06-build-and-test-audit.md) recoge pruebas ejecutadas. No se consultaron identidades ni recursos productivos.

**Dictamen. Bloquear la publicación.** La aplicación dispone de código para verificar identidad en prod. Falta autorización por operación y torneo. La afirmación de docs/06-seguridad.md sobre validación de roles no describe el comportamiento efectivo.

## Identidad y autorización

| Prioridad | Evidencia | Resultado |
|---|---|---|
| CRITICA | application.yml elige local por defecto. application-local.yml y application-test.yml activan zonad.security.emulator. FirebaseTokenFilter.doFilterInternal asigna local-admin y usa X-Test-Role o SUPER_ADMIN. | En esos perfiles se acepta administración sin token. No consulta Auth Emulator. Dockerfile no fija el perfil. FirestoreConfig decide el destino de manera independiente y admite credenciales predeterminadas sin host local. |
| CRITICA | SecurityConfig exige authenticated() en /api/v1/admin/**. EnableMethodSecurity está presente sin comprobaciones de roles en métodos. Administradores solo figura como colección permitida. | No hay separación entre torneos. Por inspección, para un administrador de A, actualizar B pasa el mismo control de identidad que actualizar A. AdminCatalogController.update concatena colección e ID y llama al repositorio sin consultar UID o membresía. El mismo defecto afecta importaciones y estadísticas. |
| ALTA | FirebaseConfig.initialize en prod usa credenciales predeterminadas. FirebaseTokenFilter exige Bearer y llama verifyIdToken, extrae UID, role y super_admin. | prod desactiva la simulación por archivo. Sin Bearer o ante FirebaseAuthException devuelve 401. No se solicita comprobación explícita de revocación. No hay bloqueo de arranque ante una sobrescritura que active la simulación. La verificación real con credenciales válidas sigue sin certificarse en esta revisión. |

| Identidad prevista | Control efectivo en rutas administrativas |
|---|---|
| SUPER_ADMIN | Se reconoce el indicador super_admin o el rol. No se reserva ninguna operación exclusivamente para esta autoridad. |
| ADMIN_TORNEO | Sin ámbito por torneo ni verificación de vigencia. |
| CAPTURISTA | Sin restricción a captura. |
| CONSULTA_ADMIN | Sin restricción a lectura. |
| PUBLICO | El anónimo sin token en prod recibe 401 en administración. Con token válido, incluso sin rol, cumple authenticated(). |

## Privacidad y superficie pública

- **CRITICA**. PublicController.torneos comprueba activo mediante published y exige publicado. torneo solo comprueba publicado. divisiones, division, divisionCollection, partido y resumen omiten la publicación del padre. Los detalles no filtran bajas. published acepta activo ausente. La semilla Cimientos 2026 sin publicar permite preparar una prueba de regresión con datos ficticios.
- **CRITICA**. La lista pública de colecciones excluye datos privados explícitos, pero devuelve mapas completos de plantillas, anotaciones, partidos y líderes sin revisar consentimiento. Las escrituras genéricas admiten campos extra. Existe riesgo de divulgación de información de menores. No se observó una filtración real. Limitar campos mediante DTO públicos y resolver nombre autorizado en servidor. Restringir la lectura de datos privados también entre administradores.
- **ALTA**. AdminCatalogController no delimita colecciones raíz. Rutas y claves de documentos aceptan valores del cuerpo sin validar segmento. Los mapas permiten modificar publicación, autoría o versión. Aplicar listas permitidas, DTO de escritura y comprobación de pertenencia antes de tocar datos. Las reglas de firestore.rules deniegan acceso directo, pero la API no implementa en ellas su autorización. firebase.json no enlaza ese archivo. No se verificó su aplicación en ningún ambiente.
- **MEDIA**. SecurityConfig configura sesiones sin estado, CSRF deshabilitado, Basic adicional, CORS por ALLOWED_ORIGINS separado por comas (localhost:3000 por defecto), métodos explícitos, todas las cabeceras de entrada y X-Trace-Id expuesto. El filtro Firebase no exceptúa OPTIONS administrativo. Comprobar el orden de filtros y preflight con orígenes admitidos y rechazados. Limitar cabeceras y retirar Basic si no existe un consumidor.
- **MEDIA**. El filtro omite Actuator y la regla residual permite acceso. Se exponen health sin detalles e info. Swagger UI y /v3/api-docs son públicos cuando están habilitados. application-prod.yml desactiva ambos. Restringir la regla residual, probar que info quede protegido y la documentación desactivada en un perfil de prueba equivalente.
- **MEDIA**. TraceIdFilter refleja un identificador del cliente sin validar formato. ImportacionController registra un usuario fijo. GlobalExceptionHandler oculta detalles internos, pero el 401 del filtro carece del contrato JSON. Registrar actor verificado, recurso, torneo y decisión sin incluir tokens ni datos personales.

## Secretos y condiciones de cierre

La búsqueda local de indicadores de claves privadas, claves API de Google, tokens JWT, secretos OAuth y tokens GitHub en archivos del proyecto no produjo coincidencias. Se excluyeron .git, target y el respaldo. El entorno Postman tiene el token vacío y .env.example solo contiene valores locales. Es una revisión acotada. .gitignore y .dockerignore excluyen .env, sin cobertura general de archivos de cuentas de servicio. Mantener credenciales fuera del árbol.

1. DevOps y security deben hacer fallar el arranque local sin emulador de bucle local y proyecto demo, impedir autenticación simulada fuera de pruebas aisladas y verificar que los perfiles no se mezclen.
2. Security y backend deben separar verificación de identidad y decisión de acceso. Con identidades ficticias y repositorio aislado, exigir 401 ante token ausente o inválido y 403 ante rol insuficiente. Verificar que el administrador autorizado edita A, recibe rechazo al editar B y deja B intacto. Repetir en rutas genéricas, publicación, cargas y recálculo.
3. QA debe comprobar denegación de escrituras para consulta y público autenticado, denegación de lectura de hijos de torneos ocultos o inactivos, ausencia de campos privados y comportamiento de consentimientos con jugadores ficticios. Verificar también CORS, Actuator y documentación. La cabecera de prueba local no demuestra autenticación Firebase.
