# Reglas deportivas de Cimientos 2026

**Dictamen de sports_rules — REQUIERE_CORRECCION (ZD-013 a ZD-015).** Publicar las tablas actuales puede asignar victorias incluso a equipos sin partidos. El escenario inicial de Coyuca C por sí solo enmascara el defecto.

## Cómo reproducir

Ejecutar `mvn -o -Dtest=Cimientos2026Test test` desde la raíz con dependencias locales. El informe 06 registra la ejecución de la suite. Las cuatro pruebas de `src/test/java/mx/zonad/deportes/estadistica/Cimientos2026Test.java` llaman al servicio y al controlador de importaciones directamente con un doble de repositorio que conserva escrituras por ruta. Las aserciones DEFECTO fijan resultados incorrectos observables para detectar cambios. Sustituirlas por los valores esperados al reparar el motor. No prueban HTTP, Firebase ni concurrencia.

Cimientos 2026, Coyuca de Benítez, Guerrero, México. División Hormiguitas, Campo 3 Cimientos, hora de America/Mexico_City (UTC−06). Seis inscritos, incluidos Coyuca A y B sin encuentros. Marcadores y jugadores ficticios.

|Diciembre de 2026|Local|Visitante|Fútbol|Básquetbol|
|---|---|---|---|---|
|20 a las 11:00|Coyuca C|Mogotes|3–1|20–15|
|22 a las 08:00|Embarcadero|Coyuca C|2–2|12–18|
|24 a las 09:00|Coyuca C|Cayaco|1–0|22–24|

|Caso|Resultado exigido|Comportamiento caracterizado|
|---|---|---|
|Coyuca C, fútbol|PJ 3, PG 2, PE 1, PP 0, GF 6, GC 3, DG 3, PTS 7|Coincide porque su única visita terminó empatada. Coyuca A recibe los mismos 7 puntos en lugar de 0.|
|Corregir el segundo a 2–3 y recalcular dos veces|9 puntos, seis filas|6 puntos, seis rutas estables. Cancelarlo deja 2 PJ y 6 puntos correctos para C.|
|J1 marca dos goles y un penal ordinario, J2 un gol|J1 primero con 3. Autogol y penal de desempate excluidos|Conteo 3, posición 0. Cancelar el primer encuentro conserva 3 goles indebidos.|
|Básquetbol de C|2 victorias, 1 derrota, 60 a favor, 51 en contra|Solo una victoria al computar siempre el local. Corregir el tercero a 26–24 produce 2 victorias en vez de 3. Cancelar el segundo deja 2 victorias en 2 PJ.|
|J1 con 4 libres, 5 dobles y 2 triples. J2 con 9 dobles|J1 lidera puntos con 20 y suma 7 canastas. J2 lidera canastas con 9 y suma 18 puntos|Totales correctos, posiciones sin ordenar. J2 conserva 9 canastas tras cancelar su partido.|
|Repetición de UPSERT de partidos sobre datos existentes|Sin duplicar encuentros|Tres rutas tras dos escrituras. No hay deduplicación por clave de lote ni garantía frente a reintentos después de correcciones.|

## Evidencia por inspección

- **CRITICA**. En `src/main/java/mx/zonad/deportes/estadistica`, `EstadisticaService.recalcular` calcula una vez y copia el agregado a cada inscripción con posición 0. Las estrategias ignoran los identificadores de participantes. La fábrica selecciona por código, de modo que un ID opaco sin código no resuelve el deporte.
- **ALTA**. `FutbolStrategy` y `BasquetbolStrategy` excluyen programados, cancelados, resultados sin confirmar y marcadores ausentes. Ignoran fase, grupo, baja lógica y configuración de puntaje. Aceptan otros estados confirmados. En básquetbol un empate suma puntos a favor y en contra sin sumar PJ. Faltan totales de canastas por equipo. No hay desempates ni corte de clasificados.
- **ALTA**. `recalcularLideres` usa la lista de partidos solo para informar su tamaño. Suma anotaciones activas sin comprobar elegibilidad del encuentro, deporte, plantilla o concordancia con el marcador. No enriquece el ranking con equipo, categoría o nombre autorizado. No hay servicios separados de tabla, ranking ni desempate.
- **ALTA**. `admin/AdminDivisionResourceController` guarda cambios sin disparar recálculo. Permite finalizar sin marcador y reprogramar sin limpiar la confirmación. `EstadisticaController.validar` devuelve verdadero sin verificar datos.
- **ALTA**. Se leen hasta 500 documentos por colección sin continuar. Dos lotes separados actualizan posiciones y líderes por mezcla sin limpiar filas obsoletas. La versión del cálculo parte siempre de cero y termina en uno. El contrato de reconstrucción de `docs/08-motor-estadisticas.md` queda sin demostrar.

## Criterios de cierre

Backend y architect deben acumular ambos lados por inscripción y fase, aplicar reglas configurables y ordenar con desempates deterministas. Firestore debe paginar la fuente y publicar una versión completa, con retirada de filas obsoletas. QA y sports_rules deben verificar los dos cuadros completos, igualdad entre victorias y derrotas, suma de diferencias cero, equipos sin actividad a cero, líderes independientes, cancelaciones, eliminatorias, lotes repetidos y más de 500 entradas en emulador. Probar también resultado sin detalle, detalle completo inconsistente, conflictos de horario, edad de corte y pertenencia a plantilla.
