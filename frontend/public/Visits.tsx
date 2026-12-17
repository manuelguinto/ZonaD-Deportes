import {useEffect,useState} from 'react'
import {Users} from 'lucide-react'

function identity(scope:'localStorage'|'sessionStorage'){
  const key='zd:contador'
  try{
    const storage=window[scope]
    const id=storage.getItem(key)||crypto.randomUUID()
    storage.setItem(key,id)
    return id
  }catch{return crypto.randomUUID()}
}

export function Visits(){
  const [counts,setCounts]=useState<{number:number,visitors:number,visits:number}>()
  useEffect(()=>{
    const headers={'X-Browser':identity('localStorage'),'X-Visit':identity('sessionStorage')}
    async function update(){
      if(document.hidden)return
      try{
        const res=await fetch(import.meta.env.DEV?'/__visits':'/api/v1/public/visitas',{method:'POST',headers,redirect:'error'})
        if(res.ok){const body=await res.json();setCounts(import.meta.env.DEV?body:body.data)}
      }catch{/* El portal funciona aunque el contador no esté disponible. */}
    }
    void update()
    document.addEventListener('visibilitychange',update)
    return ()=>document.removeEventListener('visibilitychange',update)
  },[])
  if(!counts)return null
  return <footer className="visit-count" aria-label="Visitas del portal">
    <strong><Users size={18}/> Visitante n.º {counts.number.toLocaleString('es-MX')}</strong>
    <span>{counts.visitors.toLocaleString('es-MX')} {counts.visitors===1?'navegador':'navegadores'} · {counts.visits.toLocaleString('es-MX')} {counts.visits===1?'visita':'visitas'}</span>
  </footer>
}

