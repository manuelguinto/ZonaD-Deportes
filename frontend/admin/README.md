# Portal administrativo local

Con el JAR del servicio ya compilado y el emulador verificado, ejecutar desde frontend en dos terminales:

1. npm.cmd run stack
2. npm.cmd run dev

Abrir http://127.0.0.1:5187/admin/ con admin y la clave ficticia ZonaLocal26! del emulador.
Seleccionar Usuarios en la barra superior. Crear una cuenta con nombre, usuario de 3 a 40 caracteres sin espacios, clave de al menos 8 caracteres, perfil y torneo. El administrador general tiene acceso a todos los torneos. Editar permite cambiar la clave, el perfil, el torneo y el estado. La cuenta propia está protegida. Salir antes de probar el acceso de otra cuenta.

Los perfiles se guardan en usuarios del emulador Firestore. Auth local conserva las credenciales. Vite gestiona sesiones en memoria y la API Java aplica permisos por torneo. Los cambios de cuenta invalidan las sesiones al siguiente acceso. Recargar requiere volver a iniciar sesión. Reiniciar los emuladores descarta los datos. Utilizar solo datos ficticios.

Ejecutar node dev/check-users.mjs con ambos procesos activos para verificar permisos. Crea una cuenta ficticia y la deja desactivada. Hosting usa correo y clave de Firebase con permisos zonadRole. La gestión de usuarios permanece local.

## Vista guiada en desarrollo local

1. En Torneos, crea un torneo con su nombre o abre uno existente. Editar cambia el nombre. Dar de baja requiere confirmación.
2. En Deporte y categorías, elige fútbol o básquetbol. Se vincula al torneo al guardar la primera categoría del deporte. Puedes reutilizar una categoría del catálogo o escribir un nombre. Si limitas la edad, indica la fecha de corte.
3. En Equipos, confirma el torneo, deporte y categoría. Selecciona un equipo existente o crea uno. Repite para el rival.
4. En Jugadores, selecciona equipo, nombre y número. Para categorías con edad restringida se solicita la fecha de nacimiento en el registro privado.
5. En Calendario, selecciona local, visitante, fecha y hora del dispositivo, jornada, sede y estado. La lista permite activar o desactivar partidos programados.
6. En Resultados, selecciona el partido y guarda el marcador. Agrega cada anotación seleccionando equipo, dorsal, tipo y cantidad. Las anotaciones no modifican el marcador.

El administrador general gestiona los catálogos. Las cuentas de torneo ven únicamente su ámbito, con dorsal para identificar jugadores. Avisos permite a los administradores generales y de torneo publicar para todos los deportes o para uno del torneo. Voleibol queda pendiente de las reglas deportivas del backend.

