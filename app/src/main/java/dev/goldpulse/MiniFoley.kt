package dev.goldpulse

import dev.goldpulse.TouchPart.*
import kotlin.math.*

// One gesture instrument per miniature, one shared stereo output. The
// instrument has no timer jobs of its own. Time comes from the host tick.
internal class MiniFoley(val id:Int,private val emit:(Accent)->Unit) {
    private var pan=0f
    private var species=0
    private var step=0
    private var walk=0f
    private var wait=0f
    private var last:Tip?=null
    private var extra=0
    private var previous=0
    private var roast=0
    private var island=0
    private var lastTurn=0f
    private val span=when(id){
        112->4.48f
        113->2.1f
        114->1.72f
        116->5.58f
        118->1.87f
        else->1.15f
    }
    private fun tone(key:ColorVoice,hz:Float,ms:Int,gain:Float,delay:Int=0,end:Float=1f,at:Float=pan){
        emit(Accent(gain,at,delay,pitch=hz,durationMs=ms,voice=key,bend=end))
    }
    private fun sound(name:SurfaceSound,pitch:Float,level:Float,delay:Int=0,at:Float=pan){
        emit(Accent(level,at,delay,name,pitch))
    }
    private fun pearl(hz:Float,level:Float=.09f,delay:Int=0){
        tone(ColorVoice.Pearl,hz,659,level,delay)
    }
    private fun drop(hz:Float,level:Float=.095f,delay:Int=0){
        tone(ColorVoice.Drop,hz,138,level,delay,1.39f)
    }
    private fun wave(level:Float=1f){
        sound(SurfaceSound.Bloop,.87f,.173f*level)
        drop(396f,.101f*level)
        drop(641f,.076f*level,109)
        drop(527f,.051f*level,236)
    }
    private fun call(hz:Float,factor:Float=1f) {
        tone(ColorVoice.Chirp,hz,147,.082f*factor,0,1.394f)
        tone(ColorVoice.Chirp,hz*1.22f,192,.07f*factor,109,.774f)
    }
    private fun rustle(level:Float=.152f){
        sound(if(id==113&&species==3)SurfaceSound.Snow else SurfaceSound.Grass,.894f+.053f*(step%5),level)
    }
    private fun key(i:Int=step)=scale[(i%scale.size+scale.size)%scale.size]
    private fun body(index:Int,level:Float=1f){
        val n=key(index+1)
        tone(ColorVoice.Chord,n*.5f,1172,.085f*level)
        tone(ColorVoice.Hum,n*1.002f,932,.057f*level,54)
        pearl(n*2,.052f*level,13)
    }
    fun down(hand:MiniTouch,variant:Int){
        species=variant
        pan=(hand.point.x/span).coerceIn(-1f,1f)
        step=(step+1)%59
        walk=0f;wait=.107f;last=hand.point;extra=0
        lastTurn=turn(hand)
        val pitch=.93f+(step%4)*.042f
        when(hand.zone.part){
            Coals->{
                sound(SurfaceSound.Cloth,pitch*.817f,.128f)
                sound(SurfaceSound.Grass,1.83f,.201f,73)
            }
            Skewer->sound(SurfaceSound.Wood,.842f*pitch,.212f)
            Glass->{sound(SurfaceSound.Glass,.756f*pitch,.112f);drop(424f*pitch,.094f,34)}
            Leaves->{
                rustle(.226f)
                if(hand.zone.index==8){
                    if(variant==3)call(1146f,.722f)
                    else sound(SurfaceSound.Page,1.61f,.119f)
                }
            }
            Pond->wave()
            Citrus->{sound(SurfaceSound.Clasp,1.51f,.173f);tone(ColorVoice.Pluck,698f,206,.079f)}
            Basket->sound(SurfaceSound.Wood,.71f,.21f)
            Aircraft->{sound(SurfaceSound.Swish,1.13f,.142f);tone(ColorVoice.Hum,177f,386,.081f,0,1.64f)}
            Earth->body(1,.852f)
            Moon->{pearl(932f);tone(ColorVoice.Hum,466f,1543,.094f,40)}
            Bottle->{sound(SurfaceSound.Glass,.697f,.109f);tone(ColorVoice.Round,237f,512,.104f)}
            Vane->{sound(SurfaceSound.Ratchet,1.162f,.128f);pearl(782f,.052f)}
            Water->wave(.76f)
            Beacon->{tone(ColorVoice.Chord,233f,1282,.116f);pearl(699f,.052f,57)}
            Planet->body(hand.zone.index)
            Pet->{
                val hz=petKey[variant.coerceIn(0,4)]*pitch
                call(hz,.871f)
                tone(ColorVoice.Hum,hz*.507f,348,.063f)
            }
            Belly->tone(ColorVoice.Round,186f*pitch,269,.162f,0,1.972f)
            Joint->sound(SurfaceSound.Wood,pitch,.15f)
            Clockwork->sound(SurfaceSound.Ratchet,pitch,.16f)
            Paw->{sound(SurfaceSound.Leather,1.577f,.27f);tone(ColorVoice.Round,527f,217,.111f,43,1.118f)}
            Tail->{rustle();tone(ColorVoice.Chirp,478f,222,.089f,41,1.66f)}
            Wing->{sound(SurfaceSound.Swish,1.29f,.14f);sound(SurfaceSound.Cloth,1.17f,.096f,124)}
            Sails->{sound(SurfaceSound.Wood,1.14f,.188f);sound(SurfaceSound.Hinge,.631f,.048f)}
            Falls->wave(.92f)
            Island->{rustle(.212f);call(1044f,.471f)}
            Puffin->{call(739f,.913f);sound(SurfaceSound.Cloth,1.61f,.079f)}
        }
    }
    private fun turn(h:MiniTouch)=when(h.zone.part){
        Earth->h.globe.angle
        Moon->h.moon.angle
        Sails->h.wheel.angle
        Planet->h.dial.angle+h.face.angle
        else->0f
    }

    fun up(h:MiniTouch,tap:Boolean) {
        last=null
        if(!tap)return
        when(h.zone.part){
            Glass->wave(.589f)
            Planet->pearl(key(h.zone.index+3),.064f,17)
            Belly->tone(ColorVoice.Chirp,295f,257,.09f,55,1.712f)
            Basket->{rustle(.119f);tone(ColorVoice.Pluck,466f,237,.07f,65)}
            else->Unit
        }
    }

    fun action(index:Int=0){
        pan=0f
        when(id){
            111->{sound(SurfaceSound.Grass,1.53f,.218f);sound(SurfaceSound.Swish,.887f,.124f,66)}
            112,113->wave(.76f)
            114->body(1,.732f)
            115->{sound(SurfaceSound.Glass,.77f,.13f);wave(.49f)}
            116->body(index)
            117->{sound(SurfaceSound.Clasp,1.26f,.122f);call(508f,.614f)}
            124->sound(SurfaceSound.Ratchet,1f,.15f)
            125->sound(SurfaceSound.Wood,1f,.15f)
            118->{pearl(586f,.079f);pearl(878f,.055f,136)}
        }
    }
    fun arrive(){pearl(697f,.082f);pearl(932f,.079f,143)}
    fun depart(){
        sound(SurfaceSound.Swish,.764f,.104f)
        tone(ColorVoice.Hum,130.8f,1053,.116f,0,1.573f)
        pearl(697f,.078f,73)
    }
    fun flip(){sound(SurfaceSound.Wood,.814f,.178f);sound(SurfaceSound.Clasp,1.771f,.126f,83)}

    // Sample the moving joints once a frame. A still finger initiates
    // one response only. Rotation can continue after the drag ends.
    fun step(h:MiniTouch,dt:Float,basket:Int,toast:Int,bird:Int){
        val zone=h.zone.part
        val point=h.point
        if(id==113 && basket!=previous){
            if(basket>previous && basket in 1..6){
                pan=-.061f
                for(n in (previous+1)..basket){
                    val delay=(n-previous-1)*58
                    sound(SurfaceSound.Wood,.73f+n*.098f,.212f,delay)
                    tone(ColorVoice.Pluck,key(n-1),471,.166f,delay+32)
                }
                if(basket==6){pearl(931f,.082f,138);pearl(1046f,.06f,274)}
            }
            previous=basket
        }
        if(id==111 && roast!=toast){
            if(toast==3 && roast<3)pearl(587f,.069f)
            if(toast==4){pearl(697f,.078f);pearl(932f,.075f,143)}
            roast=toast
        }
        if(id==118 && island!=bird){
            if(bird==1 || bird==3){
                sound(SurfaceSound.Swish,1.56f,.153f)
                sound(SurfaceSound.Cloth,1.647f,.133f,121)
                if(bird==3)sound(SurfaceSound.Swish,1.796f,.103f,266)
            }else if(bird==2)tone(ColorVoice.Pluck,697f,261,.079f)
            else if(bird==0&&island==3)sound(SurfaceSound.Wood,.936f,.159f)
            island=bird
        }
        wait-=dt
        if(h.pressed){
            pan=(point.x/span).coerceIn(-1f,1f)
            last?.let{walk+=it.distance(point)*h.metersPerUnit}
            last=point
            if(extra==0 && h.age>.327f)when(zone){
                Glass->if(point.y<-.87f){
                    if(abs(point.x-.954f)<.563f){
                        pearl(784f);pearl(1046f,.068f,162)
                        extra=1
                    }else if(abs(point.x)<.623f){
                        repeat(3){sound(SurfaceSound.Wood,1.81f,.102f,it*78)}
                        extra=2
                    }
                }
                Falls->{extra=1;repeat(4){pearl(key(2+it)*1.5f,.063f,it*125)}}
                Beacon->{extra=1;pearl(349f,.075f)}
                Pet->{extra=1;tone(ColorVoice.Hum,petKey[species.coerceIn(0,4)]*.43f,962,.083f)}
                else->Unit
            }
        }
        if(zone==Earth || zone==Moon || zone==Sails || zone==Planet){
            val value=turn(h)
            val distance=abs((value-lastTurn+5400f+180f)%360f-180f)
            val interval=if(zone==Sails)36f else 26f
            if(distance>=interval && wait<=0f && h.running){
                wait=if(zone==Sails).094f else .174f
                lastTurn=value
                step=(step+1)%59
                if(zone==Sails)sound(SurfaceSound.Wood,.761f+.22f*(step%2),.128f)
                else tone(ColorVoice.Chord,key(step)*if(zone==Moon)1.5f else 1f,531,.048f)
            }
            return
        }
        if(!h.pressed || !h.moved || walk<.026f || wait>0f)return
        walk=0f
        step=(step+1)%59
        wait=.162f
        val speed=sqrt(h.sweep*h.sweep+h.lift*h.lift+h.push*h.push).coerceIn(0f,1f)
        val v=.734f+.31f*speed+.038f*(step%4)
        when(zone){
            Aircraft->tone(ColorVoice.Hum,137f*v,271,.093f,0,1.15f)
            Coals->{sound(SurfaceSound.Swish,v,.058f+.067f*speed);wait=.223f}
            Skewer->sound(SurfaceSound.Grass,v*1.41f,.138f)
            Glass,Water,Pond,Falls->drop(393f+147f*v+37*(step%5),.043f+.038f*speed)
            Leaves,Island->rustle(.093f+.041f*speed)
            Bottle,Beacon->tone(ColorVoice.Hum,233f*v,548,.058f)
            Vane->sound(SurfaceSound.Ratchet,v,.077f)
            Paw,Pet,Belly->{tone(ColorVoice.Round,petKey[species.coerceIn(0,4)]*.53f*v,252,.073f,0,1.17f);wait=.25f}
            Tail,Wing,Puffin->{sound(SurfaceSound.Swish,v*1.566f,.105f);wait=.23f}
            Citrus,Basket,Moon,Earth,Planet,Sails,Joint,Clockwork->Unit
        }
    }
    companion object {
        private val petKey=floatArrayOf(476f,527f,668f,698f,316f)
        private val scale=floatArrayOf(294f,349f,392f,466f,523f,587f,698f,784f,932f,1046f)
    }
}
