package dev.goldpulse

import org.json.JSONObject
import java.time.*
import java.time.temporal.ChronoUnit
import kotlin.math.*

private fun Face.amountEntry(title:String,last:Double?,save:(Double)->Unit) {
    pad.number(title,last?.let{fmt(it)}?:"",.01,1e11){save((it*100).roundToLong()/100.0)}
}
private fun Face.valueColor(i:Int)=colors.accent((i%10)+1)
internal fun Face.assets() {
    val rows=d.rows()
    val hist=d.rows("months")
    val history=v.b("history")
    val total=rows.sumOf{it.optDouble("value",0.0)}
    fun edit(i:Int=-1) {
        val row=rows.getOrNull(i)
        pad.input("资产类别",row?.optString("name").orEmpty(),24){t->
            amountEntry("金额 · 统一使用人民币",row?.optDouble("value")){n->
                val item=obj("name" to t,"value" to n)
                d.save(if(i<0)listOf(item)+rows else rows.replacing(i,item))
                v.set("page" to 0,"history" to false)
            }
        }
    }
    if(history) {
        if(hist.isEmpty())empty("还没有月度快照","回到分布页，点「快照」保存这个月的金额")
        else {
            hist.drop(page(hist.size,3)*3).take(3).forEachIndexed{i,r->
                row(66+56*i,r.optString("month"),"${r.list().size} 项资产","¥"+moneyText(r.optDouble("total"))){
                    pad.choose(r.optString("month"),listOf("分布详情","删除快照")){j->
                        if(j==0)pad.read(r.optString("month"),r.list().joinToString("\n"){it.optString("name")+"    ¥"+moneyText(it.optDouble("value"))})
                        else pad.remove(r.optString("month")){d.save(hist.removed(page(hist.size,3)*3+i),"months")}
                    }
                }
            }
            spark(hist.reversed().map{it.optDouble("total")},40,244,400,32)
        }
        pager(hist.size,3)
        btn("返回分布",219,293,241,kind=1){v.set("history" to false,"page" to 0)}
        return
    }
    if(rows.isEmpty())empty("添加第一项资产","金额仅保存在本机，可按月留存快照")
    else {
        var angle=-90f
        for((j,r) in rows.withIndex()){
            val portion=(360*r.optDouble("value")/total).toFloat()
            arc(128f,167f,87f,angle,portion,valueColor(j),20f)
            angle+=portion
        }
        middle("资产合计",155,16,muted,140,128)
        middle("¥"+moneyText(total),188,22,ink,144,128)
        rows.drop(page(rows.size)*4).take(4).forEachIndexed {i,r->
            val j=page(rows.size)*4+i
            val y=68+54*i
            val value=r.optDouble("value")
            dot(250f,y+22f,5f,valueColor(j))
            label(r.optString("name"),264,y+19,108,17,ink,640)
            label(fmt(value*100/total,1)+"%",453,y+19,68,15,valueColor(j),620,right)
            label("¥"+moneyText(value),264,y+42,179,16,muted)
            action("编辑资产",232,y,230,54){
                pad.choose(r.optString("name"),listOf("修改","删除")){if(it==0)edit(j)else pad.remove(r.optString("name")){d.save(rows.removed(j))}}
            }
        }
    }
    pager(rows.size,width=154)
    btn("快照",181,293,80){
        val m=YearMonth.from(today).toString()
        if(rows.isEmpty())pad.toast("请先添加资产")
        else pad.ask("保存 $m 的快照？","同月的快照会被这次的分布替换。","保存"){
            d.save((listOf(feedRows(rows,"month" to m,"total" to total))+hist.filter{it.optString("month")!=m}).take(120),"months")
            pad.toast("已保存本月分布")
        }
    }
    btn("历史",269,293,80){v.set("history" to true,"page" to 0)}
    btn("＋ 资产",357,293,103,kind=1){edit()}
}
private val periodLabels=listOf("每月","每季度","每年")
private val periodMonths=listOf(1L,3L,12L)
internal fun renewal(r:JSONObject,from:LocalDate):LocalDate {
    val first=dateOf(r.optString("date"))?:from
    val step=periodMonths[r.optInt("period")]
    if(first>=from)return first
    val n=ChronoUnit.MONTHS.between(YearMonth.from(first),YearMonth.from(from))/step
    val t=first.plusMonths(n*step)
    return if(t>=from)t else first.plusMonths((n+1)*step)
}
internal fun Face.recurring() {
    val rows=d.rows()
    val next=YearMonth.from(today).plusMonths(1)
    val annual=rows.sumOf{it.optDouble("price")*(12/periodMonths[it.optInt("period")])}
    val future=rows.filter{YearMonth.from(renewal(it,next.atDay(1)))==next}
    val list=(if(v.b("next"))future else rows).sortedBy{renewal(it,today)}
    fun edit(i:Int=-1) {
        val r=rows.getOrNull(i)
        pad.input("订阅项目",r?.optString("name").orEmpty(),28){name->
            amountEntry("每次扣费 · 元",r?.optDouble("price")){n->
                pad.choose("扣费周期",periodLabels){p->
                    pad.dateInput("首次或下次扣费",r?.optString("date")?:day){date->
                        val item=obj("name" to name,"price" to n,"period" to p,"date" to date.toString())
                        d.save(if(i<0)rows+item else rows.replacing(i,item));v.set("next" to false,"page" to 0)
                    }
                }
            }
        }
    }
    label("下月 ¥"+moneyText(future.sumOf{it.optDouble("price")}),23,92,211,18,accent)
    label("折年 ¥"+moneyText(annual),453,92,219,17,muted,550,right)
    if(list.isEmpty())middle(if(v.b("next"))"下月没有扣费计划" else "记录会员续费和定期扣款",183,19,muted)
    list.drop(3*page(list.size,3)).take(3).forEachIndexed{i,r->
        val at=renewal(r,if(v.b("next"))next.atDay(1)else today)
        row(106+i*58,r.optString("name"),"$at · "+periodLabels[r.optInt("period")],"¥"+moneyText(r.optDouble("price"))){
            val j=rows.indexOf(r)
            pad.choose(r.optString("name"),listOf("修改","删除")){if(it==0)edit(j)else pad.remove(r.optString("name")){d.save(rows.removed(j))}}
        }
    }
    pager(list.size,3)
    btn(if(v.b("next"))"看全部" else "看下月",215,293,119){v.set("next" to !v.b("next"),"page" to 0)}
    btn("＋ 订阅",342,293,118,kind=1){edit()}
}
private val costs=listOf("餐饮","交通","日用","娱乐","居住","其他")
internal fun Face.budget() {
    val month=YearMonth.from(today).plusMonths(v.n("delta").toLong())
    val rows=d.rows()
    val ledger=rows.filter {it.optString("day").startsWith(month.toString())}
    val sum=ledger.sumOf{it.optDouble("cost")}
    val goals=costs.indices.map { d.f("$month:$it",d.f("limit$it")) }
    val limit=goals.sum()
    val over=sum>limit
    val details=v.b("ledger")
    label(month.toString(),22,88,114,18,ink,630)
    label("支出 ¥"+moneyText(sum)+" / "+moneyText(limit),457,88,329,17,if(over)colors.alertInk else accent,630,right)
    progressBar(22,102,435,sum/limit.coerceAtLeast(.01),if(over)colors.alertInk else accent,8)
    if(details) {
        if(ledger.isEmpty())middle("还没有本月支出",187,19,muted)
        ledger.drop(page(ledger.size,2)*2).take(2).forEachIndexed {i,r->
            row(119+56*i,costs[r.optInt("cat")],r.optString("day"),"¥"+moneyText(r.optDouble("cost"))){
                pad.remove("移除此笔消费"){d.save(rows.removed(rows.indexOf(r)))}
            }
        }
        pager(ledger.size,2,y=235,width=188)
        btn("返回分类",215,235,245){v.set("ledger" to false)}
    } else {
        for(i in costs.indices) {
            val g=goals[i]
            val paid=ledger.filter{it.optInt("cat")==i}.sumOf{it.optDouble("cost")}
            val x=20+(i%2)*224;val y=120+i/2*55
            box(x,y,216,50)
            label(costs[i],x+13,y+29,54,17)
            label(if(g==0.0 && paid==0.0)"设定预算" else "余 "+moneyText(g-paid),x+202,y+29,137,17,if(paid>g)colors.alertInk else accent,590,right)
            progressBar(x+13,y+38,188,paid/g.coerceAtLeast(.01),if(paid>g)colors.alertInk else accent,4)
            action("设置预算",x,y,216,50){
                pad.number("${month.monthValue} 月 · "+costs[i]+"预算",fmt(g),0.0,1e9){n->
                    val value=(n*100).roundToLong()/100.0
                    if(month==YearMonth.from(today))d.set("$month:$i" to value,"limit$i" to value)
                    else d.set("$month:$i" to value)
                }
            }
        }
    }
    buttons("月份" to {
        val range=(-23..1).reversed()
        pad.choose("查看月份",range.map{YearMonth.from(today).plusMonths(it.toLong()).toString()}){v.set("delta" to (1-it),"page" to 0)}
    },"明细" to {v.set("ledger" to true,"page" to 0)},"＋ 记一笔" to {
        pad.choose("消费类别",costs){i->
            amountEntry("${costs[i]} · 支出金额",null){n->
                val initial=if(month==YearMonth.from(today))day else month.atDay(1).toString()
                pad.dateInput("消费日期",initial){date->
                    val delta=ChronoUnit.MONTHS.between(YearMonth.from(today),YearMonth.from(date)).toInt()
                    d.save((listOf(obj("day" to date.toString(),"cat" to i,"cost" to n))+rows).sortedByDescending{it.optString("day")})
                    v.set("delta" to delta,"page" to 0)
                }
            }
        }
    })
}
