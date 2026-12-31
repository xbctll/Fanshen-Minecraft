package fanshen.mine;

/** 只记真实近战命中。同刻横扫按一刀计，换目标可延续节奏。 */
final class Tempo {
    static final int LIMIT=3, CHAIN=37, FADE=120, STEP_CD=26, INVUL=5;
    long lastHit=-1000, lastThreat=-1000, lastSprint=-1000, lastStep=-1000, spent=-1000;
    int chain, power;
    boolean fresh(long now){return now-lastThreat<=80;}
    boolean evade(long now){return now-lastStep>=0&&now-lastStep<INVUL;}
    boolean step(long now){
        if(now-lastStep<STEP_CD)return false;
        lastStep=now;
        return true;
    }
    void expire(long tick){
        if(tick-lastHit>CHAIN)chain=0;
        if(tick-Math.max(lastHit,lastStep)>FADE)power=0;
    }
    void landed(long tick,boolean counter){
        expire(tick);
        if(tick==lastHit)return;
        lastHit=lastThreat=tick;
        if(spent==tick){chain=0;return;}
        ++chain;
        power=Math.min(LIMIT,power+(counter?2:chain%2==0?1:0));
    }
    boolean canSpend(long tick){
        return power==LIMIT&&tick>lastHit&&tick-lastSprint<=4&&tick-Math.max(lastHit,lastStep)<=FADE;
    }
    void spend(long tick){power=0;chain=0;spent=tick;}
    static int stepInput(int left,int ahead){
        return left>=-1&&left<=1&&ahead>=-1&&ahead<=1&& (left!=0||ahead!=0)?(left+1)*3+ahead+1:-1;
    }
}
