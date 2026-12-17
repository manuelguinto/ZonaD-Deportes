# ZD-054 · Prueba independiente de componentes React

Desde la raíz, con Vite de frontend en http://127.0.0.1:5187, ejecutar `node frontend/dev/verify-notices.mjs`. Requiere Edge y Playwright del runtime Codex o PLAYWRIGHT_PATH apuntando al paquete Playwright. Node 22.14.0 y Edge sin interfaz devolvieron código 0, 22 comprobaciones verdaderas y recorrido interactivo correcto.

En 320 × 800 se montó NoticeBody en un contenedor simple y en la estructura de artículo público con CSS del portal. Las ocho plantillas mantuvieron HTML saneado, gradiente, título blanco de 26 px y esquinas de 16 px sin desbordamiento del cuerpo. Compactar la indentación conservó la altura en cada contexto. Se verificaron título, evento, fecha, hora y sede de Gran inauguración - Cimientos 2026. Una tabla con palabra larga y un PNG sintético se ajustaron al ancho disponible.

La prueba caracteriza el texto anterior con caracteres HTML literales y salto de línea. Comprueba CSS permitido y descarte de etiquetas de ejecución o incrustación, eventos, protocolo JavaScript, imagen externa, imagen sin descripción o de otro torneo, posición fija, margen negativo, ocultación y fondo remoto. En la primera ejecución las ocho plantillas activaron una advertencia incorrecta por el BODY sintético de DOMPurify. Tras el ajuste del primer filtro por la raíz, las ocho pasaron sin advertencias y se mantuvo el rechazo del caso inseguro.

En NoticeEditor se introdujo HTML rojo, se agregó texto visualmente y se verificó el retorno a HTML. Se comprobó el aviso por descripción ausente y por superar 5 MiB, la inserción mediante carga simulada, la conservación de la ruta y la imagen tras volver al modo visual a 1280 px.

Alcance de aceptación limitado a componentes con datos sintéticos y red externa bloqueada. No se publicó ni se usaron credenciales. Quedan fuera de esta prueba el flujo completo con persistencia, permisos, almacenamiento y publicación, otras combinaciones de herramientas y navegadores. Maven, emuladores y cobertura JaCoCo corresponden a la verificación de integración de la raíz.
