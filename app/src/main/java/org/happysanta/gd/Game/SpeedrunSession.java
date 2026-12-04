package org.happysanta.gd.Game;

/** A single sequential run. Times are supplied by a monotonic clock. Added 2026-12-03. */
public final class SpeedrunSession {
    public final int group, league, trackCount;
    public final String recordKey;
    public final int simulationMultiplier;
    private final long[] splits,referenceSplits;
    public final Route route;
    public final boolean noCrash;
    public final long referenceBest;
    private int completed, crashes;
    private long elapsed, resumedAt;
    private boolean running, finished, aborted,summaryTaken;
    private boolean stepActive;
    private int pendingTrack=-1;
    private long stepElapsed,stepResumedAt,stepPauseAt;

    public SpeedrunSession(int group, int league, int count, String recordKey) {
        this(Route.single(group,count),league,false,recordKey,0,null);
    }

    public SpeedrunSession(Route route,int league,boolean noCrash,String recordKey,long referenceBest,long[] referenceSplits){
        this(route,league,noCrash,recordKey,referenceBest,referenceSplits,2);
    }
    public SpeedrunSession(Route route,int league,boolean noCrash,String recordKey,long referenceBest,long[] referenceSplits,int multiplier){
        if(multiplier!=1&&multiplier!=2)throw new IllegalArgumentException("Invalid simulation speed");
        simulationMultiplier=multiplier;
        if(route==null||league<0||league>3||recordKey==null)throw new IllegalArgumentException("Invalid speedrun");
        this.route=route;this.group=route.groupAt(0);this.league=league;this.noCrash=noCrash;
        this.trackCount=route.count();this.recordKey=recordKey;this.referenceBest=Math.max(0,referenceBest);
        this.referenceSplits=validSplits(referenceSplits,trackCount,this.referenceBest)?referenceSplits.clone():null;
        splits=new long[trackCount];
    }
    public static boolean validSplits(long[] values,int count,long total){
        if(values==null||values.length!=count||count<1||total<=0)return false;
        long previous=0;
        for(long value:values){if(value<previous||value>total)return false;previous=value;}
        return previous==total;
    }
    public long[] referenceSplits(){return referenceSplits==null?null:referenceSplits.clone();}
    public static final class Route{
        private final int[] groups,tracks;
        public final boolean wholePack;
        private Route(int[] counts,int selected,boolean whole,int unlocked){
            if(counts==null||counts.length<1||counts.length>4||selected<0||selected>=counts.length)
                throw new IllegalArgumentException("Invalid route");
            wholePack=whole;int count=0;
            for(int g=0;g<counts.length;g++){
                if(counts[g]<0||counts[g]>16384)throw new IllegalArgumentException("Invalid track count");
                if(!whole&&g!=selected||counts[g]==0)continue;
                if(g>unlocked)throw new IllegalArgumentException("Locked group");
                count+=counts[g];
            }
            if(count==0)throw new IllegalArgumentException("Empty route");
            groups=new int[count];tracks=new int[count];
            int i=0;
            for(int g=0;g<counts.length;g++)if(whole||g==selected)
                for(int t=0;t<counts[g];t++){groups[i]=g;tracks[i++]=t;}
        }
        public static Route create(int[] counts,int selected,boolean whole,int unlocked){
            return new Route(counts,selected,whole,unlocked);
        }
        public static Route single(int group,int count){
            if(group<0||group>3)throw new IllegalArgumentException("Invalid group");
            int[] counts=new int[group+1];counts[group]=count;
            return create(counts,group,false,group);
        }
        public int count(){return groups.length;}
        public int groupAt(int index){return groups[index];}
        public int trackAt(int index){return tracks[index];}
    }
    public synchronized void resume(long now) {
        if (!running && !finished && !aborted) { resumedAt = now; running = true; }
    }
    public synchronized void pause(long now) {
        if (running) {
            if(stepActive)stepPauseAt=Math.min(stepPauseAt,now);
            elapsed += Math.max(0, now - resumedAt); running = false;
        }
    }
    public synchronized long elapsed(long now) {
        return elapsed + (running ? Math.max(0, now - resumedAt) : 0);
    }
    /** Admit a single game-thread step only while the session is running.
     * Pause may arrive concurrently; the already admitted step can still report its outcome.
     * No physics or I/O is performed under this monitor.
     */
    public synchronized boolean beginPhysicsStep(){
        if(!running||finished||aborted||stepActive||pendingTrack>=0)return false;
        stepActive=true;
        stepElapsed=elapsed;
        stepResumedAt=resumedAt;
        stepPauseAt=Long.MAX_VALUE;
        return true;
    }
    public enum StepOutcome { NONE, CROSSING, TERMINAL_CRASH }
    public synchronized StepOutcome completePhysicsStep(int result,boolean countCrash,long now){
        if(!stepActive)return StepOutcome.NONE;
        stepActive=false;
        if(finished||aborted)return StepOutcome.NONE;
        // A step admitted before pause counts at its crossing, capped at the first pause.
        long at=stepElapsed+Math.max(0,Math.min(now,stepPauseAt)-stepResumedAt);
        if(result==1||result==2){
            recordCrossing(at);
            if(!finished)pendingTrack=completed;
            return StepOutcome.CROSSING;
        }
        if((result==3||result==5)&&countCrash){
            crashes++;
            if(noCrash){
                elapsed=at;running=false;aborted=true;
                return StepOutcome.TERMINAL_CRASH;
            }
        }
        return StepOutcome.NONE;
    }
    /** A runtime crossing blocks further physics until this exact route index is installed. */
    public synchronized int pendingTrackIndex(){return pendingTrack;}
    public synchronized boolean markTrackReady(int index){
        if(finished||aborted||index<1||pendingTrack!=index||completed!=index)return false;
        pendingTrack=-1;
        return true;
    }
    private void recordCrossing(long at){
        splits[completed++]=at;
        if(completed==trackCount){elapsed=at;running=false;finished=true;}
    }
    /** Returns true when the crash ends a no-crash run. */
    public synchronized boolean crash(long now){
        if(finished||aborted||pendingTrack>=0||stepActive)return false;
        crashes++;
        if(noCrash){abort(now);return true;}
        return false;
    }
    public synchronized boolean finishTrack(long now) {
        if (!running || finished || aborted || stepActive || pendingTrack>=0) return false;
        recordCrossing(elapsed(now));
        return true;
    }
    public synchronized void abort(long now) {
        if (!finished) { pause(now); aborted = true; stepActive=false; pendingTrack=-1; }
    }
    /** Exactly one terminal summary; completed sessions cannot later become aborted. */
    public synchronized Summary takeSummary(){
        if(summaryTaken||(!finished&&!aborted))return null;
        summaryTaken=true;return new Summary(finished,completed,crashes,elapsed);
    }
    public static final class Summary{
        public final boolean finished;
        public final int tracks,crashes;
        public final long elapsedMillis;
        private Summary(boolean finished,int tracks,int crashes,long elapsedMillis){
            this.finished=finished;this.tracks=tracks;this.crashes=crashes;this.elapsedMillis=elapsedMillis;
        }
    }
    public synchronized int completed() { return completed; }
    public synchronized int crashes() { return crashes; }
    public synchronized boolean isFinished() { return finished; }
    public synchronized boolean isAborted() { return aborted; }
    /** Bounded presentation snapshot; no full-route copying on the result screen. */
    public static final int SPLITS_PER_PAGE = 12;
    public synchronized int splitPageCount() {
        return Math.max(1, (completed + SPLITS_PER_PAGE - 1) / SPLITS_PER_PAGE);
    }
    public synchronized Long latestSplitDelta() {
        return completed == 0 || referenceSplits == null ? null
            : splits[completed - 1] - referenceSplits[completed - 1];
    }
    public static final class SplitRow {
        public final int index, group, track;
        public final long duration, cumulative;
        public final Long delta;
        private SplitRow(int index, int group, int track, long duration, long cumulative, Long delta) {
            this.index=index; this.group=group; this.track=track;
            this.duration=duration; this.cumulative=cumulative; this.delta=delta;
        }
    }
    public synchronized SplitRow[] splitPage(int page) {
        if (page < 0 || page >= splitPageCount()) throw new IllegalArgumentException("Invalid split page");
        int start=page*SPLITS_PER_PAGE, end=Math.min(completed,start+SPLITS_PER_PAGE);
        SplitRow[] rows=new SplitRow[end-start];
        for(int i=start;i<end;i++) {
            long previous=i==0?0:splits[i-1];
            Long delta=referenceSplits==null?null:splits[i]-referenceSplits[i];
            rows[i-start]=new SplitRow(i,route.groupAt(i),route.trackAt(i),splits[i]-previous,splits[i],delta);
        }
        return rows;
    }
    public synchronized long[] splits() {
        return java.util.Arrays.copyOf(splits, completed);
    }
}
