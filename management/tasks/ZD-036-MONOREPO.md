# ZD-036 · Reorganización estructural de ZonaD-Deportes

Petición de trasladar íntegramente el backend a services y conservar la raíz Git y Codex, sin cambios de funcionalidad. Alcance autorizado en el repositorio local para movimientos, rutas, configuración, manuales, respaldo, emuladores y pruebas. Se conserva el avance del informe 15. No se alteran clases, contratos, datos productivos ni historial Git.

La raíz Codex con modelo heredado es responsable exclusiva de inventario, movimientos, integración y builds. migration y devops revisan la separación y rutas. QA comprueba el resultado de forma independiente. Sin motores externos. Riesgos de archivos sin seguimiento, bloqueos de Windows, rutas dependientes del directorio actual y artefactos obsoletos.

Aceptación por manifiestos SHA-256, dos verificaciones Maven offline, comparación de 46 pruebas y cobertura, 41 operaciones, ejecución local aislada, revisión de Docker según disponibilidad, perfiles, optimizador, documentación y continuidad. Evidencia en management/reports/project-structure-migration.md.
