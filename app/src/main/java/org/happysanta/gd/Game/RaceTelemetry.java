package org.happysanta.gd.Game;

/**
 * Read-only attempt telemetry, in engine world units and simulation time.
 * Added 2026-12-03. Ground contact is an estimate based on wheel proximity.
 */
public final class RaceTelemetry {
    private static final double TURN = 2 * Math.PI;
    private static final long MIN_TRICK_NS = 150_000_000L;
    private boolean sampled, airborne, wheelie;
    private double x, y, angle, airStartX, airRotation;
    private long airNs, wheelieNs;
    private double distance, maxSpeed, longestJump;
    private long totalAirNs, totalWheelieNs, jumps, wheelies, flips, frontLandings, rearLandings;

    public void sample(double nextX, double nextY, double nextAngle,
                       boolean frontNear, boolean rearNear, boolean frontHigher, long stepNs) {
        if (stepNs <= 0 || Double.isNaN(nextX) || Double.isInfinite(nextX)
                || Double.isNaN(nextY) || Double.isInfinite(nextY)
                || Double.isNaN(nextAngle) || Double.isInfinite(nextAngle)) return;
        if (!sampled) {
            sampled = true;
            x = nextX; y = nextY; angle = nextAngle;
            return;
        }
        double delta = Math.hypot(nextX - x, nextY - y);
        distance += delta;
        maxSpeed = Math.max(maxSpeed, delta * 1_000_000_000.0 / stepNs);
        boolean nowAir = !frontNear && !rearNear;
        if (nowAir) {
            if (!airborne) { airStartX = x; airNs = 0; airRotation = 0; }
            airNs += stepNs;
            totalAirNs += stepNs;
            airRotation += Math.IEEEremainder(nextAngle - angle, TURN);
        } else if (airborne) {
            if (airNs >= MIN_TRICK_NS) {
                jumps++;
                longestJump = Math.max(longestJump, Math.abs(nextX - airStartX));
                flips += (long) Math.floor((Math.abs(airRotation) + 1e-9) / TURN);
                if (frontNear && !rearNear) frontLandings++;
                if (rearNear && !frontNear) rearLandings++;
            }
            airNs = 0;
            airRotation = 0;
        }
        airborne = nowAir;

        boolean nowWheelie = rearNear && !frontNear && frontHigher;
        if (nowWheelie) {
            if (!wheelie) wheelieNs = 0;
            wheelieNs += stepNs;
            totalWheelieNs += stepNs;
        } else if (wheelie && wheelieNs >= MIN_TRICK_NS) {
            wheelies++;
        }
        wheelie = nowWheelie;
        x = nextX; y = nextY; angle = nextAngle;
    }

    /** Crash/abandon/finish closes the sample window without inventing a landing. */
    public Snapshot snapshot() {
        return new Snapshot(Math.round(distance * 1000), Math.round(maxSpeed * 1000),
                Math.round(longestJump * 1000), totalAirNs / 1_000_000,
                totalWheelieNs / 1_000_000, jumps,
                wheelies + (wheelie && wheelieNs >= MIN_TRICK_NS ? 1 : 0),
                flips, frontLandings, rearLandings);
    }
    public static final class Snapshot {
        public final long distanceMilli, maxSpeedMilli, longestJumpMilli, airMillis,
                wheelieMillis, jumps, wheelies, flips, frontLandings, rearLandings;
        public Snapshot(long distanceMilli, long maxSpeedMilli, long longestJumpMilli,
                        long airMillis, long wheelieMillis, long jumps, long wheelies,
                        long flips, long frontLandings, long rearLandings) {
            this.distanceMilli = distanceMilli; this.maxSpeedMilli = maxSpeedMilli;
            this.longestJumpMilli = longestJumpMilli; this.airMillis = airMillis;
            this.wheelieMillis = wheelieMillis; this.jumps = jumps; this.wheelies = wheelies;
            this.flips = flips; this.frontLandings = frontLandings; this.rearLandings = rearLandings;
        }
    }
}
