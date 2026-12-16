import {spawn} from 'node:child_process'
import {openSync,readFileSync,writeFileSync} from 'node:fs'
import {createHash} from 'node:crypto'
import {setTimeout as wait} from 'node:timers/promises'
import assert from 'node:assert/strict'
import {startAuth,token} from './phase2-auth.mjs'
import {fileURLToPath} from 'node:url'
import {resolve} from 'node:path'
const services=fileURLToPath(new URL('../',import.meta.url))
const dir=fileURLToPath(new URL('../../management/local-backup/',import.meta.url))
const host='127.0.0.1', project='demo-zonad-audit'
assert.equal(createHash('sha256').update(readFileSync(dir+'firestore.jar')).digest('hex'),'9b6498b7f62714d67f48f59b3818883cd682dbcd46b9f59511de81c97bb5166c')
const children=[]
let auth
async function start(name,jar,args,ready){
 const fd=openSync(dir+name+'.log','w')
 const child=spawn('java',['-jar',jar,...args],{cwd:services,windowsHide:true,stdio:['ignore',fd,fd],
 env:{...process.env,GCLOUD_PROJECT:project,FIRESTORE_EMULATOR_HOST:host+':18081',FIREBASE_AUTH_EMULATOR_HOST:host+':19099',ZONAD_SECURITY_EMULATOR:'false',SPRING_PROFILES_ACTIVE:'test',PORT:'18080'}})
 children.push(child)
 for(let i=0;i<240;i++){
  await wait(1000)
  assert.equal(child.exitCode,null,name)
  if(readFileSync(dir+name+'.log','utf8').includes(ready))return
 }
 throw Error(name+' timeout')
}
try{
 auth=await startAuth(project)
 const admin=await token('SUPER_ADMIN')
 await start('db',dir+'firestore.jar',['--host',host,'--port','18081','--project_id',project],'Dev App Server is now running')
 const launchApi=()=>start('api',process.argv[2]?resolve(process.argv[2]):resolve(services,'target/zonad-deportes-services-1.0.0.jar'),
  ['--server.address='+host,'--logging.level.org.springframework.web.servlet.mvc.method.annotation.ExceptionHandlerExceptionResolver=DEBUG','--logging.level.org.springframework.boot.autoconfigure.security.servlet.UserDetailsServiceAutoConfiguration=ERROR'],
  'Started ZonaDDeportesApplication')
 await launchApi()
 async function restartApi(){
  const child=children.at(-1)
  assert.equal(child.exitCode,null)
  const exited=new Promise(resolve=>child.once('exit',resolve))
  assert.ok(child.kill())
  await exited
  children.pop()
  await launchApi()
 }
 const base='http://'+host+':18080'
 const health=await fetch(base+'/actuator/health')
 assert.equal(health.status,200)
 assert.equal((await health.json()).status,'UP')
 const swagger=await fetch(base+'/swagger-ui.html')
 assert.equal(swagger.status,200)
 assert.match(await swagger.text(),/swagger-ui/i)
 console.log('Actuator UP, Swagger UI OK')
 const focused=process.env.ZONAD_CONTINUITY==='1'
 if(!focused){
 const spec=await (await fetch(base+'/v3/api-docs')).json()
 const count=Object.values(spec.paths).flatMap(Object.keys).length
 console.log('OpenAPI',count)
 assert.equal(count,41)
 writeFileSync(dir+'openapi-phase2.json',JSON.stringify(spec,null,2))
 const postman=JSON.parse(readFileSync(new URL('../postman/ZonaD-Deportes.postman_collection.json',import.meta.url),'utf8'))
 const visited=new Set()
 for(const {request} of postman.item){
  const url=request.url.replace('{{baseUrl}}','').split('?')[0].split('/')
  const matches=Object.keys(spec.paths).filter(path=>{
   const segments=path.split('/')
   return spec.paths[path][request.method.toLowerCase()] && segments.length===url.length &&
      segments.every((part,i)=>part.startsWith('{')||part===url[i])
  }).sort((a,b)=>a.split('{').length-b.split('{').length)
  visited.add(request.method+' '+matches[0])
  assert.ok(matches.length,request.url)
 }
 assert.equal(visited.size,count)
 console.log('Postman y OpenAPI coinciden en método y ruta')
 const path='/api/v1/admin/deportes'
 async function call(method,suffix,data){
  const r=await fetch(base+path+suffix,{method,headers:{Authorization:'Bearer '+admin,'Content-Type':'application/json'},body:JSON.stringify(data)})
  const j=await r.json()
  console.log(method,suffix,r.status,j.data)
  assert.equal(r.status,method==='POST'?201:200)
  return j.data
 }
 await call('POST','',{id:'audit',nombre:'Futbol',activo:true})
 assert.equal((await call('GET','/audit')).nombre,'Futbol')
 assert.ok((await call('GET','')).some(x=>x.nombre==='Futbol'))
 for(const method of ['PUT','PATCH']){
  await call(method,'/audit',{nombre:method})
  assert.equal((await call('GET','/audit')).nombre,method)
 }
 await call('DELETE','/audit')
 assert.equal((await call('GET','/audit')).activo,false)
 }
 async function check(who,method,route,status,body){
  const r=await fetch(base+'/api/v1/'+route,{method,headers:{'Content-Type':'application/json',
    ...(who?{Authorization:'Bearer '+who}:{'X-Test-Role':'SUPER_ADMIN'})},body:JSON.stringify(body)})
  assert.equal(r.status,status,method+' '+route+' HTTP '+r.status)
  if(status<300) return (await r.json()).data
 }
 const t='admin/torneos/audit', d=t+'/divisiones/d'
 await check(null,'GET',t,401)
 await check(admin,'POST','admin/torneos',201,{id:'audit',nombre:'Demo',publicado:false,estadoTorneo:'BORRADOR'})
 if(!focused) await check(admin,'POST','admin/torneos',409,{id:'audit',nombre:'Otro'})
 const manager=await token('ADMIN_TORNEO')
 await check(manager,'POST',t+'/divisiones',201,{id:'d',nombre:'Inicial',deporteId:'FUTBOL'})
 if(focused){
  const {continuity}=await import('./phase2-continuity.mjs')
  const {interruption}=await import('./phase2-interruption.mjs')
  const {runClients}=await import('./phase2-clients.mjs')
  const {resumeBatch}=await import('./phase2-batch.mjs')
  const failures=[]
  for(const task of [continuity,resumeBatch,runClients,interruption]){
   if(process.env.ZONAD_CASE && !process.env.ZONAD_CASE.split(',').includes(task.name)) continue
   try { await task({check,admin,manager,t,base,restartApi}) }
   catch(error){ failures.push(task.name); console.error(task.name,error.message,error.stack.split('\n').filter(line=>line.includes('.mjs:')).slice(0,3)) }
  }
  assert.deepEqual(failures,[])
 }else{
 await check(manager,'PATCH',d,200,{version:1,nombre:'Nueva'})
 assert.equal((await check(manager,'GET',d,200)).nombre,'Nueva')
 await check(manager,'PATCH',d,409,{version:1,nombre:'Obsoleto'})
 await check(manager,'POST',d+'/grupos',201,{id:'g',nombre:'Grupo'})
 await check(manager,'PATCH',d+'/grupos/g',200,{nombre:'Grupo A'})
 assert.equal((await check(manager,'GET',d+'/grupos/g',200)).nombre,'Grupo A')
 await check(null,'GET','public/torneos/audit/divisiones/d',404)
 for(const role of ['ADMIN_TORNEO','CAPTURISTA','CONSULTA_ADMIN','PUBLICO']){
  const user=role==='ADMIN_TORNEO'?manager:await token(role)
  await check(user,'GET',d,role==='PUBLICO'?403:200)
  await check(user,'GET',d.replace('audit','ajeno'),403)
  if(user!==manager) await check(user,'PATCH',d,403,{nombre:'No permitido'})
 }
 console.log('Auth, aislamiento, PATCH, versiones y borradores OK')
 const bulk='admin/importaciones/equipos'
 const item={codigoEquipo:'e1',nombre:'Equipo A'}
 for(const modo of ['VALIDAR','INSERTAR','ACTUALIZAR','UPSERT']){
  const body={modo,claveLote:'equipos-'+modo,registros:[{...item,nombre:modo}]}
  const result=await check(admin,'POST',bulk,200,body)
  assert.equal(result.registrosAplicados,modo==='VALIDAR'?0:1)
  if(modo==='VALIDAR') await check(admin,'GET','admin/equipos/e1',404)
  else {
   const saved=await check(admin,'GET','admin/equipos/e1',200)
   assert.equal(saved.nombre,modo)
   await check(admin,'POST',bulk,200,body)
   assert.equal((await check(admin,'GET','admin/equipos/e1',200)).version,saved.version)
   await check(admin,'POST',bulk,409,{...body,registros:[item]})
  }
 }
 console.log('Cuatro modos, reintento y conflictos OK')
 await check(admin,'POST','admin/equipos',201,{id:'e2',nombre:'Equipo B'})
 for(const sport of ['FUTBOL','BASQUETBOL']){
  const scope=t+'/divisiones/'+sport
  await check(manager,'POST',t+'/divisiones',201,{id:sport,deporteId:sport,nombre:sport})
  for(const equipoId of ['e1','e2'])
   await check(manager,'POST',scope+'/inscripciones',201,{id:equipoId,equipoId})
  await check(manager,'POST',scope+'/partidos',201,{id:'p1',estadoPartido:'PENDIENTE',
   equipoLocalInscripcionId:'e1',equipoVisitanteInscripcionId:'e2',fase:'REGULAR'})
  const score=scope+'/partidos/p1/resultado'
  await check(manager,'PUT',score,400,{marcadorLocal:2.5,marcadorVisitante:1})
  for(const [a,b,winner] of [[3,1,'e1'],[1,3,'e2']]){
   await check(manager,'PUT',score,200,{marcadorLocal:a,marcadorVisitante:b})
   const table=await check(manager,'GET',scope+'/posiciones',200)
   assert.equal(table.find(row=>row.posicion===1).equipoId,winner)
   assert.equal(table.filter(row=>row.partidosGanados===1).length,1)
  }
  await check(manager,'PATCH',scope+'/partidos/p1/cancelar',200)
  assert.ok((await check(manager,'GET',scope+'/posiciones',200)).every(row=>row.partidosJugados===0))
  console.log(sport,'alta, corrección y cancelación OK')
 }
 const prefix='projects/'+project+'/databases/(default)/documents'
 async function commit(writes) {
  const r=await fetch('http://'+host+':18081/v1/'+prefix+':commit',{method:'POST',
   headers:{'Content-Type':'application/json',Authorization:'Bearer owner'},body:JSON.stringify({writes})})
  assert.equal(r.status,200)
 }
 const pathD=prefix+'/torneos/audit/divisiones/d/'
 const rows=Array.from({length:501},(_,i)=>({update:{name:pathD+'inscripciones/i'+i,
  fields:{activo:{booleanValue:true},equipoId:{stringValue:'e'+i}}}}))
 await commit(rows.slice(0,300))
 await commit(rows.slice(300))
 const rebuild=()=>check(manager,'POST',d+'/estadisticas/recalcular',200)
 await rebuild()
 const page=await check(manager,'GET',d+'/posiciones?limite=500',200)
 assert.equal(page.length,500)
 assert.equal((await check(manager,'GET',d+'/posiciones?cursor='+page.at(-1).id,200)).length,1)
 await commit([{delete:pathD+'inscripciones/i0'}])
 await rebuild()
 await check(manager,'GET',d+'/posiciones/i0',404)
 console.log('501 filas, cursor y retiro de posición obsoleta OK')
 }
}finally{for(const child of children.reverse()) child.kill(); auth?.close()}
