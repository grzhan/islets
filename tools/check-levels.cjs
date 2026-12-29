// Verify every hand-designed dock with breadth-first search and every pixel
// puzzle by enumerating row candidates and checking all column prefixes.
const fs = require('node:fs')
const levels = [
[
'#######',
'#.....#',
'#.@$x.#',
'#.....#',
'#######'
],
[
'#######',
'#..x..#',
'#.....#',
'#..$..#',
'#@..#.#',
'#######'
],
[
'#######',
'#.x.x.#',
'#..#..#',
'#.$.$.#',
'#..@..#',
'#######'
],
[
'#######',
'#..x..#',
'#.....#',
'##.$.##',
'#..$..#',
'#@..x.#',
'#######'
],
[
'#######',
'#...x.#',
'#.$.###',
'#..@..#',
'#.#.$.#',
'#x....#',
'#######'
],
[
'#######',
'#..#x.#',
'#..$..#',
'#..#..#',
'#.$...#',
'#@.#x.#',
'#######'
],
[
'#######',
'#x....#',
'##.$..#',
'#..@..#',
'#.$.$##',
'#x...x#',
'#######'
],
[
'#######',
'#x....#',
'#..$$.#',
'#..#..#',
'#.$...#',
'#..@xx#',
'#######'
],
[
'#######',
'#.x.x.#',
'#..$..#',
'#..$..#',
'#.$#..#',
'#x.@..#',
'#######'
],
[
'#######',
'#..x..#',
'#.#.$.#',
'#x.$@.#',
'#..$..#',
'##..x.#',
'#######'
],
[
'#######',
'#...xx#',
'#..$..#',
'#..$$.#',
'#.#...#',
'#@x...#',
'#######'
],
[
'#######',
'#...xx#',
'#..$..#',
'#.$@$##',
'##.$..#',
'#xx...#',
'#######'
]]
function solve(grid){
  const n=grid[0].length, str=grid.join('')
  const rocks=Array.from(str.matchAll(/\$/g),x=>x.index)
  if(grid.some(row=>row.length!==n)||rocks.length!==str.split('x').length-1)throw Error('broken map')
  const seen=new Set()
  const q=[[str.indexOf('@'),rocks,'']]
  for(let i=0;i<q.length;i++){
    const [pos,b,path]=q[i]
    const key=pos+' '+b.sort().join('.')
    if(seen.has(key))continue
    seen.add(key)
    if(b.every(t=>str[t]==='x'))return path
    for(const [step,delta] of [-n,1,n,-1].entries()){
      const next=pos+delta, after=next+delta
      if(str[next]==='#')continue
      if(b.includes(next)&&(b.includes(after)||str[after]==='#'))continue
      q.push([next,b.map(x=>x===next?after:x),path+'URDL'[step]])
    }
  }
  return null
}
const shapes = {
'小小心意':'01010/11111/11111/01110/00100',
'松树':'00100/01110/11111/01110/00100',
'海上灯塔':'00100/01110/00100/01110/11111',
'月牙':'00111/01100/11000/01100/00111',
'茶杯':'000000/111110/100101/100101/111110/011000',
'小猫':'100001/110011/111111/101101/111111/011110',
'雨伞':'0001000/0111110/1111111/0001000/0001000/0101000/0010000',
'帆船':'0001000/0011100/0111110/1111111/0001000/1111111/0111110',
'幽灵':'0011100/0111110/1111111/1011101/1111111/1111111/1010101',
'星星':'0001000/0011100/1111111/0111110/0011100/0110110/1100011',
'掌机':'01111110/11000011/10000001/10000001/11111111/11011101/10001111/01111110',
'笑脸':'00111100/01111110/11011011/11011011/11111111/10111101/01000010/00111100',
'八爪鱼':'00111100/01111110/11111111/11011011/11111111/01111110/10100101/10100101',
'蝴蝶结':'10000001/11000011/11111111/11100111/11100111/11111111/11000011/10000001',
'屋顶':'00011000/00111100/01111110/11111111/01111110/01100110/01100110/01100110',
'樱桃':'00011000/00111100/00100100/01100110/11100111/11100111/11100111/01000010'
}
function count(str){
  const rows=str.split('/'), n=rows.length
  if(rows.some(r=>r.length!==n))throw Error('not square')
  const clues=s=>(s.match(/1+/g)||[]).map(x=>x.length).join(',')
  const all=Array.from({length:1<<n},(_,i)=>i.toString(2).padStart(n,'0'))
  const opts=rows.map(r=>all.filter(t=>clues(r)===clues(t)))
  const cols=rows.map((_,j)=>clues(rows.map(t=>t[j]).join('')))
  const possible=cols.map(c=>new Set(all.filter(t=>clues(t)===c).flatMap(t=>Array.from({length:n},(_,i)=>t.slice(0,i+1)))))
  let num=0
  function visit(i,a){
    if(i===n){num++;return}
    if(num>1)return
    for(const r of opts[i]){
      const next=a.map((v,j)=>v+r[j])
      if(next.every((v,j)=>possible[j].has(v)))visit(i+1,next)
    }
  }
  visit(0,rows.map(()=>''))
  return num
}
const answers=levels.map(solve)
console.log(answers.map((p,i)=>p?i+':'+p.length:i+':bad').join(' '))
const pics=Object.entries(shapes).filter(([name,str])=>{
  if(count(str)===1)return true
  console.log('ambiguous',name)
})
const boards=levels.map((r,i)=>[r,answers[i]]).filter(([r,path])=>path).sort((a,b)=>a[1].length-b[1].length)
if(boards.length<7 || pics.length<8)throw Error('too few qualified levels')
const dst='app/src/main/assets/'
fs.writeFileSync(dst+'levels.json',JSON.stringify({docks:boards.map(([r,ans])=>({map:r.join('/'),answer:ans})),shapes:pics.map(([name,str])=>({name,grid:str}))},null,1)+'\n')
console.log(boards.length+' solvable docks, '+pics.length+' unique artworks')
