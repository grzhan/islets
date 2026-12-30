package dev.goldpulse

import com.pico.spatial.core.ecs.Entity
import com.pico.spatial.core.ecs.TransformComponent
import com.pico.spatial.core.math.Vector3
import java.io.DataOutputStream
import java.io.File
import kotlin.math.*

// Optional, deterministic product demo. Enabled only in the QA app and
// only for requested models. Nothing here is sourced from a live pointer,
// a room, a system transform, a screenshot or a camera.
internal fun motionTape(toy:MiniatureSession,log:(String)->Unit){
    val id=toy.id
    val label="${id}_${toy.variant}"
    val folder=File(toy.app.filesDir,"qa/replay")
    if(!File(folder,"$label.request").isFile)return
    check(toy.app.packageName.endsWith(".qa"))
    val rig=checkNotNull(toy.rig)
    val map=checkNotNull(toy.surfaces)
    val d=toy.d
    fun part(name:String)=if(name.isEmpty())rig else checkNotNull(rig.findEntity(name)){name}
    val nodes=linkedMapOf<String,Entity>()
    fun add(n:Entity){
        val key=n.getName()
        if(!key.isNullOrEmpty()&&!key.startsWith("Part_"))nodes[key]=n
        n.getChildren().forEach(::add)
    }
    rig.getChildren().forEach(::add)
    val joints=nodes.map { (_,n)->n to checkNotNull(n.components[TransformComponent::class.java]) }
    val old=toy.playing
    toy.playing=false
    toy.cancelContact()
    toy.touch=MiniTouch(toy.touch.metersPerUnit)
    toy.motion=MiniMotion(rig)
    toy.effects=MiniEffects(rig,checkNotNull(rig.findEntity("TouchLight")),id)
    toy.eventKind=0
    toy.eventTime=-99f
    val original=toy.foley
    val desk=toy.app.miniatures.audio
    val mixer=MiniMixer(TapBank(toy.app.resources.openRawResource(R.raw.mini_taps)))
    val h=toy.touch
    val fps=30
    val seconds=when(id){112,115->8;111->15;113->if(toy.variant==0)15 else 6;114->16;118->14;else->6}
    val n=seconds*fps
    val start=when(id){
        112->1.67f
        114->27.73f
        115->2.79f
        118->6.51f
        else->2.1f
    }
    val previous=d.n("weather")
    when(id){
        111->d.set("heat" to 1)
        114->d.set("angle" to 254,"light" to 0,"moon" to true,"clouds" to true)
        115->d.set("weather" to 1,"night" to true)
        116->d.set("planet" to 6,"focus" to true)
        117->d.set("asleep" to false)
        118->d.set("night" to false)
    }
    toy.clock=start
    toy.draw(start)
    val path=File(folder,"$label.bin")
    val pcm=java.nio.ByteBuffer.allocate(seconds*TAP_HZ*4).order(java.nio.ByteOrder.LITTLE_ENDIAN)
    val stereo=ShortArray(2*TAP_HZ/fps)
    toy.foley=MiniFoley(id,mixer::submit)
    var gestures=0
    var airTouch:Tip?=null
    try{
    DataOutputStream(path.outputStream().buffered(65536)).use { out->
        out.writeInt(0x49534c31)
        for(x in intArrayOf(id,toy.variant,fps,n,nodes.size))out.writeInt(x)
        for(k in nodes.keys)out.writeUTF(k)
        for(j in 0 until n){
            val sec=j.toFloat()/fps
            val now=1000L+j*1000L/fps
            toy.clock=start+sec
            var p:Tip?=null
            var node=""
            fun draw(a:Float,b:Float,name:String,at:(Float)->Tip){
                if(sec<a||sec>=b)return
                val u=(sec-a)/(b-a)
                p=at(.5f-.5f*cos(u*PI.toFloat()))
                node=name
            }
            when(id){
                111->{
                    draw(.54f,1.364f,""){u->Tip(-.65f+1.34f*u,1.024f+.29f*sin(u*3.14f),.561f)}
                    if(j==60)toy.toggleToast()
                    draw(2.64f,3.417f,"Skewer"){u->Tip(1.159f-.421f*u,1.978f+.49f*u,1.279f-.061f*u)}
                    draw(4.113f,4.729f,"Skewer"){u->Tip(.784f+.402f*u,2.421f-.496f*u,1.181f-.089f*u)}
                    draw(8.714f,8.882f,"Skewer"){Tip(1.195f,1.982f,1.128f)}
                }
                112->{
                    draw(.462f,2.87f,""){u->Tip(-2.75f+5.723f*u,.326f+.41f*sin(u*6.28f),2.043f)}
                    draw(3.03f,3.2f,""){Tip(1.612f,1.526f,2.043f)}
                }
                113->{
                    if(toy.variant==0){
                        fun pick(i:Int,a:Float,b:Float,dx:Float=0f,dy:Float=0f,dz:Float=0f){
                            draw(a,b,"Citrus$i"){u->
                                val q=map.branchPoint(i)
                                Tip(q.x+dx*u,q.y+dy*u,q.z+.119f+u*dz)
                            }
                        }
                        pick(0,.64f,2.17f,-.861f,-.197f,.433f)
                        pick(6,3.11f,3.236f)
                        pick(19,3.626f,3.762f)
                        pick(28,4.319f,4.458f)
                        pick(15,4.931f,5.079f)
                        pick(18,5.694f,6.733f,.136f,-.731f,.139f)
                        if(j==280)check(toy.yieldCount==6 && toy.harvest?.visit==1f)
                        draw(10.218f,10.37f,"Basket"){Tip(-.102f,.62f,1.153f)}
                        draw(11.657f,11.889f,""){Tip(.57f,.479f,.764f)}
                    }else{
                        draw(.51f,1.71f,"Crown4"){u->Tip(-.981f+.922f*u,2.119f+.071f*sin(u*3.14f),1.321f)}
                        draw(2.811f,2.976f,""){Tip(.57f,.479f,.764f)}
                    }
                }
                114->{
                    draw(.51f,1.23f,""){u->
                        val x=-.414f+.532f*u
                        Tip(x,.105f,sqrt(1.263f*1.263f-.011f-x*x))
                    }
                    draw(1.792f,2.512f,""){Tip(-.928f,.312f,.798f)}
                    draw(3.526f,3.702f,""){Tip(.612f,-.329f,1.054f)}
                    draw(6.639f,7.83f,"Airframe"){u->
                        val here=checkNotNull(airTouch)
                        Tip(here.x-.828f*u,here.y+.361f*u,here.z-.019f*u)
                    }
                    if(j==196){
                        val p=part("Airframe").convertPositionTo(Vector3.ZERO,rig)
                        airTouch=Tip(p.x,p.y,p.z)
                        check(toy.flightStage==3)
                    }
                    if(j==412)check(toy.flightStage==4){"air stage ${toy.flightStage}, progress ${toy.flight?.progress}"}
                    draw(13.94f,14.114f,"Airframe"){
                        val p=part("Airframe").convertPositionTo(Vector3.ZERO,rig)
                        Tip(p.x,p.y,p.z)
                    }
                }
                115->{
                    draw(.399f,2.809f,""){u->
                        val a=-1.033f+2.165f*u
                        Tip(1.221f*sin(a),1.692f+.129f*sin(6.283f*u),1.221f*cos(a))
                    }
                    draw(3.219f,4.381f,""){u->Tip(.132f+.674f*u,.718f,1.139f-.231f*u)}
                    draw(5.37f,6.382f,""){u->Tip(.309f-.671f*u,2.148f,1.191f)}
                }
                116->{
                    draw(.571f,1.901f,"Detail5"){u->
                        val x=-.95f+1.885f*u
                        Tip(x,.181f,sqrt(1.526f*1.526f-.0327f-x*x))
                    }
                    draw(3.666f,3.839f,"Detail5"){Tip(.344f,.156f,1.472f)}
                }
                117->{
                    draw(.42f,1.823f,"Body"){u->Tip(-.422f+.872f*u,1.703f+.09f*sin(u*3.14f),.497f)}
                    draw(2.553f,3.212f,"ArmR"){u->Tip(.791f+.079f*u,.887f+.293f*u,.377f)}
                    draw(4.151f,4.318f,"Body"){Tip(0f,.746f,.672f)}
                }
                118->{
                    if(j==330)d.set("night" to true)
                    draw(.49f,1.091f,"Mill"){u->
                        val a=.884f-1.669f*u
                        Tip(-.571f-.682f*sin(a),1.38f+.684f*cos(a),.234f+.135f*sin(a))
                    }
                    draw(1.674f,2.51f,"Sunlit"){u->Tip(.066f+.116f*u,-.081f-.593f*u,1.531f)}
                    draw(3.594f,3.761f,"Puffin"){Tip(.817f,.593f,1.501f)}
                    draw(5.146f,9.751f,"Puffin"){u->
                        val w=sin(PI.toFloat()*u)
                        Tip(.817f-1.079f*u+.271f*sin(6.283f*u),
                            .593f+.419f*u+.257f*w,.1f*w+1.501f+.433f*u)
                    }
                    draw(11.539f,11.692f,"Puffin"){Tip(.817f,.593f,1.501f)}
                }
            }
            val point=p
            if(point!=null){
                if(!h.pressed)gestures++
                check(toy.sample(92L,part(node),map.view(point),now,!h.pressed)){"$label sample $j"}
            }else if(h.pressed){
                toy.playing=true
                toy.letGo(92L,now)
                toy.playing=false
            }
            h.step(1f/fps,now)
            toy.harvest?.step(h,1f/fps)
            toy.draw(toy.clock)
            toy.foley.step(h,1f/fps,toy.yieldCount,if(toy.fireToast==null)0 else toy.toastStage,toy.birdState)
            mixer.render(stereo,.671f)
            for(value in stereo)pcm.putShort(value)
            out.writeFloat(if(point!=null)1f else 0f)
            out.writeFloat(h.point.x);out.writeFloat(h.point.y);out.writeFloat(h.point.z)
            for((entity,t) in joints){
                val v=t.position;val q=t.quaternion;val s=t.scaleVector
                out.writeFloat(v.x);out.writeFloat(v.y);out.writeFloat(v.z)
                out.writeFloat(q.x);out.writeFloat(q.y);out.writeFloat(q.z);out.writeFloat(q.w)
                out.writeFloat(s.x);out.writeFloat(s.y);out.writeFloat(s.z)
                out.writeFloat(if(entity.selfEnabled)1f else 0f)
            }
        }
    }
    check(stereo.isNotEmpty() && pcm.position()==pcm.capacity() && desk.master==0f)
    File(folder,"$label.s16").writeBytes(pcm.array())
    }finally{toy.foley=original}
    check(!h.pressed)
    toy.cancelContact()
    toy.eventTime=-60f
    if(id==111){
        check(toy.fireToast?.ready==true)
        toy.toggleToast()
    }
    if(id==115)d.set("weather" to previous)
    toy.playing=old
    log("replay $label frames=$n gestures=$gestures joints=${nodes.size} bytes=${path.length()}")
}
