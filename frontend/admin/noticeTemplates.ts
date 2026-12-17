function card(name:string,title:string,headline:string,description:string,details:string,accent='#08766c'){
  const html=`<section style="background-color:#f2f7fc;border:1px solid #c7daee;border-radius:16px;padding:12px">
    <div style="background:linear-gradient(125deg,#092e59,#175eac);padding:18px;border-radius:12px">
      <strong style="display:inline-block;background-color:${accent};color:#ffffff;padding:4px 8px;border-radius:6px;font-size:12px;letter-spacing:1px">ZONA D · DEPORTES</strong>
      <h2 style="color:#ffffff;font-size:26px;line-height:1.15;margin:12px 0 0">${headline}</h2>
    </div>
    <p style="color:#103960;font-size:17px;font-weight:700;margin:16px 8px">${description}</p>
    <div style="border-left:4px solid ${accent};background-color:#ffffff;color:#113856;padding:12px;border-radius:6px">${details}</div>
  </section>`
  return {name,title,html}
}

export const noticeTemplates=[
  card('Aviso general','Información de la jornada','Próxima jornada','Consulta los detalles antes de salir.',
    '<strong>Fecha y hora</strong> · [día y hora]<br><strong>Sede</strong> · [lugar]'),
  card('Inauguración de torneo','Gran inauguración - Cimientos 2026','Gran inauguración - Cimientos 2026',
    'LXVI Juegos Municipales Deportivos y Culturales',
    '<strong>Fecha</strong> · 18 de diciembre de 2026<br><strong>Hora</strong> · 4:30 p. m.<br><strong>Lugar</strong> · Cancha de básquetbol','#be1837'),
  card('Cambio de horario','Cambio de horario','Nuevo horario','[Equipo local] vs. [Equipo visitante]',
    '<s>Antes · [hora anterior]</s><br><strong>Ahora · [hora nueva]</strong><br>[Fecha y sede]'),
  card('Cambio de sede','Cambio de sede','Nueva sede','La jornada del [fecha] cambia de sede.',
    '<strong>[Nombre de la cancha]</strong><br>[Dirección y referencia]<br>Inicio · [hora]'),
  card('Suspensión de partidos','Suspensión de partidos','Jornada suspendida','Se suspenden los partidos del [fecha] por [motivo].',
    '<strong>Categorías afectadas</strong> · [categorías]<br>[Información sobre reprogramación]','#be1837'),
  card('Resultados deportivos','Resultados deportivos','Marcador final','[Deporte] · [Categoría] · [Fecha]',
    '<p style="text-align:center;font-size:18px">[Local] <strong style="color:#175eac">0 – 0</strong> [Visitante]</p>'),
  card('Premiación y clausura','Premiación y clausura','Celebremos la final','Te invitamos a la entrega de premios de [torneo].',
    '<strong>[Fecha y hora]</strong><br>[Sede]<br>[Programa de la ceremonia]','#905602'),
  card('Comunicado importante','Comunicado importante','Atención, equipos','[Asunto del comunicado]',
    '<strong>[Medida que se debe tomar]</strong><br>Plazo · [fecha y hora]<br>[Canal oficial de consultas]','#be1837')
]
