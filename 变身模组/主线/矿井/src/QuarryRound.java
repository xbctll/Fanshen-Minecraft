package fanshen.mine;

/** 仅保留当前采场的击杀快照，清场前不写角色进度。 */
final class QuarryRound {
    private boolean recorded,eligible;

    record Slam(double x,double z,int radius,int damage){
        boolean hits(double px,double pz){
            return Math.hypot(px-x,pz-z)<radius;
        }
    }
    static boolean warning(int age){return age%100==50;}
    static boolean impact(int age){return age%100==82;}
    static Slam warn(double x,double z,boolean half){
        return new Slam(x,z,half?4:3,half?9:6);
    }

    boolean accepts(boolean currentBoss,boolean owner,boolean liveSurvival){
        return !recorded&&currentBoss&&owner&&liveSurvival;
    }
    void record(boolean equipped){
        if(recorded)return;
        recorded=true;
        eligible=equipped;
    }
    boolean finish(){
        boolean result=recorded&&eligible;
        reset();
        return result;
    }
    void reset(){recorded=false;eligible=false;}
}
