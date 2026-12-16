import assert from 'node:assert/strict'
import {readFile} from 'node:fs/promises'

// Reproduce las solicitudes con el transporte local de audit-local, sin leer tokens de Postman.
export async function runClients({check,admin}) {
 const file=new URL('../postman/ZonaD-Deportes.postman_collection.json',import.meta.url)
 const {item}=JSON.parse(await readFile(file,'utf8'))
 const vars={torneoId:'zd032',divisionId:'zd032-div',partidoId:'zd032-partido',
  jugadorId:'zd032-jugador',inscripcionId:'zd032-local',importacionId:'zd032-lote'}
 const expand=s=>s.replace(/{{(\w+)}}/g,(_,key)=>{
  assert.ok(Object.hasOwn(vars,key),key)
  return vars[key]
 })
 const pending=new Map(item.map(({request:r})=>{
  assert.ok(r.url.startsWith('{{baseUrl}}/api/v1/'))
  const path=expand(r.url.slice('{{baseUrl}}/api/v1/'.length))
  return [r.method+' '+path,r]
 }))
 assert.equal(pending.size,41)
 assert.equal(item.length,41)
 async function run(method,path,status=200){
  const key=method+' '+path
  const request=pending.get(key)
  assert.ok(request,key)
  pending.delete(key)
  const body=request.body && JSON.parse(expand(request.body.raw))
  const pub=path.startsWith('public/')
  if(pub) assert.equal(request.auth.type,'noauth')
  if(body) assert.ok(request.header.some(h=>h.key==='Content-Type' && h.value==='application/json'))
  return check(pub?null:admin,method,path,status,body)
 }
 async function crud(path,id){
  await run('POST',path,201)
  await run('GET',path)
  const detail=path+'/'+id
  assert.equal((await run('GET',detail)).nombre,'Demo')
  await run('PUT',detail)
  assert.equal((await run('PATCH',detail)).version,3)
  return detail
 }
 const create=(path,body)=>check(admin,'POST',path,201,body)
 const t='admin/torneos/'+vars.torneoId
 await create('admin/torneos',{id:vars.torneoId,nombre:'Demo clientes',publicado:false,estadoTorneo:'BORRADOR'})
 const team=await crud('admin/equipos','equipo-demo')
 const d=await crud(t+'/divisiones',vars.divisionId)
 const group=await crud(d+'/grupos','grupo-demo')
 await create('admin/equipos',{id:'zd032-visita',nombre:'Visita'})
 await create('admin/jugadores',{id:vars.jugadorId,nombre:'Demo'})
 await create(d+'/inscripciones',{id:vars.inscripcionId,equipoId:'equipo-demo'})
 await create(d+'/inscripciones',{id:'zd032-visita',equipoId:'zd032-visita'})
 await create(d+'/plantillas',{id:'zd032-alta',jugadorId:vars.jugadorId,inscripcionId:vars.inscripcionId})
 await create(d+'/partidos',{id:vars.partidoId,estadoPartido:'PENDIENTE',fase:'REGULAR',
  equipoLocalInscripcionId:vars.inscripcionId,equipoVisitanteInscripcionId:'zd032-visita'})
 const p=d+'/partidos/'+vars.partidoId
 await run('PATCH',p+'/reprogramar')
 await run('PUT',p+'/resultado')
 await run('PUT',p+'/anotaciones')
 await run('PATCH',p+'/finalizar')
 await run('POST',d+'/estadisticas/recalcular')
 assert.equal((await run('GET',d+'/estadisticas/validar')).valida,true)
 await run('PATCH',t+'/publicar')
 for(const key of [...pending.keys()].filter(k=>k.startsWith('GET public/'))){
  const data=await run('GET',key.slice(4))
  if(key.endsWith('/resumen')) assert.equal(data.equipos,2)
 }
 await run('PATCH',p+'/reabrir')
 await run('PATCH',p+'/cancelar')
 for(const path of ['admin/importaciones/equipos',t+'/importaciones/divisiones']){
  const result=await run('POST',path)
  assert.equal(result.registrosConError,0)
  assert.equal(result.registrosAplicados,0)
 }
 // VALIDAR no persiste historial. Un lote separado permite verificar la fila de Excel.
 await check(admin,'POST',t+'/importaciones/divisiones',200,{modo:'INSERTAR',claveLote:vars.importacionId,
  registros:[{fila:7,codigoDivision:vars.divisionId,nombre:'Duplicada',deporteId:'FUTBOL'}]})
 const history=t+'/importaciones/'+vars.importacionId
 assert.equal((await run('GET',history)).registrosConError,1)
 assert.equal((await run('GET',history+'/errores'))[0].fila,7)
 await run('PATCH',t+'/finalizar')
 for(const path of [group,d,team]) await run('DELETE',path)
 assert.deepEqual([...pending.keys()],[])
 console.log('ZD-032: 41 ejemplos Postman, resumen web y fila Excel OK')
}
