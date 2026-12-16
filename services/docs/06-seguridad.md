# Seguridad

Las rutas públicas no exigen autenticación. Las rutas administrativas exigen un Bearer token
Firebase en producción y validan custom claims por rol. Los despliegues usan Application Default
Credentials. Firestore rechaza acceso directo mediante reglas deny-by-default.

Excel VBA debe solicitar tokens temporales de usuario y nunca almacenar credenciales.
