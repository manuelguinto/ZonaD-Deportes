# Inventario de origen · 15 diciembre 2026
Se verificó C:/ZONAD/CAE-2.0 en lectura. AGENTS.md §§3 y flujo final asignan gestión, selección de motor, revisión y cierre a la sesión principal. .codex/config.toml pide workspace-write, on-request, multi_agent_v2 y cuatro hilos. Bajo .codex/agents cada nombre identifica un TOML con name, description y developer_instructions. Sin modelo, esfuerzo, herramientas ni permisos particulares declarados por perfil. Heredan sesión, políticas y herramientas disponibles. No se encontró directorio de perfiles globales ~/.codex/agents ni dependencia explícita de perfiles externos.

|Perfil de origen|Ámbito y adaptación|
|---|---|
|architect|Define límites del monolito modular, dependencias, contratos y decisiones reversibles. Revisa aislamiento entre torneos y compatibilidad con ambos clientes.|
|backend|Implementa Java 21, Spring Boot, REST y validaciones de dominio. Sigue cada flujo de DTO a persistencia y cubre errores con JUnit.|
|devops|Verifica Maven, Docker, perfiles, emuladores y preparación para Cloud Run. Documenta comandos reproducibles y aislamiento local.|
|docs_api|Mantén OpenAPI, contratos JSON, errores, Postman y ejemplos sintéticos para web y Excel. Contrasta rutas con Spring.|
|docs_react|Documenta recorridos públicos y administrativos por rol, accesibilidad móvil y estados vacíos. Verifica cada paso con frontend.|
|excel_vba|Revisa plantillas XLSM, correspondencia de hojas con REST, lotes, idempotencia y errores por fila. Centraliza reglas en backend.|
|frontend|Diseña portales React, TypeScript y Tailwind mobile first. Separa vistas públicas y administración. Usa contratos versionados.|
|migration|Inventaría sistemas existentes, compatibilidad y trazabilidad. Prepara migraciones reversibles con respaldo y pruebas de reconciliación.|
|qa|Valida independientemente requisitos con JUnit, Mockito, MockMvc y emuladores. Distingue caracterización de aceptación y reporta cobertura JaCoCo.|
|security|Audita defensivamente Firebase Auth, roles por torneo, publicación, proyecciones de menores, CORS, logs y separación de perfiles. Exige casos negativos.|
|ux_ui|Evalúa navegación móvil, accesibilidad, lectura de marcadores y personalización por torneo. Documenta estados y criterios visuales.|
|arduino|Firmware excluido|
|docs_arduino|Manuales de hardware excluidos|
|docs_biometric|Guía de lector excluida|

Contrato común de los 14 perfiles según AGENTS.md y definiciones locales. La raíz registra misión y plan en management/tasks, asigna alcance y archivos, recibe resultados en español, integra informes en management/reports y mantiene estado y continuidad en management/status. Comunicación con la raíz, sin subdelegación. Dependencias por función en la tabla. Las guías y automatizaciones están en docs y scripts, con scripts/multimotor, pruebas en tests/multimotor y optimización de contexto. No aparecen .agents, agents, skills, prompts u orchestration en la raíz. No se encontró perfil o plantilla ejecutable de fábrica de proyectos en el inventario ni referencia inequívoca en Markdown/TOML. migration gestiona transición, no inicialización. No hay perfiles independientes de PM, revisor, orquestador o Firestore.
