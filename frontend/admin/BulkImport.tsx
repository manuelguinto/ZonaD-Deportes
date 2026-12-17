import {useState} from 'react'
import {Download,FileCheck2,FileUp,Goal,Medal} from 'lucide-react'

type Report={
  advertencias?:{fila:number,mensaje:string}[],
  filas:number,cambios:number,correcciones:number,altas:number,categorias:number,bloques:number,
  errores:{fila:number,mensaje:string}[],revision:string,aplicado:boolean,muestra:string[][]
}
type Props={tour:string,token:string,global:boolean,onBusy:(busy:boolean)=>void}

export function BulkImport({tour,token,global,onBusy}:Props){
  const [kind,setKind]=useState('resultados')
  const [enroll,setEnroll]=useState(false)
  const [file,setFile]=useState<File>()
  const [report,setReport]=useState<Report>()
  const [error,setError]=useState('')
  const [status,setStatus]=useState('')
  const [limit,setLimit]=useState(20)
  const scores=kind==='resultados'
  function reset(){
    setReport(undefined);setError('');setLimit(20)
  }
  async function upload(apply:boolean){
    if(!file||status||apply&&!report?.revision)return
    if(file.size>10*1024*1024||!file.size||!file.name.toLowerCase().endsWith('.csv')){
      setError('Selecciona un CSV con datos de hasta 10 MB.');return
    }
    onBusy(true)
    setError('')
    setStatus(apply?'Guardando los bloques y actualizando las estadísticas…':'Validando el calendario y las filas…')
    try{
      const path='/api/v1/admin/torneos/'+encodeURIComponent(tour)+'/carga-csv/'+kind+'?altas='+(!scores&&enroll)
      const response=await fetch(path,{method:'POST',redirect:'error',cache:'no-store',body:file,
        headers:{Authorization:'Bearer '+token,'Content-Type':'text/csv;charset=UTF-8',
          ...(apply?{'X-Revision-CSV':report!.revision}:{})}})
      const result=await response.json()
      if(!response.ok||!result.success)throw Error(response.status===401?'Sesión vencida. Vuelve a entrar.':
        response.status===403?'Tu perfil no permite esta carga.':result.message||'No se pudo procesar el archivo.')
      setReport(result.data)
    }catch(e){
      setReport(undefined)
      const reason=e instanceof Error&&!(e instanceof TypeError||e instanceof SyntaxError)?e.message:'No se pudo confirmar la operación.'
      setError(reason+(apply?' Vuelve a validar el mismo CSV para revisar los cambios pendientes.':''))
    }finally{setStatus('');onBusy(false)}
  }
  return <div className="guide-layout">
    <section className="zd-card">
      <fieldset className="grid gap-4" disabled={!!status}>
        <h2>1. Selecciona la hoja exportada</h2>
        <a href="/plantillas/ZonaD-Cimientos-2026-v4.xlsm" download="ZonaD-Cimientos-2026-v4.xlsm"
          className="flex min-h-11 items-center justify-center gap-2 rounded-xl bg-teal-700 px-3 py-2 text-center text-sm font-bold text-white hover:bg-teal-800 focus-visible:outline-offset-2">
          <Download size={18} aria-hidden="true"/>Descargar plantilla XLSM
        </a>
        <div className="flex flex-wrap gap-2">
          {['resultados','anotadores'].map(k=><button className={'flex items-center gap-2 '+(kind===k?'zd-primary':'')}
            key={k} aria-pressed={kind===k} onClick={()=>{
              if(k!==kind){reset();setKind(k);setEnroll(false);setFile(undefined)}
            }}>{k==='resultados'?<><Goal size={18}/>Resultados</>:<><Medal size={18}/>Anotadores</>}</button>)}
        </div>
        <p>{scores?'Una fila por partido con los dos marcadores finales.':'Una fila por jugador, partido y tipo de anotación. La cantidad sustituye el total anterior de ese tipo.'}</p>
        <label>Archivo CSV de {kind}<input key={kind} type="file" accept=".csv,text/csv" onChange={e=>{reset();setFile(e.target.files?.[0])}}/></label>
        <p>Usa el CSV UTF-8 separado por comas que genera el XLSM. Puede incluir varios deportes y categorías del torneo. Máximo 10 MB y 10 000 filas.</p>
        {!scores&&global&&<label className="guide-check"><input type="checkbox" checked={enroll} onChange={e=>{reset();setEnroll(e.target.checked)}}/>Crear jugadores faltantes e inscribirlos en su equipo</label>}
        {!scores&&<p>{enroll?'Solo para categorías sin restricción de edad. Revisa las altas antes de confirmar.':'El nombre y el dorsal deben coincidir con la plantilla del equipo.'}</p>}
        <button className="zd-primary flex items-center justify-center gap-2" disabled={!file} onClick={()=>void upload(false)}><FileCheck2 size={17}/>Validar CSV</button>
      </fieldset>
      {error&&<p role="alert">{error}</p>}
      {status&&<p className="mt-4" role="status">{status}</p>}
    </section>
    <section className="zd-card grid gap-4" aria-busy={!!status}>
      <h2>2. Revisa y confirma</h2>
      {!report&&<p>La validación no guarda cambios. Se buscará cada partido por deporte, categoría, equipos, fecha y hora local del torneo.</p>}
      {report&&<>
        {!!report.advertencias?.length&&<aside role="status" className="rounded-lg border border-amber-300 bg-amber-50 p-4 text-amber-950">
          <strong>Anotadores por revisar ({report.advertencias.length})</strong>
          <p>{report.aplicado?'Se conservaron las anotaciones.':'Puedes importar los marcadores del CSV sin borrar las anotaciones existentes.'} Revisa después los anotadores en Resultados. Las estadísticas individuales pueden diferir del marcador hasta que los corrijas.</p>
          {report.advertencias.slice(0,limit).map(w=><p key={w.fila} className="mt-2"><strong>Fila {w.fila}</strong> · {w.mensaje}</p>)}
          {limit<report.advertencias.length&&<button disabled={!!status} onClick={()=>setLimit(limit+50)}>Mostrar más advertencias</button>}
        </aside>}
        {report.errores.length>0?<div>
          <p role="alert">Se encontraron {report.errores.length} errores en {report.filas} filas. Corrige el CSV y vuelve a validarlo.</p>
          {report.errores.slice(0,limit).map((e,i)=><p className="py-2 border-b" key={i}><strong>Fila {e.fila}</strong> · {e.mensaje}</p>)}
          {limit<report.errores.length&&<button onClick={()=>setLimit(limit+50)}>Mostrar más errores</button>}
        </div>:<>
          <div className="grid grid-cols-2 gap-3">
            {Object.entries({'Filas leídas':report.filas,'Categorías':report.categorias,'Sin cambios':report.filas-report.cambios,
              'Correcciones':report.correcciones,'Jugadores nuevos':report.altas,'Bloques de escritura':report.bloques}).map(([k,v])=>
              <div className="rounded-lg bg-slate-50 p-3" key={k}><strong className="text-xl">{v}</strong><p>{k}</p></div>)}
          </div>
          {report.aplicado?<p role="status" className="guide-success">Importación completada. Se aplicaron {report.cambios} filas y se actualizaron las estadísticas.</p>:
            !report.cambios?<><p role="status">Los registros ya coinciden. No hay filas que importar.</p>
              <button disabled={!!status} onClick={()=>void upload(true)}>Recalcular estadísticas</button></>:
            <><p>{report.correcciones>0?'Se reemplazarán '+report.correcciones+' registros existentes. ':''}Los registros que no aparecen en el CSV se conservan.</p>
            <button className="zd-primary flex items-center justify-center gap-2" disabled={!!status} onClick={()=>void upload(true)}><FileUp size={18}/>Importar {report.cambios} {report.cambios===1?'fila':'filas'}</button></>}
          <h2>Vista previa de las primeras filas</h2>
          {report.muestra.map((r,i)=><div className="border-t pt-2" key={i}>
            <p>{r[1]} · {r[2]} · {r[5]} {r[6]}</p>
            <strong>{r[3]} {scores?r[7]+' – '+r[8]:'vs.'} {r[4]}</strong>
            {!scores&&<p>{r[7]} · N.º {r[8]} {r[9]} · {r[10].replaceAll('_',' ')} × {r[11]}</p>}
          </div>)}
        </>}
      </>}
    </section>
  </div>
}
