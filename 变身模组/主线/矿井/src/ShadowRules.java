package fanshen.mine;

import java.util.UUID;

/** 万影归刃的时间轴、伤害账本和突进几何，均由服务端驱动。 */
final class ShadowRules {
    static final int RANGE=12, WINDOW=40, FADE=45, GRACE=10, COOLDOWN=320;
    static final float CAP=24, RATIO=.35F;
    private ShadowRules(){}

    static int remaining(long until,long now){
        return until<=now?0:(int)Math.min(COOLDOWN,until-now);
    }

    // 保留约一格半的近战间距。贴身时原地出影，绝不倒退、穿到目标背后或改变朝向。
    static double dash(double horizontal){
        if(!Double.isFinite(horizontal)||horizontal<0||horizontal>RANGE)return -1;
        return Math.max(0,horizontal-1.35);
    }
    static int steps(double x,double z){
        double length=Math.hypot(x,z);
        return !Double.isFinite(length)||length>RANGE?0:Math.max(1,(int)Math.ceil(length*4));
    }
    static boolean inBounds(double minX,double maxX,double minZ,double maxZ,
                            double west,double east,double north,double south){
        return minX>=west&&maxX<=east&&minZ>=north&&maxZ<=south;
    }

    static final class Mark {
        final UUID victim;
        final long start;
        private float bonus;
        private boolean settled;
        Mark(UUID victim,long start){this.victim=victim;this.start=start;}
        boolean accepts(UUID id,long now){
            return !settled&&victim.equals(id)&&now>=start&&now-start<WINDOW;
        }
        void credit(UUID id,long now,float amount,float health){
            if(!accepts(id,now)||!Float.isFinite(amount)||!Float.isFinite(health)||amount<=0||health<=0)return;
            bonus=Math.min(CAP,bonus+Math.min(amount,health)*RATIO);
        }
        float take(long now,int invulnerability){
            if(settled||now-start<WINDOW)return 0;
            if(invulnerability>10&&now-start<WINDOW+GRACE)return 0;
            // 先封账再发伤害，归刃自己触发的事件不能追加或重复结算。
            settled=true;
            return now-start>WINDOW+GRACE?0:bonus;
        }
        boolean finished(long now){return now<start||now-start>WINDOW+GRACE||settled&&now-start>=FADE;}
    }
}
