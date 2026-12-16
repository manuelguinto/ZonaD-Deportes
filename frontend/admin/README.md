# Portal administrativo local

Con el JAR del servicio ya compilado y el emulador verificado, ejecutar desde frontend en dos terminales:

1. npm.cmd run stack
2. npm.cmd run dev

Abrir http://127.0.0.1:5187/admin/ con admin y la clave ficticia ZonaLocal26! del emulador.
Seleccionar Usuarios en la barra superior. Crear una cuenta con nombre, usuario de 3 a 40 caracteres sin espacios, clave de al menos 8 caracteres, perfil y torneo. El administrador general tiene acceso a todos los torneos. Editar permite cambiar la clave, el perfil, el torneo y el estado. La cuenta propia está protegida. Salir antes de probar el acceso de otra cuenta.

Los perfiles se guardan en usuarios del emulador Firestore. Auth local conserva las credenciales. Vite gestiona sesiones en memoria y la API Java aplica permisos por torneo. Los cambios de cuenta invalidan las sesiones al siguiente acceso. Recargar requiere volver a iniciar sesión. Reiniciar los emuladores descarta los datos. Utilizar solo datos ficticios.

Ejecutar node dev/check-users.mjs con ambos procesos activos para verificar permisos. Crea una cuenta ficticia y la deja desactivada. La versión compilada conserva el acceso anterior y no contiene el servicio local de usuarios.
