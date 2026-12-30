package dev.goldpulse

import io.github.cosinekitty.astronomy.Aberration
import io.github.cosinekitty.astronomy.Body
import io.github.cosinekitty.astronomy.EquatorEpoch
import io.github.cosinekitty.astronomy.Observer
import io.github.cosinekitty.astronomy.Time
import io.github.cosinekitty.astronomy.equator

// Same topocentric J2000 frame as the star catalogue. Keep the Moon's
// parallax. Frame conversion to east/up/south is shared with the dome.
internal object SkyEphemeris {
    private val objects=listOf(Body.Sun,Body.Moon,Body.Mercury,Body.Venus,Body.Mars,
        Body.Jupiter,Body.Saturn,Body.Uranus,Body.Neptune)
    private data class Sample(val tick:Long,val lat:Double,val lon:Double)
    private var cached:Sample?=null
    private var points=emptyList<Double>()
    @Synchronized fun coordinates(at:Long,lat:Double,lon:Double):List<Double>{
        val sample=Sample(Math.floorDiv(at,1000L),lat,lon)
        if(cached!=sample){
            val site=Observer(lat,lon,0.0)
            val time=Time.fromMillisecondsSince1970(at)
            points=objects.flatMap { body->
                val eq=equator(body,time,site,EquatorEpoch.J2000,Aberration.Corrected)
                listOf(eq.ra*15,eq.dec)
            }
            cached=sample
        }
        return points
    }
}
