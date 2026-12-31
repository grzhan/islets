package dev.goldpulse

import com.pico.spatial.core.ecs.Entity
import com.pico.spatial.core.ecs.TransformComponent
import com.pico.spatial.core.math.EulerAngles
import com.pico.spatial.core.math.Quat
import com.pico.spatial.core.math.Vector3
import kotlin.math.*

private const val TAU=6.2831853f
private const val DEG=57.29578f
private val RIPPLE_X=floatArrayOf(-.532f,-.365f,.038f,.193f,.415f,.637f,.805f,.878f)
private val RIPPLE_Z=floatArrayOf(.874f,.965f,1.022f,.759f,.819f,.78f,.568f,.266f)
private fun smooth(x:Float):Float {
    val a=x.coerceIn(0f,1f)
    return a*a*(3-2*a)
}

// Persistently cache the native transform handles only for the life of this
// loaded model. An animation tick never traverses the model hierarchy.
internal class MiniMotion(private val root:Entity) {
    private val entities=mutableMapOf<String,Entity?>()
    private val handles=mutableMapOf<String,TransformComponent?>()
    private val enabled=mutableMapOf<String,Boolean>()
    private fun entity(name:String):Entity? {
        if(name !in entities)entities[name]=root.findEntity(name)
        return entities[name]
    }
    private fun joint(name:String):TransformComponent? {
        if(name !in handles)handles[name]=entity(name)?.components?.get(TransformComponent::class.java)
        return handles[name]
    }
    private fun at(name:String,x:Float,y:Float,z:Float){
        joint(name)?.setPosition(Vector3(x,y,z))
    }
    private fun rotate(name:String,x:Float=0f,y:Float=0f,z:Float=0f){
        joint(name)?.setEulerAngles(EulerAngles(x,y,z))
    }
    private fun size(name:String,x:Float,y:Float=x,z:Float=x){
        joint(name)?.setScaleVector(Vector3(x,y,z))
    }
    @Suppress("DEPRECATION")
    private fun show(name:String,value:Boolean){
        if(enabled[name]==value)return
        entity(name)?.enabled=value
        enabled[name]=value
    }

    fun draw(toy:MiniatureSession,t:Float) {
        val age=t-toy.eventTime
        when(toy.id){
            111->fire(toy,t,age)
            112->tank(toy,t,age)
            113->bonsai(toy,t,age)
            114->planet(toy,t)
            115->bottle(toy,t)
            116->system(toy,t)
            117->pet(toy,t,age)
            118->island(toy,t)
            124->musicBox(toy)
            125->toy.pose?.let { pose->
                PoseRig.joints.forEachIndexed { i,name->
                    rotate(name,pose.x[i],if(i==0)pose.yaw else pose.y[i],pose.z[i])
                }
            }
        }
    }
    private fun musicBox(toy:MiniatureSession){
        val p=toy.sound?:return
        val book=toy.app.workshop.record(123)
        val playing=p.v.b("playing")
        val score=if(playing)p.v.s("score") else book.chimeScore
        val beat=if(playing)(android.os.SystemClock.elapsedRealtime()-p.v.l("start")).coerceAtLeast(0L).toFloat()/p.v.n("step",320) else 0f
        val turn=beat*22.5f
        rotate("Drum",x=turn+125.48f)
        // The barrel and crown each drive a 14-tooth pinion from 24 teeth.
        rotate("GearPinion",x=-turn*12f/7f-5.474f)
        rotate("GearCrown",x=-turn*.5f)
        rotate("GearSmall",x=turn*6f/7f-9.926f)
        rotate("Turntable",y=turn*.5f+14.9f)
        rotate("Sailboat",z=2.81f*sin(turn*3/DEG))
        at("Sailboat",0f,.083f+.013f*sin(turn*2/DEG),0f)
        rotate("Winder",x=turn*2+toy.winding)
        score.forEachIndexed { i,c->
            val n=c.digitToIntOrNull()
            show("Pin$i",n!=null)
            val a=-i*TAU/16f
            if(n!=null)at("Pin$i",(n-3.5f)*.115f,.259f*cos(a),.259f*sin(a))
        }
        val note=score.getOrNull(beat.toInt()%16)?.digitToIntOrNull()
        val hit=beat%1f
        val rebound=-6.245f*cos(15f*hit)*exp(-7f*hit)
        repeat(8){i->rotate("Tine$i",x=if(playing && i==note)rebound else 0f)}
    }
    private var draft:FireDraft?=null
    private fun fire(toy:MiniatureSession,t:Float,age:Float) {
        val h=toy.d.n("heat",1)
        val hand=toy.touch
        val toast=toy.fireToast
        show("Skewer",toast!=null)
        if(toast!=null){
            toast.draw(t,hand,h)
            at("Skewer",toast.x,toast.y,toast.z)
            rotate("Skewer",y=toast.yaw*DEG,z=toast.pitch*DEG)
            rotate("Roll",x=toast.roll*DEG)
            repeat(2){i->repeat(8){j->show("Sugar${i}Step$j",toast.level[i]==j)}}
            toy.toastStage=toast.stage
        }
        val flow=draft?:FireDraft().also{draft=it}
        flow.step(hand)
        val wind=flow.wind
        val gust=flow.gust
        val fan=flow.fan
        val height=.694f+h*.219f+.162f*(1-age/1.42f).coerceIn(0f,1f)
        repeat(12){i->
            val a=t*4.76f+2.13f*i
            val surge=(height+.116f*flow.heat[i])*(.927f+.122f*cos(1.513f*a)+.091f*sin(a))
            val y=min(surge,1f+.316f*(surge-1f))
            size("Flame$i",1f+.088f*sin(.944f*a),y,1f+.105f*cos(a*.81f))
            val flex=if(i<=3)1f else .856f
            val yaw=40.68f*sin(t*1.61f+i)+13.5f*flow.x[i]
            // PICO applies YXZ angles. Undo yaw before resolving the wind
            // into local pitch and roll so every tongue leans downwind.
            val c=cos(yaw/DEG);val s=sin(yaw/DEG)
            val localX=flow.x[i]*c-flow.z[i]*s
            val localZ=flow.z[i]*c+flow.x[i]*s
            rotate("Flame$i",7.79f*sin(a)+16.74f*flex*localZ,
                yaw,7.96f*cos(a*.74f)-20.4f*flex*localX)
        }
        repeat(5){i->
            val a=i*TAU/5+1.116f
            val b=8.37f*t+4.41f*i
            val w=.693f+.111f*h+.179f*max(fan,(1-age/1.42f).coerceIn(0f,1f))
            val draft=wind*sin(a)+gust*cos(a)
            size("Kindle$i",1f,w*(1f+.237f*cos(b)+.114f*sin(2.366f*b)),1f)
            rotate("Kindle$i",7.219f*sin(b)+8.82f*draft,-a*DEG+7.678f*sin(b*.422f),
                10.886f*cos(b*.61f)-12.66f*(wind*cos(a)-gust*sin(a)))
        }
        repeat(9){i->
            val u=(t*(.73f+i%5*.089f)+i*.28473f)%1f
            val a=2.39267f*i+.128f*sin(t*2.73f+i)
            val kick=max(fan,(1-age/1.42f).coerceIn(0f,1f))
            val pulse=sin(Math.PI.toFloat()*u)
            val expand=.005f+pulse*pulse*(.791f+.214f*sin(4*i+t))*(.75f+.142f*h+.22f*kick)
            val r=(.641f+.081f*(i%5))*(1-.522f*u)+.12f*sin(i+u*8.72f)
            val y=.445f+u*(.886f+.274f*h+.157f*cos(5f*i)+.17f*kick)
            at("FlameJet$i",sin(a)*r+.141f*sin(6.32f*u+a)+.271f*wind*u,y,cos(a)*r+.228f*gust*u)
            size("FlameJet$i",expand,expand*(.79f+.599f*u),expand)
            rotate("FlameJet$i",-10.084f*cos(a)+8.652f*sin(8.07f*u+i),57.296f*(a+.63f*sin(6*u)),16.157f*sin(a))
        }
        repeat(24){i->
            val u=(t*(.244f+i%5*.027f)+i*.17331f)%1f
            val a=.73f*i
            val r=(.312f+i%6*.129f)*.892f
            at("Ember$i",cos(a)*r+.216f*sin(a+u*7)+.119f*cos(a+u*5.2f)+.308f*wind*u,
                .43f+u*(1.23f+h*.336f+i%3*.283f),sin(a)*r+.29f*gust*u)
            rotate("Ember$i",z=14.95f*cos(u*9.32f+i))
            size("Ember$i",.057f+sin(Math.PI.toFloat()*u)*(.529f+i%4*.192f+.674f*fan))
        }
    }

    // Positions are in the tank's local space. Drive the native GLB with
    // the same phase and terrain function as the panel's coastal habitat.
    private fun shore(t:Float,age:Float,hand:MiniTouch){
        at("Shimmer",.227f*sin(.618f*t),.008f*sin(.936f*t),.159f*cos(.463f*t))
        at("Shaft",.226f*sin(.416f*t)+.098f*cos(.817f*t),0f,0f)
        val phase=t*.476f
        val pace=t*5.18f
        val busy=smooth((abs(cos(phase))-.093f)/.471f)
        val x=-.168f+.453f*sin(phase)
        val z=1.471f+.087f*sin(phase*2)
        // A light tap anywhere can feed the fish. Hold over one of the
        // two inhabitants and it answers independently, even while paused.
        val p=hand.point
        val low=hand.amount*smooth((-p.y-.46f)/.78f)*smooth((hand.age-.095f)/.261f)
        val shell=low*smooth((.651f-abs(p.x-.954f))/.375f)
        val tickle=low*smooth((.595f-abs(p.x-x))/.388f)
        val feed=smooth((age-.24f)/.973f)*smooth((4.447f-age)/2.237f)
        val idle=.552f+.102f*sin(t*1.083f)+.055f*sin(t*2.63f)+.297f*feed
        val gape=idle+(1.234f-idle)*shell
        rotate("Valve",x=-DEG*gape)
        val lift=shell*(.178f+.022f*sin(hand.age*7.43f))
        at("Pearl",0f,.039f+.039f*feed+.003f*sin(t*3.02f)+lift,.374f+.312f*lift)
        val ripple=sin(.917f*x+z*.28f)
        val ridge=.063f*sin(x*1.21f+ripple*1.63f-z*.74f)+.04f*sin(z*2.4f+.483f*x)
        val floor=-1.816f+ridge*.493f+.013f*cos(8.16f*x+sin(z*8.14f))
        val look=((p.x-x)*2.36f).coerceIn(-1f,1f)
        val yaw=.358f*cos(phase)+.196f*sin(t*.758f)
        at("Hermit",x,floor+.006f+.012f*abs(sin(pace))*busy,z)
        rotate("Hermit",y=DEG*(yaw+(.49f*look-yaw)*tickle))
        repeat(2){i->
            val d=if(i==0)1f else -1f
            at("Stride$i",.046f*d*cos(pace)*busy,.047f*max(0f,d*sin(pace))*busy,0f)
            val wave=sin(11.56f*hand.age+2.21f*i)
            val arm=.238f*abs(sin(t*1.817f+i))+.737f*feed*(.736f+.264f*sin(7.3f*t+i))
            val salute=arm+tickle*(.831f+.211f*wave-.087f*d*look-arm)
            rotate("Claw$i",x=-salute*DEG,z=DEG*d*(.15f+.213f*cos(t*1.717f+i)+.19f*tickle*wave))
            rotate("Pincer$i",z=-d*(3.6f+2.86f*cos(4.18f*t+i)+tickle*(13.7f+11.2f*wave)))
            rotate("Stalk$i",x=3.8f*sin(1.57f*t+i)-tickle*(11f+3.3f*wave),
                z=-tickle*(14f*look-3.2f*d))
        }
    }

    // The five ellipses have independent widths to clear the planted
    // banks, with staggered approaches to the floating food.
    private val reef by lazy(LazyThreadSafetyMode.NONE){ReefSchool()}

    private fun tank(toy:MiniatureSession,t:Float,grains:Float) {
        val hand=toy.touch
        val p=hand.point
        shore(t,grains,hand)
        reef.advance(t,toy.eventTime,toy.feedAt,hand.pressed,hand.age,hand.release,p.x,p.y,p.z)
        for(i in reef.fish.indices) {
            val f=reef.fish[i]
            val wave=f.wave
            val body="Swimmer$i"
            at(body,f.x,f.y,f.z)
            rotate(body,y=f.yaw*DEG,z=f.pitch*DEG)
            rotate("Bite$i",z=-f.gape*DEG)
            rotate("Tail$i",y=f.tail*DEG)
            rotate("Fin${i}L",y=10f+sin(wave*.731f+.442f)*13f,z=6f*cos(wave*.74f))
            rotate("Fin${i}R",y=-10f-sin(wave*.731f-.442f)*13f,z=6f*cos(wave*.74f))
            val name="Feed$i"
            show(name,f.grainScale>.0001f)
            if(f.grainScale>.0001f){
                // Resolve the live pose, including the body scale and head tilt,
                // so each piece of food enters the mouth it belongs to.
                val point=entity(body)?.convertPositionTo(Vector3(.503f,f.lip-.026f*f.gape,0f),root)?:continue
                val q=f.inhale
                at(name,f.foodX+(point.x-f.foodX)*q,f.foodY+(point.y-f.foodY)*q,
                    f.foodZ+(point.z-f.foodZ)*q)
                size(name,max(.001f,f.grainScale))
            }
        }

        repeat(6){rotate("Kelp$it",z=3.41f*sin(t+it*.38f)-4.88f*hand.amount*hand.sweep)}
        repeat(10){i->
            val h=(t*(.074f+.011f*(i%5))+i*.177f)%1f
            val attraction=if(i<4)hand.amount*smooth((p.y+1.236f)/.63f) else 0f
            val bx=3.43f*cos(i*8.444f)+.163f*sin(8*h+t+i)
            val bz=.8f*sin(i*2.63f)
            at("Bubble$i",bx+(p.x.coerceIn(-3.81f,3.81f)+.231f*cos(t*3+i)-bx)*attraction,
                -1.69f+h*3.653f,bz+(p.z.coerceIn(-1.58f,1.58f)-bz)*attraction)
            size("Bubble$i",(.417f+.726f*h)*(.736f+.153f*(i%3)+.47f*attraction)*smooth((1-h)*14.38f).coerceAtLeast(.011f))
        }
    }

    // Keep pointer capture on the entry joint during the drag. Once
    // released, switch off its collider too. Empty branches then pass
    // the touch through to leaves and the fruit behind them.
    private val growingCitrus=BooleanArray(CitrusHarvest.FRUIT)
    private fun orchard(toy:MiniatureSession,crop:CitrusHarvest){
        if(!crop.dirty)return
        crop.dirty=false
        toy.yieldCount=crop.count
        toy.picking=crop.held!=null
        toy.growing=crop.returning
        for(i in growingCitrus.indices){
            val f=crop.occupant(i)
            val growing=f!=null && f.growth>.01f
            val onTree=f==null || growing
            show("Citrus$i",onTree || f===crop.held)
            show("Rind$i",onTree)
            if(growing || growingCitrus[i])size("Citrus$i",f?.growth?:1f)
            growingCitrus[i]=growing
        }
        for(f in crop.fruit){
            val name="Harvest${f.slot}"
            val visible=f.source>=0 && f.scale>.009f
            show(name,visible)
            if(visible){
                at(name,f.x,f.y,f.z)
                rotate(name,f.pitch,f.yaw,f.tilt)
                size(name,f.scale)
            }
        }
        val tilt=crop.rock.coerceIn(-1.3f,1.3f)
        rotate("Basket",x=.927f*tilt,z=2.617f*tilt)
    }

    private fun bonsai(toy:MiniatureSession,t:Float,age:Float) {
        val variant=toy.variant
        val hand=toy.touch
        val crop=toy.harvest
        if(crop!=null)orchard(toy,crop)
        val brush=when(hand.zone.part){
            TouchPart.Leaves->hand.amount
            TouchPart.Citrus->.361f*hand.amount*(1f-smooth(hand.age/.531f))
            else->0f
        }
        val water=if(hand.zone.part==TouchPart.Pond)hand.amount else 0f
        val flutter=max(brush,water)
        val ripple=sin(hand.release*14f)
        val p=hand.point
        val splash=(1-age/3.25f).coerceIn(0f,1f)*smooth(age/.14f)
        val gust=sin(.72f*t)
        repeat(8){i->
            val k=i*3
            val x=p.x-CROWNS[k]
            val y=p.y-CROWNS[k+1]
            val z=p.z-CROWNS[k+2]
            val falloff=1f/(1f+2.58f*(x*x+y*y+z*z))
            val weight=brush*max(if(hand.zone.index==i).89f else 0f,falloff)
            val sway=(.7f*hand.sweep+.91f*hand.dx-.87f*x).coerceIn(-1f,1f)
            val twist=(.7f*hand.push+.81f*hand.dz-.86f*z).coerceIn(-1f,1f)
            val rustle=sin(12.8f*hand.age-.86f*i)
            rotate("Crown$i",x=cos(.68f*t+.89f*i)*2.24f+weight*(12.1f*twist+4.8f*rustle+6.2f*ripple),
                z=3.32f*sin(t+1.57f*i)+6.25f*splash*sin(4.88f*t)+weight*(-14.9f*sway+6.9f*rustle-7.5f*ripple))
            size("Crown$i",1f+.021f*gust+.041f*splash-.057f*weight)
        }
        val winter=variant==3
        if(winter){
            val look=(.5f+.5f*cos(1.758f*t)).pow(6)
            val peck=(.5f+.5f*sin(2.76f*t)).pow(9)
            val surge=max(flutter,(1f-age/3.23f).coerceIn(0f,1f))
            rotate("WinterHead",x=.131f*sin(t*2.986f)*DEG,
                y=(-.23f+look*.841f+.044f*cos(t*7.12f)+brush*.628f)*DEG,z=(-.136f+.481f*peck+.18f*surge)*DEG)
            rotate("WinterTail",z=(.083f*cos(1.379f*t)-.32f*peck+.16f*surge*sin(t*7))*DEG)
            rotate("WinterBody",z=(.033f*sin(t*3.04f)+.149f*peck)*DEG)
            size("WinterBody",1f,1f+.031f*sin(t*4.32f),1f)
            val blink=smooth((cos(1.752f*t+.492f)-.961f)/.037f)
            val trill=(.5f+.5f*cos(1.631f*t-1.124f)).pow(7)*(.53f+.446f*cos(17*t))
            rotate("WinterBeak",z=(.229f*trill+.172f*surge*sin(7*t).pow(2))*DEG)
            repeat(2){i->
                show("WinterLid$i",blink>.003f)
                if(blink>.003f)rotate("WinterLid$i",x=180f*(blink-1f))
                val lift=.048f*sin(t*3.3f)+.381f*surge*sin(8.1f*t).pow(2)
                rotate("WinterWing$i",x=(if(i==1)lift else -lift)*DEG,z=-.338f*DEG)
            }
        }
        if(variant==0){
            val phase=t%15f
            val a=TAU*phase/15f
            val alarm=max(smooth(age/.324f)*smooth((3.37f-age)/1.004f),flutter)
            val rest=smooth((phase-7.31f)/1.777f)*smooth((12.917f-phase)/1.804f)*(1-alarm)
            val visit=smooth(crop?.visit?:0f)*(1f-alarm)
            val free=1-rest
            val x=.886f*sin(2*a+.084f)+.134f*sin(5*a)
            val y=1.171f+.238f*cos(3*a+.39f)+.071f*sin(7*a)+.039f*sin(8.42f*t)+.263f*alarm
            val z=1.143f+.139f*sin(3*a+.164f)
            val lift=.194f*visit*(1f-visit)*4f
            at("Butterfly",(.727f*rest+x*free)*(1-visit)+CitrusHarvest.X*visit,
                (.643f*rest+y*free)*(1-visit)+.841f*visit+lift,
                (.702f*rest+z*free)*(1-visit)+.956f*visit)
            val settled=smooth((visit-.754f)/.246f)
            rotate("Butterfly",x=(-.151f+.096f*sin(2.8f*t))*free*(1-visit)*DEG,
                y=((1.411f*cos(2*a)*free+3.426f*rest)*(1-visit)+.396f*visit)*DEG,
                z=.238f*sin(2*a+.167f)*free*(1-visit)*DEG)
            val flap=((.433f+.721f*sin(24.33f*t+.151f*sin(5.227f*t)))*free+rest*(.928f+.166f*sin(3.621f*t)))*DEG
            val fold=flap*(1-settled)+(47.3f+17.78f*sin(4.22f*t))*settled
            rotate("WingL",z=-fold)
            rotate("WingR",z=fold)
            size("Nectar",1f,.186f+.779f*rest*rest*(1-visit),1f)

        }else repeat(6){i->
            val rate=if(winter).083f+.006f*i else .147f+.01f*(i%3)
            val v=(t*rate+i*.3247f)%1f
            val a=i*2.395f+(if(winter).26f else .56f)*sin(t*1.31f+i)
            val h=if(winter)2.547f else 2.046f
            val r=1.08f+.196f*sin(i+v*7.48f)
            at("Drift$i",sin(a)*r,.621f+(h+.27f*sin(i*6.74f))*(1-v)+.089f*sin(i+v*12.63f),cos(a)*r)
            rotate("Drift$i",x=112.3f*sin(t*2.65f+i),y=(a+t*.878f)*DEG%360f,z=(.926f*t+i)*DEG%360f)
            size("Drift$i",sqrt(max(.0001f,sin(v*PI.toFloat()))))
        }
        if(!winter)repeat(2){i->
            val u=(.367f*t+.5f*i)%1f
            val wave="PoolWave$i"
            size(wave,.041f+1.097f*u+water*.33f)
            at(wave,.538f,.499f+.011f*sin(u*PI.toFloat()).coerceAtLeast(0f).pow(.46f),.761f)
        }
        show("Rain",age>=0f && age<2.974f)
        show("Moisture",age>=.925f && age<2.983f)
        if(age in 0f..2.983f){
            repeat(17){i->
                val start=i*.078f
                val u=(age-start)/1.082f
                val f=((age-start-1.082f)/.308f).coerceIn(0f,1f)
                val splashNode="Impact$i"
                show(splashNode,f>0f && f<1f)
                if(f>0f && f<1f){
                    val r=max(.004f,(.238f+.896f*f)*smooth((1f-f)/.081f))
                    size(splashNode,r,.008f+3.891f*f*(1-f),r)
                }
                show("Drop$i",u in 0f..1f)
                if(u in 0f..1f){
                    at("Drop$i",.076f*(1-u)*sin(i*.743f),(2.193f+.064f*(i%3))*(1-u*u),.062f*(1-u)*cos(i*.617f))
                    size("Drop$i",.312f+1.02f*sin(u*PI.toFloat()).coerceAtLeast(0f).pow(.683f))
                }
            }
        }
    }

    private fun pet(toy:MiniatureSession,t:Float,age:Float) {
        // The saved sleep state belongs to the outgoing pet until the new
        // one has rendered its first frame, including when play is paused.
        val asleep=!toy.switching && toy.d.b("asleep")
        val species=toy.variant
        val hand=toy.touch
        val petting=hand.zone.part==TouchPart.Pet
        val stroke=if(petting)hand.amount else 0f
        val paw=if(hand.zone.part==TouchPart.Paw && !asleep)hand.amount else 0f
        val snuggle=stroke*(if(asleep).364f else 1f)
        val tickle=if(hand.zone.part==TouchPart.Tail)hand.amount*(if(asleep).29f else 1f) else 0f
        val wing=if(hand.zone.part==TouchPart.Wing)hand.amount*(if(asleep).32f else 1f) else 0f
        val waver=sin(14.17f*hand.age)
        val swish=tickle*(.534f*waver+.466f*hand.sweep)
        val pat=if(hand.zone.part==TouchPart.Belly)hand.amount else 0f
        val lean=(.76f*hand.point.x+.42f*hand.sweep).coerceIn(-1f,1f)
        val excited=age in 0f..2.38f && !asleep
        val eating=excited && toy.eventKind==1
        val feeding=eating && age<1.26f
        val munch=if(eating)smooth(age/.221f)*smooth((1.331f-age)/.295f) else 0f
        val energy=if(excited)(1-age/2.38f)*smooth(age/.132f) else 0f
        val jumpTime=if(excited)age-(if(eating)1.036f else 0f) else -1f
        val period=if(species==1).539f else .487f
        val land=.164f+period
        val land2=land+.121f+.719f*period
        fun flight(start:Float,duration:Float):Float {
            val u=(jumpTime-start)/duration
            return max(0f,4*u*(1-u))
        }
        fun press(peak:Float,width:Float)=smooth(1-abs(jumpTime-peak)/width)
        val gain=if(eating).544f else 1f
        val hop=gain*(flight(.164f,period)+.517f*flight(land+.121f,.719f*period)+
            if(eating)0f else .155f*flight(land2+.088f,.394f*period))
        val compression=gain*(.076f*press(.103f,.102f)+.084f*press(land+.046f,.102f)+
            .05f*press(land2+.033f,.079f)+if(eating)0f else .022f*press(land2+.114f+.394f*period,.069f))
        val breath=sin(t*(if(asleep)1.63f else 2.37f+.098f*species))
        val squash=.024f*snuggle+.013f*pat+compression
        val tilt=munch*DEG*(.093f+.064f*sin(9.67f*age))+snuggle*(-6.68f+2.1f*cos(hand.age*7.86f))+pat*5.1f
        val look=if(asleep)1.95f else 8.36f*sin(.96f*t)+2.92f*sin(1.83f*t)+
            14.15f*munch*smooth((.936f-age)/.467f)
        val narrow=1+.382f*squash-.024f*hop
        val height=when(species){4->.34f;1->.351f;3->.18f;else->.271f}
        at("Buddy",0f,.254f+height*hop,0f)
        at("Body",0f,(if(asleep).829f else .933f)+.023f*breath-squash+.039f*hop,0f)
        size("Body",narrow,(if(asleep).866f else 1f)+.021f*breath-squash+.052f*hop,narrow)
        rotate("Body",x=tilt+(if(asleep)6.76f else 1.09f*sin(t*2.17f)),y=look+(snuggle*15f+paw*10f+wing*11f)*lean+tickle*10.4f*sin(hand.age*6f),
            z=-lean*snuggle*8.7f+(if(asleep)7.27f else 2.35f*sin(t*1.23f))+energy*(1-.87f*munch)*10.43f*sin(8.54f*age))
        for(j in listOf(-1,1)){
            val side=if(j<0)"L" else "R"
            val wave=energy*(1.02f+.416f*sin(age*9f+j*.35f))
            val flap=if(species==3).11f*sin(t*4.1f) else 0f
            val reach=if(hand.zone.index==j)paw else 0f
            val base=.105f+sin(t*2.3f+j*.37f)*.112f+wave+flap+snuggle*.34f+
                reach*(1.18f+.31f*sin(hand.age*11.8f))
            val arm=if(asleep)-.497f else base*(1-munch)-.174f*munch
            rotate("Arm$side",x=-.169f*DEG*munch,y=j*(if(asleep)-16f else -35.41f*munch-23.2f*reach),z=j*min(1.62f,arm)*DEG)
            if(species!=3){
                val curl=if(asleep).972f else .338f+.079f*cos(2.87f*t+j*.431f)-.117f*munch-
                    .451f*energy-.614f*reach
                rotate("Wrist$side",x=curl*DEG,y=j*DEG*(if(asleep)-.436f else -.203f-.258f*munch+.478f*reach),
                    z=-j*DEG*(.173f*hop+reach*.217f))
            }

            if(species!=0){
                val twitch=max(0f,cos(t*1.71f+j*1.92f)).pow(18)*sin(t*18+j)
                val ear=when(species){1->.211f;3->.349f;else->.279f}
                val tiltEar=ear+snuggle*(.191f+.118f*sin(13.1f*hand.age+j))+.055f*sin(2.73f*t+j*.48f)+hop*.329f+(if(asleep&&species==1).461f else .094f*twitch)
                rotate("Ear$side",x=if(asleep)-18.3f else 2f*sin(3.25f*t+j*.68f),z=-j*DEG*tiltEar)
            }
            if(species==4){
                val angle=(if(asleep).78f else .242f)+(.183f+.734f*energy)*sin(t*4.78f+age*1.56f)
                val flutter=if(j==hand.zone.index)wing else wing*.127f
                rotate("Wing$side",y=j*(angle*DEG+flutter*(34f*waver+hand.sweep*18.2f)),
                    z=j*((if(asleep)-40.1f else 6.93f*sin(t*3.18f)+energy*12.49f)+flutter*(12f+8.3f*waver)))
            }
            rotate("Foot$side",x=DEG*hop*(.326f+.032f*sin(8f*age+j)),y=j*DEG*.124f*hop,z=-j*DEG*.143f*hop)
            size("Foot$side",1f+.52f*squash,1f-1.34f*squash,1f+.52f*squash)
            at("Foot$side",j*(if(species==3).374f else .389f),.139f-.065f*squash,.177f)
        }
        if(species==0)rotate("Tuft",z=-17.62f*snuggle*lean+6.93f*sin(2.8f*t)+24.4f*energy*sin(age*12)-(if(asleep)19.48f else 0f))
        else {
            val wag=sin(t*(if(species==2)3.17f else 2.68f))*(if(asleep)4.18f else (if(species==4)6.59f else 10.71f)+22.29f*energy)
            val raise=if(species==3 || species==1)tickle*(13.6f+6.19f*waver) else 0f
            val curl=if(species==2 || species==4)tickle*(14f+7.85f*waver) else swish*8.6f
            rotate("Tail",x=raise,y=8.71f*sin(t*2.26f)-swish*24f,z=wag*(1-.612f*tickle)+curl)
        }
        val contented=!asleep && !feeding && (snuggle>.263f || paw>.381f || tickle>.347f || wing>.441f)
        val smile=contented || excited&&((!feeding&&age in 0.16f..0.765f)||age in .867f..1.324f)
        val shutter=.033f+.967f*smooth((abs(t%4.93f-2.691f)-.036f)/.11f)
        val blink=asleep||shutter<.177f
        if(!blink && !smile){
            val glance=(.009f*sin(t*1.92f)+.005f*sin(t*3.21f))*(1-munch)+
                .016f*munch*smooth((.837f-age)/.5f)+.017f*lean*(paw+stroke+pat)
            val gaze=.004f*sin(t*2.832f)-.013f*munch+.012f*(stroke-pat)
            size("IrisL",1f,shutter,.45f+.55f*shutter)
            size("IrisR",1f,shutter,.45f+.55f*shutter)
            at("IrisL",glance,gaze,0f)
            at("IrisR",glance,gaze,0f)
        }
        show("Eyes",!blink&&!smile);show("Closed",blink&&!smile);show("Grin",smile)
        show("Mouth",!excited&&!contented);show("Joy",excited||contented)
        if(excited||contented)size("Joy",1f,if(feeding).824f+.294f*abs(sin(13f*age)) else 1f,1f)
        show("Delight",excited)
        if(excited)repeat(6){i->
            val q=(age*.75f+i*.162f)%1f
            val a=.89f+i*2.4f
            val r=1.02f+.49f*q
            val name="Wish$i"
            at(name,r*sin(a),1.14f+q*1.49f,.44f+.3f*cos(a))
            rotate(name,z=2*DEG*q)
            size(name,max(.001f,(1-age/2.38f)*1.2f*sin(TAU/2*q)))
        }
        show("Dream",asleep)
        if(asleep)at("Dream",0f,.043f*sin(2.91f*t),0f)
        val eat=feeding && age<1.06f
        show("Snack",eat)
        if(eat){
            val u=smooth(age/.91f)
            // Resolve the mouth in model coordinates after the body leans.
            val target=entity("Joy")?.convertPositionTo(Vector3(0f,0f,.035f),root) ?: return
            val arc=sin(u*TAU*.5f)
            at("Snack",.782f*(1-u)+target.x*u,.632f*(1-u)+target.y*u+.223f*arc,
                1.32f*(1-u)+target.z*u+.182f*arc+.109f*smooth((.991f-age)/.298f)*u)
            size("Snack",max(.01f,1-smooth((age-.68f)/.38f)))
            rotate("Snack",z=216.6f*(1-u))
        }
    }

    private var lastTurn=-1f
    private var bearing=0
    private var turnError=0f
    private var turnRate=0f
    private fun longitude(toy:MiniatureSession,t:Float):Float {
        val aim=toy.d.n("angle")
        if(lastTurn<0f || t<lastTurn || !toy.playing){
            turnError=0f
            turnRate=0f
        }else{
            val dt=t-lastTurn
            val damping=11.4f
            turnError-=(aim-bearing+360)%360
            val rate=turnRate+damping*turnError
            val falloff=exp(-damping*dt)
            turnError=(turnError+rate*dt)*falloff
            turnRate=(turnRate-rate*damping*dt)*falloff
        }
        bearing=aim
        lastTurn=t
        return (150f+aim+turnError+t*3.163f)%360f
    }
    private var chart=-1
    private fun airPost(toy:MiniatureSession,t:Float,angle:Float){
        val route=toy.flight?:return
        route.angle=angle
        route.step(t,toy.touch)
        val stage=route.stage
        if(stage==4 && toy.flightStage==3)toy.foley.arrive()
        toy.flightStage=stage
        toy.distance=route.kilometers
        if(chart!=route.version){
            chart=route.version
            show("AirRoute",stage>=2)
            show("AirArc",stage>=3)
            show("AirTrack",stage>=3)
            show("AirEnd",stage>=3)
            if(stage>=2){
                val q=route.frame()
                joint("AirRoute")?.setQuaternion(Quat(q[0],q[1],q[2],q[3]))
                rotate("AirEnd",z=-DEG*route.span)
            }
            val count=if(stage>=3)(route.span*18).roundToInt().coerceIn(2,32) else 0
            for(i in 0..31){
                val name="Leg$i"
                show(name,i<count)
                if(i>=count)continue
                val a=route.span*(i+1)/(count+1)
                at(name,1.286f*sin(a),1.286f*cos(a),0f)
                rotate(name,z=-a*DEG)
            }
        }
        if(stage>=2){
            val ripple=1.091f+.298f*sin(4.317f*t)
            size("AirFromRipple",ripple)
            if(stage>=3)size("AirToRipple",2.16f-ripple)
        }
        if(stage<3){
            at("Dial",0f,-1.568f,0f)
            return
        }
        // Lower the dial near the south side so the undercarriage never
        // grazes the moving compass hands. It remains inside the volume.
        val point=route.point(route.progress)
        val east=cos(angle/DEG)*point.x+sin(angle/DEG)*point.z
        val south=sin(.4091f)*east-cos(.4091f)*point.y
        at("Dial",0f,-1.568f-.193f*smooth((south-.826f)/.113f),0f)
        val phase=route.progress*route.span
        rotate("AirArc",z=-DEG*phase)
        at("Airframe",0f,route.height,0f)
        rotate("Airframe",y=route.yaw,z=route.pitch)
        rotate("Bank",x=route.bank)
        rotate("Propeller",x=route.shaft)
        rotate("Pilot",x=6.1f*sin(t*3f),y=-route.bank*1.81f,z=3.7f*cos(4.2f*t))
        rotate("Silk",y=6f*sin(9f*t),z=8f*sin(16f*t))
        for(i in 0..10){
            val d=.199f+i*.039f
            val a=phase-(if(route.yaw<90f)d else -d)
            val spread=route.lift*(1f-i*.087f)
            val on=a in 0f..route.span && spread>.086f
            val name="Wake$i"
            show(name,on)
            if(on){
                val r=route.height-.013f+.008f*sin(5.47f*t-i)
                at(name,r*sin(a),r*cos(a),0f)
                rotate(name,z=-a*DEG)
                size(name,spread,spread,1f+.016f*i)
            }
        }
    }

    private fun planet(toy:MiniatureSession,t:Float) {
        val phase=toy.d.n("light").coerceIn(0,2)
        val angle=(longitude(toy,t)+toy.touch.globe.angle)%360f
        rotate("Globe",y=angle)
        airPost(toy,t,angle)
        rotate("Clouds",y=(angle+(if(phase==0).654f*sin(.183f*t) else 1.062f*t))%360f)
        val orbit=(t*.177f*DEG+toy.touch.moon.angle)%360f
        rotate("LunarOrbit",y=orbit)
        rotate("MoonPath",y=orbit)
        // Undo the inclination, then the accumulated orbit. The same
        // axis tilt and sunlight drive the model and its offline preview.
        val a=angle/DEG+.305f
        val cx=cos(a)*cos(.192f)
        val sx=cos(.4091f)*cx+sin(.4091f)*sin(.192f)
        val sy=cos(.4091f)*sin(.192f)-sin(.4091f)*cx
        val sz=-sin(a)*cos(.192f)
        rotate("SunHand",y=atan2(sx,sz)*DEG)
        val phaseMoon=orbit/DEG
        val mx=cos(.063f)*cos(phaseMoon)
        val mz=-sin(.241f)*sin(.063f)*cos(phaseMoon)-cos(.241f)*sin(phaseMoon)
        rotate("MoonHand",y=atan2(mx,mz)*DEG)
        val py=cos(.241f)*sy+sin(.241f)*sz
        val pz=-sin(.241f)*sy+cos(.241f)*sz
        val x=cos(.063f)*sx-sin(.063f)*py
        val y=sin(.063f)*sx+cos(.063f)*py
        rotate("LunaYaw",y=atan2(-pz,x)*DEG-orbit)
        rotate("LunaRise",z=asin(y.coerceIn(-1f,1f))*DEG)
        show("Aurora",phase!=1)
        show("AuroraEast",phase==2)
        rotate("Aurora",1.0313f*sin(1.363f*t),5.2712f*sin(.718f*t),1.2032f*cos(.95f*t))
        rotate("AuroraEast",.6303f*cos(.887f*t),-8.9954f*cos(.569f*t),1.4897f*sin(1.67f*t))
        show("Terra",phase==0)
        show("FullDay",phase==1)
        show("NightLights",phase==2)
        show("CloudLayer",phase==0)
        show("DayVapor",phase==1)
        show("NightVapor",phase==2)
        show("Clouds",toy.d.b("clouds",true))
        val satellite=toy.d.b("moon",true)
        show("MoonHand",satellite)
        show("MoonPath",satellite)
        show("LunarOrbit",satellite)
    }

    val harbor by lazy(LazyThreadSafetyMode.NONE){HarborMotion()}

    private fun bottle(toy:MiniatureSession,t:Float) {
        val hand=toy.touch
        // A passing shower is local. Never replace the user's city, automatic
        // forecast or manual mode with the fleeting preview.
        val passing=hand.zone.part==TouchPart.Bottle && hand.release<3.26f
        val mist=if(passing)hand.amount else 0f
        val wind=toy.bottleWind
        val north=when{
            wind!=null->(wind.bearing+min(3f,.41f*wind.speed)*sin(1.37f*t))/DEG
            toy.d.n("weather")!=0->sin(.79f*t)*.923f
            else->0f
        }
        val boat=harbor
        boat.draw(t,hand,north,!toy.playing)
        rotate("WeatherVane",y=boat.wind*DEG)
        val breeze=(hand.sweep+.68f*hand.dx).coerceIn(-1f,1f)
        val outside=toy.weather
        val mode=if(passing && outside!=4)3 else outside
        // Let the sun break through as the last drops fall. Keep an
        // existing shower or snowfall in phase when the gesture ends.
        val visitor=passing && outside in 1..2
        val curtain=if(visitor)smooth((hand.age+.039f)/.322f)*smooth((3.26f-hand.release)/.731f) else 1f
        val sun=outside in 1..2 && (!visitor || curtain<.998f)
        val sunSize=if(visitor)max(.001f,1f-curtain*1.344f) else 1f
        val night=toy.weatherNight
        val rain=mode==3
        val snow=mode==4
        show("Headland",!night);show("MoonBay",night)
        show("Sun",sun && !night)
        show("Night",sun && night)
        if(sun)size(if(night)"Night" else "Sun",sunSize)
        show("Cloud",mode!=1);show("FairCloud",!rain);show("RainCloud",rain)
        show("LitPuff",!night);show("MoonPuff",night)
        show("LitAnvil",!night);show("MoonAnvil",night)
        show("Drops",rain);show("Flurry",snow)
        show("Snowcap",snow&&!night);show("MoonIce",snow&&night)
        show("Bolt",rain && toy.thunder && t%6.4f in .125f.. .324f)
        show("Sounding",t%12.8f<6.4f);show("Breakwater",t%12.8f>=6.4f)
        rotate("Sun",z=t*15f%360f)
        rotate("Beacon",y=boat.beam*DEG)
        show("NightBeam",night)
        val on=boat.light>.003f
        show("Guide",on)
        show("Glint",on)
        if(on){
            rotate("Guide",y=boat.beam*DEG,z=boat.elevation*DEG)
            size("Guide",boat.range,boat.light,boat.light)
            at("Glint",boat.spotX,boat.spotY,boat.spotZ)
            rotate("Glint",y=boat.azimuth*DEG,z=51f*hand.age)
            size("Glint",boat.light*(1f+.066f*sin(hand.age*9.61f)))
        }
        at("Boat",boat.x,boat.y,boat.z)
        rotate("Boat",x=boat.pitch*DEG,y=boat.yaw*DEG,z=boat.bank*DEG)
        for(i in 0 until 3){
            val a=t*(1.461f+.217f*i)+2.11f*i
            at("Crest$i",.024f*sin(a)+(boat.x-.472f)*.146f,-.003f+.006f*cos(1.21f*a)+.006f*boat.wave,
                .018f*sin(.867f*a))
        }
        show("Sloop",!night);show("MoonSloop",night)
        show("Main",!night);show("MoonMain",night)
        show("Jib",!night);show("MoonJib",night)
        rotate(if(night)"MoonMain" else "Main",y=boat.sail*DEG)
        rotate(if(night)"MoonJib" else "Jib",y=boat.jib*DEG)
        rotate("Rudder",y=boat.rudder*DEG)
        at("Wake",boat.x,.6f,boat.z)
        rotate("Wake",y=boat.yaw*DEG)
        size("Wake",1f+.074f*cos(2.16f*t)+boat.swell*.098f)
        rotate("Pennant",y=boat.flag*DEG)

        val high=rain || snow
        val base=if(outside==2).854f else .014f
        val cover=if(high)curtain else 0f
        at("Cloud",.273f*(1f-cover)+.108f*sin(.88f*t)+.149f*mist*breeze*cover,
            2.22f+.081f*cover+.038f*sin(t*1.93f),.119f)
        size("Cloud",if(high)base+(1.141f-base)*curtain else .854f)
        val precipitation=boat.precipitation
        val drops=if(visitor)smooth((curtain-.226f)/.545f).coerceAtLeast(.002f) else 1f
        if(rain)for(i in 0 until 28){
            val phase=(precipitation*(.864f+.061f*(i%5))+.7548777f*i+.0127f*i*i)%1f
            val name="Rain$i"
            if(i<RIPPLE_X.size){
                val x=RIPPLE_X[i];val z=RIPPLE_Z[i]
                val u=(phase/.74f).coerceIn(0f,1f);val f=.51f*u+.49f*u*u
                show(name,phase<.74f)
                at(name,x*.61f+.079f+(x*.39f-.079f)*u,2.113f-1.526f*f,.153f+.18f*z+(.82f*z-.153f)*u)
                size(name,drops*(.451f+.513f*smooth(u/.46f)))
                val splash="Splash$i"
                val a=((phase-.74f)/.26f).coerceIn(0f,1f)
                val r=(.119f+.996f*a)*(.022f+.978f*smooth((1f-a)/.07f))
                show(splash,phase>=.74f)
                size(splash,r*drops,drops*(.031f+.977f*sin(PI.toFloat()*a).coerceAtLeast(0f).pow(.973f)),r*drops)
            }else{
                val a=i*2.396f;val r=.364f+i%3*.113f
                val u=.552f*phase+.448f*phase*phase
                val x=r*sin(a);val z=.139f+.573f*cos(a)
                val roof=x<-.012f && z>-.153f && z<.441f
                val tower=x>.16f && z<-.222f
                val h=when{tower->1.799f;roof->1.373f;else->.773f}
                at(name,x+.068f-.194f*phase,2.113f-(2.113f-h)*u,z*(.658f+.342f*phase))
                size(name,drops*(.042f+.843f*sin(PI.toFloat()*phase).coerceAtLeast(0f).pow(.527f)))
            }
        }
        if(snow)for(i in 0 until 23){
            val a=i*2.396f;val u=(precipitation*(.211f+.023f*(i%5))+i*.61803f)%1f
            val x=(.219f+i%4*.159f)*sin(a)+.122f*sin(4*u+i+t)
            val z=.61f*cos(a)+.153f+.091f*sin(t*.52f+i+u*6.05f)
            val name="Snow$i"
            at(name,x,2.118f-1.469f*u,z)
            size(name,.022f+(.733f+.133f*(i%4))*sin(PI.toFloat()*u).coerceAtLeast(0f).pow(.47f))
            rotate(name,x=17.762f*cos(i+t),y=45.264f*sin(a+t),z=(t*62.453f+i*37.071f)%360f)
        }
    }

    // In scaled cloud coordinates Jupiter is a sphere. Cast the moon's
    // centre along the lighting ray and use the nearer intersection.
    private fun galilean(t:Float) {
        val ob=OBLIQUITY[4]/DEG
        val x=-.733f*cos(ob)+.424f*sin(ob)
        val y=(.424f*cos(ob)+.733f*sin(ob))/POLAR_SCALE[4]
        val length=sqrt(x*x+y*y+.531f*.531f)
        val lx=x/length
        val ly=y/length
        val lz=.531f/length
        for(j in 0..3){
            val angle=(j*124f+15f+t*(39.7f-j*9.34f))%360f
            rotate("Galilean$j",y=angle)
            val d=1.203f+.206f*j
            val mx=d*cos(angle/DEG)
            val mz=-d*sin(angle/DEG)
            val dot=mx*lx+mz*lz
            val disc=1f-d*d+dot*dot
            val hits=dot>0f&&disc>.014f
            show("Transit$j",hits)
            if(!hits)continue
            val mu=sqrt(disc)
            val reach=dot-mu
            val nx=mx-reach*lx
            val ny=-reach*ly
            val nz=mz-reach*lz
            val h=hypot(nx,nz)
            rotate("Transit$j",y=atan2(-nz,nx)*DEG)
            rotate("TransitRise$j",z=atan2(ny,h)*DEG)
            val roll=atan2(lz*nx-lx*nz,ly*h*h-ny*(lx*nx+lz*nz))
            rotate("TransitRoll$j",x=roll*DEG)
            val fade=smooth((mu-.117f)/.274f)
            size("TransitRoll$j",fade*fade,fade/max(.588f,mu),fade)
        }
    }

    private fun system(toy:MiniatureSession,t:Float) {
        val chosen=toy.d.n("planet").coerceIn(0,8)
        val focus=toy.d.b("focus")
        val tilt=toy.d.b("tilt",true)
        rotate("Ecliptic",x=if(tilt)25f else 0f,y=if(focus)0f else toy.touch.dial.angle)
        show("OrbitLines",!focus)
        show("Cassini",!focus)
        show("UranusGuide",!focus)
        show("SaturnRings",focus&&chosen==6)
        show("SolarCrown",!focus||chosen==0)
        show("SolarDisc",!focus)
        show("SolarFine",focus&&chosen==0)
        if(focus&&chosen==0)for(i in 0..7){
            val v=t*(.687f+.052f*i)+i*4.73f
            size("Prominence$i",.843f+.257f*sin(v)+.079f*sin(2.49f*v),1f,1f)
            rotate("Prominence$i",x=.137f*sin(.813f*v)*DEG)
        }
        size("SolarCrown",if(focus)6.3f else 1f)
        rotate("Sol",y=(t*.081f*DEG+if(focus)toy.touch.face.angle else 0f)%360f)
        if(!focus)rotate("Belt",y=t*.163f*DEG%360f)
        for(i in 0 until 8){
            val active=i+1==chosen
            show("Plane$i",!focus||active)
            show("Disc$i",!focus)
            show("Detail$i",focus&&active)
            show("Mark$i",active&&!focus)
            show("Trail$i",!focus)
            if(i>=4)show("Family$i",focus&&active)
            if(focus&&!active)continue
            val yaw=if(focus)0f else (ORBIT_START[i]+ORBIT_SPEED[i]*t)%360f
            rotate("Orbit$i",y=yaw)
            rotate("Planet$i",y=-yaw)
            at("Planet$i",if(focus)0f else ORBIT_RADIUS[i],0f,0f)
            size("Planet$i",if(focus)CLOSE_UP[i]/BALL_RADIUS[i] else 1f)
            rotate("Spin$i",y=(LONGITUDE[i]+t*SPIN_RATE[i]+if(focus)toy.touch.face.angle else 0f)%360f)
            if(i==2||i>0&&focus)rotate("Weather$i",y=t*CLOUD_DRIFT[i]%360f)
            val a=OBLIQUITY[i]/DEG
            val lx=if(!focus)-cos(yaw/DEG) else if(i==5)-.653f else -.733f
            val ly=if(!focus)0f else if(i==5).634f else .424f
            val lz=if(!focus)sin(yaw/DEG) else if(i==5).431f else .531f
            val x=lx*cos(a)+ly*sin(a)
            val y=(ly*cos(a)-lx*sin(a))/POLAR_SCALE[i]
            rotate("Shadow${i}Yaw",y=atan2(-lz,x)*DEG)
            rotate("Shadow${i}Rise",z=atan2(y,hypot(x,lz))*DEG)
            if(i==2){
                val phase=(-39f+t*21f)%360f
                rotate("Selene",y=phase)
                rotate("CompanionYaw",y=atan2(-lz,lx)*DEG-phase)
                rotate("CompanionRise",z=atan2(ly,hypot(lx,lz))*DEG)
            }
        }
        if(focus)when(chosen){
            5->galilean(t)
            6->rotate("Titan",y=(14f+t*17.66f)%360f)
            7->{
                rotate("Cordelia",y=(59f+t*25.61f)%360f)
                rotate("Ophelia",y=(261f+t*22.47f)%360f)
            }
            8->{
                rotate("NeptuneArcs",y=(279f+t*23.57f)%360f)
                rotate("Triton",y=(218f-t*14.89f)%360f)
            }
        }
    }

    private fun cascade(hand:MiniTouch,spray:Float,night:Boolean){
        val stream=spray>.012f
        show("VeilL",stream)
        show("VeilR",stream)
        if(stream){
            // Invert the same falling parabola as the free droplets. Clamp
            // the lift point to the curved sheet, independent of approach.
            val a=hand.age
            val y=hand.point.y.coerceIn(-.967f,.149f)
            val u=(sqrt(.095f*.095f+4*1.236f*(.216f-y))-.095f)/(2*1.236f)
            val z=1.264f+.386f*u
            val x=hand.point.x.coerceIn(-.079f,.271f)
            val along=(.55f*hand.sweep+.647f*(x-.101f)).coerceIn(-.645f,.645f)
            val reach=((y+1.096f)/.74f).coerceIn(.15f,1.137f)
            repeat(2){i->
                val part=if(i==0)"VeilL" else "VeilR"
                val s=2f*i-1f
                val beat=a*8.429f+4.117f*i
                at(part,x,y,z)
                size(part,(.883f+.124f*cos(beat)+s*along*.347f)*spray,
                    spray*reach*(.921f+.138f*sin(1.327f*beat)),spray*(.98f+.18f*cos(beat*.662f)))
                rotate(part,-5.12f+3.57f*sin(beat),-s*(8.73f+6.26f*cos(.816f*beat)),
                    22.18f*along+3.36f*s*sin(7.89f*a))
            }
        }
        // A tap makes a splash. Sustained contact builds the bow in the
        // falling mist, where it lingers after the finger has moved away.
        val long=hand.zone.part==TouchPart.Falls && hand.age-hand.release>=.326f
        val bow=if(long)smooth((hand.age-.326f)/.458f)*(1-smooth((hand.release-.872f)/.836f)) else 0f
        show("Rainbow",!night && bow>.035f)
        show("Moonbow",night && bow>.035f)
        if(bow>.035f){
            val name=if(night)"Moonbow" else "Rainbow"
            val breath=sin(3.28f*hand.age)
            at(name,.116f+.02f*cos(1.717f*hand.age),-1.133f+.023f*breath,1.802f)
            size(name,bow*(.993f+.034f*breath),bow*(.879f+.121f*bow),.79f*bow)
            rotate(name,x=4.217f+2.539f*breath,y=8.03f*cos(2.023f*hand.age))
        }
    }

    private var puffin:PuffinMotion?=null
    private fun seabird(toy:MiniatureSession,t:Float):Float{
        val bird=puffin?:PuffinMotion().also{puffin=it}
        bird.draw(toy.touch)
        toy.birdState=bird.state
        at("Puffin",bird.x,bird.y,bird.z)
        rotate("Puffin",y=bird.yaw*DEG)
        val beat=t*3.92f
        val lift=bird.spread
        val lively=bird.attention
        val flutter=bird.flex
        val head=bird.bow
        val q=bird.phase
        at("Jacket",0f,.142f+.0024f*sin(beat)-.038f*max(0f,head),.002f*lift)
        rotate("Jacket",DEG*(.028f*cos(beat*.527f)+bird.forward+head),0f,DEG*bird.bank)
        val nod=.055f*cos(t*2.18f)-.021f+.231f*lively+.81f*head-.79f*bird.forward
        val extend=max(0f,nod)
        at("Crown",0f,.146f+.051f*extend,.042f+.026f*extend)
        rotate("Crown",DEG*nod,
            DEG*(.247f*sin(t*1.764f)+lively*.242f*sin(6.416f*q)),
            DEG*(.059f*sin(t*2.416f)+.133f*lively*cos(6.836f*q)-.75f*bird.bank))
        rotate("Bill",x=23.776f*bird.chirp)
        val blink=.092f+.908f*smooth((abs((t+.29f)%4.112f-.181f)-.032f)/.1f)
        val eye=min(blink,1f-bird.wink)
        val extension=.021f+.017f*cos(beat)+(1.542f+.589f*flutter)*lift
        val wrist=-.087f*(1-lift)+(.134f+.318f*sin(q*21.725f-.322f)-.304f*flutter)*lift
        for(i in 0..1){
            val d=2*i-1
            val side=if(i==0)"L" else "R"
            size("Eye$side",1f,eye,.618f)
            rotate("Pinion$side",(.573f-.31f*lift)*DEG,.245f*d*(1-lift)*DEG,
                (d*extension+bird.bank*.464f)*DEG)
            rotate("Wrist$side",-.083f*lift*DEG,.06f*d*lift*DEG,d*wrist*DEG)
            rotate("Socks$side",x=bird.tuck*51.77f)
        }
        rotate("Fan",x=DEG*(.084f*sin(t*2.69f)+.231f*lift+.146f*bird.chirp))
        return bird.lift
    }

    private fun island(toy:MiniatureSession,t:Float){
        val clear=seabird(toy,t)
        val night=toy.d.b("night")
        val hand=toy.touch
        val spray=if(hand.zone.part==TouchPart.Falls)hand.amount else 0f
        cascade(hand,spray,night)
        val gust=if(hand.zone.part==TouchPart.Island)hand.amount else 0f
        val draft=hand.wheel.rate/-612f
        val wind=gust*(.86f+.33f*hand.sweep)+.37f*draft
        val blade=(-t*49.046f+hand.wheel.angle)%360f
        // Night switches atlases over the same positions and indices.
        show("Lanterns",night);show("SunFlag",!night)
        show("Sunlit",!night);show("Moonlit",night)
        show("TreeTop",!night);show("TreeNight",night)
        show("Mill",!night);show("NightMill",night)
        rotate(if(night)"NightMill" else "Mill",z=blade)
        rotate(if(night)"TreeNight" else "TreeTop",z=2.406f*sin(2.43f*t)+wind*(6.12f*sin(9.2f*hand.age)-4.9f))
        if(!night)rotate("SunFlag",y=16.215f*sin(4.736f*t)+28.2f*wind,z=4.412f*cos(4.26f*t)-12.74f*wind)
        rotate("Mist",y=t*3.209f%360f)
        rotate("Gulls",y=t*15.985f%360f)
        // Alternate a gliding posture with wingbeats. The wrist lags
        // the shoulder and the neck can turn separately from the bank.
        for(i in 0 until 3){
            val a=-.331f+i*.354f
            val q=t*(9.41f-.286f*i)+i*2.236f
            val phase=.867f*t+i*2.063f
            val pulse=max(gust,smooth((sin(phase)+.178f)/.658f))
            val lift=.156f+.481f*pulse*sin(q)+.052f*cos(phase*2f)
            val flex=-.179f+pulse*(.459f*sin(q-.916f)-.381f*sin(q))
            val h=1.628f+.119f*sin(i*3.891f)+.064f*sin(t*1.516f+i)+.016f*pulse*cos(q)+max(clear,gust*(.253f+.044f*i))
            at("Gull$i",1.839f*sin(a),h,1.839f*cos(a))
            rotate("Gull$i",x=DEG*(-.032f+.058f*sin(phase+.31f)),y=90f+a*DEG,z=DEG*(.083f+.114f*sin(t*1.395f+i)))
            rotate("Gaze$i",x=DEG*(.179f+.166f*cos(phase)),y=DEG*.216f*sin(t*2.061f+i))
            rotate("Port$i",z=-DEG*lift)
            rotate("Starboard$i",z=DEG*lift)
            rotate("PortTip$i",z=-DEG*flex)
            rotate("StarTip$i",z=DEG*flex)
        }

        if(night)for(i in 0 until 12){
            val a=i*2.399f+t*.136f
            at("Firefly$i",1.338f*sin(a)+.122f*sin(i+t),.534f+.183f*sin(i*2.222f+t*1.64f),1.037f*cos(a))
            val flicker=.5f+.5f*cos(2.493f*t+3.187f*i)
            size("Firefly$i",.132f+.896f*flicker*flicker)
        }
        for(i in 0 until 9){
            val u=(t*.384f+i/9f)%1f
            val phase=3.23f*t-6.179f*u
            at("Puff$i",1.1859f+.327f*u*u+.051f*u*sin(phase),1.442f+.56f*u,-.0586f+.123f*u+.044f*u*cos(phase))
            val w=.012f+sin(u*PI.toFloat()).coerceAtLeast(0f).pow(.67f)*(.473f+1.388f*u)*(if(night).834f else 1f)
            size("Puff$i",w*(.769f+.611f*u),w*(1.326f-.359f*u),w)
            rotate("Puff$i",z=DEG*(-.076f-1.293f*u+.264f*sin(phase)))
        }

        // Track the tangent to the parabolic fall. A trail lengthens as
        // it accelerates, then fades into the cloud before wrapping.
        for(i in 0 until 19){
            val u=(t*(.675f+i%4*.061f)+i*.371f)%1f
            val b=sin(PI.toFloat()*u).coerceAtLeast(0f)
            val f=b.pow(.67f)
            val whisk=.189f*spray*hand.sweep*(.2f+.8f*u)
            val x=whisk+.09694986f+sin(2.381f*i)*(.181f-.035f*b+.029f*u*u)+.019f*u
            val y=.216f-.095f*u-1.236f*u*u
            val z=1.269f+.386f*u+.023f*sin(3f*i)+.025f*f
            val scale=(1f+.51f*spray)*(.022f+f*(.689f+.139f*(i%4)))
            at("Fall$i",x,y,z)
            rotate("Fall$i",x=-atan2(.386f,.095f+2.472f*u)*DEG)
            size("Fall$i",scale,scale*(.592f+.978f*u),scale)
        }
        for(i in 0 until 7){
            val u=(t*(1.14f+i%3*.094f)+i*.3746f)%1f
            val side=if(i%2==1)1 else -1
            at("Spindrift$i",.11594986f+side*(.118f+(.233f+.247f*spray)*u),
                -1.006f+(.532f+.134f*cos(i*5.93f))*u-.88f*u*u+spray*1.38f*u*(1f-u),
                1.626f+.149f*sin(i*2.395f)+.105f*u)
            size("Spindrift$i",.023f+sin(PI.toFloat()*u).coerceAtLeast(0f).pow(.67f)*(.644f+.237f*(i%3)+1.62f*spray))
        }
    }

    private companion object {
        // Pivots of the eight moving branch tips in all four seasonal rigs.
        val CROWNS=floatArrayOf(1.238f,1.361f,.32f,-1.25f,1.74f,.02f,.08f,1.91f,-1.08f,
            .96f,2.17f,.13f,-.58f,2.02f,.89f,.76f,2.57f,-.74f,-.84f,2.54f,0f,.09f,2.89f,.14f)
        // Kept in sync with orbit.js by tools/check-orbits.cjs.
        val ORBIT_RADIUS=floatArrayOf(.821f,1.138f,1.564f,1.968f,2.741f,3.876f,4.937f,5.55f)
        val BALL_RADIUS=floatArrayOf(.096f,.138f,.148f,.114f,.337f,.291f,.207f,.198f)
        val CLOSE_UP=floatArrayOf(3.541f,3.541f,2.34f,3.541f,2.134f,1.532f,2.004f,2.28f)
        val OBLIQUITY=floatArrayOf(.034f,177.36f,-23.44f,-25.19f,3.13f,-26.73f,97.77f,-28.32f)
        val POLAR_SCALE=floatArrayOf(1f,1f,.997f,.994f,.935f,.902f,.977f,.983f)
        val ORBIT_START=floatArrayOf(-30f,201f,85f,331f,220f,18f,152f,304f)
        val SPIN_RATE=floatArrayOf(6.84f,4.82f,10.16f,9.69f,16.34f,15.72f,12.43f,11.11f)
        val CLOUD_DRIFT=floatArrayOf(0f,3.687f,.917f,.612f,1.292f,1.036f,-.694f,2.163f)
        val LONGITUDE=floatArrayOf(30f,56f,150f,212f,148f,66f,22f,264f)
        val ORBIT_SPEED=floatArrayOf(39.48f,26.53f,20.37f,16.47f,10.27f,7.34f,4.74f,3.23f)
    }
}
