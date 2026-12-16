import {createHash} from 'node:crypto'
import assert from 'node:assert/strict'

// Model a stop after a committed block. The first row must remain untouched.
export async function resumeBatch({check,manager,t}){
 const route=t+'/importaciones/grupos'
 const groups=t+'/divisiones/d/grupos'
 const registros=['g1','g2'].map(codigoGrupo=>({codigoDivision:'d',codigoGrupo,nombre:codigoGrupo}))
 const modo='INSERTAR', claveLote='reanudar'
 const hashContenido=createHash('sha256').update(JSON.stringify(['grupos',modo,registros])).digest('hex')
 await check(manager,'POST',groups,201,{id:'g1',nombre:'Guardado'})
 const fields={
  hashContenido:{stringValue:hashContenido},estado:{stringValue:'EN_PROCESO'},modo:{stringValue:modo},
  claveLote:{stringValue:claveLote},procesados:{integerValue:'1'},totalRegistros:{integerValue:'2'},
  registrosConError:{integerValue:'0'},registrosAplicados:{integerValue:'1'},tipoImportacion:{stringValue:'grupos'}
 }
 const endpoint='http://127.0.0.1:18081/v1/projects/demo-zonad-audit/databases/(default)/documents'
 const r=await fetch(endpoint+'/torneos/audit/importaciones/reanudar',{method:'PATCH',
   headers:{'Content-Type':'application/json',Authorization:'Bearer owner'},body:JSON.stringify({fields})})
 assert.equal(r.status,200)
 for(let i=0;i<2;i++){
  const data=await check(manager,'POST',route,200,{registros,modo,claveLote})
  assert.equal(data.estado,'COMPLETADA')
  assert.equal(data.registrosAplicados,2)
 }
 const first=await check(manager,'GET',groups+'/g1',200)
 assert.equal(first.version,1)
 assert.equal(first.nombre,'Guardado')
 assert.equal((await check(manager,'GET',groups+'/g2',200)).version,1)
 console.log('Reanudación desde comprobante parcial y repetición sin duplicados OK')
}
