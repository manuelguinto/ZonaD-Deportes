# Fase 2 · Continuidad de ZD-028, 029, 031 y 032

Se conserva el permiso de ZD-023-FASE2. Trabajo local con Codex y modelo heredado, sin Gemini. La raíz integró los cambios Java, pruebas y scripts de continuidad. Los perfiles firestore y qa revisaron los riesgos y docs_api preparó el recorrido de contratos y corrigió la colección. Los tres reintentaron tras agotar inicialmente la cuota. Máximo cuatro hilos, sin historial heredado y sin compilaciones paralelas.

## Optimización comprobada

Desde la raíz, en PowerShell, usar el intérprete aislado del lanzador del proyecto.

```powershell
$python = "$HOME/.cache/codex-runtimes/codex-primary-runtime/dependencies/python/python.exe"
& $python -I -B -X utf8 agentes/token-optimizer/optimizer.py estado
& $python -I -B -X utf8 agentes/token-optimizer/optimizer.py leer AGENTS.md --modo indice
& $python -I -B -X utf8 agentes/token-optimizer/optimizer.py leer scripts/phase2-continuity.mjs --modo buscar --patron 'race('
```

Resultado real del kit 1.3.0 con Python 3.12.14, perfil determinista. El índice devolvió 264 caracteres de 2262. La búsqueda encontró las tres referencias previstas. Se comprobaron estado y consultas. No se ejercitó la edición del kit. AGENTS.md contiene reglas de entradas mínimas y cuatro hilos, sin sección específica de Token Optimizer. El adaptador excluye status y reports y su lista de áreas no contempla src. Se usaron extractos puntuales fuera de su alcance. Se conservaron sus controles.

## Validación focalizada

El control 14 conserva la línea base. Usar el entorno demo y loopback del informe 14 para Maven. La raíz ejecuta mvn -o clean verify. El modo siguiente arranca sus propios emuladores y evita la auditoría base.

```powershell
$env:ZONAD_CONTINUITY='1'
node scripts/audit-local.mjs *> management/local-backup/continuidad-e2e.log
```

El emulador detectó una lectura posterior a escritura al actualizar un partido. Se aplazó la escritura del documento común de torneo hasta terminar las lecturas y operaciones de la transacción. La recuperación de lotes se contrasta con un fallo simulado tras 100 de 101 filas en Mockito y un comprobante parcial sintético en Firestore. VALIDAR se prueba con cero, 10 000 y 10 001 filas. El límite de 10 000 se prueba con duplicados, no como medición de rendimiento de 10 000 altas únicas.

## Contraste de la raíz y QA

Surefire en nueve suites confirmó 46 pruebas aprobadas sin fallos, errores ni omisiones. JaCoCo registró 706 de 1137 líneas (62,1 %) y 471 de 903 ramas (52,2 %). Registro de Maven en management/local-backup/continuidad.log. Los datos de cobertura no incluyen los procesos E2E.

El archivo continuidad-e2e.log acredita la reanudación preparada y la ejecución de 41 solicitudes de Postman por HTTP. Se comprobó el resumen para web y la devolución de errores por fila para Excel con datos sintéticos. No se inició un portal ni se ejecutaron macros.

Las cuatro primeras líneas de continuidad-corte.log acreditan clasificaciones individuales de ambos deportes, retiro al cancelar, exclusión de inscripciones simultáneas y rechazo de doble reserva entre divisiones. La carrera de sede usa equipos e identificadores de partido diferentes. Se comprobó que reactivar una división no restablece el solape. La prueba Java adicional contrasta inscripciones distintas de un mismo equipo en dos divisiones. Se coordina la escritura con un documento de torneo compartido dentro de la transacción. Solo se ha probado en emulador, sin garantías de rendimiento en producción.

El primer corte real dejó un bloqueo de transacción en el emulador y devolvió 409 CONFLICTO_VERSION. El cliente de prueba conserva los datos originales, verifica avance y hash y aplica esperas crecientes acotadas. La reanudación la solicita el cliente. No se añadió un proceso automático de recuperación en el servidor.

El ensayo aislado ZONAD_CASE=interruption terminó con código 0. Se detuvo la API después de la primera fila y se mantuvieron Auth y Firestore activos. Tras reiniciar se recuperaron las 40 filas, todas con versión 1. Evidencia en management/local-backup/continuidad-reintento.log. El segundo ensayo no necesitó agotar ni ejercitar los reintentos por conflicto. Para reproducir el otro grupo usar ZONAD_CASE=continuity,resumeBatch,runClients con ZONAD_CONTINUITY=1.

Quedan dos bloqueos locales. Docker no encuentra la tubería dockerDesktopLinuxEngine y no hay diagnósticos exportados del IDE. No se cambió la configuración del equipo.
