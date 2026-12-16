import {municipales} from '../../frontend/dev/municipales.mjs'
import assert from 'node:assert/strict'
import {isDeepStrictEqual} from 'node:util'
import {readFileSync} from 'node:fs'

const db = 'projects/zonad-deportes/databases/(default)'
const docs = new Map()
function add(path, data) {
  const name = db+'/documents/zonad/deportes/'+path
  assert(!docs.has(name) && !path.includes('undefined') && !path.includes('//'))
  const fields = {}
  for (const [key,value] of Object.entries({activo:true,version:1,...data})) {
    if (typeof value === 'boolean') fields[key]={booleanValue:value}
    else if (Number.isInteger(value)) fields[key]={integerValue:String(value)}
    else {
      assert.equal(typeof value,'string')
      fields[key]={stringValue:value}
    }
  }
  docs.set(name,fields)
}
for (const [codigo,nombre] of [['FUTBOL','Fútbol'],['BASQUETBOL','Básquetbol']])
  add('deportes/'+codigo,{codigo,nombre,permiteEmpate:codigo==='FUTBOL'})
municipales(add)
assert.equal(docs.size,762)
const names = [...docs.keys()]
for (const [sport,total] of [['futbol',185],['basquetbol',201]]) {
  const games = names.filter(n=>n.includes('/divisiones/'+sport+'-') && n.includes('/partidos/'))
  assert.equal(games.length,total)
  for (const n of games) {
    const f=docs.get(n), base=n.split('/partidos/')[0]
    assert(Number(f.jornada.integerValue)>0 && Number.isFinite(Date.parse(f.fechaHoraInicio.stringValue)))
    for(const id of [f.equipoLocalInscripcionId,f.equipoVisitanteInscripcionId])
      assert(docs.has(base+'/inscripciones/'+id.stringValue))
  }
  console.log(sport,total)
}
if(process.argv[2] !== '--apply') process.exit(0)
const token=readFileSync(0,'utf8').trim()
assert(token && !/\s/.test(token))
async function api(path,body) {
  const response=await fetch('https://firestore.googleapis.com/v1/'+db+path,{
    headers:{Authorization:'Bearer '+token,'Content-Type':'application/json'},
    redirect:'error',method:body?'POST':'GET',body:JSON.stringify(body)})
  const result=await response.json()
  if(!response.ok) throw Error(response.status+' '+result.error?.status)
  return result
}
const info=await api('')
assert(info.freeTier && info.locationId==='us-central1' && info.type==='FIRESTORE_NATIVE')
async function check() {
  const missing=[]
  for(let i=0;i<names.length;i+=200) {
    const documents=names.slice(i,i+200)
    const rows=await api('/documents:batchGet',{documents})
    assert.deepEqual(new Set(rows.map(r=>r.missing||r.found.name)),new Set(documents))
    for(const {missing:name,found} of rows) {
      if(name) missing.push(name)
      else if(!isDeepStrictEqual(found.fields,docs.get(found.name))) throw Error('Conflicto de datos')
    }
  }
  return missing
}
const pending=await check()
pending.sort((a,b)=>Number(a.endsWith('/torneos/municipales-2026'))-Number(b.endsWith('/torneos/municipales-2026')))
for(let i=0;i<pending.length;i+=400) {
  const writes=pending.slice(i,i+400).map(name=>({update:{name,fields:docs.get(name)},currentDocument:{exists:false}}))
  await api('/documents:commit',{writes})
  console.log('Creados',writes.length)
}
assert.equal((await check()).length,0)
console.log('Verificados',docs.size)
