# Validación de orquestación
Codex CLI 0.172.0. Desde la raíz, codex.cmd features list mostró multi_agent_v2 stable false antes y stable true tras configurar. multi_agent aparece deprecated y multi_agent_mode removed. No se añadieron. Hubo avisos de acceso al directorio temporal arg0. La CLI sí devolvió el listado. Se comprobaron 13 archivos individuales y se mantuvo el límite de cuatro hilos.

|Estado|Evidencia|
|---|---|
|Encontrados|14 TOML de CAE, raíz orquestadora por instrucciones|
|Migrados y configurados|11 adaptaciones del informe 07 más 2 nuevos locales|
|Disponible en sesión|Herramienta de delegación real por nombre de tarea y modelo heredado. No ofrece selector de perfil TOML|
|Ejecutados|/root/sports_rules, /root/backend y /root/firestore en paralelo. /root/qa al liberarse un hilo|
|Validados como tareas|10 y Cimientos2026Test, 02/05 y RestAuditTest, 03/04 y revisión independiente de 10 casos Surefire respectivamente|
|Pendiente|Carga automática y ejecución nativa individual de los 13 TOML en sesión nueva|

La raíz asignó archivos exclusivos, corrigió el conteo de tipos de semilla a siete tras revisión del especialista, ejecutó dos builds, comprobó OpenAPI y persistencia y consolidó resultados. Los agentes iniciales se lanzaron durante la migración. Sus nombres de tarea no acreditan selección automática. Ver resume.md.

## ZD-034 · Fase 2 · 2026-12-15

Codex CLI 0.177.4, multi_agent_v2 stable true según codex.cmd features list. Los avisos de permisos para alias temporales no impidieron seleccionar agent_type. La raíz contrastó nombre y descripción en los 13 TOML con el selector y la devolución individual de cada agente. Hasta tres especialistas activos, solo lectura. Selección nativa comprobada para 13 de 13. Esta prueba verifica la asignación y la lectura, sin acreditar aceptación funcional.

|Tarea|Perfil nativo|Responsabilidad y evidencia por informe|
|---|---|---|
|infra|devops|Build, 06 bloqueo del Wrapper|
|deporte|sports_rules|Cimientos, 10 victorias sin encuentros|
|control|qa|Aceptación, 06 incluye caracterizaciones|
|arq|architect|Límites, 11 acoplamiento ZD-002|
|api|backend|REST, 02 dos rutas ausentes|
|datos|firestore|Lecturas, 03 tope de 500|
|seg|security|Auth, 04 administración local sin token|
|contratos|docs_api|OpenAPI, 02 registro MVC incompleto|
|excel|excel_vba|Lotes, 05 cuatro modos pendientes|
|web|frontend|Listados, 02 falta cursor|
|guia|docs_react|Recorridos, 02 operaciones inaccesibles|
|inventario|migration|Trazabilidad, 07 migración reversible|
|usabilidad|ux_ui|Marcadores, 02 resultados fraccionarios|
