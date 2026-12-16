import assert from 'node:assert/strict'
import {setTimeout as wait} from 'node:timers/promises'

// Stop only the API child spawned by this audit. Firestore and Auth retain their demo state.
export async function interruption({check,manager,t,base,restartApi}){
 const path=t+'/importaciones/grupos'
 const claveLote='corte-real'
 const history=t+'/importaciones/'+claveLote
 const registros=Array.from({length:40},(_,i)=>({
  codigoDivision:'d',codigoGrupo:'corte-'+i,nombre:'Grupo '+i
 }))
 const body={modo:'INSERTAR',claveLote,registros}
 const headers={Authorization:'Bearer '+manager,'Content-Type':'application/json'}
 const url=base+'/api/v1/'
 const flight=fetch(url+path,{method:'POST',headers,body:JSON.stringify(body)})
  .then(r=>r.status,()=>0)
 let saved
 for(let i=0;i<100;i++){
  await wait(50)
  const response=await fetch(url+history,{headers})
  const json=await response.json()
  if(response.status===404) continue
  assert.equal(response.status,200)
  if(json.data.procesados>0){saved=json.data; break}
 }
 assert.equal(saved?.estado,'EN_PROCESO')
 assert.ok(saved.procesados<registros.length)
 await restartApi()
 assert.equal(await flight,0)
 const partial=await check(manager,'GET',history,200)
 assert.equal(partial.estado,'EN_PROCESO')
 assert.ok(partial.procesados>=saved.procesados && partial.procesados<registros.length)
 // A killed client can leave an in-flight transaction locked until the emulator expires it.
 // Retry only transient version conflicts, with the exact same request and checkpoint.
 let result
 for(let attempt=0;attempt<5;attempt++){
  const response=await fetch(url+path,{method:'POST',headers,body:JSON.stringify(body)})
  const reply=await response.json()
  if(response.status===200){result=reply.data;break}
  assert.equal(response.status,409)
  assert.equal(reply.code,'CONFLICTO_VERSION')
  const current=await check(manager,'GET',history,200)
  assert.equal(current.estado,'EN_PROCESO')
  assert.equal(current.hashContenido,partial.hashContenido)
  assert.ok(current.procesados>=partial.procesados)
  console.log('Conflicto temporal, avance conservado',current.procesados)
  await wait(2000*2**attempt)
 }
 assert.ok(result,'Se agotaron los reintentos del mismo lote')
 assert.equal(result.estado,'COMPLETADA')
 assert.equal(result.registrosAplicados,registros.length)
 assert.equal(result.registrosConError,0)
 const groups=await check(manager,'GET',t+'/divisiones/d/grupos',200)
 const imported=groups.filter(row=>row.id.startsWith('corte-'))
 assert.equal(imported.length,registros.length)
 assert.ok(imported.every(row=>row.version===1))
 console.log('API interrumpida tras',partial.procesados,'filas. Recuperadas 40/40 sin reescrituras')
}
