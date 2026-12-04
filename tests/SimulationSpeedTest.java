import org.happysanta.gd.Game.ArcadeRules;
import org.happysanta.gd.Game.SpeedrunSession;
import org.happysanta.gd.Storage.ReplayIdentity;
public final class SimulationSpeedTest{
 static void yes(boolean v){if(!v)throw new AssertionError();}
 public static void main(String[] args){
  yes(ArcadeRules.multiplier(null,1)==1&&ArcadeRules.multiplier(null,2)==2);
  for(int i=0;i<8;i++)yes(ArcadeRules.multiplier(ArcadeRules.fromChoice(i),1)==i%4+1);
  byte[] g=new byte[32];ReplayIdentity legacy=new ReplayIdentity(1,0,0,0,g);
  ReplayIdentity classic=new ReplayIdentity(1,0,0,0,g,ReplayIdentity.rulesForMultiplier(1));
  yes(legacy.rules==1&&classic.rules!=legacy.rules&&!classic.matches(legacy)&&!classic.sameGeometryAndLeague(legacy));
  yes(!legacy.fileStem().equals(classic.fileStem()));
  SpeedrunSession s=new SpeedrunSession(SpeedrunSession.Route.single(0,1),0,false,"test_1x",0,null,1);
  yes(s.simulationMultiplier==1);
  System.out.println("SimulationSpeedTest PASS");
 }
}
