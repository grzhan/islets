// Optional numerical check. Use the same debug classpath as LunarSeries.java.
// Independently project of-date equatorial coordinates and compare them with
// J2000 positions sent by the host rotated via the dome's local axes.
import dev.goldpulse.SkyEphemeris;
import io.github.cosinekitty.astronomy.*;
import java.time.Instant;
import static java.lang.Math.*;

public class SkyDirections {
    public static void main(String[] args) {
        Body[] bodies={Body.Sun,Body.Moon,Body.Mercury,Body.Venus,Body.Mars,
            Body.Jupiter,Body.Saturn,Body.Uranus,Body.Neptune};
        long origin=Instant.parse("2026-01-01T00:00:00Z").toEpochMilli();
        double worst=0;
        int checked=0;
        for(double lat:new double[]{-89.98,-35,0,31.21,55,89.98})
        for(double lon:new double[]{-122.42,0,121.47,179.94})
        for(int i=0;i<26;i++){
            long ms=origin+1209600000L*i+7919321L*i;
            var site=new Observer(lat,lon,0.0);
            var list=SkyEphemeris.INSTANCE.coordinates(ms,lat,lon);
            if(list.size()!=18)throw new AssertionError("coordinates");
            var t=Time.Companion.fromMillisecondsSince1970(ms);
            var m=Astronomy.rotationEqjHor(t,site).getRot();
            for(int j=0;j<bodies.length;j++){
                var eq=Astronomy.equator(bodies[j],t,site,EquatorEpoch.OfDate,Aberration.Corrected);
                var h=Astronomy.horizon(t,site,eq.getRa(),eq.getDec(),Refraction.None);
                double a=toRadians(list.get(2*j)),d=toRadians(list.get(2*j+1));
                double x=cos(a)*cos(d),y=sin(a)*cos(d),z=sin(d);
                double east=-(m[0][1]*x+m[1][1]*y+m[2][1]*z);
                double north=m[0][0]*x+m[1][0]*y+m[2][0]*z;
                double up=m[0][2]*x+m[1][2]*y+m[2][2]*z;
                double err=abs(IEEEremainder(toDegrees(atan2(east,north))-h.getAzimuth(),360));
                err=max(err,abs(toDegrees(asin(up))-h.getAltitude()));
                if(!(err<1e-6))throw new AssertionError(bodies[j]+" "+err);
                worst=max(worst,err);checked++;
            }
        }
        System.out.println(checked+" directions, worst disagreement = "+worst+" degrees");
    }
}
