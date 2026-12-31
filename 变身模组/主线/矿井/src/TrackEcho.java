package fanshen.mine;

import java.util.Random;

/** 废轨上的两段回声。只保留本次尝试，收过的实物另由角色存档记账。 */
final class TrackEcho {
    static final int BEAT=14,GAP=4,TIMEOUT=240;
    enum Result { IGNORED,RIGHT,MISS,NEXT,WON }
    private final int run;
    private final Random random;
    private int[] notes;
    private int step;
    private long since,ready,last;
    private boolean won;
    private int repeatKey;
    private long repeatTick;
    private boolean repeating;

    TrackEcho(int run,int seed,long now){
        this.run=run;
        random=new Random(((long)run<<32)^(seed&0xffffffffL));
        compose(3,now);
    }
    static int index(int x,int y,int z){
        return y==30&&z==19&&x>=-14&&x<=-8&&(x&1)==0?(x+14)/2:-1;
    }
    static boolean eligible(int phase,int run,boolean paid){
        return phase>=2&&phase<=6&&run>0&&!paid;
    }
    private void compose(int count,long now){
        notes=new int[count];
        notes[0]=random.nextInt(4);
        for(int i=1;i<count;i++)notes[i]=(notes[i-1]+1+random.nextInt(3))%4;
        replay(now);
    }
    private void replay(long now){
        step=0;since=now;ready=now+notes.length*BEAT;
        last=now;
        repeatKey=-1;repeating=false;
    }
    int run(){return run;}
    int[] pattern(){return notes.clone();}
    int round(){return notes.length-2;}
    int progress(){return step;}
    boolean justStarted(long now){return now==since;}
    long ready(){return ready;}
    boolean stale(int currentRun,long now){
        return currentRun!=run||now<last||now-Math.max(ready,last)>TIMEOUT;
    }
    int cue(long now){
        if(won||now<since||now>=ready)return -1;
        return notes[(int)((now-since)/BEAT)];
    }
    // 服务端只收到点击。演示中同一键已按四刻间隔重发，且进入应答后仍延续该节奏，
    // 才视为长按。单次抢答、换键或松开后再按仍可正常判定。连发不刷新 last。
    private boolean duringDemoOrHeld(int key,long now){
        if(now<ready){
            if(key!=repeatKey||now!=repeatTick){
                repeating=key==repeatKey&&now-repeatTick==GAP;
                repeatKey=key;repeatTick=now;
            }
            return true;
        }
        if(repeating&&key==repeatKey&&(now==repeatTick||now-repeatTick==GAP)){
            repeatTick=now;
            return true;
        }
        return false;
    }
    Result press(int key,long now){
        if(won||key<0||key>=4||stale(run,now))return Result.IGNORED;
        if(step==0&&duringDemoOrHeld(key,now))return Result.IGNORED;
        if(now-last<GAP)return Result.IGNORED;
        // 原版长按会每四刻再发一次。同一段不会有相邻同键，忽略连发也不续时。
        if(step>0&&key==notes[step-1])return Result.IGNORED;
        last=now;
        if(key!=notes[step]){replay(now);return Result.MISS;}
        if(++step<notes.length)return Result.RIGHT;
        if(notes.length==3){compose(4,now);return Result.NEXT;}
        won=true;
        return Result.WON;
    }
}
