package dev.goldpulse

import android.app.*
import android.os.Bundle
import android.util.Log
import com.pico.spatial.core.ecs.TransformComponent
import com.pico.spatial.ui.platform.containers.openWindowContainer
import kotlinx.coroutines.*
import java.io.File

internal fun miniPrepare(app:IsletsApp,start:Int,end:Int,grouped:Boolean){
    check(app.packageName.endsWith(".qa") && start<=end && (start..end).all {widgetsById[it]?.volume==true})
    check(app.getSharedPreferences("groups",0).edit().clear().putBoolean("mode",grouped)
        .putBoolean("initialized",true).putBoolean("showTop",false).commit())
    check(app.getSharedPreferences("islands",0).edit().putStringSet("open",emptySet()).commit())
    check(app.getSharedPreferences("workshop",0).edit().clear().commit())
    check(app.getSharedPreferences("miniatures",0).edit().clear()
        .putStringSet("open",(start..end).map{it.toString()}.toSet()).commit())
}

internal suspend fun miniCheck(app:IsletsApp,folder:File,start:Int,end:Int,recovery:Boolean=false) {
    check(app.packageName.endsWith(".qa") && start<=end && (start..end).all {widgetsById[it]?.volume==true})
    if(recovery)check(BuildConfig.REMOTE_MODELS && start in setOf(113,117))
    val ids=start..end
    val report=File(folder,"mini$start.txt").apply {writeText("")}
    fun log(msg:String){report.appendText(msg+"\n");Log.i("WidgetCheck",msg)}
    val windows=mutableListOf<Activity>()
    val callback=object:Application.ActivityLifecycleCallbacks {
        override fun onActivityCreated(a:Activity,b:Bundle?){windows.add(a);log("create "+a.javaClass.simpleName)}
        override fun onActivityStarted(a:Activity){}
        override fun onActivityResumed(a:Activity){}
        override fun onActivityStopped(a:Activity){}
        override fun onActivityPaused(a:Activity){}
        override fun onActivitySaveInstanceState(a:Activity,b:Bundle){}
        override fun onActivityDestroyed(a:Activity){windows.remove(a)}
    }
    val toys=app.miniatures
    app.registerActivityLifecycleCallbacks(callback)
    try{
        log("open=${toys.opened} grouped=${app.groups.enabled}")
        check(toys.opened==ids.toSet())
        val before=Rail.entries.map{app.groups.tiles(it)}
        app.bringHub()
        delay(1750)
        if(toys.sessions.isEmpty() && !app.restored){
            log("Hub in background, requesting QA containers directly")
            for(n in ids){
                app.openWindowContainer(MINI,spec(n).tag,Bundle().apply{ putInt("miniature",n) })
                delay(420)
            }
        }
        withTimeout(76000){
            while(!ids.all{toys.sessions[it]?.let{t->t.ready||t.summary.isNotBlank()}==true})delay(133)
        }
        delay(1200)
        for(i in ids){
            val session=checkNotNull(toys.sessions[i])
            // Model decoding can complete before the first choreographer
            // callback after standby. Check a real tick, not just load().
            if(i>=124)repeat(3){session.draw(session.clock)}
            withTimeout(7400){
                while(toys.active(i) && session.frames<3)delay(42)
            }
            log("$i ${session.summary} active=${toys.active(i)} frames=${session.frames}")
            val rig=checkNotNull(session.rig)
            val part=when(i){
                111->"Flame0";112->"Swimmer0";113->"Crown0";114->"Globe"
                115->"Bottle";116->"Orbit3";117->"Body";124->"Drum";125->"Plinth";else->"Mill"
            }
            val node=rig.findEntity(part)
            if(node==null)log("missing $part, got "+rig.getChildren().map{it.getName()})
            val t=checkNotNull(node).components[TransformComponent::class.java]
            log("joint $part pos=${t?.position} angle=${t?.eulerAngles} enabled=${node.selfEnabled}")
            check(session.ready && session.attachment!=null)
            if(!toys.active(i)){
                val host=windows.filterIsInstance<MiniatureActivity>().firstOrNull{it.item==i}
                log("background ${host?.lifecycle?.currentState}, testing motion directly")
                for(n in 1..9){session.draw(n*.148f);delay(30)}
            }
            log("pose ${t?.position} angle=${t?.eulerAngles} scale=${t?.scaleVector}")
            check(session.frames>1)
        }
        for(i in ids){
            val toy=checkNotNull(toys.sessions[i])
            fun part(name:String)=checkNotNull(toy.rig?.findEntity(name)){"$i $name"}
            fun visible(name:String)=part(name).selfEnabled
            fun animate(age:Float){toy.draw(toy.eventTime+age)}
            val old=toy.clock
            toy.mainAction(if(i==117)1 else 0)
            animate(.54f)
            when(i) {
                111->{
                    check(toy.d.n("heat")==2)
                    fun pose(name:String)=checkNotNull(part(name).components[TransformComponent::class.java])
                    val start=pose("FlameJet5").position
                    val twist=pose("Flame0").eulerAngles
                    val ash=pose("Ember17").position
                    animate(.872f)
                    check(pose("FlameJet5").position!=start && pose("Flame0").eulerAngles!=twist)
                    check(pose("Ember17").position!=ash)
                    for(j in 0..8)check(pose("FlameJet$j").scaleVector.x>0f)
                }
                112->{
                    check(visible("Feed1"))
                    fun pose(name:String)=checkNotNull(part(name).components[TransformComponent::class.java])
                    val glints=pose("Shimmer").position
                    val crab=pose("Hermit").position
                    val elbow=pose("Claw1").eulerAngles
                    val breathing=pose("Valve").eulerAngles
                    animate(1.725f)
                    check(pose("Pearl").position.y>.072f)
                    check(pose("Valve").eulerAngles!=breathing && pose("Claw1").eulerAngles!=elbow)
                    animate(8f)
                    check(!visible("Feed1") && pose("Pearl").position.y<.05f)
                    check(pose("Shimmer").position!=glints && pose("Hermit").position!=crab)
                    part("Shaft");part("Stride0");part("Stride1")
                }
                113->{
                    check(visible("Rain"))
                    fun pose(name:String)=checkNotNull(part(name).components[TransformComponent::class.java])
                    for(j in 0 until 17){
                        val landing=1.082f+.078f*j
                        animate(landing-.002f)
                        check(visible("Drop$j") && !visible("Impact$j"))
                        check(pose("Drop$j").position.y in 0f.. .011f)
                        val center=pose("Line$j").position
                        animate(landing+.103f)
                        check(!visible("Drop$j") && visible("Impact$j"))
                        val impact=pose("Impact$j")
                        check(impact.scaleVector.y>.5f && impact.position.x==center.x && impact.position.z==center.z)
                        check(kotlin.math.abs(impact.position.y-center.y-.002f)<.001f)
                    }
                    animate(5f)
                    check(!visible("Rain") && !visible("Moisture"))
                }
                114->{
                    check(visible("LunarOrbit") && visible("MoonPath") && visible("Clouds"))
                    fun angle(name:String)=checkNotNull(part(name).components[TransformComponent::class.java]).eulerAngles
                    val start=angle("MoonHand")
                    val phase=angle("LunaYaw")
                    val solar=angle("SunHand")
                    animate(1.078f)
                    check(angle("LunaYaw")!=phase && angle("SunHand")!=solar && angle("MoonHand")!=start)
                    check(angle("LunarOrbit")==angle("MoonPath"))
                    part("LunaRise");part("Luna")
                    for(light in 0..2){
                        toy.d.set("light" to light)
                        animate(1.7f)
                        check(visible("Aurora")==(light!=1) && visible("AuroraEast")==(light==2))
                        for((p,pair) in listOf("Terra" to "CloudLayer","FullDay" to "DayVapor","NightLights" to "NightVapor").withIndex()){
                            check(visible(pair.first)==(p==light) && visible(pair.second)==(p==light))
                        }
                    }
                    toy.d.set("clouds" to false,"moon" to false)
                    animate(4f)
                    check(!visible("LunarOrbit") && !visible("MoonPath") && !visible("Clouds") && !visible("MoonHand"))
                }
                115->{
                    check(surfaceWind(obj("temperature_2m" to 9))==null)
                    check(surfaceWind(obj("wind_speed_10m" to 2,"wind_direction_10m" to -1))==null)
                    for((j,label) in listOf("北风","东北风","东风","东南风","南风","西南风","西风","西北风","北风").withIndex()){
                        val wind=checkNotNull(surfaceWind(obj("wind_speed_10m" to 3.4,"wind_direction_10m" to 45*j)))
                        check(wind.label==label && wind.bearing==90f-45f*(j%8))
                        check(wind.copy(speed=0f).label=="静风")
                    }
                    for(n in 1..5)for(night in listOf(false,true)){
                        toy.d.set("weather" to n,"night" to night)
                        toy.draw(.21f)
                        val rain=n==3||n==5
                        check(visible("Drops")==rain && visible("RainCloud")==rain)
                        check(visible("MoonBay")==night && visible("Headland")!=night)
                        check(visible("Snowcap")==(!night && n==4)&&visible("MoonIce")== (night&&n==4))
                        check(visible("Bolt")== (n==5))
                        check(visible("Sounding") && !visible("Breakwater"))
                        check(visible("NightBeam")==night)
                        check(visible("Sloop")!=night && visible("MoonSloop")==night)
                        check(visible("Jib")!=night && visible("MoonJib")==night)
                        check(visible("Main")!=night && visible("MoonMain")==night)
                        check(toy.bottleWind==null)
                        val vane=checkNotNull(part("WeatherVane").components[TransformComponent::class.java])
                        val beak=vane.eulerAngles
                        checkNotNull(part("Crest2").components[TransformComponent::class.java])
                        checkNotNull(part("Pennant").components[TransformComponent::class.java])
                        check(visible("LitPuff")!=night && visible("MoonPuff")==night)
                        check(visible("LitAnvil")!=night && visible("MoonAnvil")==night)
                        check(visible("Sun")== (!night&&n<3)&&visible("Night")== (night&&n<3))
                        toy.draw(.63f)
                        check(vane.eulerAngles!=beak)
                        check(!visible("Bolt"))
                        if(rain){
                            fun pose(name:String)=checkNotNull(part(name).components[TransformComponent::class.java])
                            val beacon=pose("Beacon").eulerAngles
                            for(j in 0..7){
                                val freq=.864f+.061f*(j%5)
                                val phase=.7548777f*j+.0127f*j*j
                                val hit=(7.74f-phase)/freq
                                toy.draw(hit-.001f)
                                check(visible("Rain$j") && !visible("Splash$j"))
                                val bead=pose("Rain$j").position
                                toy.draw(hit+.043f)
                                check(!visible("Rain$j") && visible("Splash$j"))
                                val circle=pose("Splash$j").position
                                check(kotlin.math.abs(bead.x-circle.x)<.003f &&
                                    kotlin.math.abs(bead.z-circle.z)<.003f && bead.y<circle.y)
                                check(pose("Splash$j").scaleVector.x>.2f)
                            }
                            toy.draw(6.61f)
                            check(visible("Bolt")== (n==5))
                            check(visible("Breakwater") && !visible("Sounding"))
                            check(pose("Beacon").eulerAngles!=beacon)
                        }
                        if(n==4){
                            val flake=checkNotNull(part("Snow22").components[TransformComponent::class.java])
                            val pos=flake.position
                            toy.draw(.957f)
                            check(flake.position!=pos && flake.scaleVector.x>0f)
                        }
                    }

                }
                116->checkOrrery(toy)

                117->{
                    check(visible("Snack") && visible("Delight"))
                    val star=checkNotNull(part("Wish3").components[TransformComponent::class.java])
                    val beforeStar=star.position
                    animate(1.4f)
                    check(!visible("Snack") && visible("Delight") && star.position!=beforeStar)
                    animate(3f)
                    check(!visible("Delight"))
                    toy.draw(7.621f)
                    check(visible("Closed") && !visible("Eyes"))
                    toy.draw(7.721f)
                    check(visible("Eyes") && !visible("Closed"))
                    for(side in listOf("L","R")){
                        val iris=checkNotNull(part("Iris$side").components[TransformComponent::class.java])
                        check(iris.scaleVector.y in 0.4f..0.9f)
                    }
                }
                118->{
                    fun checkLight(night:Boolean){
                        for(name in listOf("Lanterns","Moonlit","TreeNight","NightMill"))check(visible(name)==night){"$name at night=$night"}
                        for(name in listOf("SunFlag","Sunlit","TreeTop","Mill"))check(visible(name)!=night){"$name at night=$night"}
                    }
                    checkLight(true)
                    val main=toy.rig
                    for(j in 1..4){
                        toy.mainAction()
                        animate(.53f+j*1.37f)
                        checkLight(j%2==0)
                        check(toy.rig===main)
                    }
                    part("Port1");part("Firefly8");part("Puff4")
                    fun pose(name:String)=checkNotNull(part(name).components[TransformComponent::class.java])
                    val smoke=pose("Puff8").scaleVector
                    val drop=pose("Fall18").position
                    val plume=pose("Spindrift6").position
                    val eye=pose("Gaze1").eulerAngles
                    animate(6.84f)
                    check(pose("Puff8").scaleVector!=smoke)
                    check(pose("Fall18").position!=drop && pose("Spindrift6").position!=plume)
                    check(pose("Gaze1").eulerAngles!=eye)
                    // Wingbeats are interrupted by long glides. Sample
                    // the absolute animation clock, not the last tap.
                    for((time,expected) in listOf(1.5f to 10.256f,2f to 10.256f,
                            3.35f to -5.588f,3.93f to 17.404f,5.1f to 22.11f)){
                        toy.draw(time)
                        val left=pose("PortTip2").eulerAngles.roll
                        val right=pose("StarTip2").eulerAngles.roll
                        log("Gull wrist t=$time $left $right")
                        check(kotlin.math.abs(left-expected)<.1f && kotlin.math.abs(left+right)<.1f)
                    }
                    part("StarTip0")
                }
            }
            when(i){
                124->{
                    val player=checkNotNull(toy.sound)
                    check(player.v.b("playing"))
                    part("Winder");part("Turntable");part("Tine7");part("Pin15")
                    part("GearPinion");part("GearCrown");part("GearSmall");part("Sailboat")
                    check(toy.surfaces?.count==2)
                    player.stopChime()
                }
                125->{
                    PoseRig.joints.forEach {part(it)}
                    check(toy.surfaces?.count==PoseRig.joints.size)
                    val hand=checkNotNull(toy.surfaces)
                    val arm=part("LArm")
                    val p=Tip(-.4f,2.1f,0f)
                    check(toy.sample(7,arm,hand.view(p),1000L,true))
                    check(toy.sample(7,arm,hand.view(p.copy(x=-.7f)),1060L,false))
                    toy.letGo(7,1070L)
                    check(!toy.touching)
                    check(checkNotNull(toy.pose).z[3]<-16f)
                    check(toy.d.s("joints")==toy.pose.encode())
                    toy.nextPose(0)
                }
                else->verifyContacts(toy,::log)
            }
            toy.clock=old+4f
            if(i==117 || i==113) {
                val count=if(i==117)5 else 4
                toy.playing=false
                if(recovery)verifyVariantRecovery(app,toy,::log)
                val first=toy.variant
                val rounds=when{
                    start!=end->1
                    i==113 && !app.groups.enabled->7
                    else->2
                }
                val tray=if(i==113)checkNotNull(toy.rig?.components?.get(TransformComponent::class.java)) else null
                val origin=tray?.position
                val fixedScale=tray?.scaleVector
                fun memory(label:String){
                    val info=android.os.Debug.MemoryInfo()
                    android.os.Debug.getMemoryInfo(info)
                    val graphics=info.getMemoryStat("summary.graphics")
                    val heap=info.getMemoryStat("summary.java-heap")
                    log("$i $label graphicsKiB=$graphics heapKiB=$heap pssKiB=${info.totalPss} nativeKiB=${android.os.Debug.getNativeHeapAllocatedSize()/1024}")
                }
                memory("initial")
                repeat(count*rounds){j->
                    val oldRig=checkNotNull(toy.rig)
                    val oldTouch=checkNotNull(oldRig.findEntity("TouchLight"))
                    val cycle=if(i==113)listOf(2,0,1,3) else (0 until count).toList()
                    val next=cycle[(cycle.indexOf(toy.variant)+1)%count]
                    toy.nextVariant()
                    withTimeout(if(BuildConfig.REMOTE_MODELS)76000L else 34000L){
                        while(!toy.ready || toy.rig===oldRig || toy.variantLoaded!=next){
                            check(!toy.failed){toy.summary}
                            delay(86)
                        }
                    }
                    delay(120)
                    check(toy.attachment!=null && toy.rig!=null)
                    val name=if(i==117)"Body" else "Crown0"
                    part(name)
                    check(!toy.playing)
                    toy.draw(.76f)
                    if(i==117){
                        part("IrisL");part("IrisR");part("Wish5");part("Snack")
                    }
                    if(i==113){
                        val transform=checkNotNull(toy.rig?.components?.get(TransformComponent::class.java))
                        check(transform.position==origin && transform.scaleVector==fixedScale){"tray moved while switching seasons"}
                    }
                    if(i==113 && next!=3){
                        fun pose(name:String)=checkNotNull(part(name).components[TransformComponent::class.java])
                        val halo=pose("PoolWave0").position
                        toy.draw(1.983f)
                        check(halo!=pose("PoolWave0").position)
                        if(next==0){
                            toy.draw(9.821f)
                            val landed=pose("Butterfly").position
                            check(kotlin.math.abs(landed.y-.643f)<.001f && pose("Nectar").scaleVector.y>.95f)
                            toy.eventTime=9.821f
                            toy.draw(10.251f)
                            check(pose("Butterfly").position.y>1f && pose("Nectar").scaleVector.y<.2f)
                            check(visible("WingL") && visible("WingR"))
                        }else repeat(6){part("Drift$it")}
                    }
                    if(i==113 && next==3){
                        part("WinterBody");part("WinterTail")
                        val h=checkNotNull(part("WinterHead").components[TransformComponent::class.java])
                        val beforeLook=h.eulerAngles
                        toy.draw(3.51f)
                        check(h.eulerAngles!=beforeLook)
                        val beak=checkNotNull(part("WinterBeak").components[TransformComponent::class.java])
                        val beforeCall=beak.eulerAngles
                        check(!visible("WinterLid0"))
                        toy.draw(3.305f)
                        check(visible("WinterLid0") && visible("WinterLid1"))
                        toy.draw(.689f)
                        check(!visible("WinterLid0") && !visible("WinterLid1"))
                        check(beak.eulerAngles!=beforeCall)
                        part("WinterWing0");part("WinterWing1")
                        repeat(6){part("Drift$it")}
                    }
                    if(j<count)verifyContacts(toy,::log)
                    check(!toy.switching && toy.d.n(if(i==113)"season" else "species")==next)
                    log("$i switched to $next, ${toy.summary.substringBefore(' ')}, previous rig valid=${oldRig.valid}")
                    check(!oldRig.valid){"retired model still active"}
                    check(!oldTouch.valid){"retired touch layer still active"}
                    if((j+1)%count==0){
                        delay(360)
                        memory("round${(j+1)/count}")
                    }
                }
                check(toy.variant==first)
                toy.playing=true
            }
            if(toys.active(i)){
                toy.playing=false;delay(260)
                val count=toy.frames;delay(178);check(toy.frames==count)
                toy.playing=true;delay(450);if(toys.active(i))check(toy.frames>count)
            }
            log("$i actions OK")
        }
        check(before==Rail.entries.map{app.groups.tiles(it)})
        log("PASS")
    }finally{
        app.unregisterActivityLifecycleCallbacks(callback)
        windows.toList().asReversed().forEach {if(it.packageName==app.packageName)it.finish()}
        delay(580)
    }
}

private fun checkOrrery(toy:MiniatureSession){
    val original=checkNotNull(toy.rig)
    fun part(name:String)=checkNotNull(original.findEntity(name)){"Orrery $name"}
    fun pose(name:String)=checkNotNull(part(name).components[TransformComponent::class.java])
    fun visible(name:String)=part(name).selfEnabled
    for(focus in listOf(false,true,false))for(n in 0..8){
        toy.d.set("planet" to n,"focus" to focus,"tilt" to (n%2==0))
        toy.draw(2.357f+n*.738f)
        check((0..7).count{visible("Mark$it")}==if(n==0||focus)0 else 1)
        check(visible("SolarCrown")==(!focus||n==0) && visible("OrbitLines")!=focus)
        check(visible("SolarDisc")!=focus && visible("SolarFine")== (focus&&n==0))
        check(visible("Cassini")!=focus && visible("UranusGuide")!=focus)
        check(visible("SaturnRings")== (focus&&n==6))
        for(p in 0..7){
            check(visible("Plane$p")==(!focus||n==p+1))
            check(visible("Disc$p")!=focus && visible("Trail$p")!=focus)
            check(visible("Detail$p")== (focus&&n==p+1))
            if(p>=4)check(visible("Family$p")== (focus && n==p+1))
            if(!focus||n==p+1){
                val node=pose("Planet$p")
                check((node.scaleVector.x>2f)==focus)
                check((node.position.x==0f)==focus)
                pose("Shadow${p}Yaw");pose("Shadow${p}Rise")
            }
        }
        if(focus){
            val motion=when(n){
                0->"Prominence4"
                1->"Spin0"
                3->"CompanionYaw"
                7->"Cordelia"
                8->"NeptuneArcs"
                else->"Weather${n-1}"
            }
            val a=pose(motion).eulerAngles
            toy.draw(12.401f)
            check(a!=pose(motion).eulerAngles){"Inactive $motion"}
            if(n==5){
                toy.draw(4.78f)
                check(visible("Transit0"))
                check(pose("TransitRoll0").scaleVector.y>.1f)
                toy.draw(11.216f)
                check((0..3).none{visible("Transit$it")})
            }
        }
        check(toy.rig===original)
    }
    for(name in listOf("Titan","Triton","Galilean3","Photosphere","RingDust",
            "RingShadow","Adams","Epsilon","Ophelia","Strata1","WaterClouds"))part(name)
}
