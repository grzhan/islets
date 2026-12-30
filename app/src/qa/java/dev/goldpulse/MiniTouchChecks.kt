package dev.goldpulse

import com.pico.spatial.core.ecs.CollisionComponent
import com.pico.spatial.core.ecs.Entity
import java.io.File
import org.json.JSONArray
import org.json.JSONObject
import com.pico.spatial.core.ecs.InteractableComponent
import com.pico.spatial.core.ecs.TransformComponent
import com.pico.spatial.core.math.Vector3
import dev.goldpulse.TouchPart.*
import kotlin.math.abs

// Real entities and the SDK conversion in a live volume. Replay synthetic
// finger samples only in the isolated QA package, never read room imagery.
internal suspend fun verifyContacts(toy:MiniatureSession,log:(String)->Unit) {
    check(toy.app.packageName.endsWith(".qa"))
    val rig=checkNotNull(toy.rig)
    val map=checkNotNull(toy.surfaces)
    checkNotNull(toy.effects){"Missing response rig ${toy.id}"}
    val id=toy.id
    val d=toy.d
    fun entity(name:String)=if(name.isEmpty())rig else checkNotNull(rig.findEntity(name)){name}
    fun pose(name:String)=checkNotNull(entity(name).components[TransformComponent::class.java])
    fun visible(name:String)=entity(name).selfEnabled
    val old=toy.playing
    toy.playing=false
    toy.clock=31f
    toy.eventTime=-60f
    toy.cancelContact()
    toy.draw(31f)
    probeMiniature(toy,log)
    var total=0
    var now=android.os.SystemClock.uptimeMillis()
    var maxError=0f
    val saved=d.n("weather")
    fun advance(steps:Int){
        repeat(steps){
            now+=24L
            toy.touch.step(.024f,now)
            toy.harvest?.step(toy.touch,.024f)
            toy.draw(31f)
        }
    }
    fun stroke(node:String,part:TouchPart,p:Tip,dx:Float=0f,dy:Float=0f,
               tap:Boolean=false,checkHeld:()->Unit={}){
        val target=entity(node)
        check(target.components[InteractableComponent::class.java]!=null){"$id/$node inactive"}
        check(checkNotNull(target.components[CollisionComponent::class.java]).collisionShape.isNotEmpty())
        val v=map.view(p)
        val result=map.local(v)
        val error=p.distance(result)*toy.touch.metersPerUnit
        maxError=maxOf(error,maxError)
        check(error<.0002f){"$id $node $p -> $v -> $result, delta=$error m"}
        check(toy.sample(22L,target,v,now,true))
        check(toy.touch.zone.part==part){"$id/$node expected $part got ${toy.touch.zone}"}
        check(!toy.sample(38L,target,v,now+1,true))
        check(!toy.sample(38L,target,v,now+2,false))
        toy.letGo(38L,now+3)
        check(toy.touch.owns(22L))
        repeat(6){
            val f=(it+1)/6f
            val next=map.view(Tip(p.x+f*dx,p.y+f*dy,p.z))
            check(toy.sample(22L,target,next,now+18L,false))
            advance(1)
        }
        check(toy.touch.moved!=tap)
        val effect=when(part){
            Skewer->"Skewer"
            Aircraft->"Airframe"
            Citrus->"Harvest"+checkNotNull(toy.harvest?.held).slot
            Basket->"Basket"
            Puffin->"Puffin"
            Planet,Moon,Earth,Pond->"TouchWave0"
            Beacon->"Glint"
            Vane->"Breeze0"
            Bottle->if(toy.weather==4)"Crystal0" else "TouchDot0"
            else->"TouchDot0"
        }
        check(visible(effect)){"$id/$part inactive $effect"}
        check(pose(effect).scaleVector.x>.0001f)
        checkHeld()
        if(id!=116 || !tap){
            if(part==Pet || part==Leaves || part==Glass || part==Bottle || part==Coals)advance(10)
            contactPose(toy,part)
        }
        toy.letGo(22L,now+4L)
        check(!toy.touch.pressed)
        advance(2)
        total++
    }
    when(id){
        111->{
            val heat=d.n("heat",1)
            val still=pose("Flame0").eulerAngles.roll
            stroke("",Coals,Tip(-.44f,1.23f,.67f),.947f){
                check(abs(pose("Flame0").eulerAngles.roll-still)>2f)
            }
            check(heat==d.n("heat",1))
            check(!visible("Skewer"))
            toy.toggleToast()
            fun onRod(x:Float):Tip {
                val p=entity("Skewer").convertPositionTo(Vector3(x,0f,0f),rig)
                return Tip(p.x,p.y,p.z)
            }
            val toast=checkNotNull(toy.fireToast)
            stroke("Skewer",Skewer,onRod(1.223f),-.585f,.441f){
                check(!visible("TouchDot0") && visible("Sugar0Step0") && visible("Sugar1Step0"))
                check(toast.x<-.25f && toast.y>2f && toast.roll==0f)
                check(abs(pose("Flame0").eulerAngles.roll-still)<.01f)
            }
            stroke("Skewer",Skewer,onRod(.184f),.713f,-.551f)
            check(toast.y<1.91f && toast.stage==1)
            fun cook(){
                repeat(254){toy.clock+=.052f;toy.draw(toy.clock)}
            }
            cook()
            check(toy.toastStage==3 && visible("Sugar0Step7") && visible("Sugar1Step0"))
            stroke("Skewer",Skewer,onRod(1.343f),tap=true)
            check(toast.roll>3f && !toast.ready)
            cook()
            check(toast.ready && toast.y>2.29f && visible("Sugar1Step7") && !visible("Sugar0Step0"))
            contactPose(toy,Skewer,"Toasted")
            stroke("Skewer",Skewer,onRod(-.17f),tap=true)
            check(!checkNotNull(toy.fireToast).ready && visible("Sugar0Step0"))
            toy.toggleToast()
            check(!visible("Skewer") && toy.fireToast==null && heat==d.n("heat",1))
            toy.clock=31f
        }
        112->{
            val hermit=pose("Hermit").position.x
            val resting=pose("Pincer0").eulerAngles.roll
            val stalk=pose("Stalk0").eulerAngles
            stroke("",Glass,Tip(.72f,-1.531f,2.02f),.24f){
                advance(11)
                check(pose("Pearl").position.y>.184f)
                check(abs(pose("Pincer0").eulerAngles.roll-resting)<.2f)
                check(pose("Stalk0").eulerAngles==stalk || abs(pose("Stalk0").eulerAngles.roll)<.1f)
                contactPose(toy,Glass,"Nacre")
            }
            stroke("",Glass,Tip(hermit-.28f,-1.475f,2.02f),.393f){
                advance(12)
                check(pose("Pearl").position.y<.05f)
                check(abs(pose("Pincer0").eulerAngles.roll-resting)>1.5f && pose("Stalk0").eulerAngles!=stalk)
                contactPose(toy,Glass,"Claws")
            }
            val start=pose("Swimmer1").position
            stroke("",Glass,Tip(.27f,-.18f,2.02f),.71f){
                check(pose("Swimmer1").position!=start)
            }
            stroke("",Glass,Tip(2.67f,.092f,2.02f),.964f){
                // A sustained drag still moves the curious fish while the
                // automatic school animation is paused.
                repeat(10){
                    val v=map.view(Tip(3.64f+.037f*it,.18f,2.02f))
                    check(toy.sample(22L,rig,v,now+18L,false))
                    advance(9)
                }
                contactPose(toy,Glass,"Chase")
                check(pose("Swimmer0").position.x>2.15f){"The right pane is out of reach"}
            }
            check(!visible("Feed2"))
            toy.playing=true
            stroke("",Glass,Tip(.68f,1.266f,2.02f),tap=true)
            check(visible("Feed2") && abs(checkNotNull(toy.feedAt)-.68f)<.002f)
            check(abs(pose("Feed2").position.x-.68f)<.2f)
            stroke("",Glass,Tip(-3.672f,1.465f,2.02f),tap=true)
            check(abs(pose("Feed2").position.x+3.672f)<.2f)
            toy.playing=false
            val zero=Vector3(0f,0f,0f)
            for((i,f) in ReefSchool().fish.withIndex().sortedBy { it.value.biteAt }){
                toy.draw(31f+f.biteAt)
                val food=entity("Feed$i").convertPositionTo(zero,entity("Swimmer$i"))
                val gape=pose("Bite$i").eulerAngles.roll
                check(visible("Feed$i") && gape< -15f){"$i closed $gape"}
                check(abs(food.x-.503f)<.003f && abs(food.z)<.003f && abs(food.y-f.lip)<.014f){
                    "Lost grain $i at $food"
                }
                contactPose(toy,Glass,"Bite$i")
            }
            toy.draw(35.5f)
            check(!visible("Feed3"))
        }
        113->{
            val before=pose("Crown0").eulerAngles
            stroke("Crown0",Leaves,Tip(1.11f,1.368f,.81f),.332f){
                check(before!=pose("Crown0").eulerAngles)
            }
            if(toy.variant==0){
                val crop=checkNotNull(toy.harvest)
                val list=listOf(0,6,19,28,15,18)
                for((j,i) in list.withIndex()){
                    val p=map.branchPoint(i)
                    check(visible("Citrus$i") && visible("Rind$i") && !visible("Harvest$j"))
                    val tap=j!=0
                    stroke("Citrus$i",Citrus,Tip(p.x,p.y,p.z+.105f),
                        if(tap)0f else -.618f,if(tap)0f else .271f,tap){
                        check(crop.held?.source==i && toy.picking && !visible("Rind$i"))
                        check(visible("Citrus$i") && visible("Harvest$j"))
                        if(!tap)check(pose("Harvest$j").position.x<p.x-.514f)
                    }
                    check(!visible("Citrus$i") && !toy.picking)
                }
                advance(86)
                check(crop.count==6 && toy.yieldCount==6 && crop.visit==1f)
                check(abs(pose("Butterfly").position.y-.841f)<.012f)
                for(f in crop.fruit){
                    val t=pose("Harvest${f.slot}").position
                    check(f.target.distance(Tip(t.x,t.y,t.z))<.005f)
                }
                stroke("Basket",Basket,Tip(-.104f,.673f,1.132f),tap=true)
                check(crop.returning)
                advance(53)
                check(crop.count==0 && !crop.returning && toy.yieldCount==0)
                list.forEach {i->check(visible("Citrus$i") && visible("Rind$i"))}
                check(crop.fruit.none{visible("Harvest${it.slot}")})
                val v=map.view(map.branchPoint(0))
                check(toy.sample(51L,entity("Citrus0"),v,now,true))
                check(toy.picking)
                toy.cancelContact()
                check(visible("Rind0") && visible("Citrus0") && !visible("Harvest0"))
                repeat(8){toy.pickOne()}
                advance(83)
                check(toy.yieldCount==6 && crop.held==null)
                toy.pickOne()
                advance(62)
                check(crop.count==0 && toy.yieldCount==0 && !crop.running)
            }
            check(!visible("Rain"))
            toy.playing=true
            stroke("",Pond,Tip(.51f,.51f,.72f),tap=true)
            check(visible("Rain"))
            toy.playing=false
        }
        114->{
            d.set("moon" to true)
            toy.draw(31f)
            val a=pose("Globe").eulerAngles
            stroke("",Earth,Tip(-.53f,.03f,1.116f),1.01f)
            val after=pose("Globe").eulerAngles
            check(a!=after && toy.touch.globe.rate>20f)
            advance(9)
            check(after!=pose("Globe").eulerAngles)
            stroke("MoonBall",Moon,Tip(1.74f,-.1f,0f),dy=.091f,tap=false)
            stroke("MoonBall",Moon,Tip(1.74f,-.1f,0f),tap=true)
            check(toy.touch.moon.rate>20f)
            val post=checkNotNull(toy.flight)
            check(toy.flightStage==0 && !visible("AirRoute"))
            val from=Tip(-.76f,.127f,1.001f)
            val dest=Tip(.694f,-.217f,1.031f)
            check(toy.sample(5L,rig,map.view(from),now,true))
            advance(25)
            toy.letGo(5L,now)
            check(toy.flightStage==2 && visible("AirRoute") && !visible("AirArc"))
            fun direction(name:String,expected:Tip){
                val p=entity(name).convertPositionTo(Vector3.ZERO,rig)
                val n=kotlin.math.sqrt(p.x*p.x+p.y*p.y+p.z*p.z)
                val m=expected.distance(Tip(0f,0f,0f))
                check(Tip(p.x/n,p.y/n,p.z/n).distance(Tip(expected.x/m,expected.y/m,expected.z/m))<.001f){"Air pin $name $p $expected"}
            }
            direction("AirFrom",from)
            stroke("",Earth,dest,tap=true)
            toy.playing=false
            check(toy.flightStage==3 && visible("AirArc") && toy.distance in 6900..10000)
            direction("AirTo",dest)
            val f=entity("Airframe").convertPositionTo(Vector3.ZERO,rig)
            stroke("Airframe",Aircraft,Tip(f.x,f.y,f.z),.593f,-.217f){
                check(post.progress>.193f)
            }
            repeat(137){toy.draw(31f+it*.1f)}
            check(post.stage==4)
            val p=entity("Airframe").convertPositionTo(Vector3.ZERO,rig)
            stroke("Airframe",Aircraft,Tip(p.x,p.y,p.z),tap=true)
            toy.playing=false
            check(post.stage==3)
            toy.routeMode()
            check(post.stage==0 && !visible("AirRoute"))
        }
        115->{
            d.set("weather" to 1)
            toy.draw(31f)
            check(!visible("Drops"))
            stroke("",Bottle,Tip(.04f,2.18f,1.23f),-.363f){check(visible("Drops"))}
            advance(145)
            check(!visible("Drops") && d.n("weather")==1)
            d.set("weather" to 4)
            val still=pose("Snow1").position
            stroke("",Bottle,Tip(.192f,2.17f,1.182f),-.337f){
                check(!visible("Drops") && visible("Flurry") && !visible("TouchDot0"))
                check(pose("Snow1").position!=still)
                contactPose(toy,Bottle,"Snowfall")
            }
            d.set("weather" to 1)
            val beamTip=Vector3(1f,0f,0f)
            for(side in listOf(1,-1)){
                val p=Tip(.16f,1.617f,1.21f*side)
                stroke("",Beacon,p,.412f,.13f){
                    repeat(21){
                        val v=map.view(Tip(.572f,1.747f,1.21f*side))
                        check(toy.sample(22L,rig,v,now+18L,false))
                        advance(1)
                    }
                    val tip=entity("Guide").convertPositionTo(beamTip,rig)
                    val light=pose("Glint").position
                    check(visible("Guide") && visible("Glint") && !visible("Drops"))
                    check(abs(tip.x-light.x)+abs(tip.y-light.y)+abs(tip.z-light.z)<.0026f){
                        "Beam diverges $tip -> $light"
                    }
                    check(light.z*side>.94f && abs(light.y-1.747f)<.004f)
                    contactPose(toy,Beacon,if(side>0)"GuideFront" else "GuideBack")
                }
                advance(52)
                check(!visible("Guide") && !visible("Glint") && !visible("Drops"))
            }
            val boat=pose("Boat").position
            val rudder=pose("Rudder").eulerAngles
            val canvas=if(toy.weatherNight)"MoonMain" else "Main"
            val sheet=pose(canvas).eulerAngles
            stroke("",Water,Tip(.32f,.694f,1.15f),.412f){
                advance(9)
                val next=pose("Boat").position
                check(next.x>boat.x+.063f && abs(next.x-pose("Wake").position.x)<.0001f)
                check(pose("Rudder").eulerAngles!=rudder && pose(canvas).eulerAngles!=sheet)
            }
            advance(188)
            check(abs(pose("Boat").position.x-boat.x)<.0002f)
            val weather=pose("WeatherVane").eulerAngles
            stroke("WeatherVane",Vane,Tip(.33f,3.713f,0f),-.316f){
                check(pose("WeatherVane").eulerAngles!=weather && !visible("TouchDot0"))
            }
            d.set("weather" to saved)
        }
        116->{
            d.set("focus" to false)
            toy.draw(31f)
            val center=entity("Disc4").convertPositionTo(com.pico.spatial.core.math.Vector3.ZERO,rig)
            val overview=pose("Ecliptic").quaternion
            stroke("Disc4",Planet,Tip(center.x,center.y,center.z+.29f),dx=.872f,dy=.398f)
            check(!d.b("focus") && pose("Ecliptic").quaternion!=overview)
            for(i in 0..8){
                val target=if(i==0)"Sol" else "Disc${i-1}"
                val zoom=if(i==0)"Sol" else "Detail${i-1}"
                val anchor=entity(target).convertPositionTo(com.pico.spatial.core.math.Vector3.ZERO,rig)
                stroke(target,Planet,Tip(anchor.x,anchor.y,anchor.z+.32f),tap=true)
                check(d.b("focus") && d.n("planet")==i && visible(zoom))
                val spin=if(i==0)"Sol" else "Spin${i-1}"
                val before=pose(spin).eulerAngles
                stroke(zoom,Planet,Tip(.05f,0f,1.4f),1.01f)
                check(d.b("focus") && pose(spin).eulerAngles!=before)
                stroke(zoom,Planet,Tip(.152f,.35f,1.44f),tap=true)
                check(!d.b("focus"))
            }
        }
        117->{
            stroke("Body",Pet,Tip(-.45f,1.64f,.52f),.6f){
                check(visible("Grin") && visible("Joy") && !visible("Eyes"))
            }
            val wrist=if(toy.variant!=3)pose("WristR").eulerAngles else null
            val arm=pose("ArmR").eulerAngles
            stroke("ArmR",Paw,Tip(.911f,1.058f,.17f),dy=.192f){
                check(arm!=pose("ArmR").eulerAngles && toy.touch.zone.index==1)
                if(wrist!=null)check(wrist!=pose("WristR").eulerAngles)
            }
            if(toy.variant!=0){
                val tail=pose("Tail").eulerAngles
                stroke("Tail",Tail,Tip(.164f,.718f,-.786f),dx=.391f){
                    check(tail!=pose("Tail").eulerAngles && visible("Grin"))
                }
            }
            if(toy.variant==4){
                for(i in intArrayOf(-1,1)){
                    val joint=if(i<0)"WingL" else "WingR"
                    val wing=pose(joint).eulerAngles
                    stroke(joint,Wing,Tip(i*.91f,1.312f,-.427f),dx=.268f*i){
                        check(toy.touch.zone.index==i && pose(joint).eulerAngles!=wing)
                    }
                }
            }
            toy.playing=true
            stroke("Body",Belly,Tip(0f,.74f,.762f),tap=true)
            check(visible("Delight"))
            toy.playing=false
            toy.cancelContact()
            val previousKind=toy.eventKind
            toy.eventKind=1
            toy.eventTime=31f
            toy.draw(32f)
            val bite=entity("Joy").convertPositionTo(Vector3(0f,0f,.035f),rig)
            val snack=pose("Snack").position
            check(visible("Snack") && abs(snack.x-bite.x)+abs(snack.y-bite.y)+abs(snack.z-bite.z)<.002f){
                "Pet ${toy.variant} missed its treat $bite -> $snack"
            }
            toy.draw(32.48f)
            check(!visible("Snack") && pose("Buddy").position.y>.334f)
            toy.eventKind=previousKind
        }
        118->{
            val mill=if(d.b("night"))"NightMill" else "Mill"
            val before=pose(mill).eulerAngles
            stroke(mill,Sails,Tip(-.97f,1.919f,.237f),.76f)
            check(toy.touch.wheel.rate<0f && pose(mill).eulerAngles!=before)
            val drop=pose("Fall6").scaleVector
            val nightBefore=d.b("night")
            val bow=if(nightBefore)"Moonbow" else "Rainbow"
            val alt=if(nightBefore)"Rainbow" else "Moonbow"
            stroke(if(nightBefore)"Moonlit" else "Sunlit",Falls,Tip(.091f,-.151f,1.487f),.214f){
                check(pose("Fall6").scaleVector!=drop && visible("VeilL") && !visible(bow))
                advance(29)
                check(visible(bow) && !visible(alt) && pose(bow).scaleVector.x>.91f)
                check(abs(pose("VeilR").position.y+.151f)<.001f)
                d.toggle("night");advance(1)
                check(!visible(bow) && visible(alt))
                d.toggle("night");advance(1)
            }
            check(visible(bow))
            advance(78)
            check(!visible(bow) && !visible(alt) && !visible("VeilR"))
            val bird=pose("Gull2").position
            stroke("",Island,Tip(.611f,.047f,.717f),.26f){check(pose("Gull2").position!=bird)}
            val home=pose("Puffin").position
            val night=d.b("night")
            val beak=pose("Bill").eulerAngles
            val wing=pose("PinionR").eulerAngles
            val finger=Tip(.817f,.593f,1.501f)
            stroke("Puffin",Puffin,finger,tap=true){
                check(toy.birdState==1 && pose("Bill").eulerAngles!=beak && !visible("TouchDot0"))
            }
            advance(5)
            check(toy.birdState==4 && pose("Puffin").position.y>home.y)
            check(pose("PinionR").eulerAngles!=wing)
            advance(37)
            check(toy.birdState==0 && pose("Puffin").position==home)
            val passing=pose("Gull1").position.y
            stroke("Puffin",Puffin,finger,-1.317f,1.003f){
                advance(19)
                val p=pose("Puffin").position
                check(toy.birdState==2 && abs(p.x+.5f)<.002f && abs(p.y-1.623f)<.002f)
                check(pose("Gull1").position.y>passing+.759f)
                contactPose(toy,Puffin,"Perched")
            }
            check(toy.birdState==3)
            advance(8)
            contactPose(toy,Puffin,"Flight")
            advance(66)
            check(toy.birdState==0 && pose("Puffin").position==home)
            check(d.b("night")==night && !toy.playing)
        }
    }
    check(!toy.playing)
    toy.cancelContact()
    toy.eventTime=-60f
    toy.draw(31f)
    toy.playing=old
    motionTape(toy,log)
    log("$id variant=${toy.variant} contacts=$total surfaces=${map.count} maxRoundTripMm=${maxError*1000} OK")
}

// Only named, synthetic transforms in the model's own coordinates. The rig
// root and every system or view transform are intentionally excluded.
private fun contactPose(toy:MiniatureSession,part:TouchPart,label:String=part.name) {
    val table=JSONObject()
    fun capture(node:Entity){
        val key=node.getName()
        if(!key.isNullOrEmpty() && !key.startsWith("Part_")){
            val t=checkNotNull(node.components[TransformComponent::class.java])
            val p=t.position;val q=t.quaternion;val k=t.scaleVector
            val values=JSONArray()
            for(v in floatArrayOf(p.x,p.y,p.z,q.x,q.y,q.z,q.w,k.x,k.y,k.z)){
                check(v.isFinite())
                values.put(v.toDouble())
            }
            values.put(node.selfEnabled)
            table.put(key,values)
        }
        for(c in node.getChildren())capture(c)
    }
    for(node in checkNotNull(toy.rig).getChildren())capture(node)
    val folder=File(toy.app.filesDir,"qa/contact").apply{mkdirs()}
    val index=if(toy.id==116)toy.d.n("planet") else toy.variant
    File(folder,"${toy.id}_${index}_$label.json").writeText(table.toString())
}
