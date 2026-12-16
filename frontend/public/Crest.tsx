import * as React from 'react'

function mirror(face: string, shadow: string, accent: string) {
  return [1, -1].map(side => (
    <g key={side} transform={side === 1 ? undefined : 'translate(64 0) scale(-1 1)'}>
      <path fill="white" d={face}/>
      <path d={shadow}/>
      <path fill="currentColor" d={accent}/>
    </g>
  ))
}

type Badge = [string, string, string, React.ReactNode]

const badges = new Map<string, Badge>([
  ['aguilas', ['#102957', '#ffc534', 'M32 3 59 10V28Q59 49 32 61Q5 49 5 28V10Z',
    <>
      <path fill="white" d="M11 43 21 29 12 31 25 20 17 19Q41 9 47 26L38 38 31 49 30 40 20 46 24 36Z"/>
      <path d="M26 22 47 27 37 31Z"/>
      <path fill="currentColor" d="M42 28Q55 27 52 40L47 35 33 38ZM35 26 41 27 38 29Z"/>
    </>]],
  ['halcones', ['#831537', '#ff9566', 'M3 6H61L55 37 32 61 9 37Z',
    <>
      <path fill="white" d="M10 14 45 20 54 29 41 31 28 48 31 34 20 38 28 29 15 24 31 25Z"/>
      <path d="M30 21 47 25 40 28Z"/>
      <path fill="currentColor" d="M43 30 54 29 50 37 49 33 39 34ZM13 42 25 39 20 45Z"/>
    </>]],
  ['jaguares', ['#003e39', '#ffbd38', 'M17 4H47L60 17V42L32 61 4 42V17Z',
    mirror('M33 17 24 18Q9 6 13 25L11 34 21 40 24 47 33 51Z',
      'M15 18 21 21 16 24ZM16 27 29 30 26 34 21 33ZM28 38H33V44ZM19 36H23V39H19ZM24 23H28V27H24Z',
      'M29 18H33V28L29 24ZM24 41 33 44V48L26 46Z')]],
  ['lobos', ['#263752', '#79e1ff', 'M32 3 60 15 54 45 32 61 10 45 4 15Z',
    mirror('M33 21 26 20 14 12 16 28 11 35 20 35 17 40 29 50H33Z',
      'M17 19 26 25 19 25ZM16 28 29 33 28 37 23 35ZM26 43H33V48Z',
      'M25 21H33V40ZM18 37 24 38 27 44Z')]],
  ['titanes', ['#30165e', '#d5acff', 'M32 3 57 12V42L32 61 7 42V12Z',
    <>
      <path fill="currentColor" d="M12 25Q14 9 32 9T52 25L46 27Q32 12 18 27Z"/>
      {mirror('M33 22Q18 22 18 34V43L26 49V37L22 33 30 35 31 42H33Z',
        'M21 29 31 32 29 35 22 33Z','M17 28 14 39 16 41 19 30Z')}
    </>]],
  ['toros', ['#790e23', '#ff7373', 'M4 10 32 4 60 10V31L47 53 32 60 17 53 4 31Z',
    mirror('M33 22 23 22Q13 22 11 13Q8 27 21 29L14 31 22 35 25 45 33 49Z',
      'M22 28 30 32 28 35 25 34ZM26 41 30 42V45H27Z',
      'M27 22H33V32ZM23 38 27 36 25 41Z')]],
  ['leones', ['#442010', '#ffad24', 'M32 3A29 29 0 1 1 31.99 3Z',
    mirror('M33 17 16 18 21 29 19 35 26 41 27 45 33 49Z',
      'M20 25 29 28 27 32 24 31ZM27 35H33V40ZM26 42 33 40V44Z',
      'M33 10 12 15 16 24 9 32 15 32 13 39 21 39 20 46 33 55 26 40 21 34 22 26 17 18 33 21Z')]],
  ['condores', ['#072c36', '#4de4bc', 'M2 14 32 4 62 14 51 44 32 60 13 44Z',
    <>
      {mirror('M33 26 9 16 12 24 21 28 13 28 17 34 25 35 21 39 28 38 33 44Z',
        'M17 23 28 28 29 32Z','M33 34 26 46 33 51Z')}
      <path fill="currentColor" d="M27 22Q30 12 39 19L41 23 35 22 34 30Z"/>
    </>]],
])

export const TeamSport = React.createContext({basket:false,municipal:false})

export default function Crest({id,size=34}:{id:string;size?:number}) {
  const {basket,municipal} = React.useContext(TeamSport)
  const badge = badges.get(id.replace(/^b-/, ''))
  if (municipal || !badge) return <span aria-hidden="true" style={{
    display:'inline-grid',placeItems:'center',width:size,height:size,fontSize:size*.88,
    lineHeight:1,flexShrink:0,fontFamily:'"Segoe UI Emoji","Apple Color Emoji",sans-serif'
  }}>{basket?'🏀':'⚽'}</span>
  const [base, trim, outline, mascot] = badge
  return (
    <svg width={size} height={size} viewBox="0 0 64 64" aria-hidden="true" focusable="false"
      fill={base} color={trim} style={{flexShrink: 0}}>
      <path d={outline} stroke={base} strokeWidth="3" strokeLinejoin="round"/>
      <path d={outline} stroke={trim} strokeWidth="3" strokeLinejoin="round"
        transform="translate(32 32) scale(.91) translate(-32 -32)"/>
      {mascot}
    </svg>
  )
}
