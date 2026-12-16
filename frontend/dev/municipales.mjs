import {readFileSync} from 'node:fs'

const calendar = JSON.parse(readFileSync(new URL('./cimientos.json',import.meta.url),'utf8'))
const basketball = JSON.parse(readFileSync(new URL('./basquet.json',import.meta.url),'utf8'))
const categories = {
  '1a. FUERZA':'Primera Fuerza', '2a. FUERZA':'Segunda Fuerza',
  'S. MASTER':'S. Máster', VETERANOS:'Veteranos', FEMENIL:'Femenil',
  PONY:'Pony', HORMIGUITAS:'Hormiguitas', JUVENIL:'Juvenil', INFANTIL:'Infantil'
}
const slug = name => name.normalize('NFD').replace(/\p{M}|\./gu,'').toLowerCase().replaceAll(' ','-')

export function municipales(add) {
  const tournament = 'torneos/municipales-2026'
  add(tournament,{nombre:'Municipales Cimientos 2026', publicado:true, estadoTorneo:'PROGRAMADO',
    zonaHoraria:'America/Mexico_City',fechaInicio:'2026-12-19',fechaFin:'2026-12-26'})
  const docs = new Map()
  const days = [...new Set(calendar.map(row=>row[0]))].sort((a,b)=>a-b)
  function schedule([day,field,time,home,away,category,grupoId,rama],index) {
    const football = typeof field==='number'
    const deporteId = football?'FUTBOL':'BASQUETBOL'
    const title = football?categories[category]:category
    const nombre = football?title:title+' '+rama[0]+rama.slice(1).toLowerCase()
    const categoriaId = slug(title)
    const base = tournament+'/divisiones/'+deporteId.toLowerCase()+'-'+slug(nombre)
    const venue = field<=4?'Cimientos':field===5?'Mi Rancho':'B'
    const sede = football?'Campo '+field+' '+venue:'Cancha '+field
    const sedeId = slug(sede)
    docs.set('sedes/'+sedeId,{nombre:sede})
    docs.set('categorias/'+categoriaId,{nombre:title})
    docs.set(base,{nombre,deporteId,categoriaId,formatoCompetencia:'LIGA',permiteEmpate:football,
      puntosVictoria:football?3:2,puntosEmpate:football?1:0,puntosDerrota:football?0:1,
      ...(rama?{rama}:category==='FEMENIL'?{rama:'FEMENIL'}:{})})
    docs.set(base+'/grupos/'+grupoId,{nombre:'Grupo '+grupoId,codigo:grupoId})
    function register(team) {
      const equipoId = slug(team)
      docs.set('equipos/'+equipoId,{nombre:team,codigo:equipoId})
      docs.set(base+'/inscripciones/'+equipoId,{equipoId,grupoId})
      return equipoId
    }
    add(base+'/partidos/rol-'+String(index+1).padStart(3,'0'),{
      grupoId,sedeId,jornada:days.indexOf(day)+1,fase:'REGULAR',
      fechaHoraInicio:'2026-12-'+day+'T'+time.padStart(5,'0')+':00-06:00',
      equipoLocalInscripcionId:register(home),equipoVisitanteInscripcionId:register(away),
      estadoPartido:'PROGRAMADO',resultadoConfirmado:false
    })
  }
  calendar.forEach(schedule)
  basketball.forEach(schedule)
  for(const [path,data] of docs) add(path,data)
}
