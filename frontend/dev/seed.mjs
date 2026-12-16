import assert from 'node:assert/strict'
import { municipales } from './municipales.mjs'

const root = 'projects/demo-zonad-audit/databases/(default)/documents'
const clubs = ['aguilas', 'halcones', 'jaguares', 'lobos', 'titanes', 'toros', 'leones', 'condores']
const names = ['Águilas', 'Halcones', 'Jaguares', 'Lobos', 'Titanes', 'Toros', 'Leones', 'Cóndores']

function scalar(value) {
  if (typeof value === 'boolean') return {booleanValue: value}
  if (Number.isInteger(value)) return {integerValue: String(value)}
  assert.equal(typeof value, 'string')
  return {stringValue: value}
}

function fixtures(add, football) {
  const torneo = football ? 'cimientos-2026' : 'basquet-2026'
  const division = football ? 'futbol-libre-varonil' : 'basquet-libre'
  const base = `torneos/${torneo}/divisiones/${division}`
  const deporteId = football ? 'FUTBOL' : 'BASQUETBOL'
  const teams = football ? clubs : clubs.slice(0, 4).map(id => 'b-' + id)
  add('deportes/' + deporteId, {codigo: deporteId, nombre: football ? 'Fútbol' : 'Básquetbol',
    permiteEmpate: football})
  add('torneos/' + torneo, {nombre: football ? 'Copa Cimientos 2026' : 'Copa Básquet 2026',
    publicado: true, estadoTorneo: 'EN_CURSO', zonaHoraria: 'America/Mexico_City',
    fechaInicio: '2026-11-14', fechaFin: '2026-12-31'})
  add(base, {deporteId, categoriaId: 'libre', rama: 'VARONIL', formatoCompetencia: 'LIGA',
    nombre: football ? 'Fútbol libre varonil' : 'Básquetbol libre varonil',
    permiteEmpate: football, puntosVictoria: football ? 3 : 2, puntosEmpate: football ? 1 : 0,
    puntosDerrota: football ? 0 : 1, numeroEquiposClasificados: teams.length / 2})
  add(base + '/grupos/A', {nombre: 'Grupo A', codigo: 'A'})
  teams.forEach((equipoId, index) => {
    const jugadorId = 'demo-' + equipoId
    add('equipos/' + equipoId, {nombre: names[index] + (football ? '' : ' BC'), codigo: equipoId})
    add('jugadores/' + jugadorId, {nombre: 'Demo ' + equipoId})
    add(base + '/inscripciones/' + equipoId, {equipoId, grupoId: 'A'})
    add(base + '/plantillas/' + jugadorId, {jugadorId, inscripcionId: equipoId, dorsal: index + 7})
  })

  function score(partidoId, inscripcionId, points) {
    const entries = football ? [['GOL', 1, points]]
      : [['DOBLE', 2, Math.floor(points / 2)], ['TIRO_LIBRE', 1, points % 2]]
    for (const [tipoAnotacion, valorUnitario, cantidad] of entries) {
      if (!cantidad) continue
      add(`${base}/anotaciones/${partidoId}-${inscripcionId}-${tipoAnotacion}`, {
        partidoId, inscripcionId, jugadorId: 'demo-' + inscripcionId, tipoAnotacion,
        cantidad, valorUnitario, totalPuntos: cantidad * valorUnitario
      })
    }
  }

  // Rotación inversa desde la próxima jornada, con el primer equipo fijo.
  const rotation = football ? [0, 3, 4, 5, 6, 7, 1, 2] : [0, 1, 2, 3]
  const next = football ? 6 : 3
  for (let jornada = next; jornada >= 1; jornada--) {
    const played = jornada < next
    for (let i = 0; i < teams.length / 2; i++) {
      const id = `j${jornada}-${i + 1}`
      let home = teams[rotation[i]], away = teams[rotation.at(-1 - i)]
      if (jornada % 2 && played) [home, away] = [away, home]
      const time = offset => new Date(Date.UTC(2026, 11, 19 - 7 * (next - jornada),
        15 + 2 * i + offset)).toISOString()
      const game = {grupoId: 'A', jornada, fase: 'REGULAR', fechaHoraInicio: time(0),
        fechaHoraFin: time(2), sedeId: football ? (i % 2 ? 'campo-norte' : 'campo-central') : 'duela-central',
        equipoLocalInscripcionId: home, equipoVisitanteInscripcionId: away,
        estadoPartido: played ? 'FINALIZADO' : 'PROGRAMADO', resultadoConfirmado: played}
      if (played) {
        const a = football ? (jornada + i * 2) % 5 : 58 + jornada * 5 + i
        const b = football ? (2 * jornada + i) % 4 : 54 + i * 17
        Object.assign(game, {marcadorLocal: a, marcadorVisitante: b})
        score(id, home, a)
        score(id, away, b)
      }
      add(base + '/partidos/' + id, game)
    }
    rotation.splice(1, 0, rotation.pop())
  }
  return {base, count: teams.length, played: (next - 1) * teams.length / 2}
}

function batch() {
  const writes = []
  function add(path, data) {
    const row = {activo: true, version: 1, ...data}
    const fields = Object.fromEntries(Object.entries(row).map(([key, value]) => [key, scalar(value)]))
    writes.push({update: {name: root + '/' + path, fields}, currentDocument: {exists: false}})
  }
  return {add,writes}
}

export async function loadMunicipales() {
  const {add,writes} = batch()
  municipales(add)
  for(let i=0;i<writes.length;i+=450) {
  const response = await fetch('http://127.0.0.1:18081/v1/' + root + ':commit', {
    method:'POST', redirect:'error', body:JSON.stringify({writes:writes.slice(i,i+450)}),
    headers:{'Content-Type':'application/json', Authorization:'Bearer owner'}
  })
  assert.equal(response.status,200)
  }
}

export async function seed(token) {
  const {add,writes} = batch()
  add('categorias/libre', {nombre: 'Libre'})
  add('sedes/campo-central', {nombre: 'Campo Central'})
  add('sedes/campo-norte', {nombre: 'Campo Norte'})
  add('deportes/BASQUETBOL',{codigo:'BASQUETBOL',nombre:'Básquetbol',permiteEmpate:false})
  const divisions = [fixtures(add, true)]
  async function request(url, options) {
    const response = await fetch('http://127.0.0.1:' + url, {
      redirect: 'error', signal: AbortSignal.timeout(60000), ...options
    })
    assert.equal(response.status, 200, url + ' HTTP ' + response.status)
    return response.json()
  }
  await request('18081/v1/' + root + ':commit', {method: 'POST', body: JSON.stringify({writes}),
    headers: {'Content-Type': 'application/json', Authorization: 'Bearer owner'}})
  await loadMunicipales()
  for (const {base, count, played} of divisions) {
    const result = await request('18080/api/v1/admin/' + base + '/estadisticas/recalcular',
      {method: 'POST', headers: {Authorization: 'Bearer ' + token}})
    assert.equal(result.data.partidosProcesados, played)
    const path = '18080/api/v1/public/' + base
    assert.equal((await request(path + '/posiciones')).data.length, count)
    assert.ok((await request(path + '/lideres')).data.length > 0)
  }
}
