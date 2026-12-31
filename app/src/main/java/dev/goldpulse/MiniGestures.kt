package dev.goldpulse

import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.pointerInput
import android.content.Context
import com.pico.spatial.core.ecs.Entity
import com.pico.spatial.core.math.Vector3
import com.pico.spatial.ui.foundation.gesture.TargetEntity
import com.pico.spatial.ui.foundation.gesture.data.InteractionKind
import com.pico.spatial.ui.foundation.gesture.detectSpatialPointerEvent
import com.pico.spatial.ui.foundation.gesture.detectSpatialTapGesture
import dev.goldpulse.TouchPart.*

private val InteractionKind.near get()=this==InteractionKind.Poke || this==InteractionKind.DirectPinch

// The system continues to handle the volume frame. Distant clicks still use
// PICO's own tap recognition (including gaze, controllers and the mouse).
// Do not turn a local drag into a second tap when the finger lifts.
internal fun Modifier.miniGestures(ctx:Context,session:MiniatureSession,model:Entity?)=
    pointerInput(model) {
        if(model!=null)detectSpatialTapGesture(ctx,TargetEntity.hit(model)){tap->
            if(session.rig===model && !tap.interactionKind.near)session.mainAction()
        }
    }.pointerInput(model) {
        if(model==null)return@pointerInput
        try {
            detectSpatialPointerEvent(ctx,TargetEntity.hit(model)){points->
                if(session.rig!==model || !session.ready || session.closed)return@detectSpatialPointerEvent false
                var used=false
                for(finger in points){
                    val id=finger.pointerId.value
                    if(!session.touch.owns(id) && !finger.kind.near)continue
                    if(!finger.pressed || finger.isUpEvent()){
                        if(session.touch.owns(id)){
                            session.letGo(id,finger.uptimeMillis)
                            used=true
                        }
                    }else{
                        val p=finger.position3D
                        if(session.sample(id,finger.targetedEntity,Vector3(p.x,p.y,p.z),
                            finger.uptimeMillis,finger.isDownEvent()))used=true
                    }
                }
                used
            }
        }finally{
            if(session.rig===model)session.cancelContact()
        }
    }

// Both the SDK and the QA fixture enter here. Avoid storing spatial samples
// in preferences, sending them to a service, or recording a hand skeleton.
internal fun MiniatureSession.sample(pointer:Long,entity:Entity?,view:Vector3,time:Long,down:Boolean):Boolean {
    if(closed || !ready || !view.x.isFinite() || !view.y.isFinite() || !view.z.isFinite())return false
    val map=surfaces?:return false
    if(!down && !touch.owns(pointer))return false
    val p=map.local(view)
    if(!down){
        val last=touch.point
        val accepted=touch.move(pointer,p,time)
        if(accepted && touch.zone.part==Clockwork && touch.zone.index==1 && touch.moved){
            val before=last.y-.423f
            val after=touch.point.y-.423f
            val angle=kotlin.math.atan2(before*touch.point.z-last.z*after,before*after+last.z*touch.point.z)
            winding+=angle.coerceIn(-.65f,.65f)*57.29578f
            draw(clock)
        }
        if(accepted && touch.zone.part==Joint && touch.moved){
            pose?.drag(touch.point,touch.zone.index)
            draw(clock)
        }
        return accepted
    }
    val target=map.zone(entity,p)?:return false
    if(!touch.begin(pointer,target,p,time,id==116 && d.b("focus"),map.normal(entity,target,p)))return false
    if(target.part==Joint){
        stopPosing()
        pose?.begin(p,target.index)
    }
    touching=true
    foley.down(touch,variant)
    if(target.part==Citrus)harvest?.take(target.index,map.branchPoint(target.index))
    if(target.part==Planet && !d.b("focus") && d.n("planet")!=target.index)
        d.set("planet" to target.index)
    if(target.part==Belly && d.b("asleep"))d.set("asleep" to false)
    draw(clock)
    return true
}

internal fun MiniatureSession.letGo(pointer:Long,time:Long){
    if(!ready || closed || !touch.owns(pointer))return
    val tap=touch.end(pointer,time)
    foley.up(touch,tap)
    if(deskModel)touching=touch.running
    if(touch.zone.part==Citrus){
        harvest?.drop(touch)
        draw(clock)
        return
    }
    if(touch.zone.part==Earth && !touch.moved){
        val route=flight
        if(route!=null && (route.stage in 1..2 || !tap && touch.age>=.39f)){
            route.pin(touch.point)
            if(route.stage==3){foley.depart();playing=true}
            draw(clock)
            return
        }
    }
    if(touch.zone.part==Clockwork && touch.zone.index==1){
        if(kotlin.math.abs(winding)>30f)sound?.wind() else if(tap)mainAction()
        winding=0f
        draw(clock)
        return
    }
    if(touch.zone.part==Joint){
        if(tap && touch.zone.index==0)turnPose() else savePose()
        return
    }
    if(!tap)return
    when(touch.zone.part){
        Clockwork->mainAction()
        Basket->regrow()
        Skewer->turnToast()
        Glass->if(playing)mainAction(2,true)
        Pond->if(playing)mainAction(fromHand=true)
        Belly->if(playing)mainAction(fromHand=true)
        Aircraft->{flight?.reverse();foley.depart();playing=true}
        Earth->touch.globe.spin(if(touch.point.x<0f)-72f else 72f)
        Moon->touch.moon.spin(173f)
        Sails->touch.wheel.spin(-512f)
        Planet->{
            d.set("focus" to !d.b("focus"))
            touch.face.brake()
        }
        else->Unit
    }
    draw(clock)
}

internal fun MiniatureSession.cancelContact(){
    val resetPose=touching && !playing && ready && !closed
    winding=0f
    touch.cancel()
    harvest?.cancel()
    touching=harvest?.running==true
    if(resetPose)draw(clock) else effects?.draw(this)
}

internal fun MiniatureSession.handHint()=when(id){
    124->"拧发条 · 点盒身"
    125->"拖关节 · 拨底座"
    111->when{
        fireToast==null->"拂过火焰带起火星"
        toastStage==4->"点烤串 · 换一串"
        else->"拖烤串 · 点翻面"
    }
    112->"划动引鱼 · 点喂 · 按住贝壳"
    113->when{
        variant!=0->"拂枝 · 点池浇水"
        growing->"新果正在枝头长出"
        picking->"拖动金桔 · 松手入篮"
        yieldCount==6->"满篮了 · 点篮再摘"
        yieldCount>0->"摘金桔 · 点篮还原"
        else->"摘金桔 · 点池浇水"
    }
    114->when(flightStage){
        1->"轻点地球选起点"
        2->"转动后点选终点"
        3->"拖飞机 · 点它返航"
        4->"已抵达 · 点飞机返航"
        else->"拨地月 · 长按选起点"
    }
    115->"拂云 · 引灯 · 推船"
    116->if(d.b("focus"))"拨动 · 点按返回" else "拨轨道 · 点星球"
    117->when(variant){
        0->"摸头 · 击掌 · 拨叶"
        4->"摸头 · 拂翼 · 拨尾"
        else->"摸头 · 击掌 · 拨尾"
    }
    else->when{
        birdState in 1..2->"托着走 · 松手送回"
        touching && touch.zone.part==Falls->"按住瀑布 · 看彩虹"
        else->"托海鹦 · 拨风车 · 拂水"
    }
}
