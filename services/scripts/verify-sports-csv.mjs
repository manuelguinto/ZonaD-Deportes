import {spawn} from 'node:child_process'
import {readFileSync} from 'node:fs'
import {createHash} from 'node:crypto'
import {setTimeout as pause} from 'node:timers/promises'
import {createServer} from 'node:net'
import {once} from 'node:events'
import assert from 'node:assert/strict'
import {municipales} from '../../frontend/dev/municipales.mjs'

const project='demo-zonad-audit',host='127.0.0.1'
const emulator='management/local-backup/firestore.jar'
assert.equal(createHash('sha256').update(readFileSync(emulator)).digest('hex'),'9b6498b7f62714d67f48f59b3818883cd682dbcd46b9f59511de81c97bb5166c')
const children=[]
const env=Object.fromEntries(Object.entries(process.env).filter(([k])=>/^(PATH|JAVA_HOME|SYSTEMROOT|WINDIR|TEMP|TMP|TMPDIR|LANG|LC_ALL)$/i.test(k)))
Object.assign(env,{GCLOUD_PROJECT:project,GOOGLE_CLOUD_PROJECT:project,SPRING_PROFILES_ACTIVE:'test',FIRESTORE_EMULATOR_HOST:host+':18085'})
async function start(port,args,ready){
 const socket=createServer().listen(port,host)
 await once(socket,'listening')
 await new Promise(resolve=>socket.close(resolve))
 const child=spawn('java',['-jar',...args],{env,windowsHide:true})
 children.push(child)
 child.stdout.on('data',b=>{if(b.toString().includes('ERROR'))console.error(b.toString().slice(0,280))})
 child.stderr.resume()
 for(let n=0;n<160;n++){
  if(child.exitCode!==null)throw Error('Proceso detenido')
  if(await fetch('http://'+host+':'+port+ready).then(r=>r.ok).catch(()=>false))return
  await pause(750)
 }
 throw Error('Tiempo de inicio agotado')
}
const docs=new Map()
municipales((p,d)=>docs.set(p,d))
const root='projects/'+project+'/databases/(default)/documents'
const writes=Array.from(docs,([path,data])=>({update:{name:root+'/'+path,fields:Object.fromEntries(
 Object.entries({version:1,activo:true,...data}).map(([k,v])=>[k,typeof v==='boolean'?{booleanValue:v}:typeof v==='number'?{integerValue:String(v)}:{stringValue:v}]))},currentDocument:{exists:false}}))
const games=Array.from(docs).filter(([p])=>p.includes('/partidos/')).map(([path,g])=>{
 const d=docs.get(path.split('/partidos/')[0])
 return ['Municipales Cimientos 2026',d.deporteId==='FUTBOL'?'Fútbol':'Básquetbol',d.nombre,...[g.equipoLocalInscripcionId,g.equipoVisitanteInscripcionId].map(id=>docs.get('equipos/'+id).nombre),g.fechaHoraInicio.slice(0,10),g.fechaHoraInicio.slice(11,16)]
})
const header='torneo,deporte,categoria,local,visitante,fecha,hora,'
const csv=(scores,rows)=>'\ufeff'+header+(scores?'marcadorLocal,marcadorVisitante':'equipo,dorsal,jugador,tipoAnotacion,cantidad')+'\r\n'+rows.map(r=>r.map(v=>'"'+String(v).replaceAll('"','""')+'"').join(',')).join('\r\n')+'\r\n'
const api='http://127.0.0.1:18086/api/v1/admin/torneos/municipales-2026/'
async function send(file,revision='',role='SUPER_ADMIN',expected=200,add=false){
 const kind=file.includes('tipoAnotacion')?'anotadores':file.includes('sede,jornada,activo')?'programacion':'resultados'
 const t=performance.now()
 const r=await fetch(api+'carga-csv/'+kind+'?altas='+add,{method:'POST',redirect:'error',headers:{
 'Content-Type':'text/csv;charset=UTF-8','X-Test-Role':role,'X-Test-Torneo':'municipales-2026','X-Revision-CSV':revision},body:file})
 const b=await r.json()
 assert.equal(r.status,expected,b.message)
 if(!r.ok)return
 const d=b.data
 console.log(kind,revision?'aplicar':'validar',d.filas,d.bloques,d.errores.length,Math.round(performance.now()-t)+'ms')
 return d
}
try{
 await start(18085,[emulator,'--host',host,'--port','18085','--project_id',project],'/')
 for(let i=0;i<writes.length;i+=400){
  const r=await fetch('http://127.0.0.1:18085/v1/'+root+':commit',{method:'POST',headers:{'Content-Type':'application/json',Authorization:'Bearer owner'},body:JSON.stringify({writes:writes.slice(i,i+400)})})
  assert.equal(r.status,200)
 }
 await start(18086,[process.argv[2]||'services/target/zonad-deportes-services-1.0.0.jar','--server.address='+host,'--server.port=18086'],'/actuator/health')
 if(process.argv[4]){
  const actual=await send(readFileSync(process.argv[4],'utf8'))
  assert.equal(actual.filas,386)
  assert.deepEqual(actual.errores.slice(0,3),[])
  assert.equal(actual.cambios,0)
 }
 const results=process.argv[3]?readFileSync(process.argv[3],'utf8'):csv(true,games.map(g=>[...g,1,0]))
 await send(results,'','CAPTURISTA',403)
 await send(results,'','CONSULTA_ADMIN',403)
 await send('malformado','','SUPER_ADMIN',400)
 const invalid=csv(true,[[...games[0],1,0],[...games[0],2,0],[...games.at(-1),-1,0]])
 assert.equal((await send(invalid,'fake')).errores.length,2)
 const preview=await send(results)
 assert.equal(preview.cambios,386,JSON.stringify(preview.errores.slice(0,2)))
 assert.equal(preview.bloques,1)
 const saved=await send(results,preview.revision)
 assert(saved.aplicado)
 await send(results,preview.revision,'SUPER_ADMIN',409)
 assert.equal((await send(results)).cambios,0)
 const events=csv(false,games.map(g=>[...g,g[3],7,'Prueba, "Núñez"',g[1]==='Fútbol'?'GOL':'TIRO_LIBRE',1]))
 assert((await send(events)).errores.length>0)
 await send(events,'','ADMIN_TORNEO',403,true)
 const check=await send(events,'','SUPER_ADMIN',200,true)
 assert.equal(check.errores.length,0,JSON.stringify(check.errores.slice(0,2)))
 assert(check.bloques>1)
 const imported=await send(events,check.revision,'SUPER_ADMIN',200,true)
 assert(imported.aplicado)
 assert.equal((await send(events,'','ADMIN_TORNEO')).cambios,0)
 const change=csv(true,[[...games[0],2,0]])
 const correction=await send(change,'','ADMIN_TORNEO')
 assert.equal(correction.correcciones,1)
 assert((await send(change,correction.revision,'ADMIN_TORNEO')).aplicado)
 const more=csv(false,[[...games[0],games[0][3],7,'Prueba, "Núñez"','GOL',2]])
 const corrected=await send(more)
 assert.equal(corrected.correcciones,1)
 assert((await send(more,corrected.revision)).aplicado)
 assert.equal((await send(more)).cambios,0)
 assert((await send(csv(false,[[...games[0],games[0][3],7,'Prueba, "Núñez"','GOL',3]]))).errores.length>0)
 const lower=csv(true,[[...games[0],1,0]])
 const warn=await send(lower)
 assert.equal(warn.errores.length,0)
 assert.equal(warn.advertencias.length,1)
 assert.equal(warn.advertencias[0].fila,2)
 const applied=await send(lower,warn.revision)
 assert(applied.aplicado)
 assert.equal(applied.advertencias.length,1)
 const repeat=await send(lower)
 assert.equal(repeat.cambios,0)
 assert.match(repeat.advertencias[0].mensaje,/2 a 0/)
 const fix=csv(false,[[...games[0],games[0][3],7,'Prueba, "Núñez"','GOL',1]])
 const repair=await send(fix)
 assert.equal(repair.correcciones,1)
 assert((await send(fix,repair.revision)).aplicado)
 assert.equal((await send(lower)).advertencias.length,0)
 const programming=(game,round,active=true)=>csv(true,[[...game,'Campo 3 Cimientos',round,active]])
  .replace('marcadorLocal,marcadorVisitante','sede,jornada,activo')
 const saveOnce=async(file,newGames,corrections)=>{
  const plan=await send(file)
  assert.deepEqual(plan.errores.slice(0,3),[])
  assert.equal(plan.partidosNuevos,newGames)
  assert.equal(plan.correcciones,corrections)
  assert.equal(plan.cambios,1)
  assert((await send(file,plan.revision)).aplicado)
  assert.equal((await send(file)).cambios,0)
 }
 const later=time=>[...games[0].slice(0,6),time]
 await saveOnce(programming(later('21:00'),21),1,0)
 await saveOnce(programming(later('21:20'),21),0,1)
 await saveOnce(programming(later('21:20'),21,false),0,1)
 await saveOnce(programming(later('21:20'),21),0,1)
 await saveOnce(csv(true,[[...later('21:20'),3,0]]),0,0)
 await saveOnce(csv(true,[[...later('21:20'),2,0]]),0,1)
 await saveOnce(programming(later('21:30'),21),0,1)
 assert.equal((await send(csv(true,[[...later('21:30'),2,0]]))).cambios,0)
 await saveOnce(csv(true,[[...later('22:00'),1,0]]),1,0)
 await saveOnce(programming(later('22:00'),22),0,1)
 const goal=n=>csv(false,[[...later('23:00'),games[0][3],7,'Prueba, "Núñez"','GOL',n]])
 await saveOnce(goal(1),1,0)
 await saveOnce(goal(2),0,1)
 await saveOnce(programming(later('23:00'),23),0,1)
 assert.equal((await send(goal(2))).cambios,0)
 console.log('CSV OK')
}finally{for(const child of children.reverse())child.kill()}
