function polygon(x:number,y:number,r:number,angle:number,points=5) {
  return Array.from({length:points},(_,i)=>{
    const a=angle+i*2*Math.PI/points
    return [x+r*Math.cos(a),y+r*Math.sin(a)].join(',')
  }).join(' ')
}

export default function Arena({basket}:{basket:boolean}){
 return <svg aria-hidden="true" className="arena" viewBox="0 0 800 300" preserveAspectRatio="xMaxYMid slice">
  <defs>
   <radialGradient id="sky" cx="68%" cy="43%" r="68%">
    <stop stopColor="var(--blue)"/><stop offset=".49" stopColor="var(--navy)"/><stop offset="1" stopColor="var(--navy-dark)"/>
   </radialGradient>
   <linearGradient id="stripe" x1="0" y1="1" x2="1" y2="0">
    <stop stopColor="var(--navy)" stopOpacity="0"/><stop offset="1" stopColor="var(--blue-soft)"/>
   </linearGradient>
   <linearGradient id="shine" x1="0" y1="0" x2=".7" y2="1">
    <stop stopColor="#fff" stopOpacity=".85"/><stop offset=".52" stopColor="#fff" stopOpacity="0"/><stop offset="1" stopColor="var(--navy-dark)" stopOpacity=".68"/>
   </linearGradient>
   <radialGradient id="shadow" cx=".34" cy=".25" r=".8">
    <stop offset=".3" stopColor="var(--navy-dark)" stopOpacity="0"/><stop offset=".74" stopColor="var(--navy)" stopOpacity=".2"/>
    <stop offset=".94" stopColor="var(--navy-dark)" stopOpacity=".87"/><stop offset="1" stopColor="var(--blue)" stopOpacity=".9"/>
   </radialGradient>
   <pattern id="dots" width="7" height="7" patternUnits="userSpaceOnUse"><circle cx="3" cy="3" r="1.3" fill="var(--blue-soft)" opacity=".24"/></pattern>
   <pattern id="leather" width="3" height="3" patternUnits="userSpaceOnUse"><circle cx="1" cy="1" r=".75" fill="var(--navy-dark)" opacity=".17"/></pattern>
   <clipPath id="rim"><circle r="130"/></clipPath>
   <filter id="glow"><feGaussianBlur stdDeviation="8"/></filter>
  </defs>
  <path fill="url(#sky)" d="M0 0H800V300H0Z"/>
  <path d="M160 300 638 0H760L232 300ZM560 300 800 139V300Z" fill="url(#dots)"/>
  <path d="M214 300 668 0H720L268 300ZM382 300 800 19V96L467 300Z" fill="url(#stripe)" opacity=".6"/>
  <path d="M224 282 741 0H751L280 264 474 170ZM644 240 800 141V158L672 225 724 189Z" fill="var(--blue-soft)"/>
  <g fill="none" stroke="var(--blue-soft)">
   <path d="M103 300 586 0M475 300 800 113M530 300 800 132M612 300 800 193" opacity=".62"/>
   <path d="M355 0 196 128Q546 21 721 0M147 298Q497 187 790 -24" opacity=".25"/>
  </g>
  <g transform="rotate(-23 539 148)">
   <ellipse cx="532" cy="157" rx="143" ry="142" fill="var(--navy-dark)" filter="url(#glow)" opacity=".8"/>
   <g transform="translate(540 140)" clipPath="url(#rim)">
    <circle r="130" fill={basket?'#ff8b2e':'var(--surface)'}/>
    {basket?<g stroke="var(--navy-dark)" strokeWidth="6" fill="none">
     <path d="M-145 -8 Q0 32 141 2M-50 -142Q29 -28 -36 146M87 -126C-65 -12 139 45 65 147M-124 -82Q-25 2 -127 79"/>
    </g>:<g fill="var(--navy-dark)" stroke="var(--navy)" strokeWidth="1.4" strokeLinejoin="round">
     <polygon points={polygon(-17,-7,47,-1.25)}/>
     <path d="M-4 -51 11 -100 M25 -24 73 -25 M8 31 40 77 M-45 31 -72 65 M-58 -22 -101 -39" fill="none" strokeWidth="2.4"/>
     <path d="M11 -99 -26 -117 -14 -142 56 -125 55 -111ZM75 -24 96 -67 126 -56 139 -14 112 12ZM39 76 87 63 96 95 59 126 21 115ZM-70 64 -29 94 -47 128 -98 100 -105 73ZM-101 -39 -85 -86 -115 -92 -146 -22 -127 -3Z"/>
     <path d="M-26 -117 -85 -86M55 -111 96 -67M112 12 87 63M21 115 -29 94M-105 73 -127 -3" fill="none" strokeWidth="2"/>
     <path fill="var(--blue)" stroke="none" d="M-53 -22 -2 -48 -17 -34 -10 -44ZM73 -19 108 13 90 54 97 18ZM-42 37 -13 53 34 76 -13 62ZM-77 -85 -35 -110 -59 -87 -48 -98Z"/>
     <path fill="var(--ink)" stroke="none" d="M-62 -28 -21 -56 -61 -37 -83 -76ZM68 -20 81 -58 67 -33 42 -27ZM-32 90 -69 53 -53 78Z"/>
    </g>}
    <circle r="130" fill="url(#leather)"/><circle r="130" fill="url(#shadow)"/>
    <circle r="130" fill="url(#shine)" opacity=".4"/>
   </g>
  </g>
  <path d="M399 156C386 223 657 159 789 11 690 151 367 260 399 156" fill="var(--blue-soft)"/>
  <path d="M303 235C412 245 687 139 781 42 668 158 400 248 303 235" fill="var(--surface)"/>
  <g fill="var(--blue-soft)">{[[370,62],[407,236],[709,90],[750,209],[331,171],[686,227]].map(([x,y])=><path key={x} transform={'translate('+x+','+y+') rotate(29)'} d="M0 0h5v5H0Z"/>)}</g>
 </svg>
}
