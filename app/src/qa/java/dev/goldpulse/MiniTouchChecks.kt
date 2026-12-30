package dev.goldpulse

import com.pico.spatial.core.ecs.CollisionComponent
import com.pico.spatial.core.ecs.InteractableComponent
import com.pico.spatial.core.ecs.TransformComponent
import dev.goldpulse.TouchPart.*
import kotlin.math.abs

// Real entities and the SDK conversion in a live volume. Replay synthetic
// finger samples only in the isolated QA package, never read room imagery.
internal fun verifyContacts(toy:MiniatureSession,log:(String)->Unit) {
    check(toy.app.packageName.endsWith(".qa"))
    val rig=checkNotNull(toy.rig)
    val map=checkNotNull(toy.surfaces)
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
    var total=0
    var now=android.os.SystemClock.uptimeMillis()
    var maxError=0f
    val saved=d.n("weather")
    fun advance(steps:Int){
        repeat(steps){
            now+=24L
            toy.touch.step(.024f,now)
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
        checkHeld()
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
        }
        112->{
            val start=pose("Swimmer1").position
            stroke("",Glass,Tip(.27f,-.18f,2.02f),.71f){
                check(pose("Swimmer1").position!=start)
            }
            check(!visible("Feed2"))
            toy.playing=true
            stroke("",Glass,Tip(.68f,1.266f,2.02f),tap=true)
            check(visible("Feed2") && abs(checkNotNull(toy.feedAt)-.68f)<.002f)
            check(abs(pose("Feed2").position.x-.68f)<.2f)
            toy.playing=false
        }
        113->{
            val before=pose("Crown0").eulerAngles
            stroke("Crown0",Leaves,Tip(1.11f,1.368f,.81f),.332f){
                check(before!=pose("Crown0").eulerAngles)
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
        }
        115->{
            d.set("weather" to 1)
            toy.draw(31f)
            check(!visible("Drops"))
            stroke("",Bottle,Tip(.04f,2.18f,1.23f),-.363f){check(visible("Drops"))}
            advance(145)
            check(!visible("Drops") && d.n("weather")==1)
            val boat=pose("Boat").position
            stroke("",Water,Tip(.32f,.694f,1.15f),.412f){check(pose("Boat").position!=boat)}
            val weather=pose("WeatherVane").eulerAngles
            stroke("WeatherVane",Vane,Tip(.33f,3.713f,0f),-.316f){
                check(pose("WeatherVane").eulerAngles!=weather)
            }
            d.set("weather" to saved)
        }
        116->{
            d.set("focus" to false)
            toy.draw(31f)
            for(i in 0..8){
                val target=if(i==0)"Sol" else "Disc${i-1}"
                val zoom=if(i==0)"Sol" else "Detail${i-1}"
                stroke(target,Planet,Tip(.27f,0f,.31f),tap=true)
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
            val arm=pose("ArmR").eulerAngles
            stroke("ArmR",Paw,Tip(.911f,1.058f,.17f),dy=.192f){
                check(arm!=pose("ArmR").eulerAngles && toy.touch.zone.index==1)
            }
            toy.playing=true
            stroke("Body",Belly,Tip(0f,.74f,.762f),tap=true)
            check(visible("Delight"))
            toy.playing=false
        }
        118->{
            val mill=if(d.b("night"))"NightMill" else "Mill"
            val before=pose(mill).eulerAngles
            stroke("Gearbox",Sails,Tip(-.97f,1.919f,.237f),.76f)
            check(toy.touch.wheel.rate<0f && pose(mill).eulerAngles!=before)
            val drop=pose("Fall6").scaleVector
            stroke("",Falls,Tip(.091f,-.151f,1.487f),.262f){check(pose("Fall6").scaleVector!=drop)}
            val bird=pose("Gull2").position
            stroke("",Island,Tip(.611f,.047f,.717f),.26f){check(pose("Gull2").position!=bird)}
        }
    }
    check(!toy.playing)
    toy.cancelContact()
    toy.eventTime=-60f
    toy.draw(31f)
    toy.playing=old
    log("$id variant=${toy.variant} contacts=$total surfaces=${map.count} maxRoundTripMm=${maxError*1000} OK")
}
