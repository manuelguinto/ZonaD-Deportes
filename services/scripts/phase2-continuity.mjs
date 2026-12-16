import assert from 'node:assert/strict'

export async function continuity({check,admin,manager,t,base}) {
 const divisions=t+'/divisiones'
 const post=(path,data)=>check(manager,'POST',path,201,data)
 const get=path=>check(manager,'GET',path,200)
 const create=(collection,id)=>check(admin,'POST','admin/'+collection,201,{id,nombre:id})
 for(const id of ['e1','e2']){
  await create('equipos',id)
  await create('jugadores','j'+id)
 }
 await create('sedes','s1')
 const match={estadoPartido:'PENDIENTE',equipoLocalInscripcionId:'e1',equipoVisitanteInscripcionId:'e2',fase:'REGULAR'}
 for(const sport of ['FUTBOL','BASQUETBOL']){
  const scope=divisions+'/'+sport
  await post(divisions,{id:sport,deporteId:sport,nombre:sport})
  for(const id of ['e1','e2']){
   await post(scope+'/inscripciones',{id,equipoId:id})
   await post(scope+'/plantillas',{id,jugadorId:'j'+id,inscripcionId:id})
  }
  const game=scope+'/partidos/p'
  await post(scope+'/partidos',{...match,id:'p'})
  const football=sport==='FUTBOL'
  for(const [team,quantity] of [['e1',2],['e2',1]])
   await check(manager,'PUT',game+'/anotaciones',200,{id:team,jugadorId:'j'+team,inscripcionId:team,
     tipoAnotacion:football?'GOL':'TRIPLE',cantidad:quantity})
  await check(manager,'PUT',game+'/resultado',200,{marcadorLocal:football?2:6,marcadorVisitante:football?1:3,
    detalleAnotacionesCompleto:true})
  const leaders=await get(scope+'/lideres')
  assert.equal(leaders.length,2)
  for(const [team,rank] of [['e1',1],['e2',2]]){
   const player=leaders.find(l=>l.jugadorId==='j'+team)
   assert.equal(player.posicionRanking,rank)
   if(football) assert.equal(player.goles,3-rank)
   else {
    assert.equal(player.totalPuntos,3*(3-rank))
    assert.equal(player.totalCanastas,3-rank)
    assert.equal(player.posicionPuntos,rank)
    assert.equal(player.posicionCanastas,rank)
   }
  }
  await check(manager,'PATCH',game+'/cancelar',200)
  assert.deepEqual(await get(scope+'/lideres'),[])
  console.log(sport,'ranking individual y retiro tras cancelar OK')
 }
 async function race(requests){
  const codes=await Promise.all(requests.map(async ([path,data])=>{
   const res=await fetch(base+'/api/v1/'+path,{method:'POST',headers:{
    Authorization:'Bearer '+manager,'Content-Type':'application/json'},body:JSON.stringify(data)})
   await res.arrayBuffer()
   return res.status
  }))
  assert.deepEqual(codes.sort(),[201,409])
 }
 const registrations=divisions+'/d/inscripciones'
 await race(['a','b'].map(id=>[registrations,{id,equipoId:'e1'}]))
 assert.equal((await get(registrations)).length,1)
 const slot={...match,id:'same',estadoPartido:'PROGRAMADO',sedeId:'s1',
  fechaHoraInicio:'2026-12-22T09:00:00-06:00',fechaHoraFin:'2026-12-22T10:00:00-06:00'}
 await post(divisions,{id:'otra',deporteId:'FUTBOL',nombre:'Otra'})
 for(const id of ['e3','e4']){
  await create('equipos',id)
  await post(divisions+'/otra/inscripciones',{id,equipoId:id})
 }
 const paths=['FUTBOL','otra'].map(d=>divisions+'/'+d+'/partidos')
 const other={...slot,id:'other',equipoLocalInscripcionId:'e3',equipoVisitanteInscripcionId:'e4'}
 await race([[paths[0],slot],[paths[1],other]])
 const games=(await Promise.all(paths.map(get))).flat()
 assert.equal(games.filter(g=>g.sedeId==='s1').length,1)
 const winner=games.find(g=>g.sedeId==='s1').id==='same'?0:1
 const inactive=paths[winner].slice(0,-'/partidos'.length)
 await check(manager,'DELETE',inactive,200)
 await post(paths[1-winner],winner===0?other:slot)
 await check(manager,'PATCH',inactive,409,{activo:true})
 assert.equal((await get(inactive)).activo,false)
 console.log('Reactivacion con conflicto de sede rechazada OK')
 console.log('Competencia entre altas y entre divisiones por sede OK')
}
