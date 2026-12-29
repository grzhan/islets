// Run from the project root. Standard Sudoku constraints, shuffled complete
// grids, and a two-solution cut-off to check every deletion for uniqueness.
const fs = require('node:fs')
let seed = 743191
function rnd(n) {
  seed ^= seed << 13
  seed ^= seed >>> 17
  seed ^= seed << 5
  return (seed >>> 0) % n
}
function shuffled(n) {
  const out = Array.from({length:n}, (_,i)=>i)
  for(let i=n-1; i>0; i--) {
    const j = rnd(i+1)
    const t = out[i]
    out[i] = out[j]
    out[j] = t
  }
  return out
}
const masks = new Int32Array(27)
const row = i => (i/9)|0
const col = i => i%9+9
const box = i => ((i/27)|0)*3+((i%9/3)|0)+18
const pop = Array.from({length:1024},(_,i)=>i.toString(2).split('1').length-1)
function unique(b) {
  masks.fill(0)
  const spaces = []
  for(let i=0; i<81; i++){
    if(!b[i]){spaces.push(i); continue}
    const mask = 1 << b[i]
    masks[row(i)] |= mask; masks[col(i)] |= mask; masks[box(i)] |= mask
  }
  let found = 0
  function search(p) {
    if(p === spaces.length){found++; return}
    let best = p, count = 10, bits = 0
    for(let k=p; k<spaces.length; k++){
      const i = spaces[k]
      const a = 1022 & ~(masks[row(i)] | masks[col(i)] | masks[box(i)])
      const c = pop[a]
      if(!c)return
      if(c<count){
        best=k;count=c;bits=a
        if(count===1)break
      }
    }
    const i=spaces[best]
    spaces[best]=spaces[p]; spaces[p]=i
    const a=row(i), y=col(i), z=box(i)
    while(bits && found<2){
      const bit=bits & -bits
      bits ^= bit
      masks[a] ^= bit; masks[y] ^= bit; masks[z] ^= bit
      search(p+1)
      masks[a] ^= bit; masks[y] ^= bit; masks[z] ^= bit
    }
    spaces[p]=spaces[best];spaces[best]=i
  }
  search(0)
  return found===1
}
function order() {return shuffled(3).flatMap(n=>shuffled(3).map(k=>n*3+k))}
function make(keep){
  const r=order(), c=order(), d=shuffled(9)
  const b = r.flatMap(y=>c.map(x=>d[(x+y*3+Math.floor(y/3))%9]+1))
  let n=81
  for(let k of shuffled(81)){
    const t=b[k];b[k]=0
    if(!unique(b))b[k]=t
    else if(--n===keep)break
  }
  if(!unique(b))throw Error('multiple solutions')
  return b.join('')
}
const boards = Array.from({length:1096},(_,n)=>make([42,38,35,32,34,38,36][n%7]))
if(new Set(boards).size!==boards.length)throw Error('repeat')
fs.writeFileSync('app/src/main/assets/sudoku.txt',boards.join('\n')+'\n')
console.log(boards.length+' unique-solution boards')
