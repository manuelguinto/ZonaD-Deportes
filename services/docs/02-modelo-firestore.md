# Modelo Firestore

Se implementan las 17 colecciones especificadas: deportes, categorias, equipos, jugadores,
sedes, torneos, divisiones, grupos, inscripciones, plantillas, partidos, anotaciones,
posiciones, lideres, administradores, importaciones y datosPrivados.

Cada documento conserva `id`, `activo`, `fechaCreacion`, `fechaActualizacion`, `version`
cuando corresponde. Las posiciones y líderes son colecciones calculadas.
