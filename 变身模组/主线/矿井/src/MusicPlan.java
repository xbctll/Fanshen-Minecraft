package fanshen.mine;

import java.util.Arrays;

/** 单人音乐的时间轴。只处理游戏刻，不读取世界，也不依赖客户端声音类。 */
final class MusicPlan {
    enum Track {
        SILENCE("",0,0,0),
        WILDS("wilds",.52f,160,4600),
        HUNT("hunt",.46f,20,0),
        TWILIGHT("twilight",.46f,50,2400),
        LANTERN("lantern",.43f,50,2000),
        PALACE("palace",.55f,4,0),
        THRONE("throne",.58f,4,0);

        final String id;
        final float gain;
        final int lead,rest;
        Track(String id,float gain,int lead,int rest){
            this.id=id;this.gain=gain;this.lead=lead;this.rest=rest;
        }
        boolean loop(){return this!=SILENCE&&rest==0;}
    }

    enum Zone {
        LAND, MINE, FOREST, REALM, SUMMIT;
        Track select(boolean crowned,boolean duel){
            return switch(this){
                case MINE -> Track.HUNT;
                case FOREST -> Track.TWILIGHT;
                case REALM -> crowned?Track.PALACE:Track.LANTERN;
                case SUMMIT -> duel?Track.THRONE:Track.SILENCE;
                case LAND -> Track.WILDS;
            };
        }
    }

    enum Action {KEEP,START,STOP}
    static final int RETRY=600, FADE=16;
    private final long[] next=new long[Track.values().length];
    private Track wanted=Track.SILENCE, current=Track.SILENCE;
    private long now,ready,started;
    private int level;
    private boolean crossing;

    static boolean audible(float master,float music){return master>0&&music>0;}
    Track current(){return current;}
    float volume(){return current.gain*level/FADE;}

    void reset(){
        now=0;Arrays.fill(next,0);
        wanted=Track.SILENCE;stop();
    }
    void move(){
        // 即使换到同曲的另一个世界，也重新确认入场条件。保留每首曲子的休息期。
        wanted=Track.SILENCE;crossing=current!=Track.SILENCE;
    }
    private Action stop(){
        current=Track.SILENCE;level=0;crossing=false;
        return Action.STOP;
    }
    private void defer(int ticks){
        int i=current.ordinal();
        next[i]=Math.max(next[i],now+ticks);
    }
    boolean yieldToVanilla(){
        // 只在刚要起播、还没创建声音通道时调用。探索曲休息期结束后，等原曲播完再接。
        if(current==Track.SILENCE||current.loop()||next[current.ordinal()]==0||now!=started)return false;
        defer(RETRY);stop();return true;
    }
    Action tick(Track cue,boolean audible,boolean paused,boolean active){
        if(!audible){
            wanted=Track.SILENCE;
            return current==Track.SILENCE?Action.KEEP:stop();
        }
        // 游戏暂停时声音通道由原版挂起。冻结计时，避免每次看任务书都从头播放。
        if(paused)return Action.KEEP;
        now++;
        if(cue!=wanted){
            wanted=cue;
            ready=now+cue.lead;
        }
        if(current!=Track.SILENCE){
            boolean leaving=crossing||wanted!=current;
            if(!active){
                if(!leaving)defer(current.loop()||now-started<100?RETRY:current.rest);
                return stop();
            }
            if(leaving){
                if(--level==0){
                    // 战斗结束后让场地安静片刻，不接着从头播放刚打断的探索曲。
                    if(!current.loop())defer(320);
                    return stop();
                }
            }else if(level<FADE)level++;
            return Action.KEEP;
        }
        if(cue==Track.SILENCE||now<ready||now<next[cue.ordinal()])return Action.KEEP;
        current=cue;started=now;level=1;
        return Action.START;
    }
}
