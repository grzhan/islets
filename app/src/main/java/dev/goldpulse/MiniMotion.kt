package dev.goldpulse

import com.pico.spatial.core.ecs.Entity
import com.pico.spatial.core.ecs.TransformComponent
import com.pico.spatial.core.math.EulerAngles
import com.pico.spatial.core.math.Vector3
import kotlin.math.*

private const val TAU=6.2831853f
private const val DEG=57.29578f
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
            112->tank(t,age)
            113->bonsai(t,age)
            114->planet(toy,t)
            115->bottle(toy,t)
            116->system(toy,t)
            117->pet(toy,t,age)
            118->island(toy,t)
        }
    }
    private fun fire(toy:MiniatureSession,t:Float,age:Float) {
        val h=toy.d.n("heat",1)
        val height=.701f+h*.195f+.164f*(1-age/1.58f).coerceIn(0f,1f)
        repeat(12){i->
            val a=t*4.76f+2.13f*i
            val y=height*(.878f+.11f*cos(1.61f*a)+.112f*sin(a))
            size("Flame$i",1f,y,1f)
            rotate("Flame$i",7.8f*sin(a),36.6f*sin(t+i),7.1f*cos(a*.74f))
        }
        repeat(15){i->
            val u=(t*(.244f+i%5*.027f)+i*.17331f)%1f
            val a=.73f*i
            val r=(.374f+i%6*.113f)*.84f
            at("Ember$i",cos(a)*r+.163f*sin(a+u*7),.43f+u*(1.22f+h*.302f+i%3*.24f),sin(a)*r)
            size("Ember$i",.06f+sin(Math.PI.toFloat()*u)*(.52f+i%4*.19f))
        }
    }
    private fun tank(t:Float,age:Float) {
        val chase=smooth(age*.67f)*smooth((6.1f-age)*.53f)
        val feedX=.816f*sin((t-age)*2.2f)
        repeat(5){i->
            val q=t*(.246f+.018f*i)+i*1.734f
            val r=.42f+i*.063f
            val x=2.961f*sin(q)
            val y=.17f+.98f*cos(i*2.52f)+.154f*sin(t+.79f*i)
            val z=.68f*cos(i*1.83f)+r*cos(q)
            val side=if(cos(q)>0)1 else -1
            val target=feedX-side*(.43f+.13f*(i%3))
            at("Swimmer$i",x+(target-x)*chase,
                y+(.94f-.257f*age+.448f*sin(2.43f*i+.391f*age)-y)*chase,
                z+(.779f*cos(2.37f*i)-z)*chase)
            val wave=t*(5.8f+i*.168f)+i*2.32f
            val yaw=atan2(r*sin(q),2.96f*cos(q))*DEG
            rotate("Swimmer$i",y=yaw+sin(wave)*4.85f,z=cos(.92f*t+i)*4.33f+chase*8.9f)
            rotate("Tail$i",y=sin(wave-1.31f)*34f)
            rotate("Fin$i"+"L",y=11f+sin(wave*.714f)*12f)
            rotate("Fin$i"+"R",y=-11f-sin(wave*.714f)*12f)
            show("Feed$i",age<4f+i*.154f)
            if(age<5f)at("Feed$i",feedX+.19f*cos(i*1.72f+age*.777f),1.93f-age*(.39f+i*.016f),.38f*sin(i*1.98f))
        }
        repeat(6){rotate("Kelp$it",z=4.3f*sin(t+it*.38f))}
        repeat(10){i->
            val h=(t*(.074f+.011f*(i%5))+i*.177f)%1f
            at("Bubble$i",3.43f*cos(i*8.444f)+.12f*sin(8*h+t+i),-1.69f+h*3.69f,.8f*sin(i*2.63f))
        }
    }
    private fun bonsai(t:Float,age:Float) {
        val splash=(1-age/3.25f).coerceIn(0f,1f)
        val season=sin(.72f*t)
        repeat(8){i->
            rotate("Crown$i",x=cos(.68f*t+.89f*i)*2.76f,z=4.9f*sin(t+1.57f*i)+7.5f*splash*sin(4.88f*t))
            size("Crown$i",1f+.042f*season+.088f*splash)
        }
        show("Rain",age<2.84f)
        show("Moisture",age in .57f..2.95f)
        if(age<3f){
            repeat(17){i->
                val a=i*2.393f
                val u=(age-i*.078f)/1.18f
                show("Drop$i",u in 0f..1f)
                if(u in 0f..1f)at("Drop$i",1.236f*sin(a),.65f+2.48f*(1-u*u),.773f*cos(a))
            }
            size("Moisture",.933f+(age*1.72f)%1.057f)
        }
    }
    private fun pet(toy:MiniatureSession,t:Float,age:Float) {
        val asleep=toy.d.b("asleep")
        val excited=age<2.38f && !asleep
        val energy=if(excited)1-age/2.38f else 0f
        val hop=abs(sin(age*6.4f))*energy
        val breath=sin(t*(if(asleep)1.61f else 2.52f))
        at("Buddy",0f,.254f+.254f*hop,0f)
        at("Body",0f,(if(asleep).861f else .951f)+.027f*breath,0f)
        size("Body",1f,(if(asleep).873f else 1f)+.026f*breath,1f)
        rotate("Body",y=8.31f*sin(.95f*t),z=(if(asleep)6.79f else 2.63f*sin(t*1.23f))+energy*9.6f*sin(8.52f*age))
        for(j in listOf(-1,1)){
            val suffix=if(j<0)"L" else "R"
            rotate("Arm$suffix",z=j*(if(asleep)-31f else 6.762f+sin(t*2.3f)*6.27f+energy*(61.8f+23f*sin(age*9f))))
            rotate("Ear$suffix",z=-j*(16.7f+4.03f*sin(2.73f*t+j*.48f)+hop*14.3f))
            rotate("Foot$suffix",x=hop*15f)
        }
        rotate("Tuft",z=7.2f*sin(2.8f*t))
        rotate("Tail",z=11.93f*sin(3*t))
        val blink=asleep||t%4.93f in 2.62f..2.77f
        show("Eyes",!blink);show("Closed",blink)
        show("Mouth",!excited);show("Joy",excited)
        show("Dream",asleep)
        val eat=age<1.04f && !asleep && toy.eventKind==1
        show("Snack",eat)
        if(eat){
            val u=(age/.87f).coerceIn(0f,1f)
            at("Snack",.84f*(1-u),.31f+.71f*u+.45f*sin(u*3.14159f),.92f)
            size("Snack",((1.04f-age)*5f).coerceIn(.01f,1f));rotate("Snack",z=210f*u)
        }
    }
    private fun planet(toy:MiniatureSession,t:Float) {
        rotate("Globe",y=(150f+t*5.15f+toy.d.n("angle"))%360f)
        rotate("Clouds",y=(t*6.28f+toy.d.n("angle"))%360f)
        rotate("LunarOrbit",y=t*12.6f%360f)
        show("Clouds",toy.d.b("clouds",true))
        show("LunarOrbit",toy.d.b("moon",true))
    }
    private fun bottle(toy:MiniatureSession,t:Float) {
        val mode=toy.weather
        val night=toy.d.n("weather")==0 && toy.app.daily.weather?.day==false
        val rain=mode==3
        val snow=mode==4
        show("Sun",mode in 1..2 && !night)
        show("Night",night && mode in 1..2)
        show("Cloud",mode!=1)
        show("Drops",rain);show("Flurry",snow);show("Snowcap",snow)
        show("Bolt",rain && toy.thunder && t%6.4f in .125f.. .324f)
        rotate("Sun",z=t*15f%360f)
        at("Cloud",sin(t*.88f)*.136f,2.16f+.061f*sin(t*1.93f),.036f)
        if(rain||snow)for(i in 0 until 20){
            val a=i*2.396f
            val u=(t*(if(snow).312f else 1.422f)+i*.519f)%1f
            val drift=if(snow).127f*sin(4*u+i+t) else -.124f*u
            val name=if(snow)"Snow$i" else "Rain$i"
            at(name,(.364f+(i%3)*.156f)*sin(a)+drift,2.096f-1.57f*u,.65f*cos(a))
            if(snow)rotate(name,z=t*63f+i*37f)
        }
        rotate("WeatherVane",y=sin(.79f*t)*53f)
    }
    private fun system(toy:MiniatureSession,t:Float) {
        val chosen=toy.d.n("planet")
        val tilt=toy.d.b("tilt")
        rotate("Ecliptic",x=if(tilt)25f else 0f)
        rotate("Sol",y=t*4.6f%360)
        for(i in 0 until 8){
            val speed=ORBIT_SPEED[i]
            val yaw=(i*137.5f+speed*t)%360f
            rotate("Orbit$i",y=yaw)
            rotate("Spin$i",y=t*(13f+(i%3)*9f)%360f)
            val focus=i+1==chosen
            size("Spin$i",if(focus)1.32f else 1f)
            show("Mark$i",focus)
        }
    }
    private fun island(toy:MiniatureSession,t:Float){
        val night=toy.d.b("night")
        show("Lanterns",night);show("SunFlag",!night)
        rotate("Mill",z=(-t*49f)%360f)
        rotate("Gulls",y=t*16f%360f)
        rotate("Mist",y=t*3.26f%360f)
        for(i in 0 until 13){
            val u=(t*(.51f+i%3*.14f)+i*.371f)%1f
            at("Fall$i",.33f+.104f*sin(2.381f*i),.064f-1.68f*u,1.183f+.214f*u)
            size("Fall$i",.043f+sin(3.14159f*u)*.917f)
        }
        rotate("TreeTop",z=3.69f*sin(2.43f*t))
    }
    private companion object {
        val ORBIT_SPEED=floatArrayOf(39.48f,26.53f,20.37f,16.47f,10.27f,7.34f,4.74f,3.23f)
    }
}
