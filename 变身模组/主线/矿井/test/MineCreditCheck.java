package fanshen.mine;

/** 只检查归属规则和三境记录，不创建玩家或世界。 */
public final class MineCreditCheck {
    private static int checks;
    private static void check(boolean ok,String why){
        if(!ok)throw new AssertionError(why);
        checks++;
    }
    private static void sources(){
        check(Mine.useBurnCredit(false,true),"无来源的持续燃烧应查询原版归属");
        check(!Mine.useBurnCredit(false,false),"摔落、岩浆等环境伤害不能借用旧归属");
        check(!Mine.useBurnCredit(true,true),"已有责任实体时不能把火伤转给上次出手者");
        check(!Mine.useBurnCredit(true,false),"近战、箭矢与战技保留原来的责任实体");
    }
    private static void players(){
        String twilight="twilightforest:twilight_forest";
        for(int flags=0;flags<32;flags++){
            boolean same=(flags&1)!=0,alive=(flags&2)!=0;
            boolean spectator=(flags&4)!=0,creative=(flags&8)!=0,allied=(flags&16)!=0;
            check(Mine.eligible(twilight,same,alive,spectator,creative,allied)==(flags==3),
                "仅同一暮色世界、存活、非旁观非创造、非友方可计功 "+flags);
        }
        for(String world:new String[]{"minecraft:overworld","fanshen_mine:hexi","other:twilight_forest"})
            check(!Mine.eligible(world,true,true,false,false,false),"错误维度 "+world);
    }
    private static void regions(){
        String[] bosses={"hydra","ur_ghast","snow_queen"};
        for(int i=0;i<bosses.length;i++){
            int bit=Combat.region("twilightforest:"+bosses[i]);
            check(bit==(1<<i),"三境首领对应错误 "+bosses[i]);
            for(int old=0;old<8;old++){
                int now=Rescue.learn(old,bit);
                check(now==(old|bit)&&Rescue.learn(now,bit)==now,"重杀改变记录 "+old+"/"+bit);
            }
        }
        for(String other:new String[]{"twilightforest:lich","twilightforest:alpha_yeti","minecraft:ghast"})
            check(Combat.region(other)==0,"非三境首领被计入 "+other);
        for(int mask=0;mask<8;mask++){
            String note=Mine.regions(mask);
            String expected=switch(mask){
                case 3,5,6->"已过两境";
                case 7->"齐备·追击强化";
                default->"任选两境";
            };
            check(note.endsWith(expected)&&!note.contains("已通行"),"三境进度不等于章节结算 "+mask);
        }
    }
    public static void main(String[] args){
        sources();
        players();
        regions();
        System.out.println("MineCreditCheck OK "+checks);
    }
    private MineCreditCheck(){}
}
