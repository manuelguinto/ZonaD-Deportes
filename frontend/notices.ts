// El contrato de anuncios conserva el título completo en todos los clientes.
export const destinations = [
  {id:'FUTBOL',nombre:'Fútbol'},
  {id:'BASQUETBOL',nombre:'Básquetbol'},
  {id:'VOLEIBOL',nombre:'Voleibol'}
]
export const prefix=(id:string)=>id?'[Aviso · '+destinations.find(d=>d.id===id)!.nombre+'] ':''
export function visible(title:string,sport?:string){
  const destination=destinations.find(d=>title.startsWith(prefix(d.id)))
  return !destination || destination.id===sport
}
