package org.happysanta.gd.Game;
import org.happysanta.gd.Storage.Replay;

/** Read-only snapshot assembled by replay I/O before publication. Slots: best, last, imported. */
public final class GhostSet {
    public static final int MAX_TOTAL_FRAMES=240000;
    private final Replay[] slots;
    public final GhostProgress reference;
    public final int referenceSlot;
    public GhostSet(Replay[] candidates){
        if(candidates==null||candidates.length!=3)throw new IllegalArgumentException("Three slots required");
        slots=new Replay[3];int remaining=MAX_TOTAL_FRAMES,first=-1;
        for(int i=0;i<3;i++){
            Replay replay=candidates[i];
            if(replay==null||replay.isEmpty()||replay.frames.size()>remaining)continue;
            slots[i]=replay;remaining-=replay.frames.size();if(first<0)first=i;
        }
        referenceSlot=first;reference=first<0?null:new GhostProgress(slots[first]);
    }
    public Replay get(int slot){return slots[slot];}
}
