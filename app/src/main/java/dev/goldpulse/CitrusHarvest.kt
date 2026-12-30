package dev.goldpulse

import kotlin.math.*

// One basketful per summer visit. A down event borrows a fruit. Only an
// explicit pointer-up commits it, so tracking loss can never pick a fruit.
internal class CitrusHarvest {
    companion object {
        const val FRUIT=32
        const val CAPACITY=6
        const val X=-.102f
        const val Y=.506f
        const val Z=.932f

        private fun ease(t:Float):Float {
            val v=t.coerceIn(0f,1f)
            return v*v*(3f-2f*v)
        }
        private fun between(a:Float,b:Float,v:Float)=a+(b-a)*v
    }

    internal class Orange(val slot:Int) {
        private val phase=slot*1.256637f
        val target=if(slot==5)Tip(X,Y+.221f,Z)
            else Tip(X+.136f*sin(phase),Y+.127f,Z+.136f*cos(phase))
        val theta=phase*57.29578f
        var source=-1
        var x=target.x
        var y=target.y
        var z=target.z
        var scale=1f
        var pitch=0f
        var yaw=theta
        var tilt=0f
        var growth=0f
        var landed=false
        private var anchor=target
        private var age=0f
        private var flight=0f
        private var travel=0f
        private var spin=0f
        private var side=0f
        private var weight=0f
        private var direction=1f
        private var depth=0f

        fun attach(fruit:Int,point:Tip){
            source=fruit
            anchor=point
            x=point.x;y=point.y;z=point.z
            yaw=0f;scale=1f;pitch=0f;tilt=0f
            age=0f;growth=0f;landed=false
        }

        fun carry(hand:MiniTouch){
            val pluck=ease(hand.age/.181f)
            val lift=.108f*pluck
            x=(anchor.x+hand.dx).coerceIn(-2.05f,2.05f)
            y=(anchor.y+hand.dy+lift).coerceIn(.682f,3.218f)
            z=(anchor.z+hand.dz+.078f*pluck).coerceIn(-2.05f,2.05f)
            scale=1f+.518f*pluck
            pitch=(hand.push*23f-hand.dy*23f).coerceIn(-39f,39f)
            yaw=(54f*hand.dx).coerceIn(-138f,138f)
            tilt=(-27f*hand.sweep-13f*hand.dx).coerceIn(-49f,49f)
        }

        fun launch(){
            anchor=Tip(x,y,z)
            age=0f
            travel=anchor.distance(target)
            flight=.309f+.121f*travel
            direction=if(x<-.13f)-1f else 1f
            weight=scale
            spin=yaw
            side=tilt
            depth=pitch
        }

        // Ease out to the front of the foliage before descending. From the
        // back, arc around the trunk on the near side of the chosen branch.
        fun fly(dt:Float):Float {
            age+=dt
            val u=(age/flight).coerceAtMost(1f)
            val bell=sin(3.1415927f*u).coerceAtLeast(0f)
            val rear=ease((.49f-anchor.z)/.802f)
            val reach=ease(travel/.943f)
            val advance=ease(u/.904f)
            val kink=sin(3.1415927f*(u/.66f).coerceAtMost(1f)).coerceAtLeast(0f)
            val out=reach*kink
            x=between(anchor.x,target.x,advance)+direction*out*(.09f+.535f*rear)
            z=between(anchor.z,target.z,ease(u/.713f))+.329f*out
            val up=min(.483f+.083f*travel,3.226f-anchor.y)
            val arc=up*bell*(.267f+.733f*reach)
            val fall=u*u
            y=between(anchor.y,target.y,fall)+arc
            scale=between(weight,1f,ease(u/.871f))+.214f*bell
            pitch=depth*(1f-advance)+38f*bell
            tilt=side*(1f-advance)-direction*33f*bell
            val shift=(theta-spin+540f)%360f-180f
            yaw=spin+advance*shift+direction*83f*bell
            if(age<flight)return 0f
            landed=true
            val settled=age-flight
            val decay=exp(-settled*9.47f)
            val bounce=abs(sin(25f*settled))*decay
            y=target.y+.092f*bounce
            tilt=direction*15.7f*decay*sin(18.3f*settled)
            return if(settled>.64f)0f else decay*sin(18f*settled)
        }
    }

    val fruit=Array(CAPACITY){Orange(it)}
    private val slots=IntArray(FRUIT){-1}
    private var used=0
    private var timer=-1f
    private var requested=false
    var held:Orange?=null
        private set
    var count=0
        private set
    var rock=0f
        private set
    var visit=0f
        private set
    var busy=0f
        private set
    var dirty=true
    val returning get()=timer>=0f || requested
    val running get()=busy>0f || returning || held!=null

    fun occupant(index:Int):Orange? {
        val i=slots[index]
        return if(i>=0)fruit[i] else null
    }

    fun take(index:Int,origin:Tip):Boolean {
        if(index !in slots.indices || slots[index]>=0 || held!=null || returning ||
            used==CAPACITY || !origin.finite)return false
        val item=fruit[used]
        slots[index]=used++
        item.attach(index,origin)
        held=item
        dirty=true
        return true
    }

    fun cancel(){
        val item=held?:return
        slots[item.source]=-1
        item.source=-1
        used--
        held=null
        dirty=true
    }

    fun drop(hand:MiniTouch?=null){
        val item=held?:return
        if(hand!=null)item.carry(hand)
        item.launch()
        held=null
        busy=1.93f
        dirty=true
    }

    // Never cut short an incoming arc. A tap while the last orange is
    // in the air waits for its landing before emptying the basket.
    fun restore(){
        if(held!=null || used==0 || returning)return
        requested=true
        dirty=true
    }

    fun step(hand:MiniTouch,seconds:Float) {
        if(!running)return
        val dt=seconds.coerceIn(0f,.117f)
        if(held!=null && !hand.pressed)cancel()
        busy=(busy-dt).coerceAtLeast(0f)
        if(requested && count==used){
            requested=false
            timer=0f
        }
        rock=0f
        if(timer>=0f){
            timer+=dt
            for(i in 0 until used){
                val f=fruit[i]
                val a=timer-.061f*i
                f.scale=1f-ease(a/.216f)
                f.y=f.target.y+.094f*ease(a/.231f)
                val v=((a-.146f)/.461f).coerceIn(0f,1f)
                f.growth=ease(v)+.339f*sin(3.14159f*v)*ease(v/.546f)
            }
            count=0
            if(timer>=.63f+.061f*(used-1)){
                slots.fill(-1)
                for(i in 0 until used)fruit[i].source=-1
                timer=-1f
                used=0
            }
        }else{
            count=0
            for(i in 0 until used){
                val f=fruit[i]
                if(held===f)f.carry(hand)
                else rock+=(if(i==5)1.28f else cos(i*1.257f+.66f))*f.fly(dt)
                if(f.landed)count++
            }
        }
        // A swallowtail comes to the calyx when the basket is full.
        visit=(visit+if(count==CAPACITY)dt*1.13f else -dt*3.91f).coerceIn(0f,1f)
        dirty=true
    }
}
