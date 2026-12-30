package dev.goldpulse

import com.pico.spatial.core.ecs.Entity
import com.pico.spatial.core.ecs.TransformComponent
import com.pico.spatial.core.math.EulerAngles
import com.pico.spatial.core.math.Vector3
import dev.goldpulse.TouchPart.*
import kotlin.math.*

// A handful of mesh instances per window. All are inert between gestures.
// Every emitted piece has a fixed launch point so a fast sweep leaves a
// trail; moving the finger never drags the entire effect to a new location.
internal class MiniEffects(private val rig:Entity,private val layer:Entity,private val id:Int) {
    @Suppress("DEPRECATION")
    private class Piece(entity:Entity,name:String) {
        val node=checkNotNull(entity.findEntity(name)){name}
        private val transform=checkNotNull(node.components[TransformComponent::class.java])
        var on=false
            set(value){if(value!=field){node.enabled=value;field=value}}
        init {node.enabled=false}
        var seed=-1
        var origin=Tip(0f,0f,0f)
        var vx=0f
        var vz=0f
        fun draw(x:Float,y:Float,z:Float,r:Float,pitch:Float=0f,yaw:Float=0f,roll:Float=0f){
            if(r<.001f){on=false;return}
            transform.setPosition(Vector3(x,y,z))
            transform.setScaleVector(Vector3(r,r,r))
            transform.setEulerAngles(EulerAngles(pitch,yaw,roll))
            on=true
        }
    }
    private val waves=Array(if(id==111 || id==117)0 else 2){Piece(layer,"TouchWave$it")}
    private val pieces=Array(when(id){111->10;113->7;114,116->0;117->6;else->8}){
        Piece(layer,"TouchDot$it")
    }
    private val snow=Array(if(id==115)7 else 0){Piece(layer,"Crystal$it")}
    private val breeze=Array(if(id==115)3 else 0){Piece(layer,"Breeze$it")}
    private var boat:HarborMotion?=null
    private var flurry=false
    private var stroke=0
    private var showing=false
    private var center:Entity?=null
    private var zoom=false
    @Suppress("DEPRECATION")
    fun draw(toy:MiniatureSession){
        val hand=toy.touch
        val active=hand.release<1.96f && hand.zone.part!=Aircraft
        if(!active){
            if(showing)layer.enabled=false
            showing=false
            return
        }
        if(stroke!=hand.stroke){
            stroke=hand.stroke
            for(q in waves)q.seed=-1
            for(q in pieces)q.seed=-1
            zoom=id==116 && toy.d.b("focus")
            center=when(hand.zone.part){
                Moon->rig.findEntity("MoonBall")
                Planet->if(zoom || hand.zone.index==0)null else rig.findEntity("Planet${hand.zone.index-1}")
                else->null
            }
        }
        if(id==115){
            boat=toy.motion?.harbor
            flurry=hand.zone.part==Bottle && toy.weather==4
            weather(hand)
        }
        if(waves.isNotEmpty()){
            if(id==114 || id==116)locator(toy) else rings(hand)
        }
        for(i in pieces.indices)particle(hand,i)
        if(!showing){layer.enabled=true;showing=true}
    }

    private fun weather(hand:MiniTouch){
        val a=hand.age
        val wave=boat?.wind?:0f
        for(i in breeze.indices){
            val q=breeze[i]
            if(hand.zone.part!=Vane || hand.release>.894f){q.on=false;continue}
            val u=a*1.69f-i*.219f
            val f=u-floor(u)
            val power=hand.amount*(.778f+.222f*sin(f*3.1415927f))
            val angle=wave*RAD+121f*i-191f*u
            q.draw(0f,3.601f+.096f*i+.022f*sin(a*6.7f+i),0f,
                (.29f+.051f*i)*power,3f,angle,-4f)
        }
        for(i in snow.indices){
            val q=snow[i]
            if(!flurry || hand.release>1.33f){q.on=false;continue}
            val u=a*.791f+i*.14286f
            val f=u-floor(u)
            val scale=sin(3.1415927f*f).coerceAtLeast(0f)
            val x=hand.point.x.coerceIn(-.391f,.391f)+.362f*sin(i*2.386f+f*1.746f)
            val z=.451f+.137f*sin(1.31f*i+f)
            q.draw(x,2.19f-.927f*f,z,.039f*scale*hand.amount,
                32f*sin(4f*f+i),35f*cos(i+2.651f*f),f*197f+13f*i)
        }
    }

    private fun locator(toy:MiniatureSession){
        val h=toy.touch
        if(h.release>.226f || id==116 && zoom!=toy.d.b("focus")){
            for(q in waves)q.on=false
            return
        }
        val center=center?.convertPositionTo(Vector3.ZERO,rig)?:Vector3.ZERO
        val x=h.point.x-center.x
        val y=h.point.y-center.y
        val z=h.point.z-center.z
        val r=when{
            h.zone.part==Moon->.218f
            id==114->1.283f
            zoom->CLOSE[h.zone.index]+.032f
            else->WIDE[h.zone.index]+.036f
        }
        val d=sqrt(x*x+y*y+z*z).coerceAtLeast(.0001f)
        val yaw=atan2(x,z)*RAD
        val pitch=-atan2(y,hypot(x,z))*RAD
        val pulse=1f-.162f*cos(h.age*11.34f)
        val a=(1f-h.release/.226f).coerceAtLeast(0f)
        for(i in waves.indices){
            val offset=r+.004f+i*.004f
            val span=when{
                h.zone.part==Moon->.093f
                id==114->.139f
                zoom->.389f
                else->.238f
            }
            waves[i].draw(center.x+offset*x/d,center.y+offset*y/d,center.z+offset*z/d,
                span*a*(if(i==0)pulse else 1.051f),pitch,yaw,(h.age*44f)%360f)
        }
    }

    private fun rings(h:MiniTouch){
        val part=h.zone.part
        for(i in waves.indices){
            val q=waves[i]
            // Let the gesture read, then clear the view of the pearl and
            // the hermit's face. The upper pane keeps the full ripple trail.
            val low=part==Glass && h.point.y<-.81f
            if(part !in RIPPLES || low && (i!=0 || h.age>.313f)){q.on=false;continue}
            val speed=if(part==Glass)1.29f else 1.47f
            val t=h.age*speed-i*.29f
            val u=t-floor(t)
            if(t<0f || (h.release-.287f)*speed>u){q.on=false;continue}
            val loop=t.toInt()
            if(q.seed!=loop){
                q.seed=loop
                q.origin=h.point
            }
            val p=q.origin
            val tail=(1f-((u-.73f)/.27f).coerceIn(0f,1f).pow(2))
            val r=(.117f+.88f*sqrt(u))*tail
            when(part){
                Glass->{
                    // Choose the nearest tank wall and keep the ring clear
                    // of its frame even on a grazing contact at a corner.
                    val sx=4.54f-abs(p.x)
                    val sy=2.21f-abs(p.y+.058f)
                    val sz=2.043f-abs(p.z)
                    val k=if(low).283f else if(i==0).569f else .427f
                    when{
                        sy<min(sx,sz)->q.draw(p.x,if(p.y>0)2.189f else -2.347f,p.z,
                            r*min(k,min(sx,sz).coerceAtLeast(.071f)),90f)
                        sx<sz->q.draw(sign(p.x)*4.589f,p.y,p.z,r*min(k,min(sy,sz).coerceAtLeast(.071f)),yaw=90f)
                        else->q.draw(p.x,p.y,if(p.z<0f)-2.099f else 2.099f,
                            r*min(k,min(sx,sy).coerceAtLeast(.071f)))
                    }
                }
                Pond->q.draw(.53f,.519f,.745f,.232f*r,90f)
                Water->q.draw(boat?.x?:.472f,.605f,boat?.z?:.51f,.282f*r,90f)
                Falls->q.draw(.119f,-.967f,1.62f,.362f*r,90f)
                else->Unit
            }
        }
    }

    private fun particle(h:MiniTouch,i:Int){
        val q=pieces[i]
        val part=h.zone.part
        val duration=when(id){
            111->.654f
            112->1.121f
            113->1.412f
            117->1.038f
            else->.694f
        }
        val delay=if(id==117).085f else .041f
        val f=(h.age-i*delay)/duration
        val loop=f.toInt()
        val u=f-loop
        if(f<0f || h.release>u*duration+.294f || part==Citrus || part==Basket || part==Skewer || part==Puffin || part==Pond || part==Beacon || part==Vane || flurry){
            q.on=false
            return
        }
        if(q.seed!=loop){
            q.seed=loop
            val vessel=boat
            if(part==Water && vessel!=null){
                val side=if(i%2==0)1f else -1f
                val a=vessel.yaw
                q.origin=Tip(vessel.x+.109f*cos(a)*side,.601f,vessel.z-.109f*sin(a)*side)
            }else q.origin=h.point
            q.vx=h.sweep
            q.vz=h.push
        }
        val p=q.origin
        val a=i*2.39996f+loop*.687f
        val side=if(i%2==0)1 else -1
        val bell=sin(3.1415927f*u).coerceAtLeast(0f)
        val v=bell.pow(.52f)
        val speed=.769f+.274f*sin(4.318f*i+.38f)
        when(id){
            111->{
                // A cinder keeps the air speed at release. Drag slows the
                // horizontal drift, without pulling it back to the finger.
                val drift=1f-exp(-3.153f*u)
                val curl=bell*.158f*sin(a+u*4.728f)
                val x=(p.x.coerceIn(-.958f,.958f)+.463f*cos(a)*u+.932f*q.vx*drift+curl).coerceIn(-2.09f,2.09f)
                val z=(p.z.coerceIn(-.883f,.883f)+.476f*sin(a)*u+.767f*q.vz*drift-curl).coerceIn(-2.09f,2.09f)
                val y=p.y.coerceIn(.423f,2.312f)+(.83f+.94f*speed)*u+.397f*bell
                    -max(0f,p.y-1.672f).coerceAtMost(.65f)*u
                q.draw(x,y,z,.068f*v*speed,12.1f*sin(a),83f*cos(4*u),-37f*q.vx+21.77f*sin(a+5*u))
            }
            112->{
                val low=p.y<-.81f
                val x=p.x.coerceIn(-3.946f,3.946f)+.192f*cos(a+4.28f*u)+if(low).292f*side else 0f
                val z=p.z.coerceIn(-1.624f,1.624f)+.121f*sin(a+2.98f*u)
                val base=p.y.coerceIn(-1.512f,1.352f)+if(low).254f else 0f
                val y=base+min(1.98f-base,.712f+speed)*u
                q.draw(x,y,z,(.048f+.061f*speed)*v*(if(low).424f else 1f),roll=11f*cos(u*6.1f+a))
            }
            113->{
                val height=p.y.coerceIn(.837f,3.249f)
                val y=height-(height-.52f)*(.388f*u+.612f*u*u)+.124f*bell
                val x=p.x.coerceIn(-1.71f,1.71f)+.261f*bell*cos(a+5*u)+.514f*u*q.vx
                val z=p.z.coerceIn(-1.21f,1.366f)+.264f*bell*sin(a+5.42f*u)+.32f*u
                q.draw(x,y,z,.085f*v*(.66f+.48f*speed),38f*sin(7.13f*u+a),
                    72f*cos(9.65f*u+a),side*207f*u+i*41f)
            }
            117->{
                val base=if(part==Belly)1.473f else max(1.11f,p.y).coerceAtMost(2.068f)
                val x=p.x.coerceIn(-.876f,.876f)+(.18f+.386f*u)*sin(a+.731f*u)+.19f*u*q.vx
                val y=base+min(2.942f-base,.768f+.541f*speed)*u+.089f*bell
                val z=max(.638f,p.z.coerceAtMost(.847f))+.157f*cos(a+u)
                q.draw(x,y,z,(if(i%3==1).075f else .109f)*v*(.653f+.453f*speed),
                    -7.4f+14f*cos(a+5*u),31f*sin(a+u),15.6f*sin(4*u+a))
            }
            else->when(part){
                Water,Falls->{
                    val river=part==Falls
                    if(river && i%3!=1){
                        val y0=p.y.coerceIn(-.956f,.153f)
                        val x=p.x.coerceIn(-.079f,.271f)+(.26f*side*speed+.143f*q.vx)*u
                        val y=y0+(.213f+.151f*speed)*u-minOf(.911f,y0+1.414f)*u*u
                        val z=1.269f+.379f*sqrt((.216f-y0)/1.364f)+(.249f+.137f*cos(a))*u
                        q.draw(x,y,z,.038f*v,roll=-side*34f*cos(2.691f*u+a))
                        return
                    }
                    val r=(.094f+(.142f+.089f*speed)*u)
                    val x=if(river).11f+sin(a)*r+.07f*q.vx else p.x+u*(sin(a)*.087f+.041f*q.vx)
                    val y=if(river)-.972f+(.664f+.523f*speed)*u*(1-u) else p.y+(.212f+.174f*speed)*u*(1-u)
                    val z=if(river)1.64f+cos(a)*r else p.z+.091f*u*side
                    q.draw(x,y,z,(if(river).044f else .0142f)*v,roll=34f*sin(a+2.44f*u))
                }
                Sails->{
                    // Two brief curved wakes point along the real direction
                    // of turn, just in front of the canvas.
                    val turn=if(h.wheel.rate>0f)1 else -1
                    val angle=atan2(p.y-1.38f,p.x+.57f)+turn*(1.592f*u+.138f*i)
                    val r=.63f+.143f*speed
                    q.draw(-.539f+.977f*r*cos(angle),1.38f+r*sin(angle),
                        .352f-.2153f*r*cos(angle),.031f*v,0f,12.43f,angle*RAD)
                }
                Bottle,Vane->{
                    val high=part==Vane
                    val x=if(high).325f*cos(a+u*4f) else p.x.coerceIn(-.508f,.508f)+.331f*sin(a+u)
                    val y=if(high)3.553f+.283f*u else 2.216f-.959f*u*u
                    val z=if(high).369f*sin(a+u*4f) else .51f+.114f*sin(a)
                    q.draw(x,y,z,.033f*v,roll=-19f*q.vx)
                }
                else->{
                    val x=p.x.coerceIn(-1.43f,1.43f)+.241f*cos(a+u)
                    val y=p.y.coerceIn(-.54f,1.42f)+(.33f+.38f*speed)*u
                    q.draw(x,y,p.z.coerceIn(-1.14f,1.28f)+.263f*sin(a),.043f*v,roll=73f*sin(u*4+a))
                }
            }
        }
    }

    private companion object {
        const val RAD=57.29578f
        val RIPPLES=setOf(Glass,Pond,Water,Falls)
        val CLOSE=floatArrayOf(3.276f,3.541f,3.541f,2.34f,3.541f,2.134f,1.532f,2.004f,2.28f)
        val WIDE=floatArrayOf(.52f,.096f,.138f,.148f,.114f,.337f,.291f,.207f,.198f)
    }
}
