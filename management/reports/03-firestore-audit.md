# Auditoría de Firestore

15 de diciembre de 2026 · Revisión estática del código inicial. Las pruebas ejecutadas y el alcance del emulador se registran en [06](06-build-and-test-audit.md). Ningún dato de este informe proviene de producción.

## Qué existe

Hay un cliente real de Google Cloud Firestore y llamadas al SDK. `config/FirestoreConfig.firestore` construye `FirestoreOptions` con `GCLOUD_PROJECT` (predeterminado `demo-zonad`). Con host explícito utiliza el emulador, en su ausencia busca credenciales predeterminadas incluso en local o test. Firebase Admin inicializa FirebaseApp por separado en `config/FirebaseConfig` solo con prod. El repositorio inyecta el cliente Cloud directamente. La autenticación simulada no garantiza aislamiento de datos.

El diseño y `docs/02-modelo-firestore.md` enumeran 17 colecciones. **16 nombres coinciden con rutas admisibles**, de los cuales seis dependen del acceso genérico a cualquier raíz. La restante usa otro nombre. Esto mide compatibilidad de rutas. No hay 17 esquemas validados. `config/LocalSeed` intenta poblar siete tipos al iniciar en local si la variable de entorno del host existe. No verifica que sea un destino local ni que los documentos estén vacíos.

En la tabla, R corresponde a la raíz en `AdminCatalogController`, T a `torneos/{t}` en `AdminDivisionController.isCollection` y D a `torneos/{t}/divisiones/{d}` en `AdminDivisionResourceController.allowed`. Las clases están en `src/main/java/mx/zonad/deportes`.

| Nº | Ruta | Semilla | Evidencia y brecha |
|---|---|---|---|
| 1 | R/deportes | Sí | Dos deportes y tipos de anotación. No exige reglas ni descripción al crear. |
| 2 | R/categorias | Sí | Siete códigos. No se comprueba su referencia en divisiones. |
| 3 | R/equipos | Sí | Seis equipos. No exige código único ni valida localidad o colores. |
| 4 | R/jugadores | No | Mapas sin separación obligatoria de nombre público y datos privados. |
| 5 | R/sedes | Sí | Campo 3. Sin validación de coordenadas o conflictos. |
| 6 | R/torneos | Sí | Cimientos 2026 sin publicar. Acciones publicar y finalizar sin validar organizador, fechas ni transición. |
| 7 | T/divisiones | Sí | Fútbol mixto con puntaje. No exige edades, corte, desempates o combinación única. |
| 8 | T/administradores | No | CRUD genérico sin consulta para determinar permisos. |
| 9 | T/importaciones | No | ImportacionController guarda resumen por clave, también crea una raíz adicional para cargas globales. |
| 10 | D/grupos | No | Sin integridad con formato, participantes o fase. |
| 11 | D/inscripciones | No | Sin unicidad de equipo, comprobación de grupo o referencias obligatorias. |
| 12 | D/plantillas | No | Sin unicidad por jugador y división ni validación de dorsal, vigencia o edad. |
| 13 | D/partidos | Sí | Tres programados, marcadores ausentes. Referencias a códigos de equipos sin documentos de inscripción en la semilla. |
| 14 | D/anotaciones | No | La acción de captura acepta partidoId del cuerpo con putIfAbsent y no verifica equipo, jugador ni claveOrigen. |
| 15 | D/posiciones | No | Escritura por inscripción con agregado común y posición cero. Sin inscripciones no genera filas. |
| 16 | D/lideres | No | Escritura por jugador con posición cero. No concilia con partidos confirmados. |
| 17 | D/datosPrivados | No | Solo permite `datos-privados` y propaga el nombre literalmente. Falta contrato para fecha de nacimiento y autorización de publicación. |

## Integridad y concurrencia

| Evidencia en repository/FirestoreRepository y consumidores | Consecuencia | Siguiente criterio de aceptación |
|---|---|---|
| create/createAt → writeDocument → set sin precondición | Un alta con igual ID o reinicio de la semilla reemplaza el documento. Con UUID distinto duplica la entidad lógica. | Alta exclusiva, claves únicas de negocio y semilla que preserve ediciones en segundo arranque. |
| findById y list devuelven getData. update lee, combina y reemplaza. softDelete cambia activo. | Sin transacciones ni comprobación de versión, dos editores pierden cambios. La baja no oculta hijos ni impide lecturas directas. | Prueba concurrente con un conflicto explícito y otra que descarte derivados de bajas. |
| id, activo y fechaCreacion por defecto, fechaActualizacion con reloj local, version desde el mapa. batchSet omite estos pasos. | El cliente puede alterar metadatos. Faltan autor e historial. Ni la versión ni la fecha resuelven conflictos. | Controlar campos en servidor, registrar UID y cambios, incluir escrituras agrupadas. |
| batchSet confirma una agrupación con merge. EstadisticaService escribe posiciones y líderes por separado. | Pueden quedar versiones diferentes y filas obsoletas tras correcciones. Repetir la misma ruta conserva campos no sustituidos. | Publicar una versión completa y retirar derivados obsoletos. Probar reintentos y fallo entre agrupaciones. |
| ImportacionController acepta hasta 10 000 filas y genera un solo lote de partidos y un documento de resumen con errores. | No acota bytes, tamaño por documento ni por operación. Reutilizar clave o hash no evita otra ejecución. Claves repetidas en el mapa se pisan. | Medir tamaño serializado, separar errores y lotes, reservar clave y hash con control transaccional y reanudar por segmento. Ver [05](05-bulk-import-audit.md). |

Las operaciones esperan sin plazo explícito mediante get. El manejo conjunto de ExecutionException e InterruptedException marca el hilo como interrumpido incluso ante errores de servicio. Faltan clasificación de fallos y pruebas de recuperación. Las rutas anidadas se construyen sin comprobar existencia de padres.

## Lecturas públicas y escalabilidad

- `PublicController.divisionCollection` permite leer posiciones y líderes almacenados directamente. Esta ruta evita releer partidos, pero no ordena por clasificación. El recálculo es explícito, no se dispara al corregir o cancelar. Véase [10](10-sports-rules-audit.md).
- `PublicController.resumen` recupera hasta 500 inscripciones, 500 partidos y 500 posiciones solo para contar. Con colecciones llenas son hasta **1 500 documentos por solicitud** y 150 000 para cien solicitudes iguales sin caché. Son volúmenes teóricos, sin estimación monetaria. Cuenta también bajas y trunca resultados. Materializar contadores por versión.
- `list` restringe cada página a 1–500 (100 predeterminado). Los controladores pasan cursor y estado nulos. El cursor interno requiere leer un documento por ruta, sin validar ámbito, y si no existe se reinicia. No se devuelve cursor siguiente. Filtrar activos o publicados después del límite pierde registros. El recálculo también omite entradas posteriores a 500 por colección. Probar 501 documentos, bajas intercaladas y recorridos sin repeticiones. `queryCollectionGroup` no tiene límite y no se encontró un consumidor.
- `firestore.indexes.json` define partidos por activo y fecha, líderes por activo y puntos, posiciones por grupo y puntos. Las consultas actuales no usan estas combinaciones ni orden explícito. El filtro genérico por estado no distingue estadoPartido y estadoTorneo. `firebase.json` declara puertos de emuladores sin enlazar índices o reglas. Revisar consultas filtradas y paginadas antes de fijar índices.

**Prioridad inmediata**. Aislar los perfiles locales, controlar acceso y fijar contratos de datos antes de importar información personal. Ver [04](04-security-audit.md). Verificar en un proyecto demo desechable el ciclo alta, lectura, edición, baja y nueva lectura, incluida la inspección de documentos independientes del JSON devuelto por el controlador.

