package dev.goldpulse

import android.graphics.*
import android.os.SystemClock
import kotlinx.coroutines.*
import java.time.*
import kotlin.math.*
import kotlin.random.Random

internal fun Face.games(){
    when(id) {
        91->sudoku()
        92->minefield()
        93->pairs()
        94->stones()
        95->lamps()
        96->pieces()
        97->twentyFour()
        98->dock()
        99->pixels()
        100->echo()
    }
}
private fun String.setAt(i:Int,c:Char)=substring(0,i)+c+substring(i+1)
internal fun Record.numbers(key:String)=strings(key).mapNotNull{it.toIntOrNull()}
private var grids:List<String>?=null
internal fun dailySudoku(pad:Pad,date:LocalDate):String {
    val list=grids?:pad.app.assets.open("sudoku.txt").bufferedReader().use{it.readLines()}.also{grids=it}
    return list[Math.floorMod(date.toEpochDay().toInt(),list.size)]
}
internal fun sameCellUnit(i:Int,j:Int)=i/9==j/9 || i%9==j%9 || i/27==j/27 && i%9/3==j%9/3
internal fun conflict(s:String,i:Int)=s[i]!='0' && s.indices.any{j->j!=i && s[i]==s[j] && sameCellUnit(i,j)}
private fun Face.sudoku() {
    val initial=dailySudoku(pad,today)
    val fresh=day!=d.s("day")
    val board=if(fresh)initial else d.s("grid",initial)
    val notes=if(fresh)List(81){0}else d.numbers("notes").takeIf{it.size==81}?:List(81){0}
    val pencil=d.b("pencil")
    val bad=board.indices.filter{conflict(board,it)}
    val done=bad.isEmpty() && '0' !in board
    val pick=v.n("pick",initial.indexOf('0'))
    val line=fade(ink,120)
    for(i in 0..80){
        val x=18+30*(i%9);val y=66+30*(i/9)
        val c=when {
            i==pick->fade(accent,70)
            i in bad->fade(colors.alertInk,41)
            board[pick]!='0' && board[i]==board[pick]->fade(accent,49)
            sameCellUnit(i,pick)->fade(accent,18)
            else->soft
        }
        box(x,y,30,30,c,0)
        if(board[i]!='0')middle(board[i].toString(),y+22,19,when{i in bad->colors.alertInk;initial[i]=='0'->accent;else->ink},24,x+15,if(initial[i]=='0')570 else 700)
        else if(notes[i]!=0)for(k in 0..8)if(notes[i] and (1 shl k)!=0)middle((k+1).toString(),y+9+k/3*10,10,accent,10,x+5+k%3*10)
        action("第 ${i/9+1} 行 ${i%9+1} 列",x,y,30,30){v.set("pick" to i)}
    }
    for(i in 0..9){
        val c=if(i%3==0)line else fade(ink,40);val w=if(i%3==0)1.9f else .7f
        line(18f+i*30,66f,18f+i*30,336f,c,w);line(18f,66f+i*30,288f,66f+i*30,c,w)
    }
    fun number(n:Int) {
        if(initial[pick]!='0'){pad.toast("这是题目给出的数字");return}
        var grid=board
        val next=notes.toMutableList()
        if(pencil && n>0 && board[pick]=='0')next[pick]=next[pick] xor (1 shl (n-1))
        else {
            next[pick]=0;grid=board.setAt(pick,n.digitToChar())
            if(n>0)for(j in 0..80)if(sameCellUnit(pick,j))next[j]=next[j] and (1 shl (n-1)).inv()
        }
        d.set("day" to day,"grid" to grid,"notes" to next.map{it.toString()})
    }
    middle(if(done)"顺利解出！" else if(bad.isEmpty())"今日 · 余 ${board.count{it=='0'}} 格" else "冲突 ${bad.size} 格",89,17,if(bad.isEmpty())accent else colors.alertInk,158,384)
    for(i in 0..8)btn((i+1).toString(),306+i%3*54,103+i/3*47,49,43,if(pencil)2 else 0,19){number(i+1)}
    btn(if(pencil)"候选 · 开" else "候选 · 关",306,246,155,42,if(pencil)2 else 0){d.toggle("pencil")}
    btn("擦除",306,295,74,43){number(0)}
    btn("重置",386,295,75,43){pad.ask("重置今日数独？"){d.set("grid" to null,"notes" to null,"pencil" to false)}}
}
internal fun neighbors(i:Int,n:Int)=buildList {
    for(y in max(0,i/n-1)..min(n-1,i/n+1))for(x in max(0,i%n-1)..min(n-1,i%n+1))if(y*n+x!=i)add(y*n+x)
}
internal fun reveal(board:String,mine:Set<Int>,n:Int,start:Int):String {
    if(board[start]!='.' || start in mine)return board
    val list=ArrayDeque<Int>();list.add(start)
    val next=board.toCharArray()
    while(list.isNotEmpty()) {
        val i=list.removeFirst()
        if(next[i]!='.' || i in mine)continue
        val around=neighbors(i,n)
        val count=around.count{it in mine}
        next[i]=count.digitToChar()
        if(count==0)for(j in around)if(next[j]=='.')list.add(j)
    }
    return next.concatToString()
}
private val fields=listOf("轻松 6×6" to 5,"标准 8×8" to 10,"挑战 9×9" to 15)
private fun Face.minefield() {
    val level=d.n("level",1)
    val n=listOf(6,8,9)[level]
    val amount=fields[level].second
    val size=270/n
    val cells=d.s("cells",".".repeat(n*n))
    val mines=d.numbers("mines").toSet()
    val start=d.l("start")
    val status=d.n("status")
    val flag=d.b("flag")
    val best=d.l("best$level")
    val spent=when{start==0L->0L;status>0->d.l("spent");else->max(0L,now-start)}
    fun reset(lev:Int=level){d.set("level" to lev,"cells" to null,"mines" to null,"start" to 0,"status" to 0,"flag" to false)}
    fun tap(i:Int){
        if(status!=0)return
        val ms=System.currentTimeMillis()
        if(flag) {
            if(cells[i]=='F')d.set("cells" to cells.setAt(i,'.'))
            else if(cells[i]=='.' && cells.count{it=='F'}<amount)d.set("cells" to cells.setAt(i,'F'))
            return
        }
        if(cells[i]!='.')return
        val mine=if(mines.isEmpty())(cells.indices-neighbors(i,n).toSet()-i).shuffled().take(amount).toSet()else mines
        val first=if(start==0L)ms else start
        val next=reveal(cells,mine,n,i)
        val end=when{i in mine->2;next.count{it.isDigit()}==n*n-amount->1;else->0}
        val t=(ms-first).coerceAtLeast(1)
        d.set("cells" to next,"mines" to mine.map{it.toString()},"start" to first,"status" to end,"spent" to t,
            "best$level" to if(end==1 && (best==0L || t<best))t else best)
    }
    for((i,c)in cells.withIndex()) {
        val x=19+i%n*size;val y=66+i/n*size
        val hit=status>0 && i in mines
        val fill=when{hit->fade(colors.alertInk,58);c=='.' || c=='F'->fade(accent,56);else->soft}
        box(x,y,size-2,size-2,fill,6)
        val cx=x+size/2-1;val cy=y+size/2-1
        if(hit) {
            dot(cx.toFloat(),cy.toFloat(),6f,colors.alertInk)
            for(j in 0..3){val a=j*PI/2;line(cx.toFloat(),cy.toFloat(),cx+9*cos(a).toFloat(),cy+9*sin(a).toFloat(),colors.alertInk,2f)}
        }else if(c=='F'){
            line(cx-5f,cy-9f,cx-5f,cy+9f,ink,2.5f)
            poly(colors.alertInk,cx-4f,cy-9f,cx+9f,cy-4f,cx-4f,cy.toFloat())
        }else if(c in '1'..'8')middle(c.toString(),cy+7,19,when(c){'1'->accent;'2'->colors.rising;else->colors.alertInk},27,cx)
        action("格子 ${i+1}",x,y,size-1,size-1){tap(i)}
    }
    middle(when(status){1->"全部排除";2->"踩到雷了";else->"余 ${amount-cells.count{it=='F'}} 面旗"},92,20,if(status==2)colors.alertInk else accent,151,383)
    middle(duration(spent),138,29,ink,149,383)
    middle("最佳 "+if(best>0)duration(best)else "—",165,15,muted,153,383)
    btn(fields[level].first,305,182,156,46){pad.choose("选择难度并重新开始",fields.map{it.first}){reset(it)}}
    btn(if(flag)"插旗模式" else "排雷模式",305,236,156,45,if(flag)2 else 0){d.toggle("flag")}
    btn("新一局",305,290,156,46,1){
        if(start>0 && status==0)pad.ask("重新开始？"){reset()}else reset()
    }
}
private val pairGlyphs=listOf(36,35,83,74,84,82)
private fun newPairs()=(0..5).flatMap{listOf(it,it)}.shuffled().map{it.toString()}
private fun Face.pairs() {
    val deck=d.numbers("deck").ifEmpty {listOf(0,1,2,3,3,4,1,5,2,5,0,4)}
    val first=d.n("first",-1)
    val matched=d.numbers("matched")
    val done=matched.size==12
    val showing=v.l("hide")>now
    fun reset(){d.set("deck" to newPairs(),"first" to -1,"matched" to null,"moves" to 0);v.set("hide" to 0)}
    for((i,k)in deck.withIndex()){
        val x=20+i%4*112;val y=63+i/4*75
        val shown=i in matched || i==first || showing && i in v.numbers("reveal")
        val c=colors.accent(k+1)
        box(x,y,105,69,if(shown)fade(c,if(i in matched)30 else 65) else fade(accent,58),16)
        if(shown)glyph(pairGlyphs[k],x+52f,y+34f,36f,c)
        else {
            dot(x+52f,y+34f,15f,fade(accent,146),1.5f)
            poly(accent,x+44f,y+38f,x+51f,y+27f,x+55f,y+33f,x+58f,y+31f,x+62f,y+38f)
        }
        action("翻牌 ${i+1}",x,y,105,69){
            if(!showing && i !in matched && i!=first){
                val cards=if(d.strings("deck").isEmpty())newPairs()else d.strings("deck")
                if(first==-1)d.set("deck" to cards,"first" to i,"moves" to d.n("moves")+1)
                else {
                    val match=deck[first]==deck[i]
                    val moves=d.n("moves")+1
                    if(!match)v.set("hide" to System.currentTimeMillis()+830,"reveal" to listOf(i.toString(),first.toString()))
                    d.set("first" to -1,"moves" to moves,"matched" to (if(match)matched+listOf(i,first)else matched).map{it.toString()},
                        "best" to if(match && matched.size==10)min(moves,d.n("best",9999))else d.n("best",9999))
                }
            }
        }
    }
    label((if(done)"完成  " else "${matched.size/2} / 6 对  ·  ")+"翻牌 ${d.n("moves")} 次",24,323,209,17,accent)
    if(d.n("best",9999)<9999)label("最佳 ${d.n("best")}",233,323,96,15,muted)
    btn("重新洗牌",333,293,127,kind=1){reset()}
}
internal fun winLine(moves:List<Int>,n:Int=11):List<Int> {
    val last=moves.lastOrNull()?:return emptyList()
    val stones=moves.filterIndexed{i,_->i%2==moves.lastIndex%2}.toSet()
    for((a,b)in listOf(1 to 0,0 to 1,1 to 1,1 to -1)){
        val line=mutableListOf(last)
        for(dir in listOf(-1,1)) {
            var x=last%n;var y=last/n
            while(true) {
                x+=dir*a;y+=dir*b
                val k=x+y*n
                if(x !in 0 until n || y !in 0 until n || k !in stones)break
                if(dir<0)line.add(0,k)else line.add(k)
            }
        }
        if(line.size>=5)return line
    }
    return emptyList()
}
private fun Face.stones() {
    val moves=d.numbers("moves")
    val win=winLine(moves)
    val preview=v.n("cell",-1)
    val black=moves.size%2==0
    val brown=col("7D5B3F")
    fun x(i:Int)=34+i%11*25f
    fun y(i:Int)=76+i/11*25f
    val shade=if(black)col("292B37") else Color.WHITE
    box(19,61,280,280,col("E0BA86"),17)
    for(j in 0..10){
        line(x(j),76f,x(j),326f,brown)
        line(34f,y(j*11),284f,y(j*11),brown)
    }
    for(i in listOf(24,30,60,90,96))dot(x(i),y(i),3.2f,brown)
    for(i in 0..120){
        val j=moves.indexOf(i)
        if(j>=0){
            dot(x(i)+.8f,y(i)+2,11f,col("46633210"))
            dot(x(i),y(i),10.6f,if(j%2==0)col("252733")else col("FAF8EE"))
            if(j==moves.lastIndex)dot(x(i),y(i),4f,col("EE5837"))
        } else if(win.isEmpty()) {
            if(i==preview)dot(x(i),y(i),10f,fade(shade,132))
            action("选择落点",x(i).toInt()-12,y(i).toInt()-12,25,25){v.set("cell" to i)}
        }
    }
    if(win.isNotEmpty())line(x(win.first()),y(win.first()),x(win.last()),y(win.last()),col("E8542F"),4f)
    val state=when{win.isNotEmpty()->if(black)"白方胜" else "黑方胜";moves.size>=121->"平局";else->if(black)"黑方走" else "白方走"}
    middle(state,102,24,ink,142,386)
    middle("${moves.size} 手",133,16,muted,130,386)
    middle(if(preview<0)"点格后确认" else "${'A'+preview%11} ${1+preview/11}",165,17,accent,139,386)
    btn("落子",312,186,149,46,1){
        if(preview>=0 && preview !in moves && win.isEmpty()){
            d.set("moves" to (moves+preview).map{it.toString()});v.set("cell" to -1)
        }else pad.toast("请先选一个空位")
    }
    btn("悔棋",312,239,149,46){d.set("moves" to moves.dropLast(1).map{it.toString()});v.set("cell" to -1)}
    btn("重新开始",312,292,149,46){pad.ask("开始新一局？"){d.set("moves" to null);v.set("cell" to -1)}}
}

internal fun lampMask(i:Int):Int {
    var z=1 shl i
    if(i%5>0)z=z or (1 shl (i-1))
    if(i%5<4)z=z or (1 shl (i+1))
    if(i>=5)z=z or (1 shl (i-5))
    if(i<20)z=z or (1 shl (i+5))
    return z
}
internal fun lampState(solution:Int):Int {
    var state=0x1ffffff
    for(i in 0..24)if(solution and (1 shl i)!=0)state=state xor lampMask(i)
    return state
}
private fun Face.lamps() {
    val level=d.n("level",1)
    val plan=d.n("bits",(1 shl 6) or (1 shl 12) or (1 shl 18))
    val state=lampState(plan)
    val win=state==0x1ffffff
    val hint=v.n("hint",-1)
    val night=col("233249")
    val amber=col("FFC765")
    fun new(level:Int) {
        var next=0
        do {
            next=(0..24).shuffled().take(min(20,level+2)).sumOf{1 shl it}
        }while(lampState(next)==0x1ffffff)
        d.set("bits" to next,"original" to next,"moves" to 0,"level" to level);v.set("hint" to null)
    }
    box(20,64,273,273,night,22)
    for(i in 0..24){
        val x=28+i%5*52;val y=72+i/5*52
        val on=state and (1 shl i)!=0
        if(on)glow(x+24f,y+24f,33f,col("69FEB65F"))
        rect(x+6f,y+6f,37f,37f,11f,if(on)amber else col("445877"))
        if(on)dot(x+24f,y+24f,9f,col("FFF1B9"))
        if(hint==i)rect(x+1f,y+1f,47f,47f,13f,Color.WHITE,2.5f)
        action("灯 ${i+1}",x,y,49,49){if(!win){d.set("bits" to (plan xor (1 shl i)),"moves" to d.n("moves")+1);v.set("hint" to null)}}
    }
    middle(if(win)"点亮了！" else "第 $level 关",99,22,accent,142,386)
    middle("${state.countOneBits()} / 25   ·   ${d.n("moves")} 步",137,16,muted,154,386)
    lines("点灯同步切换上下左右邻灯",171,133,16,2,318,ink,22)
    btn("提示",310,211,151,40){if(!win)v.set("hint" to plan.countTrailingZeroBits())}
    btn("重置",310,256,151,40){d.set("bits" to d.n("original",(1 shl 6) or (1 shl 12) or (1 shl 18)),"moves" to 0);v.set("hint" to null)}
    btn(if(win)"下一关" else "换一题",310,301,151,40,1){new(if(win)level+1 else level)}
}
private fun Face.pieces() {
    val n=d.n("size",3)
    val indices=(0 until n*n).toList()
    val layout=d.numbers("piece").ifEmpty{listOf(2,7,6,5,0,1,4,8,3)}
    val win=layout==indices
    val peek=v.b("peek")
    val pick=v.n("sel",-1)
    val style=d.n("style")
    val cell=268/n
    fun new(dim:Int=n,next:Int=style){
        val all=(0 until dim*dim).toList()
        val order=all.shuffled().let{if(it==all)it.reversed()else it}
        d.set("piece" to order.map{it.toString()},"moves" to 0,"style" to next,"size" to dim)
        v.set("sel" to -1,"peek" to false)
    }
    for((i,tile) in (if(peek)indices else layout).withIndex()){
        val x=21+i%n*cell;val y=67+i/n*cell
        val gap=if(peek || win)0 else 2
        clip(x.toFloat(),y.toFloat(),cell.toFloat()-gap,cell.toFloat()-gap,if(gap==0)0f else 8f)
        postcard(x-tile%n*cell,y-tile/n*cell,n*cell,n*cell,style)
        g.restore()
        if(i==pick && !peek)rect(x+2f,y+2f,cell-6f,cell-6f,7f,col("FFF9D6"),4f)
        action("图块 ${i+1}",x,y,cell,cell){
            if(!win && !peek){
                if(pick<0 || pick==i)v.set("sel" to if(pick==i)-1 else i)
                else {
                    val next=layout.replacing(i,layout[pick]).replacing(pick,tile)
                    d.set("piece" to next.map{it.toString()},"moves" to d.n("moves")+1);v.set("sel" to -1)
                }
            }
        }
    }
    middle(if(win)"拼好了！" else "${d.n("moves")} 次交换",97,21,accent,153,383)
    middle("点两块来交换",132,16,muted,155,383)
    clip(312f,149f,145f,72f,12f);postcard(312,149,145,72,style);g.restore()
    btn(if(peek)"继续" else "看原图",308,236,151,45){v.toggle("peek")}
    btn("选图与难度",308,290,151,46,1){
        pad.choose("选择图案",listOf("海湾","夜色","晚霞")){a->
            pad.choose("重新洗牌",listOf("3 × 3","4 × 4")){new(3+it,a)}
        }
    }
}
private val operators=listOf("+","−","×","÷")
internal data class Value(val value:Double,val expr:String)
internal fun combine(a:Value,b:Value,op:Int):Value? {
    val n=when(op){0->a.value+b.value;1->a.value-b.value;2->a.value*b.value;else->if(abs(b.value)<1e-10)return null else a.value/b.value}
    return Value(n,"(${a.expr}${operators[op]}${b.expr})")
}
internal fun answer24(items:List<Value>):String? {
    if(items.size==1)return items[0].expr.takeIf {abs(items[0].value-24)<1e-7}
    for(i in items.indices)for(j in items.indices)if(j!=i)for(op in 0..3) {
        if(i>j && op%2==0)continue
        val r=combine(items[i],items[j],op)?:continue
        val next=items.filterIndexed{k,_->k!=i && k!=j}+r
        answer24(next)?.let{return it}
    }
    return null
}
private fun Face.twentyFour() {
    val source=d.numbers("four").ifEmpty{listOf(5,5,5,1)}
    val values=source.map{Value(it.toDouble(),it.toString())}
    val list=d.rows().map{Value(it.optDouble("n"),it.optString("expr"))}.ifEmpty{values}
    val pick=v.n("first",-1)
    val op=v.n("op",-1)
    val win=list.size==1 && abs(list.first().value-24)<1e-7
    fun reset(next:List<Int>){
        d.set("four" to next.map{it.toString()},"rows" to null)
        v.set("first" to -1,"op" to -1)
    }
    middle(when{win->"正好 24！";list.size==1->"再试一次";pick==-1->"任选一个数";op<0->"选择运算符";else->"选择第二个数"},93,19,accent)
    val step=448/list.size
    list.forEachIndexed{i,z->
        btn(fmt(z.value,4),20+i*step,109,step-8,73,if(i==pick)1 else 0,26){
            if(pick<0 || op<0 || i==pick)v.set("first" to if(i==pick)-1 else i,"op" to -1)
            else {
                val r=combine(list[pick],z,op)
                if(r==null)pad.toast("不能除以零")else{
                    d.save((list.filterIndexed{j,_->j!=pick && j!=i}+r).map{obj("n" to it.value,"expr" to it.expr)})
                    v.set("first" to -1,"op" to -1)
                }
            }
        }
    }
    if(list.size>1)strip(operators,194,op){if(pick<0)pad.toast("先点一个数")else v.set("op" to it)}
    middle(list.joinToString("   "){it.expr},if(list.size>1)271 else 238,18,muted)
    buttons("重来" to {reset(source)},"解法" to {pad.read("一种解法",answer24(values).orEmpty()+" = 24")},"下一题" to {
        var next:List<Int>
        do{next=List(4){Random.nextInt(1,10)}}while(answer24(next.map{Value(it.toDouble(),it.toString())})==null)
        reset(next)
    })
}

private var puzzleData:org.json.JSONObject?=null
internal fun levels(p:Pad)=puzzleData?:org.json.JSONObject(p.app.assets.open("levels.json").bufferedReader().use{it.readText()}).also{puzzleData=it}
internal class Dock(map:String) {
    private val rows=map.split('/')
    val n=rows.first().length
    val height=rows.size
    val ground=map.replace("/","")
    val start=ground.indexOf('@')
    val cargo=ground.indices.filter{ground[it]=='$'}
    val targets=ground.indices.filter{ground[it]=='x'}.toSet()
    data class State(val x:Int,val crates:List<Int>)
    val initial=State(start,cargo)
    fun move(s:State,c:Char):State? {
        val step=when(c){'U'->-n;'D'->n;'L'->-1;'R'->1;else->return null}
        val next=s.x+step
        if(next !in ground.indices || ground[next]=='#')return null
        if(next !in s.crates)return s.copy(x=next)
        val push=next+step
        if(push !in ground.indices || ground[push]=='#' || push in s.crates)return null
        return State(next,s.crates.map{if(it==next)push else it})
    }
    fun after(moves:String)=moves.fold(initial){state,c->move(state,c)?:state}
    fun solved(s:State)=s.crates.all{it in targets}
}
private fun Face.dock() {
    val maps=levels(pad).list("docks")
    val level=d.n("level")
    val puzzle=maps[level]
    val dock=Dock(puzzle.getString("map"))
    val moves=d.s("path")
    val at=dock.after(moves)
    val done=dock.solved(at)
    val step=38
    val top=68+(7-dock.height)*step/2
    val wall=colors.tone("607F92","3E5C74")
    val brown=col("BF6D3F")
    fun go(dir:Char){
        if(!done && dock.move(at,dir)!=null){
            if(moves.length>=4096)pad.toast("步数已满，可以重来")else d.set("path" to moves+dir)
        }
    }
    fun jump(i:Int){d.set("level" to i,"path" to "")}
    for((i,c)in dock.ground.withIndex()) {
        val x=21+i%dock.n*step;val y=top+i/dock.n*step
        box(x,y,36,36,if(c=='#')wall else soft,7)
        if(c=='#') {
            line(x+7f,y+7f,x+26f,y+7f,col("55DDEAFA"),3f)
            continue
        }
        val cx=x+18f;val cy=y+18f
        if(i in dock.targets)dot(cx,cy,10f,colors.rising,3f)
        if(i in at.crates){
            val wood=if(i in dock.targets)colors.tone("39956E","46A77E")else brown
            box(x+2,y+3,32,32,wood,5)
            rect(x+6f,y+7f,24f,24f,1f,col("FFEAB9"),2f)
            line(x+7f,y+8f,x+29f,y+30f,col("FFEAB9"),3f)
            line(x+29f,y+8f,x+7f,y+30f,col("FFEAB9"),3f)
        }else if(i==at.x){
            dot(cx,cy,14f,col("2D4058"));rect(cx-9,cy-5,18f,12f,5f,col("FFE3B0"))
            dot(cx-4,cy,1.9f,col("273644"));dot(cx+4,cy,1.9f,col("273644"))
            rect(cx-11,cy-11,22f,7f,3f,col("FDB955"))
        }
        val delta=i-at.x
        if(delta in listOf(1,-1,dock.n,-dock.n))action("移动",x,y,36,36){go(when(delta){1->'R';-1->'L';dock.n->'D';else->'U'})}
    }
    middle("码头 ${level+1}/${maps.size}",89,19,ink,166,381)
    middle(if(done)"货箱已就位！" else "推到绿圈 · ${moves.length} 步",116,15,accent,166,381)
    btn("↑",356,128,51,48,2,23){go('U')}
    btn("←",300,180,51,48,2,23){go('L')}
    btn("↓",356,180,51,48,2,23){go('D')}
    btn("→",412,180,51,48,2,23){go('R')}
    btn("撤销",302,236,76,45){d.set("path" to moves.dropLast(1))}
    btn("重来",385,236,76,45){jump(level)}
    btn(if(done)"下一关" else "选关 / 提示",302,289,159,47,1){
        if(done)jump((level+1)%maps.size)else pad.choose("码头",listOf("看起点解法","切换关卡")){i->
            if(i==0) {
                val way=puzzle.getString("answer").map{"↑→↓←"["URDL".indexOf(it)]}.joinToString(" ")
                pad.read("从起点出发",way)
            }else pad.choose("跳转并重置当前进度",maps.indices.map{"码头 ${it+1}"}){jump(it)}
        }
    }
}
internal fun clues(line:String)=Regex("1+").findAll(line).map{it.value.length}.toList().ifEmpty{listOf(0)}
private fun Face.pixels() {
    val shapes=levels(pad).list("shapes")
    val level=d.n("level")
    val r=shapes[level]
    val pic=r.getString("grid").split("/")
    val target=pic.joinToString("")
    val n=pic.size
    val cells=d.s("progress",".".repeat(n*n))
    val done=target==cells.replace('x','0').replace('.','0')
    val mark=d.b("cross")
    val cell=219/n
    val w=cell*n;val x0=76+(219-w)/2;val y0=119+(219-w)/2
    for(i in 0 until n){
        val a=clues(pic[i]).joinToString(" ")
        val b=clues(pic.map{it[i]}.joinToString(""))
        val included=clues(cells.substring(i*n,i*n+n)).joinToString(" ")==a
        val vertical=clues((0 until n).map{cells[i+n*it]}.joinToString(""))==b
        label(a,x0-6,y0+i*cell+cell/2+5,60,15,if(included)accent else muted,610,right)
        for((j,number) in b.reversed().withIndex())middle(number.toString(),y0-7-j*14,14,if(vertical)accent else muted,25,x0+i*cell+cell/2)
    }
    for((i,c)in cells.withIndex()){
        val x=x0+(i%n)*cell;val y=y0+(i/n)*cell
        box(x,y,cell-2,cell-2,if(c=='1')accent else soft,4)
        if(c=='x')middle("×",y+cell/2+5,17,muted,24,x+cell/2)
        if(!done)action("方格 ${i+1}",x,y,cell,cell){
            val next=if(mark)'x'else '1'
            d.set("progress" to cells.setAt(i,if(next==c)'.' else next))
        }
    }
    middle("第 ${level+1} / ${shapes.size} 关",94,17,muted,148,383)
    middle(if(done)r.optString("name")else "像素谜题",132,22,accent,150,383)
    fun jump(i:Int){d.set("level" to i,"progress" to null,"cross" to false)}
    btn("规则",309,153,151,41){
        pad.read("逻辑画","数字是每行或每列连续实心格的长度。不同色块间至少空一格。再点一次可清除，× 只作标记。所有填色正确后自动揭晓。")
    }
    btn(if(mark)"标记 ×" else "填色",309,200,151,42,2){d.toggle("cross")}
    btn("重置",309,248,151,42){pad.ask("清空当前画板？"){jump(level)}}
    btn(if(done)"下一幅" else "选关",309,296,151,43,1){
        if(done)jump((level+1)%shapes.size)else pad.choose("选择关卡并清空当前进度",shapes.indices.map{"第 ${it+1} 关"}){jump(it)}
    }
}
private fun Pad.signal(index:Int) {
    playNote(pitch(listOf(0,2,4,7)[index]),358)
    v.set("lit" to index,"at" to System.currentTimeMillis())
}
internal fun Pad.replay(seq:List<Int>) {
    if(store.sandbox)return
    sequenceJob?.cancel()
    v.set("playing" to true,"sequence" to seq.map{it.toString()},"cursor" to 0,"miss" to false,"lit" to -1)
    sequenceJob=scope.launch {
        delay(320)
        for(note in seq){
            signal(note);delay(max(345,690-seq.size*20).toLong())
        }
        v.set("playing" to false,"lit" to -1)
    }
}
private fun Face.echo() {
    val seq=v.numbers("sequence")
    val cursor=v.n("cursor")
    val showing=v.b("playing")
    val fail=v.b("miss")
    val words=when{showing->"先听一遍";fail->"差一点，再试试";seq.isEmpty()->"记住亮起的顺序";else->"轮到你  ${cursor+1} / ${seq.size}"}
    label(words,25,92,268,19)
    label("最佳  ${d.n("best")} 音",455,92,148,16,muted,600,right)
    val colors=listOf("316D83","B44953","8E6319","4D5194")
    for(i in 0..3) {
        val x=20+i%2*224;val y=108+i/2*90
        val active=i==v.n("lit",-1) && now-v.l("at")<287
        val c=col(colors[i])
        box(x,y,216,82,if(active)col("FFF3BC") else c,24)
        if(active)glow(x+107f,y+41f,91f,col("ACFFFFB5"))
        middle(listOf("C","E","G","C′")[i],y+50,26,if(active)c else Color.WHITE,160,x+108)
        action("音符 ${i+1}",x,y,216,82){
            if(!showing) {
                pad.signal(i)
                when {
                    seq.isEmpty() || fail->Unit
                    seq.getOrNull(cursor)!=i->v.set("miss" to true)
                    cursor+1==seq.size->{
                        d.set("best" to max(d.n("best"),seq.size))
                        pad.replay(seq+Random.nextInt(4))
                    }
                    else->v.add("cursor")
                }
            }
        }
    }
    buttons("再听一次" to {if(seq.isNotEmpty())pad.replay(seq)else pad.toast("点开始出题")},
        (if(showing)"停止" else if(seq.isEmpty())"开始" else "新挑战") to {
            if(showing){pad.sequenceJob?.cancel();pad.synth.stop();v.set("playing" to false,"sequence" to null,"lit" to -1)}
            else pad.replay(List(3){Random.nextInt(4)})
        })
}
