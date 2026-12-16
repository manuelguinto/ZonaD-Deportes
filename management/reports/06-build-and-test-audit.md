# Compilación y pruebas · Windows
java -version dio 21.0.5 y mvn -version Apache Maven 3.9.16 sobre ese JDK. .\mvnw.cmd -version falla antes de Maven. PowerShell ConstrainedLanguage bloquea [Scriptblock]::Create en el lanzador híbrido con MethodInvocationNotSupportedInConstrainedLanguage y Cannot start maven from wrapper. No se alteraron políticas. Usar mvn -o clean verify desde la raíz con caché disponible. Los 16 avisos del IDE no estaban exportados y no se reprodujeron como errores de compilación.

Dos ejecuciones limpias BUILD SUCCESS. Original 2/2, ampliada 10/10 en Surefire (3.5.4). Cero fallos, errores y omitidas en ambas. JAR target/zonad-deportes-services-1.0.0.jar. Failsafe sin configurar ni informes. Ver target/surefire-reports, target/site/jacoco/index.html y management/local-backup/{base.log,base.csv,audit.log}. Avisos de Mockito por carga dinámica de agente y de Spring por dos PATCH ignorados. Los dos tests iniciales solo cubrían líneas de FutbolStrategy y BasquetbolStrategy. Cuatro Cimientos2026Test con doble local y cuatro RestAuditTest con MVC aislado y Mockito documentan comportamiento, incluidos defectos. No convertir estas expectativas en requisitos.

|Paquete|Líneas iniciales|Ramas iniciales|Líneas finales|Ramas finales|Cero líneas al final|
|---|---|---|---|---|---|
|deportes|0/3 (0.0%)|—|0/3 (0.0%)|—|ZonaDDeportesApplication|
|Total|48/531 (9.0%)|22/244 (9.0%)|189/531 (35.6%)|88/244 (36.1%)|ZonaDDeportesApplication, SecurityConfig, FirebaseTokenFilter, TraceIdFilter, PageResult, GlobalExceptionHandler, BusinessException, FirebaseConfig, FirestoreConfig, OpenApiConfig, LocalSeed|
|security|0/52 (0.0%)|0/20 (0.0%)|0/52 (0.0%)|0/20 (0.0%)|SecurityConfig, FirebaseTokenFilter|
|common|0/14 (0.0%)|0/4 (0.0%)|3/14 (21.4%)|0/4 (0.0%)|TraceIdFilter, PageResult|
|exception|0/16 (0.0%)|0/2 (0.0%)|0/16 (0.0%)|0/2 (0.0%)|GlobalExceptionHandler, BusinessException|
|estadistica|48/123 (39.0%)|22/64 (34.4%)|114/123 (92.7%)|47/64 (73.4%)||
|config|0/53 (0.0%)|0/12 (0.0%)|0/53 (0.0%)|0/12 (0.0%)|FirebaseConfig, FirestoreConfig, OpenApiConfig, LocalSeed|
|admin|0/96 (0.0%)|0/56 (0.0%)|3/96 (3.1%)|0/56 (0.0%)||
|importacion|0/81 (0.0%)|0/60 (0.0%)|65/81 (80.2%)|41/60 (68.3%)||
|publico|0/32 (0.0%)|0/10 (0.0%)|1/32 (3.1%)|0/10 (0.0%)||
|repository|0/61 (0.0%)|0/16 (0.0%)|3/61 (4.9%)|0/16 (0.0%)||

Suma de contadores por clase en jacoco.csv, cubierto sobre cubierto más omitido. Sin ramas se indica —. Una línea de constructor ejecutada no demuestra cobertura del flujo.

## Integración separada de JaCoCo
Se descargó el JAR oficial cloud-firestore-emulator-v1.22.0.jar desde https://storage.googleapis.com/firebase-preview-drop/emulator/ y se verificó contra SHA256 de downloadableEmulatorInfo.json de Firebase CLI. Guardar como management/local-backup/firestore.jar. Con puertos 18080 y 18081 libres y Node 22 ejecutar node scripts/audit-local.mjs tras compilar. En esta auditoría se pasó management/local-backup/base.jar como argumento para usar la copia del build original. Ambos procesos se cierran al terminar. Proyecto demo-zonad-audit, loopback, perfil test con autenticación simulada, sin semilla local.

OpenAPI devolvió 39 operaciones. Bajo /api/v1/admin/deportes, POST audit 201 versión 1, GET individual y lista 200, PUT y PATCH 200 con relecturas de nombre y versiones 2 y 3, DELETE 200 y GET posterior activo=false versión 4. Seis pares de método y ruta, nueve solicitudes de negocio. Confirma escritura y recuperación por SDK en emulador, sin acreditar persistencia tras reinicio, autenticación Firebase, las demás colecciones ni reglas de negocio. No se contactó una base remota.

Se repitió el recorrido completo con el JAR final de target y la aserción de 39 operaciones OpenAPI. Las nueve respuestas coincidieron con la línea base. La comparación de src/main y pom.xml con el archivo original extraído no mostró diferencias.
