import dev.goldpulse.PoseRig;
public class Angles {
 public static void main(String[] args) {
  PoseRig p = new PoseRig();
  System.out.println(PoseRig.Companion.getJoints());
  System.out.println(PoseRig.Companion.getNames());
  for(int i=0;i<PoseRig.Companion.getNames().size();i++){p.select(i);System.out.println(p.encode());}
 }
}
