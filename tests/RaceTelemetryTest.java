import org.happysanta.gd.Game.RaceTelemetry;

public final class RaceTelemetryTest {
    private static void check(boolean condition) {
        if (!condition) throw new AssertionError("Telemetry regression");
    }
    public static void main(String[] args) {
        long dt = 50_000_000;
        RaceTelemetry t = new RaceTelemetry();
        t.sample(0,0,0,true,true,false,dt);
        t.sample(1,0,0,true,true,false,dt);
        for (int i=1;i<=8;i++)
            t.sample(1+i,0,Math.IEEEremainder(i*Math.PI/4,2*Math.PI),false,false,false,dt);
        t.sample(10,0,0,true,false,false,dt);
        for (int i=0;i<4;i++) t.sample(11+i,0,0,false,true,true,dt);
        t.sample(15,0,0,true,true,false,dt);
        RaceTelemetry.Snapshot s=t.snapshot();
        check(s.distanceMilli==15000 && s.maxSpeedMilli==20000);
        check(s.jumps==1 && s.flips==1 && s.frontLandings==1 && s.rearLandings==0);
        check(s.airMillis==400 && s.wheelies==1 && s.wheelieMillis==200);
        check(s.longestJumpMilli==9000);
        RaceTelemetry crash=new RaceTelemetry();
        crash.sample(0,0,0,true,true,false,dt);
        crash.sample(1,1,1,false,false,false,dt);
        check(crash.snapshot().jumps==0 && crash.snapshot().flips==0);
        System.out.println("RaceTelemetryTest PASS");
    }
}
