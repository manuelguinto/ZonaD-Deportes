# Configuración local

Usar JDK 21, Maven 3.9 y Firebase CLI. Desde la raíz Git ejecutar `Set-Location services` en ambas consolas PowerShell. En la primera ejecutar `firebase.cmd emulators:start --only firestore,auth --project demo-zonad`. Cuando ambos emuladores estén listos, ejecutar en la segunda los siguientes comandos.

```powershell
$env:SPRING_PROFILES_ACTIVE="local"
$env:FIRESTORE_EMULATOR_HOST="127.0.0.1:8081"
$env:FIREBASE_AUTH_EMULATOR_HOST="127.0.0.1:9099"
$env:GCLOUD_PROJECT="demo-zonad"
mvn -o spring-boot:run
```

La semilla local conserva registros existentes. El perfil local requiere token de Auth Emulator para operar como administrador. Sin el emulador de Auth se puede consultar la parte pública. Ver [servicios REST](04-servicios-rest.md).

Para regresión ejecutar `mvn -o clean verify` en `services` con proyecto demo y Firestore de loopback. Después ejecutar `node scripts/audit-local.mjs` con Node 22 desde ese directorio o `node services/scripts/audit-local.mjs` desde la raíz Git.

El script resuelve las rutas desde su ubicación. Usa los puertos 18080, 18081 y 19099 y el módulo Auth de Firebase CLI. El JAR verificado del informe 06 debe estar en `management/local-backup/firestore.jar` desde la raíz Git. Los registros quedan en ese mismo directorio. Si Firebase CLI está fuera de `APPDATA/npm/node_modules/firebase-tools`, indicar `FIREBASE_TOOLS_DIR`. El script inicia y cierra sus procesos sin semilla. [OpenAPI](openapi.json) conserva el puerto de auditoría.

## Continuidad de Fase 2

En una consola PowerShell nueva desde `services`, tras compilar, ejecutar únicamente los casos nuevos.

```powershell
$env:ZONAD_CONTINUITY="1"
node scripts/audit-local.mjs
```

La variable opcional ZONAD_CASE selecciona escenarios separados por comas. continuity cubre rankings, conflictos y reactivación. resumeBatch parte de un comprobante preparado. runClients prueba los ejemplos Postman por HTTP. interruption detiene y reinicia solo el proceso hijo de la API creado por el ensayo, sin detener los emuladores. Los datos son ficticios y desaparecen al cerrar el emulador. Usar una consola nueva para volver a la auditoría base.
