# PROYECTO: ZonaD-Deportes
# ACTIVIDAD: Adopción, auditoría y migración multiagente
# RESPONSABLE: Agente Orquestador
# PRIORIDAD: ALTA

Asume el control técnico y la orquestación del proyecto
ZonaD-Deportes.

Este proyecto fue iniciado mediante GitHub Copilot, que
aparentemente ha terminado una primera implementación
del backend y servicios REST.

A partir de este momento, Codex será el encargado de
continuar el desarrollo mediante una arquitectura
multiagente basada en la que actualmente utilizamos
en nuestro proyecto CAE-2.0.

Tienes DOS OBJETIVOS PRINCIPALES:

OBJETIVO 1:
Retomar, comprender, revisar, analizar, auditar y validar
todo lo desarrollado por GitHub Copilot, contrastándolo
contra los requerimientos funcionales y técnicos originales.

OBJETIVO 2:
Migrar y adaptar la arquitectura multiagente existente
en CAE-2.0 hacia ZonaD-Deportes, incluyendo el agente
orquestador, agentes especializados, configuraciones,
metodología de trabajo y mecanismos de seguimiento.

No reconstruyas el proyecto desde cero.

El código existente representa el punto de partida.

============================================================
1. UBICACIÓN DE LOS PROYECTOS
============================================================

PROYECTO DESTINO:

C:\ZONAD\municipales\ZonaD-Deportes

PROYECTO ORIGEN DE AGENTES:

C:\ZONAD\CAE-2.0

Verifica la ubicación real de los proyectos.

Si CAE-2.0 se encuentra en una ruta diferente, localízalo
dentro de C:\ZONAD.

RESTRICCIONES:

- CAE-2.0 será exclusivamente de lectura.
- No modificar ningún archivo del proyecto CAE-2.0.
- No modificar configuraciones globales de Codex.
- No modificar otros proyectos.
- No copiar credenciales.
- No copiar secretos.
- No copiar configuraciones productivas de Firebase.
- No eliminar trabajo existente de GitHub Copilot.
- No realizar git reset --hard.
- No realizar git clean.
- No realizar push.
- No realizar despliegues.
- No crear recursos productivos.
- No acceder a bases de datos productivas.
- No generar costos en Google Cloud.

============================================================
2. ESTADO ACTUAL REPORTADO POR GITHUB COPILOT
============================================================

GitHub Copilot reportó lo siguiente:

- 60 archivos modificados.
- 1,716 líneas agregadas.
- Maven clean verify: BUILD SUCCESS.
- Pruebas ejecutadas: 2.
- Fallos: 0.
- JAR generado:
  target/zonad-deportes-services-1.0.0.jar
- Reporte JaCoCo:
  target/site/jacoco/index.html
- Pendientes pruebas end-to-end con Firebase Emulator.
- Pendiente ampliar las pruebas de integración.
- Sin despliegues productivos.

Adicionalmente, Visual Studio Code muestra:

- 16 problemas detectados.
- Un error al ejecutar Maven Wrapper desde PowerShell.
- Error MethodInvocationNotSupportedInConstrainedLanguage.
- Mensaje Cannot start maven from wrapper.

Considera toda esta información como antecedentes pendientes
de verificación independiente.

No asumas que el proyecto está terminado porque compila.

No asumas que los reportes de Copilot son correctos sin
contrastar las evidencias.

============================================================
3. CONTEXTO FUNCIONAL DEL PROYECTO
============================================================

ZonaD-Deportes es una plataforma para la administración
y consulta de torneos deportivos.

El objetivo es permitir que organizadores, entrenadores,
jugadores, padres de familia y público en general puedan
consultar información deportiva desde dispositivos móviles
y computadoras.

El proyecto iniciará con torneos de fútbol y básquetbol,
principalmente para competencias municipales.

La plataforma deberá estar preparada para administrar
múltiples torneos, deportes, categorías y equipos.

La arquitectura deberá permitir incorporar nuevos deportes
en el futuro sin reconstruir completamente el sistema.

El proyecto estará compuesto por tres aplicaciones:

1. PORTAL PÚBLICO

Desarrollado con React, TypeScript y Tailwind CSS.

Permitirá consultar sin autenticación:

- Torneos disponibles.
- Deportes.
- Categorías.
- Ramas.
- Grupos.
- Equipos participantes.
- Roles de juegos.
- Jornadas.
- Fechas y horarios.
- Sedes.
- Resultados.
- Tablas de posiciones.
- Estadísticas individuales.
- Estadísticas por equipo.
- Líderes de goleo.
- Líderes de canastas.
- Líderes de puntos.
- Clasificaciones.

2. PORTAL ADMINISTRATIVO

Permitirá realizar:

- Administración de torneos.
- Administración de deportes.
- Administración de categorías.
- Configuración de edades.
- Configuración de ramas.
- Configuración de grupos.
- Registro de equipos.
- Registro de jugadores.
- Inscripción de equipos.
- Administración de plantillas.
- Configuración de sedes.
- Registro de jornadas.
- Programación de partidos.
- Reprogramación de partidos.
- Registro de resultados.
- Registro de anotaciones.
- Corrección de resultados.
- Administración de usuarios.
- Publicación de torneos.

3. HERRAMIENTA EXCEL VBA

Se desarrollará posteriormente una herramienta XLSM
similar a las utilizadas en otros proyectos.

Permitirá configurar y administrar torneos mediante
diferentes hojas de Excel.

Hojas previstas:

- CONFIGURACION.
- DEPORTES.
- CATEGORIAS.
- DIVISIONES.
- GRUPOS.
- EQUIPOS.
- JUGADORES.
- PLANTILLAS.
- SEDES.
- ROL_JUEGOS.
- RESULTADOS.
- ANOTACIONES.

Las macros VBA consumirán los mismos servicios REST
utilizados por el portal administrativo.

Las reglas de negocio deberán centralizarse en el backend.

============================================================
4. ARQUITECTURA TECNOLÓGICA DEFINIDA
============================================================

Backend:

- Java 21.
- Spring Boot 3.5.x.
- Maven.
- Spring Web.
- Spring Security.
- Spring Validation.
- Spring Boot Actuator.
- Firebase Admin SDK.
- Google Cloud Firestore.
- Firebase Authentication.
- Swagger / OpenAPI.
- JUnit 5.
- Mockito.
- JaCoCo.

Infraestructura:

- Google Cloud Run.
- Firebase Hosting.
- Firestore.
- Docker.
- Firebase Emulator.

Frontend futuro:

- React.
- TypeScript.
- Tailwind CSS.
- Diseño responsivo.
- Mobile First.

Herramienta administrativa complementaria:

- Excel XLSM.
- VBA.
- Servicios REST JSON.

Arquitectura deseada:

- Monolito modular.
- Separación de responsabilidades.
- Controller.
- Service.
- Repository.
- Model.
- DTO.
- Mapper.
- Validator.
- Exception.
- Configuration.

Analiza la arquitectura implementada por Copilot y determina
si cumple con estos principios.

No realices refactorizaciones masivas únicamente por
preferencias de organización.

============================================================
5. MODELO DE DATOS ORIGINALMENTE DISEÑADO
============================================================

El modelo definido contempla inicialmente 17 colecciones
de Cloud Firestore.

------------------------------------------------------------
5.1 COLECCIONES RAÍZ
------------------------------------------------------------

1. deportes

Catálogo de deportes.

Campos principales:

- codigo.
- nombre.
- descripcion.
- tipoEstadistica.
- tiposAnotacion.
- permiteEmpate.
- activo.

2. categorias

Catálogo reutilizable de categorías.

Ejemplos:

- Hormiguitas.
- Pony Menor.
- Pony Mayor.
- Infantil.
- Juvenil.
- Libre.
- Veteranos.

Las edades se configurarán por torneo y división.

3. equipos

Catálogo de equipos.

- codigo.
- nombre.
- nombreCorto.
- escudoUrl.
- localidad.
- municipio.
- estado.
- colores.
- activo.

Un equipo podrá participar en diferentes torneos.

4. jugadores

Catálogo de jugadores.

- codigo.
- nombrePublico.
- activo.

Proteger la información personal, especialmente la
correspondiente a menores de edad.

5. sedes

Catálogo de espacios deportivos.

- nombre.
- cancha.
- direccion.
- localidad.
- municipio.
- estado.
- latitud.
- longitud.
- googleMapsUrl.

6. torneos

- codigo.
- nombre.
- descripcion.
- organizadorId.
- logoUrl.
- bannerUrl.
- fechaInicio.
- fechaFin.
- zonaHoraria.
- estadoTorneo.
- publicado.
- activo.

------------------------------------------------------------
5.2 SUBCOLECCIONES DE TORNEOS
------------------------------------------------------------

Ruta base:

/torneos/{torneoId}

7. divisiones

Una división representa la combinación de:

TORNEO + DEPORTE + CATEGORIA + RAMA.

Campos principales:

- deporteId.
- categoriaId.
- nombre.
- rama.
- edadMinima.
- edadMaxima.
- fechaCorteEdad.
- formatoCompetencia.
- puntosVictoria.
- puntosEmpate.
- puntosDerrota.
- permiteEmpate.
- criteriosDesempate.
- metricaLiderAnotacion.
- numeroEquiposClasificados.

Ramas:

- VARONIL.
- FEMENIL.
- MIXTA.

Formatos de competencia:

- TODOS_CONTRA_TODOS.
- FASE_GRUPOS.
- ELIMINACION_DIRECTA.
- GRUPOS_Y_ELIMINATORIAS.

8. administradores

Usuarios autorizados para administrar cada torneo.

9. importaciones

Historial de operaciones realizadas mediante cargas
masivas desde Excel.

------------------------------------------------------------
5.3 SUBCOLECCIONES DE DIVISIONES
------------------------------------------------------------

Ruta base:

/torneos/{torneoId}/divisiones/{divisionId}

10. grupos

Agrupación de equipos dentro de una división.

11. inscripciones

Representa la participación de un equipo en una división
y su asignación a un grupo.

12. plantillas

Representa la participación de jugadores en un equipo.

Incluye dorsal, posición, estado y fechas de participación.

13. partidos

- codigo.
- grupoId.
- jornada.
- fase.
- fechaHoraInicio.
- fechaHoraFin.
- sedeId.
- equipoLocalInscripcionId.
- equipoVisitanteInscripcionId.
- marcadorLocal.
- marcadorVisitante.
- penalesLocal.
- penalesVisitante.
- ganadorInscripcionId.
- estadoPartido.
- resultadoConfirmado.
- detalleAnotacionesCompleto.

14. anotaciones

- partidoId.
- inscripcionId.
- jugadorId.
- tipoAnotacion.
- cantidad.
- valorUnitario.
- totalPuntos.
- periodo.
- minuto.
- claveOrigen.

15. posiciones

Tabla de posiciones precalculada por equipo y división.

16. lideres

Estadísticas individuales precalculadas por jugador.

17. datosPrivados

Información personal restringida.

- nombres.
- apellidos.
- fechaNacimiento.
- edadVerificada.
- autorizadoPublicacionNombre.

Todos los documentos deberán contemplar campos de
auditoría cuando corresponda.

Contrasta las 17 colecciones diseñadas contra la
implementación real de Copilot.

Identifica diferencias, omisiones y oportunidades de mejora.

============================================================
6. REGLAS DE NEGOCIO DEPORTIVAS
============================================================

FÚTBOL

La tabla de posiciones deberá incluir:

- Posición.
- Equipo.
- PJ: Partidos jugados.
- PG: Partidos ganados.
- PE: Partidos empatados.
- PP: Partidos perdidos.
- GF: Goles a favor.
- GC: Goles en contra.
- DG: Diferencia de goles.
- PTS: Puntos.

Fórmulas:

PJ = PG + PE + PP

DG = GF - GC

PTS = PG * puntosVictoria
    + PE * puntosEmpate
    + PP * puntosDerrota

Configuración predeterminada:

- Victoria: 3 puntos.
- Empate: 1 punto.
- Derrota: 0 puntos.

Los valores deberán ser configurables.

Ranking individual:

- Nombre público del jugador.
- Equipo.
- Categoría.
- Goles anotados.
- Posición en el ranking.

Los autogoles no sumarán al ranking individual.

Los penales de desempate no sumarán al goleo individual.

------------------------------------------------------------

BÁSQUETBOL

La tabla deberá incluir:

- Posición.
- Equipo.
- Partidos jugados.
- Partidos ganados.
- Partidos perdidos.
- Canastas a favor.
- Canastas en contra.
- Diferencia de canastas.
- Puntos a favor.
- Puntos en contra.
- Diferencia de puntos.
- Puntos de clasificación.

Tipos de anotación:

TIRO_LIBRE = 1 punto.
DOBLE = 2 puntos.
TRIPLE = 3 puntos.

TotalPuntos =
    tirosLibres + dobles * 2 + triples * 3

TotalCanastas =
    dobles + triples

Ejemplo:

4 tiros libres.
5 dobles.
2 triples.

Resultado esperado:

20 puntos.
7 canastas de campo.

Se deberán distinguir los líderes en canastas de los
líderes en puntos.

------------------------------------------------------------

REGLAS GENERALES

- Los partidos programados deben tener marcadores null.
- Un partido pendiente no se contabiliza como empate 0-0.
- Únicamente los resultados oficiales confirmados generan
  estadísticas.
- Las eliminatorias no modifican la tabla regular.
- Permitir corregir resultados.
- Permitir cancelar partidos.
- Recalcular estadísticas automáticamente.
- Evitar duplicidad de estadísticas.
- Permitir registrar el marcador antes de las anotaciones.
- Validar coincidencia cuando el detalle esté completo.
- Evitar jugadores duplicados en una división.
- Evitar equipos duplicados.
- Validar edades conforme a fecha de corte.
- Validar conflictos de horarios.
- Validar pertenencia de jugadores a equipos.
- Conservar información histórica.
- Permitir reconstruir todas las estadísticas.

Evaluar la implementación del patrón Strategy para separar
las reglas deportivas.

El diseño original contempla:

- DeporteStrategy.
- FutbolStrategy.
- BasquetbolStrategy.
- DeporteStrategyFactory.
- EstadisticaService.
- TablaPosicionesService.
- RankingJugadoresService.
- DesempateService.

============================================================
7. AUDITORÍA DEL BACKEND EXISTENTE
============================================================

Antes de realizar cambios funcionales, crea un inventario
completo de la implementación actual.

Inspecciona:

- Repositorio Git.
- Archivos con cambios pendientes.
- Archivos sin seguimiento.
- pom.xml.
- Maven Wrapper.
- Código fuente.
- Configuraciones.
- Controllers.
- Services.
- Repositories.
- Modelos.
- DTOs.
- Validadores.
- Firestore.
- Seguridad.
- Excepciones.
- Pruebas.
- Swagger.
- Postman.
- Docker.
- Documentación.
- Scripts.
- Reportes existentes.
- management/status/project-status.md.

Preserva el estado inicial mediante un respaldo local
recuperable, excluyendo credenciales y secretos.

Identifica especialmente:

- Métodos vacíos.
- Implementaciones incompletas.
- Datos hardcodeados.
- Datos simulados.
- TODOs.
- UnsupportedOperationException.
- Endpoints que devuelven respuestas constantes.
- Persistencia exclusivamente en memoria.
- Repositorios sin conexión real a Firestore.
- Validaciones faltantes.
- Código duplicado.
- Clases excesivamente grandes.
- Dependencias innecesarias.
- Configuraciones inseguras.
- Credenciales expuestas.
- Consultas Firestore ineficientes.
- Problemas de concurrencia.
- Errores de cálculo.
- Riesgos de pérdida de información.

No reportes una funcionalidad como completa únicamente
porque existe un endpoint.

Verifica que el flujo funcione desde el Controller hasta
la persistencia y recuperación de datos.

Genera:

management/reports/01-copilot-audit.md

============================================================
8. AUDITORÍA DE SERVICIOS REST
============================================================

Identifica todos los endpoints implementados.

Genera un inventario con las siguientes columnas:

- Método HTTP.
- Endpoint.
- Descripción.
- Controller.
- Service.
- Repository.
- Colección Firestore.
- Autenticación requerida.
- Roles autorizados.
- DTO de entrada.
- DTO de salida.
- Validaciones.
- Pruebas existentes.
- Estado funcional.
- Observaciones.

La API deberá utilizar:

/api/v1/public

/api/v1/admin

Verifica la cobertura funcional de:

SERVICIOS PÚBLICOS:

- Torneos.
- Deportes.
- Categorías.
- Divisiones.
- Grupos.
- Equipos.
- Jugadores autorizados.
- Jornadas.
- Roles de juegos.
- Partidos.
- Resultados.
- Posiciones.
- Goleadores.
- Líderes de canastas.
- Líderes de puntos.
- Resumen del torneo.

SERVICIOS ADMINISTRATIVOS:

- CRUD de catálogos.
- Torneos.
- Divisiones.
- Grupos.
- Inscripciones.
- Plantillas.
- Jugadores.
- Sedes.
- Partidos.
- Resultados.
- Anotaciones.
- Administración de usuarios.
- Publicación de torneos.
- Recálculo de estadísticas.
- Carga masiva.

Clasificar cada servicio como:

- IMPLEMENTADO_Y_VALIDADO.
- IMPLEMENTADO_SIN_VALIDAR.
- PARCIAL.
- SIMULADO.
- PENDIENTE.
- DEFECTUOSO.

Generar:

management/reports/02-rest-api-inventory.md

============================================================
9. AUDITORÍA DE FIRESTORE
============================================================

Verificar:

- Conexión real mediante Firebase Admin SDK.
- Configuración por ambientes.
- Uso real de Firestore Emulator.
- Persistencia de documentos.
- Lectura de documentos.
- Actualizaciones.
- Bajas lógicas.
- Transacciones.
- Escrituras agrupadas.
- Índices compuestos.
- Paginación por cursor.
- Idempotencia.
- Control de concurrencia.
- Integridad de referencias.
- Manejo de subcolecciones.
- Prevención de duplicados.
- Límites de tamaño de documentos.

Analizar los costos potenciales de lectura.

El sistema tendrá muchas más consultas públicas que
operaciones administrativas.

Verificar que las tablas de posiciones y los rankings
estén precalculados y puedan consultarse sin recuperar
todos los partidos en cada solicitud.

Generar:

management/reports/03-firestore-audit.md

============================================================
10. AUDITORÍA DE SEGURIDAD
============================================================

Validar Firebase Authentication y Spring Security.

Roles originalmente definidos:

- SUPER_ADMIN.
- ADMIN_TORNEO.
- CAPTURISTA.
- CONSULTA_ADMIN.
- PUBLICO.

Verificar:

- Validación real de Firebase ID Tokens.
- Autorización por torneo.
- Restricciones por rol.
- Protección de endpoints administrativos.
- Protección de datos personales.
- Protección de menores de edad.
- Exclusión de torneos no publicados.
- CORS.
- Manejo seguro de variables de entorno.
- Protección de Actuator.
- Protección de Swagger en producción.
- Ausencia de credenciales en el repositorio.
- Ausencia de autenticación simulada en producción.

Validar especialmente que un administrador de un torneo
no pueda modificar información de otro torneo.

Generar:

management/reports/04-security-audit.md

============================================================
11. AUDITORÍA DE CARGAS MASIVAS
============================================================

Verificar que el backend permita recibir JSON desde
Excel VBA.

Se requieren los siguientes modos:

- VALIDAR.
- INSERTAR.
- ACTUALIZAR.
- UPSERT.

Verificar:

- Códigos externos estables.
- Identificación de filas de Excel.
- Validaciones por registro.
- Reporte de errores por campo.
- Prevención de duplicados.
- Idempotencia.
- Reintentos seguros.
- Procesamiento por lotes.
- Manejo de errores parciales.
- Registro de importaciones.
- Validación sin modificar datos.
- Recálculo de estadísticas al finalizar la carga.

Verificar que los servicios masivos reutilicen las reglas
de negocio de los servicios individuales.

Generar:

management/reports/05-bulk-import-audit.md

============================================================
12. COMPILACIÓN Y PRUEBAS
============================================================

Investiga el error mostrado por PowerShell:

MethodInvocationNotSupportedInConstrainedLanguage

Cannot start maven from wrapper

Determina si corresponde a:

- Restricciones del entorno PowerShell.
- Maven Wrapper.
- Configuración de Java.
- Configuración de Maven.
- Scripts generados.
- Configuración del proyecto.

No deshabilites políticas de seguridad del equipo.

Comprueba las herramientas disponibles mediante:

java -version

mvn -version

.\mvnw.cmd -version

Utiliza Maven instalado directamente si el Wrapper presenta
problemas y documenta la diferencia.

Ejecuta una compilación limpia.

Inspecciona los reportes reales de Surefire, Failsafe
y JaCoCo.

Determina:

- Número real de pruebas.
- Pruebas exitosas.
- Pruebas fallidas.
- Pruebas omitidas.
- Cobertura de líneas.
- Cobertura de ramas.
- Cobertura por módulo.
- Clases sin pruebas.

Distingue problemas reales de compilación de diagnósticos
del servidor Java de Visual Studio Code.

No asumas que los 16 problemas del IDE son errores
del código sin verificarlo.

Realiza pruebas de caracterización y pruebas adicionales
para validar los servicios existentes.

Utiliza Firebase Emulator y datos locales aislados.

No utilizar Firestore productivo como alternativa.

Generar:

management/reports/06-build-and-test-audit.md

============================================================
13. SEGUNDO OBJETIVO — MIGRACIÓN MULTIAGENTE
============================================================

Inspecciona la arquitectura multiagente real implementada
en CAE-2.0.

Localiza:

- AGENTS.md.
- .codex/.
- .codex/config.toml.
- .codex/agents/.
- .agents/.
- agents/.
- skills/.
- prompts/.
- orchestration/.
- management/.
- management/status/.
- management/reports/.
- scripts/.
- Plantillas de actividades.
- Archivos TOML.
- Instrucciones Markdown.
- Configuración multi_agent_v2.
- Integraciones con Gemini.
- Agente fábrica de proyectos.

Identifica cualquier dependencia de agentes definidos
globalmente en Codex.

Inspecciona exclusivamente las configuraciones relevantes.

No leas ni expongas archivos de autenticación.

Por cada agente identifica:

- Nombre.
- Identificador.
- Responsabilidad.
- Modelo utilizado.
- Nivel de razonamiento.
- Permisos.
- Instrucciones.
- Herramientas.
- Dependencias.
- Mecanismo de delegación.
- Mecanismo de comunicación.
- Formato de solicitudes.
- Formato de entregables.
- Relación con el orquestador.

Generar:

management/reports/07-cae-agent-inventory.md

============================================================
14. AGENTE FÁBRICA DE PROYECTOS
============================================================

En CAE-2.0 se ha trabajado en la posibilidad de disponer
de un agente fábrica capaz de inicializar nuevos proyectos.

Investiga si actualmente existe este agente.

Si existe, analiza su funcionamiento y reutiliza sus
capacidades para realizar la migración.

Considera que ZonaD-Deportes ya contiene una implementación
generada por GitHub Copilot.

No utilizar procedimientos de inicialización que requieran
vaciar el proyecto destino.

Si el agente fábrica está incompleto, realiza directamente
la migración de la arquitectura multiagente.

Documenta los hallazgos y limitaciones.

============================================================
15. MIGRACIÓN Y ADAPTACIÓN DE AGENTES
============================================================

Migra los agentes reutilizables de CAE-2.0.

Conserva, siempre que sean compatibles:

- Agente orquestador.
- Agente arquitecto.
- Agente Project Manager.
- Agente backend.
- Agente frontend.
- Agente Firestore.
- Agente QA.
- Agente DevOps.
- Agente de seguridad.
- Agente de documentación.
- Agente Excel VBA.
- Agente revisor de código.
- Agente fábrica.

Respeta los nombres originales cuando sea posible.

Evita duplicar agentes equivalentes.

Conserva las configuraciones de modelos existentes cuando
sean compatibles con la versión instalada de Codex y
los modelos disponibles.

Conserva los mecanismos de colaboración con Gemini si
están disponibles y autorizados.

No transfieras credenciales ni amplíes permisos.

Adapta todas las referencias funcionales al dominio
deportivo.

Excluir de la migración:

- Firmware.
- ESP32.
- Arduino.
- Huellas digitales.
- Sensores biométricos.
- Alumnos.
- Tutores.
- Control de asistencia.
- Autorizaciones escolares.
- Reglas académicas.
- Datos institucionales de CAE.
- Historial de actividades de CAE.
- Configuraciones de infraestructura productiva de CAE.

Conservar las capacidades técnicas reutilizables y la
metodología de trabajo.

Instalar las configuraciones específicas dentro del
repositorio ZonaD-Deportes.

============================================================
16. NUEVO AGENTE ESPECIALIZADO EN DEPORTES
============================================================

Crear un agente adicional denominado:

sports_rules

Responsabilidades:

- Reglas deportivas.
- Estadísticas de fútbol.
- Estadísticas de básquetbol.
- Tablas de posiciones.
- Criterios de desempate.
- Clasificaciones.
- Líderes individuales.
- Goles.
- Autogoles.
- Tiros libres.
- Dobles.
- Triples.
- Fases de grupos.
- Eliminatorias.
- Reglas de competencia.
- Consistencia matemática.
- Validación de escenarios deportivos.

El agente deberá colaborar con architect, backend,
firestore y QA.

Su primera actividad será auditar el motor de estadísticas
implementado por GitHub Copilot.

============================================================
17. CONFIGURACIÓN DEL AGENTE ORQUESTADOR
============================================================

El agente principal de Codex asumirá el rol de orquestador.

El orquestador será responsable de:

1. Recibir requerimientos.
2. Analizar solicitudes.
3. Identificar agentes necesarios.
4. Descomponer actividades.
5. Identificar dependencias.
6. Delegar actividades.
7. Ejecutar trabajos independientes en paralelo.
8. Evitar modificaciones simultáneas incompatibles.
9. Supervisar avances.
10. Revisar resultados.
11. Solicitar validación independiente a QA.
12. Integrar entregables.
13. Ejecutar pruebas.
14. Mantener actualizada la documentación.
15. Informar avances al usuario.

Utilizar subagentes reales de Codex cuando estén disponibles.

No simular agentes mediante archivos Markdown.

Verificar la versión instalada de Codex CLI y los
mecanismos de configuración que realmente soporta.

No activar configuraciones experimentales obsoletas
sin verificar su compatibilidad.

Distinguir entre:

- Agente encontrado.
- Agente migrado.
- Agente configurado.
- Agente disponible.
- Agente ejecutado.
- Agente validado.

Realizar pruebas reales de delegación.

Si las nuevas configuraciones requieren reiniciar Codex,
preparar un archivo de continuidad con instrucciones
precisas para reanudar el trabajo.

============================================================
18. DISTRIBUCIÓN INICIAL DE ACTIVIDADES
============================================================

Una vez disponibles los agentes, distribuir la auditoría
de manera paralela cuando sea posible.

ORCHESTRATOR:

- Coordinación general.
- Integración de resultados.
- Control del alcance.

ARCHITECT:

- Arquitectura.
- Diseño.
- Modularidad.
- Escalabilidad.
- Patrones de diseño.

BACKEND:

- Servicios REST.
- Controllers.
- Services.
- DTOs.
- Validaciones.
- Excepciones.

FIRESTORE:

- Modelo de datos.
- Persistencia.
- Índices.
- Transacciones.
- Integridad.
- Costos.

SPORTS_RULES:

- Fórmulas.
- Estadísticas.
- Rankings.
- Reglas deportivas.
- Criterios de desempate.

QA:

- Compilación.
- Pruebas unitarias.
- Pruebas de integración.
- Cobertura.
- Casos funcionales.

SECURITY:

- Autenticación.
- Autorización.
- Roles.
- Protección de datos.

DEVOPS:

- Maven.
- Maven Wrapper.
- Java.
- Docker.
- Firebase Emulator.
- Preparación para Cloud Run.

EXCEL_VBA:

- Contratos de carga masiva.
- Compatibilidad JSON.
- Idempotencia.
- Reporte de errores.

FRONTEND:

- Evaluar si los contratos REST permiten construir
  el portal público y administrativo.
- No implementar todavía el frontend.

DOCUMENTATION:

- Consolidar documentación.
- Inventario de endpoints.
- Diccionario de datos.
- Manuales técnicos.

PROJECT_MANAGER:

- Reconstrucción del backlog.
- Seguimiento.
- Dependencias.
- Estimación de pendientes.

Si algún perfil no existe, asignar sus responsabilidades
a un agente disponible con capacidades equivalentes.

============================================================
19. RECONSTRUCCIÓN DEL BACKLOG ORIGINAL
============================================================

El desarrollo original contemplaba las siguientes
actividades:

ZD-001 Inicialización Spring Boot.
ZD-002 Arquitectura y configuración.
ZD-003 Firestore y emulador.
ZD-004 Excepciones y respuestas estándar.
ZD-005 Seguridad y autenticación.
ZD-006 Catálogos generales.
ZD-007 Administración de torneos.
ZD-008 Divisiones y grupos.
ZD-009 Equipos e inscripciones.
ZD-010 Jugadores y plantillas.
ZD-011 Sedes y rol de juegos.
ZD-012 Resultados y anotaciones.
ZD-013 Estadísticas de fútbol.
ZD-014 Estadísticas de básquetbol.
ZD-015 Posiciones y rankings.
ZD-016 Servicios públicos.
ZD-017 Carga masiva.
ZD-018 Swagger y Postman.
ZD-019 Pruebas unitarias e integración.
ZD-020 Docker y preparación para Cloud Run.
ZD-021 Seguridad y optimización.
ZD-022 Validación integral.

Conservar estos identificadores.

Auditar cada actividad contra el código fuente real.

Registrar:

- Identificador.
- Descripción.
- Agente responsable.
- Estado.
- Evidencia.
- Archivos relacionados.
- Pruebas.
- Dependencias.
- Hallazgos.
- Pendientes.

Estados:

- COMPLETADO_VALIDADO.
- IMPLEMENTADO_SIN_VALIDAR.
- PARCIAL.
- PENDIENTE.
- BLOQUEADO.
- REQUIERE_CORRECCION.

No utilizar porcentajes arbitrarios.

Calcular el avance conforme a criterios de aceptación
verificables y documentar el método utilizado.

Crear actividades adicionales para los hallazgos
encontrados durante la auditoría.

============================================================
20. ESCENARIO FUNCIONAL DE VALIDACIÓN
============================================================

Utilizar como referencia el siguiente torneo:

Nombre: Cimientos 2026.
Municipio: Coyuca de Benítez.
Estado: Guerrero.
País: México.
Zona horaria: America/Mexico_City.

Deportes:

- Fútbol.
- Básquetbol.

Categorías:

- Hormiguitas.
- Pony Menor.
- Infantil.
- Libre.
- Veteranos.

Equipos:

- Coyuca A.
- Coyuca B.
- Coyuca C.
- Mogotes.
- Embarcadero.
- Cayaco.

División:

Fútbol Hormiguitas.

Partidos reales de referencia:

PARTIDO 1

Fecha: 2026-12-20
Hora: 11:00
Local: Coyuca C
Visitante: Mogotes
Sede: Campo 3 Cimientos

PARTIDO 2

Fecha: 2026-12-22
Hora: 08:00
Local: Embarcadero
Visitante: Coyuca C
Sede: Campo 3 Cimientos

PARTIDO 3

Fecha: 2026-12-24
Hora: 09:00
Local: Coyuca C
Visitante: Cayaco
Sede: Campo 3 Cimientos

Utilizar resultados ficticios exclusivamente para pruebas:

Coyuca C 3 - 1 Mogotes.
Embarcadero 2 - 2 Coyuca C.
Coyuca C 1 - 0 Cayaco.

Resultado esperado para Coyuca C:

PJ = 3
PG = 2
PE = 1
PP = 0
GF = 6
GC = 3
DG = 3
PTS = 7

Validar automáticamente estos resultados.

Posteriormente:

- Corregir un marcador.
- Recalcular posiciones.
- Confirmar que no existe duplicidad.
- Cancelar un partido.
- Volver a calcular.
- Registrar anotaciones individuales.
- Validar el ranking de goleadores.
- Repetir una carga masiva.
- Confirmar idempotencia.

Crear un escenario equivalente para básquetbol.

Utilizar exclusivamente datos ficticios de jugadores
y ambientes locales de prueba.

============================================================
21. ENTREGABLES
============================================================

Crear o actualizar:

AGENTS.md

Configuración multiagente compatible con Codex.

management/status/project-status.md
management/status/backlog.md
management/status/agent-assignments.md
management/status/decisions.md
management/status/resume.md

management/reports/01-copilot-audit.md
management/reports/02-rest-api-inventory.md
management/reports/03-firestore-audit.md
management/reports/04-security-audit.md
management/reports/05-bulk-import-audit.md
management/reports/06-build-and-test-audit.md
management/reports/07-cae-agent-inventory.md
management/reports/08-agent-migration.md
management/reports/09-agent-validation.md
management/reports/10-sports-rules-audit.md
management/reports/11-gap-analysis.md
management/reports/12-executive-summary.md

Conservar los documentos existentes que sean útiles.

Documentar permanentemente el contexto funcional y técnico
del proyecto para que cualquier agente pueda retomarlo
sin depender del historial de esta conversación.

============================================================
22. ALCANCE DE ESTA PRIMERA INTERVENCIÓN
============================================================

En esta intervención tienes autorización para:

- Inspeccionar el proyecto existente.
- Auditar el código.
- Ejecutar compilaciones.
- Ejecutar pruebas.
- Agregar pruebas de validación.
- Migrar agentes.
- Crear configuraciones multiagente.
- Adaptar instrucciones.
- Crear documentación.
- Actualizar el backlog.
- Corregir problemas menores necesarios para ejecutar
  la auditoría local, documentando cada cambio.

Durante esta intervención conserva el comportamiento
funcional original del backend para establecer una
línea base confiable.

No realices todavía:

- Reimplementaciones masivas del backend.
- Cambios incompatibles en contratos REST.
- Cambios estructurales definitivos en Firestore.
- Desarrollo del frontend.
- Desarrollo de macros VBA.
- Despliegues productivos.

Registra los defectos funcionales y las modificaciones
recomendadas como actividades pendientes para la siguiente
fase de desarrollo.

============================================================
23. INFORME EJECUTIVO FINAL
============================================================

Al finalizar presenta un resumen ejecutivo en español.

Necesito conocer:

1. ¿Qué construyó realmente GitHub Copilot?

2. ¿El backend funciona o solamente compila?

3. ¿Cuántos servicios REST existen?

4. ¿Cuántos servicios funcionan correctamente?

5. ¿Cuántos servicios están incompletos?

6. ¿Se implementaron las 17 colecciones diseñadas?

7. ¿Existe persistencia real en Firestore?

8. ¿Funciona la autenticación?

9. ¿Funcionan las cargas masivas?

10. ¿Las estadísticas deportivas son correctas?

11. ¿Qué cobertura de pruebas existe realmente?

12. ¿Qué errores presenta Maven Wrapper?

13. ¿Qué problemas críticos deben resolverse?

14. ¿Qué agentes fueron encontrados en CAE-2.0?

15. ¿Qué agentes fueron migrados correctamente?

16. ¿Qué agentes pudieron ejecutarse realmente?

17. ¿Está funcionando el agente orquestador?

18. ¿Se conservó la integración con Gemini?

19. ¿Cuál es el avance funcional real del backend?

20. ¿Qué actividades deben ejecutarse a continuación?

Presenta una tabla de hallazgos clasificados por prioridad:

- CRITICA.
- ALTA.
- MEDIA.
- BAJA.

Presenta también una tabla comparativa:

REQUERIMIENTO ORIGINAL
IMPLEMENTACIÓN ACTUAL
ESTADO
EVIDENCIA
ACCIÓN RECOMENDADA
AGENTE RESPONSABLE

============================================================
24. INSTRUCCIÓN DE EJECUCIÓN
============================================================

Comienza inmediatamente.

Primero preserva el estado actual e identifica la
arquitectura multiagente de CAE-2.0.

Migra y activa los agentes disponibles tan pronto como
sea técnicamente posible para distribuir la auditoría.

Ejecuta ambos objetivos de manera autónoma.

No te limites a elaborar un plan de trabajo.

No esperes confirmación entre actividades autorizadas.

Si una actividad se encuentra bloqueada, continúa con
las demás actividades independientes.

El objetivo de esta intervención es obtener un diagnóstico
real y verificable del trabajo de Copilot, además de dejar
operativa la arquitectura multiagente de ZonaD-Deportes.

Al finalizar, entrega el informe ejecutivo y el backlog
priorizado para continuar el desarrollo.