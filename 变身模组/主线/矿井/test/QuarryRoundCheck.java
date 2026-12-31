package fanshen.mine;

/** 核对落锤预警、伤区、原始伤害及矿监死亡到清场之间的凭证。 */
public final class QuarryRoundCheck {
    private static void check(boolean ok,String message){
        if(!ok)throw new AssertionError(message);
    }
    private static void timing(){
        int[] warnings={50,150,250},impacts={82,182,282};
        int w=0,i=0;
        for(int age=0;age<=300;age++){
            if(QuarryRound.warning(age)){
                check(w<warnings.length&&age==warnings[w],"预警时刻异常 "+age);
                w++;
            }
            if(QuarryRound.impact(age)){
                check(i<impacts.length&&age==impacts[i]&&w==i+1,"落锤时刻异常 "+age);
                i++;
            }
        }
        check(w==3&&i==3,"三轮预警与落锤应各有三次");
    }
    private static void boundary(boolean half){
        double x=-2.25,z=51.5;
        int r=half?4:3;
        var slam=QuarryRound.warn(x,z,half);
        check(slam.x()==x&&slam.z()==z,"预警中心应保留小数坐标");
        check(slam.radius()==r&&slam.damage()==(half?9:6),"半血状态与落锤数值不符");
        check(slam.hits(x,z),"圆心应命中");
        for(int sign:new int[]{-1,1}){
            check(slam.hits(x+sign*(r-.01),z)&&slam.hits(x,z+sign*(r-.01)),"圈内应命中");
            check(!slam.hits(x+sign*r,z)&&!slam.hits(x,z+sign*r),"压线应安全");
            check(!slam.hits(x+sign*(r+.01),z)&&!slam.hits(x,z+sign*(r+.01)),"圈外应安全");
        }
        check(slam.hits(x+.6*r,z-.6*r),"斜向圈内应命中");
        check(!slam.hits(x+.75*r,z-.75*r),"斜向圈外应安全");
    }
    private static void locked(){
        var first=QuarryRound.warn(.5,54.5,false);
        var heavy=QuarryRound.warn(.5,54.5,true);
        var next=QuarryRound.warn(-5.5,48.5,true);
        check(!first.hits(4,54.5)&&first.damage()==6,"预警后跨半血，原招退开三格半应安全");
        check(heavy.hits(4,54.5)&&heavy.damage()==9,"半血后新招应扩大至四格");
        check(!first.hits(next.x(),next.z())&&!next.hits(first.x(),first.z()),"新招应独立锁定圆心");
    }
    private static void proof(){
        QuarryRound round=new QuarryRound();
        check(!round.finish(),"没击杀就清场不得领证");
        for(int flags=0;flags<7;flags++){
            check(!round.accepts((flags&1)!=0,(flags&2)!=0,(flags&4)!=0),
                "拒绝非本场矿监、无归属或非存活生存玩家 "+flags);
        }
        check(!round.finish(),"拒绝的击杀不留凭证");
        check(round.accepts(true,true,true),"本场有效击杀");
        check(round.accepts(true,true,true),"检查归属不应提前占用记录");
        check(!round.finish(),"仅检查归属未记录击杀不得领证");

        round.record(false);
        check(!round.accepts(true,true,true),"空装击杀也应锁定第一条记录");
        round.record(true);
        check(!round.finish(),"空装击杀后补装或重复事件不能补领");

        check(round.accepts(true,true,true),"上场结束后允许新击杀");
        round.record(true);
        check(!round.accepts(true,true,true),"重复击杀事件须拒绝");
        round.record(false);
        check(round.finish(),"带部位击杀，清蛛前卸装不丢凭证");
        check(!round.finish(),"同场重复清场不再发证");

        round.record(true);
        round.reset();
        check(!round.finish(),"留蛛撤退或活体移除后不得沿用上次击杀");
        check(round.accepts(true,true,true),"重开允许重新记录");
        round.record(false);
        check(!round.finish(),"重开时空装击杀不得继承上场凭证");

        round.record(true);
        QuarryRound restarted=new QuarryRound();
        check(!restarted.finish(),"重启不恢复未清场的临时凭证");
        check(restarted.accepts(true,true,true),"重启后可重新挑战");
        restarted.record(true);
        check(restarted.finish()&&!restarted.finish(),"重启后完成新战斗只发一次");
    }
    public static void main(String[] args){
        timing();
        boundary(false);
        boundary(true);
        locked();
        proof();
        System.out.println("QuarryRoundCheck OK");
    }
    private QuarryRoundCheck(){}
}
