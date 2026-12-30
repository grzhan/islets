// Optional generator. After :app:assembleDebug, put the debug Kotlin output
// and kotlin-stdlib.jar on the classpath. From JDK 17 or newer:
// java -cp CLASSPATH tools/LunarSeries.java 2026-01-01T00:00:00Z 8760 hourly.jsonl
// java -cp CLASSPATH tools/LunarSeries.java --eclipse tools/showcase/eclipse.json
import dev.goldpulse.LunarAspect;
import dev.goldpulse.LunarAspectKt;
import dev.goldpulse.LunarPass;
import io.github.cosinekitty.astronomy.Time;
import java.io.BufferedWriter;
import java.io.FileWriter;
import java.time.Instant;
import java.util.Locale;

public class LunarSeries {
    static String sample(long ms) {
        Time t=Time.Companion.fromMillisecondsSince1970(ms);
        LunarAspect m=LunarAspectKt.lunarAspect(t);
        return String.format(Locale.ROOT,
            "[%.10f,%.10f,%.10f,%.10f,%.10f,%.10f,%.3f,%.9f,%.11f,%.11f,%.14f]",
            m.getLongitude(),m.getLatitude(),m.getRoll(),
            m.getSunX(),m.getSunY(),m.getSunZ(),m.getDistanceKm(),m.getAngularSize(),
            m.getEclipseEast(),m.getEclipseUp(),m.getSolarParallax());
    }

    public static void main(String[] args) throws Exception {
        boolean eclipse=args[0].equals("--eclipse");
        try (BufferedWriter out=new BufferedWriter(new FileWriter(args[args.length-1]))) {
            if(eclipse) {
                long anchor=Instant.parse("2026-06-01T00:00:00Z").toEpochMilli();
                LunarPass pass=LunarPass.Companion.find(anchor,false,true);
                out.write("{\"peak\":"+pass.getPeak()+",\"minutes\":"+pass.getMinutes()+
                    ",\"partial\":"+pass.getPartial()+",\"total\":"+pass.getTotal()+
                    ",\"frames\":[\n");
                for(int i=-256;i<=256;i+=8) {
                    out.write(sample(pass.instant(i)));
                    out.write(i==256?"\n]}\n":",\n");
                }
            }else{
                long start=Instant.parse(args[0]).toEpochMilli();
                int count=Integer.parseInt(args[1]);
                for(int i=0;i<count;i++) {
                    out.write(sample(start+3600000L*i));
                    out.write('\n');
                }
            }
        }
    }
}
