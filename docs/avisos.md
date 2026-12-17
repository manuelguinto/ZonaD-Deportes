# Avisos de Zona D Deportes

## Crear y editar

En Administración → Avisos, selecciona el torneo y crea un aviso o elige uno existente. Destinatarios permite todos los deportes o uno del torneo. El título admite hasta 120 caracteres incluyendo el prefijo de deporte. El mensaje admite 24 000 unidades UTF-16 incluyendo etiquetas y envoltorio. Guardar cambios conserva la fecha inicial. Los administradores del torneo y los superadministradores pueden administrar avisos. Los torneos activos sin publicar mantienen los avisos fuera del portal público.

El selector Plantillas incluye aviso general, inauguración, cambio de horario, cambio de sede, suspensión, resultados, premiación y clausura, y comunicado importante. La plantilla de inauguración carga la muestra de Cimientos 2026. Reemplazar un mensaje pide confirmación. Revisa los campos entre corchetes antes de publicar.

La barra aplica estilo a la selección o al bloque. Permite encabezados, tamaño, negrita, cursiva, subrayado, tachado, color, fondo, resaltado, alineación, listas, enlaces, citas, separadores, imágenes, deshacer, rehacer y quitar formato. El editor visual pega texto plano. Para pegar una tarjeta con formato usa HTML. En HTML escribe párrafos o br para los saltos intencionales. La sangría se trata como espacio HTML normal. La vista previa muestra la versión filtrada y permite alternar el ancho disponible con una columna móvil de hasta 360 px. El público ve el mismo componente en Resumen.

## Contrato y seguridad

GET y POST en /api/v1/admin/torneos/{torneoId}/anuncios consultan y crean avisos. PUT en la misma ruta con /{id} actualiza el aviso. GET en /api/v1/public/torneos/{torneoId}/anuncios devuelve únicamente avisos activos del torneo visible, más recientes primero. Se mantiene la subcolección torneos/{torneoId}/anuncios y los campos titulo, mensaje y fechaPublicacion. El prefijo del título dirige la presentación por deporte, no restringe la lectura pública del aviso. No incluyas información privada.

Los mensajes anteriores de texto se muestran literalmente con sus saltos. El contenido enriquecido se guarda dentro de `<div data-zd="aviso">…</div>`. En la interfaz se edita solo la parte interior. Los clientes de la API deben tratar todo mensaje como entrada no confiable. El backend analiza el fragmento con jsoup 1.24.1, Cleaner y Safelist, valida CSS y referencias y comprueba nuevamente la longitud. React usa DOMPurify 3.5.1 y reconstruye únicamente nodos autorizados dentro del contenedor. El HTML original no se inserta directamente en la página. Se mantienen React, Lucide, contentEditable y los comandos de edición del navegador. Se agregó un historial de hasta 50 estados del cuerpo en memoria. El filtrado descarta formato no permitido y puede normalizar la escritura de las etiquetas.

### Elementos y atributos

- Bloques y texto admitidos incluyen div, section, span, h1 a h6, p, br, hr, strong, b, em, i, u, s, strike, mark, blockquote, ul, ol y li.
- Las tablas admiten table, thead, tbody, tr, th y td. Las celdas aceptan colspan y rowspan de 1 a 12.
- Los enlaces a admiten href absoluto HTTP o HTTPS sin credenciales. Las imágenes img necesitan texto alt y src de la ruta de imágenes del torneo con UUID. La ruta se comprueba también en el servidor. Se excluyen recursos remotos, data, scripts, eventos, SVG, marcos, formularios, clases, IDs y hojas de estilo. El editor convierte atributos de formato heredados de los comandos del navegador a estilos permitidos.
- style se filtra por declaración. No se admiten reglas CSS, variables, URL, código, posicionamiento libre, z-index, dimensiones verticales fijas, márgenes negativos ni !important. El cuerpo aísla la pintura y ajusta palabras, imágenes y tablas al espacio disponible.

### CSS aceptado

| Propiedades | Valores |
| --- | --- |
| color, background-color, border-color | Colores estándar por nombre, hexadecimal, rgb, rgba, hsl y hsla con comas |
| background, background-image | linear-gradient de 2 a 5 colores con ángulo o dirección sencilla y porcentajes opcionales. background admite también color plano |
| font-family | Arial, Verdana, Georgia, system-ui, sans-serif, serif o monospace, con reserva genérica opcional |
| font-size, font-weight, font-style | 10 a 40 px, normal o bold o centenas de 100 a 900, normal o italic |
| text-align, text-decoration, text-transform | left, center, right, justify, start, end. underline, line-through, none. uppercase, lowercase, capitalize, none |
| letter-spacing, line-height | 0 a 4 px y factor de 1 a 2 |
| padding, margin, variantes por lado, gap | 0 a 32 px, gap admite hasta dos valores |
| border, variantes por lado | 0, none o ancho de un dígito en px, solid, dashed, dotted o double y color |
| border-width, border-style, border-radius, border-collapse | 0 a 8 px, estilos anteriores o none, 0 a 999 px, collapse o separate |
| width, max-width | 1 a 100 % o 1 a 1200 px. Para móviles usa width al 100 % y limita max-width |
| box-shadow | Una sombra con desplazamientos de hasta 24 px por eje, desenfoque de 0 a 48 px, expansión de 0 a 12 px, color opcional al principio o final, o none |
| display, flex-direction, flex-wrap | inline, inline-block, block, flex, inline-flex. column o row. wrap |
| justify-content, align-items, vertical-align | center, flex-start, flex-end, space-between, space-around o space-evenly. center, flex-start, flex-end o stretch. top, middle, bottom o baseline |

Las longitudes de tipografía, márgenes, relleno, separación, radio y grosor también admiten rem tomando 16 px como base de validación. El cero puede escribirse sin unidad.

## Imágenes locales y propuesta Cloud

Insertar imagen permite elegir PNG o JPEG y escribir una descripción. Editar imagen permite cambiar su descripción, reemplazarla o quitarla. El servicio acepta hasta 5 MiB antes y después de recodificar, 4096 px por lado y 8 millones de píxeles. Comprueba el tipo y decodifica la imagen, vuelve a codificarla y asigna un UUID. El editor usa una URL temporal para la vista previa. Firestore recibe únicamente la referencia.

El adaptador local exige perfil test, proyecto demo-zonad-audit, emulador y origen de red de loopback. La carpeta de imágenes es management/local-backup/notice-images. POST en la ruta administrativa de avisos con /imagenes recibe bytes y devuelve id y url. GET y DELETE con /imagenes/{id} permiten consultar o retirar un borrador. La ruta pública equivalente de lectura exige una referencia en un aviso activo de un torneo publicado. La edición retira archivos sustituidos si no quedan referencias. El editor intenta limpiar descartes al guardar, cancelar o salir. Un cierre abrupto puede dejar un borrador sin referencias. No hay caducidad automática. La limpieza coordina una sola JVM y la lectura pública local revisa referencias por torneo.

Para producción se propone un bucket privado de Google Cloud Storage con el mismo servicio Java como único escritor, manteniendo los permisos por torneo. Firebase Storage es una alternativa si posteriormente se necesita carga directa del cliente, con reglas específicas por torneo y retención. La alternativa con Java reutiliza la autorización actual y evita publicar direcciones permanentes de descarga. Separar borradores y objetos confirmados, usar referencias por UUID y generación, reconciliar borradores sin uso con un proceso periódico y validar referencias compartidas antes de borrar. Sustituir el recorrido de todos los avisos por un índice de referencias. Revisar región, retención, permisos mínimos de la cuenta de servicio, almacenamiento, operaciones, transferencia y límites de gasto antes de habilitarlo. No se creó infraestructura, no se habilitaron servicios y no se desplegó en Cloud. El adaptador de archivos está desactivado fuera del perfil local de prueba.
