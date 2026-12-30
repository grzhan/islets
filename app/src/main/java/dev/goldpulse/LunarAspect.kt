package dev.goldpulse

import io.github.cosinekitty.astronomy.Aberration
import io.github.cosinekitty.astronomy.Body
import io.github.cosinekitty.astronomy.KM_PER_AU
import io.github.cosinekitty.astronomy.geoVector
import io.github.cosinekitty.astronomy.Time
import io.github.cosinekitty.astronomy.Vector
import io.github.cosinekitty.astronomy.geoMoon
import io.github.cosinekitty.astronomy.helioVector
import io.github.cosinekitty.astronomy.libration
import io.github.cosinekitty.astronomy.rotationAxis
import kotlin.math.atan2

// Geocentric view with J2000 celestial north up. All rotation angles are
// radians. The projected Sun uses the same axes as the lunar mesh.
internal data class LunarAspect(
    val longitude:Double,val latitude:Double,val roll:Double,
    val sunX:Double,val sunY:Double,val sunZ:Double,
    val distanceKm:Double,val angularSize:Double,
    val eclipseEast:Double,val eclipseUp:Double,val solarParallax:Double
) {
    val fraction get()=((1.0+sunZ)*.5).coerceIn(0.0,1.0)
}

private fun Vector.unit()=this/length()
private infix fun Vector.cross(b:Vector)=Vector(y*b.z-z*b.y,z*b.x-x*b.z,x*b.y-y*b.x,t)

internal fun lunarAspect(t:Time):LunarAspect {
    val lib=libration(t)
    val observer=(-geoMoon(t)).unit()
    val light=(-helioVector(Body.Moon,t)).unit()
    val right=Vector(-observer.y,observer.x,0.0,t).unit()
    val up=observer cross right
    val pole=rotationAxis(Body.Moon,t).north
    // Latitude and position angle use the same pole model. This keeps the
    // pole projection on the rendered sphere consistent with its bearing.
    val angle=atan2(-(pole dot right),pole dot up)
    // Use Astronomy Engine's aberration-corrected Earth-to-Sun vector
    // for the terrestrial shadow cone, just like its eclipse search.
    val sun=if((light dot observer)>.9995)geoVector(Body.Sun,t,Aberration.Corrected) else null
    val ray=sun?.unit()
    return LunarAspect(
        Math.toRadians(lib.elon),Math.asin((pole dot observer).coerceIn(-1.0,1.0)),angle,
        light dot right,light dot up,light dot observer,lib.distanceKm,
        lib.diamDeg/.518,
        if(ray==null)0.0 else ray dot right,if(ray==null)0.0 else ray dot up,
        if(sun==null)0.0 else 1737.4/(sun.length()*KM_PER_AU)
    )
}
