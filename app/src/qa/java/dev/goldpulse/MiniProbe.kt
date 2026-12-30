package dev.goldpulse

import com.pico.spatial.core.ecs.simulation.CollisionCastHitMode
import com.pico.spatial.core.ecs.simulation.CollisionGroup
import com.pico.spatial.core.math.Vector3
import kotlinx.coroutines.delay

// Probe only the volume owned by this test instance. Compare visible-model
// targets to actual SDK collision hits without injecting global input.
internal suspend fun probeMiniature(toy:MiniatureSession,log:(String)->Unit){
    val root=checkNotNull(toy.rig)
    val scene=checkNotNull(root.scene)
    val group=CollisionGroup()
    val id=toy.id
    if(id==114){toy.d.set("moon" to true);toy.draw(toy.clock)}
    // Shared Space may keep a newly created volume in CREATED during
    // wake-up. Its rig exists but its collision scene has not ticked yet.
    val devices=toy.app.miniatures
    delay(92)
    var n=0
    var matches=0
    suspend fun cast(label:String,target:Vector3,direction:Vector3=Vector3(0f,0f,-1f)){
        val length=if(id==116)5.86f else 4.98f
        val a=Vector3(target.x-direction.x*length,target.y-direction.y*length,target.z-direction.z*length)
        fun query()=scene.rayCast(a,direction,length*2,CollisionCastHitMode.ALL,group,root).results
        var hits=query()
        var retries=0
        if(label!="empty" && hits.isEmpty()){
            var shown=0
            val deadline=android.os.SystemClock.uptimeMillis()+38_000
            while(hits.isEmpty() && shown<90 && android.os.SystemClock.uptimeMillis()<deadline){
                retries++
                if(devices.active(id))shown++
                delay(if(devices.active(id))28 else 71)
                hits=query()
            }
            log("ray-start $id $label active="+devices.active(id)+" awake=$shown retries=$retries")
        }
        if(label!="empty" && hits.isEmpty())error("No active collision for $id $label")
        val nearest=scene.rayCast(a,direction,length*2,CollisionCastHitMode.NEAREST,group,root).results.firstOrNull()
        val names=hits.map{if(it.entity.id==root.id)"rig" else it.entity.getName()}.distinct()
        val p=nearest?.position
        val first=nearest?.entity
        val part=if(first?.id==root.id)"rig" else first?.getName()
        if(label==part && label in names || (label=="empty" && hits.isEmpty() && first==null))matches++
        n++
        log("ray $id/$label found $names nearest=${nearest?.entity?.getName()} @ $p")
    }
    suspend fun test(name:String,x:Float,y:Float,z:Float,dir:Vector3=Vector3(0f,0f,-1f)){
        val local=Vector3(x,y,z)
        val p=if(name=="rig" || name=="empty")local else checkNotNull(root.findEntity(name)).convertPositionTo(local,root)
        cast(name,p,dir)
    }
    when(id){
        111->{
            test("rig",0f,1.36f,0f)
            test("empty",1.44f,2.81f,0f)
            toy.toggleToast()
            delay(124)
            test("Skewer",1.163f,0f,0f)
            test("Skewer",.121f,0f,0f)
            val tip=checkNotNull(root.findEntity("Skewer")).convertPositionTo(Vector3(1.29f,0f,0f),root)
            toy.toggleToast()
            delay(124)
            cast("empty",tip)
        }
        112->{test("rig",0f,1.57f,0f);test("rig",1f,-1f,.33f,Vector3(-1f,0f,0f))}
        113->{
            test("rig",.53f,.39f,.77f)
            // Aim just above the summer fruit rather than firing through it.
            repeat(8){i->
                if(toy.variant==0)test("Crown$i",if(i==5).193f else 0f,.198f,0f)
                else test("Crown$i",0f,.076f,0f)
            }
            if(toy.variant==0){
                test("Basket",0f,.084f,.015f)
                // Cast from several directions outside the whole canopy.
                // Count a fruit only if the SDK reports it as the first hit.
                for(i in 0 until CitrusHarvest.FRUIT){
                    val name="Citrus$i"
                    val p=checkNotNull(root.findEntity(name)).convertPositionTo(Vector3.ZERO,root)
                    val directions=listOf(Vector3(0f,0f,-1f),Vector3(0f,0f,1f),
                        Vector3(1f,0f,0f),Vector3(-1f,0f,0f),Vector3(0f,1f,0f),
                        Vector3(0f,-1f,0f),Vector3(-.8f,.6f,0f),Vector3(.8f,.6f,0f),
                        Vector3(0f,.6f,-.8f),Vector3(0f,.6f,.8f))
                    val from=directions.firstOrNull{direction->
                        val a=Vector3(p.x-direction.x*4.98f,p.y-direction.y*4.98f,p.z-direction.z*4.98f)
                        val first=scene.rayCast(a,direction,9.96f,CollisionCastHitMode.NEAREST,group,root)
                            .results.firstOrNull()
                        first?.entity?.getName()==name
                    }
                    cast(name,p,from?:directions[0])
                }
            }
        }
        114->{
            test("rig",0f,0f,0f)
            test("MoonBall",0f,0f,0f)
            val post=checkNotNull(toy.flight)
            post.pin(Tip(0f,0f,1.263f));post.pin(Tip(.764f,.035f,1.001f))
            toy.draw(toy.clock);delay(135)
            test("Airframe",.052f,.011f,0f)
            test("Airframe",.038f,0f,.164f)
            toy.routeMode();delay(131)
            test("rig",0f,0f,0f)
        }
        115->{test("rig",0f,2.052f,0f);test("WeatherVane",0f,.174f,0f)}
        116->{
            toy.d.set("focus" to false);toy.draw(toy.clock)
            delay(132)
            test("Sol",0f,0f,0f)
            repeat(8){test("Disc$it",0f,0f,0f,Vector3(0f,-1f,0f))}
            toy.d.set("focus" to true,"planet" to 4);toy.draw(toy.clock)
            delay(132)
            test("Detail3",0f,0f,0f)
        }
        117->{
            test("Body",0f,.092f,.35f)
            test("ArmL",-.117f,-.141f,.116f)
            test("ArmR",.117f,-.141f,.116f)
            for(side in intArrayOf(-1,1)){
                val label=if(side<0)"ArmL" else "ArmR"
                if(toy.variant==3)test(label,side*.25f,-.33f,.184f)
                else test(label,side*.18f,-.231f,.24f)
            }
            if(toy.variant==0)test("Tuft",0f,.26f,0f)
            else test("EarL",0f,.253f,0f)
            val back=Vector3(0f,0f,1f)
            when(toy.variant){
                0->test("Tuft",.301f,.424f,.046f)
                1->test("Tail",-.305f,-.096f,-.291f,back)
                2->test("Tail",.924f,.296f,-.214f,back)
                3->test("Tail",-.294f,-.349f,-.355f,back)
                4->{
                    test("Tail",.551f,-.179f,-.344f,back)
                    test("WingL",-.508f,.338f,-.034f,back)
                    test("WingR",.508f,.338f,-.034f,back)
                }
            }
        }
        118->{
            test(if(toy.d.b("night"))"Moonlit" else "Sunlit",.114f,-.68f,1.45f)
            val mill=if(toy.d.b("night"))"NightMill" else "Mill"
            test(mill,0f,0f,0f)
            test(mill,.068f,.673f,0f)
            test("Puffin",0f,.147f,.021f)
            test("Puffin",0f,.281f,.079f)
            test("Puffin",0f,.054f,.02f,Vector3(0f,-1f,0f))
        }
    }
    log("ray-check $id $matches/$n")
    check(matches==n){"$id incomplete collision checks $matches/$n, active=${devices.active(id)}"}
}
