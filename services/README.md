# ZonaD-Deportes Services

Backend REST para la administración de torneos deportivos, construido con Java 21 y Spring Boot 3.5.

## Requisitos

- Java 21
- Maven 3.9 o Maven Wrapper
- Firebase CLI para los emuladores y Node 22 para la auditoría

Desde la raíz Git ejecuta `Set-Location services` en cada consola PowerShell. Los comandos siguientes parten de ese directorio. Maven en modo offline requiere las dependencias y los plugins en caché.

## Ejecución local con Firestore Emulator

```powershell
# Consola 1
firebase.cmd emulators:start --only firestore,auth --project demo-zonad
```

Espera a que ambos emuladores estén listos. En la segunda consola define las variables antes de arrancar Spring. Consulta [.env.example](.env.example) para el puerto, los orígenes permitidos y la zona horaria.

```powershell
$env:SPRING_PROFILES_ACTIVE="local"
$env:FIRESTORE_EMULATOR_HOST="127.0.0.1:8081"
$env:GCLOUD_PROJECT="demo-zonad"
$env:FIREBASE_AUTH_EMULATOR_HOST="127.0.0.1:9099"
mvn -o spring-boot:run
```

- API: http://localhost:8080
- Swagger: http://localhost:8080/swagger-ui.html
- Health: http://localhost:8080/actuator/health

## Seguridad local

Usar Authorization Bearer con ID token de Auth Emulator del proyecto demo y claims role y torneoId. Local sin Auth rechaza accesos administrativos. Las cabeceras X-Test-Role y X-Test-Torneo requieren perfil test con simulación activa y sin Auth Emulator. Ver [servicios REST](docs/04-servicios-rest.md).

No se realizan despliegues ni se crean recursos productivos con esta implementación.

## Construcción y pruebas

Detén Spring con Ctrl+C y conserva las variables de loopback y del proyecto demo para Maven. Revisa los informes Surefire en `target/surefire-reports/` y la cobertura JaCoCo en `target/site/jacoco/index.html`.

```powershell
mvn -o clean verify
# Node 22, Firebase CLI instalado y JAR verificado del informe 06
node scripts/audit-local.mjs
```

Desde la raíz Git, con las mismas variables, los equivalentes son `mvn -o -f services/pom.xml clean verify` y `node services/scripts/audit-local.mjs`. Consulta [configuración local](docs/09-configuracion-local.md) para la auditoría aislada y los casos de continuidad.

## Docker

Con motor local disponible, construye la imagen desde `services`. Desde la raíz Git sustituye el punto final por `./services`.

```powershell
docker build -t zonad-deportes-services:1.0.0 .
```

## Paquetes y contratos

En [mx.zonad.deportes](src/main/java/mx/zonad/deportes/), `publico` y `admin` exponen `/api/v1/public` y `/api/v1/admin`. Los paquetes `estadistica` e `importacion` contienen la lógica deportiva y de carga. La infraestructura se distribuye entre `repository`, `config`, `security`, `common` y `exception`.

Consulta [OpenAPI](docs/openapi.json) o la especificación local en [/v3/api-docs](http://localhost:8080/v3/api-docs). En Postman importa los dos JSON de [postman](postman/), selecciona ZonaD Local y ajusta `baseUrl` al puerto de Spring.

- [Arquitectura](docs/01-arquitectura.md), [Firestore](docs/02-modelo-firestore.md), [índices](docs/11-indices-firestore.md) y [seguridad](docs/06-seguridad.md)
- [Estadísticas](docs/08-motor-estadisticas.md) y [ejemplos JSON](docs/12-ejemplos-json.md)
- Documentación compartida de [datos](../docs/03-diccionario-datos.md), [reglas](../docs/05-reglas-negocio.md) y [Excel](../docs/07-carga-masiva-excel.md)
