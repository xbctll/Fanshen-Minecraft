package fanshen.mine;

import java.util.UUID;
import net.minecraft.nbt.CompoundTag;

/** 只核对提示快照、潮汐判定与结算条件。没有创建玩家或世界，也不模拟死亡事件的派发。 */
public final class RealmBattleSignalCheck {
    private static int checks;

    private static void check(boolean ok,String why){
        if(!ok)throw new AssertionError(why);
        checks++;
    }

    private static void expect(UUID id,Realms.Cue cue,boolean expected,String why){
        if(cue==null)Realms.cues.remove(id);
        else Realms.cues.put(id,cue);
        check(Realms.crowned(id)==expected,why);
        check(Realms.cues.get(id)==cue,"查询改动了原提示 "+why);
    }

    private static void restore(UUID id,Realms.Cue old){
        if(old==null)Realms.cues.remove(id);
        else Realms.cues.put(id,old);
    }

    private static void lifecycle(){
        UUID a=new UUID(0x5245414c4dL,101),b=new UUID(0x5245414c4dL,102);
        var oldA=Realms.cues.get(a);
        var oldB=Realms.cues.get(b);
        try{
            check(!Realms.crowned(null),"空玩家标识");
            expect(a,null,false,"空记录");
            var visit=new Realms.Cue(0,5,10,-1,0,0,"涡心神庙",3,64,false,false);
            check(!visit.reverse(),"旧构造应默认正向");
            expect(a,visit,false,"到访尚未开战");
            expect(a,new Realms.Cue(0,5,10,-1,0,-1,"无战斗",3,64,false,false),false,"阶段必须为正");
            for(int d=0;d<5;d++){
                for(int s=0;s<5;s++)
                    expect(a,new Realms.Cue(d,s,10,1,10,2,"据点",3,64,true,true),false,"普通据点 "+d+"/"+s);
                expect(a,new Realms.Cue(d,5,10,-1,0,1,"开战",3,64,false,false),true,"王庭空档 "+d);
            }
            expect(a,new Realms.Cue(0,5,10,-1,0,1,"沉钟司祭",3,64,false,false),true,"到访转开战");
            expect(b,visit,false,"甲开战时乙仅到访");
            check(Realms.crowned(a),"乙到访影响甲");
            var danger=new Realms.Cue(0,5,20,0,7,2,"反潮",3,64,true,true,true);
            expect(b,danger,true,"乙进入反潮");
            var counter=new Realms.Cue(0,5,20,Realms.COUNTER,33,2,"破绽 · 立即还击",3,64,false,false);
            check(Realms.COUNTER_TICKS==33&&counter.warningText().equals(counter.title()),"追击被安全提示遮住");
            check(!counter.reverse(),"旧构造不能根据半血推断反转");
            expect(b,counter,true,"追击窗口仍在战斗");
            expect(a,null,false,"甲离开王庭");
            check(Realms.crowned(b)&&Realms.cues.get(b)==counter,"甲离场影响乙");
            expect(b,new Realms.Cue(0,5,20,-1,0,0,"涡心神庙",5,64,false,false),false,"同一时间戳的战后快照");
            expect(b,new Realms.Cue(1,5,40,-1,0,1,"断层王座",3,70,false,false),true,"下次跨界开战");
            expect(b,null,false,"移除战斗提示后不得沿用上场状态");
        }finally{
            restore(a,oldA);
            restore(b,oldB);
        }
        check(Realms.cues.get(a)==oldA&&Realms.cues.get(b)==oldB,"未恢复原有测试记录");
    }

    private static void point(boolean reverse,int phase,double x,double y,double z,boolean hurt,boolean inside){
        String at="反转="+reverse+" 阶段="+phase+" 位置="+x+","+y+","+z;
        boolean risk=Realms.Battle.field(0,x,z,0,reverse);
        boolean court=Realms.Battle.inCourt(x,y,z);
        check(risk==hurt&&court==inside,"伤区或王庭边界 "+at);
        String text=Realms.Battle.prompt(0,reverse);
        String direction=reverse?"退到灯圈外":"进灯圈内";
        check(direction.equals(text),"预警方向 "+at);
        var cue=new Realms.Cue(0,5,30,0,7,phase,text,3,64,risk,court,reverse);
        check(cue.reverse()==reverse,"快照丢失锁定方向 "+at);
        String expected=hurt?direction:inside?"脚下安全":"阵外 · 无破绽";
        check(expected.equals(cue.warningText()),"提示与伤区不符 "+at+" 实际="+cue.warningText());
    }

    private static void tide(){
        // 第二次预警开始时还在半血以上。读条中跌到半血，当前阶段变了，方向不能跟着变。
        boolean normal=Realms.Battle.reverseRound(false,1);
        boolean reversed=Realms.Battle.reverseRound(true,1);
        check(!normal&&reversed&&!Realms.Battle.reverseRound(true,2),"反潮轮次");
        for(int phase:new int[]{1,2}){
            point(normal,phase,3,0,0,false,true);
            point(normal,phase,0,0,6,false,true);
            point(normal,phase,0,0,-8,true,true);
        }
        point(reversed,2,-3,0,0,true,true);
        point(reversed,2,0,0,-6,false,true);
        point(reversed,2,8,0,0,false,true);
        point(reversed,2,24,0,0,false,false);
        point(normal,2,24,0,0,true,false);
        point(normal,2,3,4,0,false,false);
        point(reversed,2,3,4,0,true,false);
    }

    private static void victory(int wins,boolean seal,int expectedWins,boolean shouldTell){
        var tag=new CompoundTag();
        String key=Realms.key(0,"lord");
        if(wins>0)tag.m_128405_(key,wins);
        if(seal)tag.m_128405_(Realms.key(0,"loot"),1);
        boolean first=tag.m_128451_(key)==0;
        boolean owned=Realms.recordLordWin(tag,0);
        String before="胜场="+wins+" 已有印="+seal;
        check(owned==seal&&tag.m_128451_(key)==expectedWins&&Realms.hasSeal(tag,0),"胜场或王印 "+before);
        check(Realms.firstPalace(0,5,first,owned,true)==shouldTell,"首胜对白 "+before);
    }

    private static void story(){
        victory(0,false,1,true);
        victory(0,true,2,false);
        victory(1,false,2,false);
        victory(1,true,2,false);
        var owner=new UUID(7,11);
        var other=new UUID(11,7);
        var mob=new CompoundTag();
        mob.m_128359_(Realms.ENEMY,owner.toString());
        mob.m_128405_(Realms.CROWN,1);
        boolean credited=RealmLegacy.owned(mob,0,owner);
        check(credited&&Realms.firstPalace(0,5,true,false,credited),"本人首次击败沉钟司祭");
        check(!Realms.firstPalace(0,5,true,false,RealmLegacy.owned(mob,0,other)),"旁人误领对白");
        mob.m_128405_(Realms.CROWN,2);
        check(!Realms.firstPalace(0,5,true,false,RealmLegacy.owned(mob,0,owner)),"异界标记误领对白");
        for(int d=0;d<5;d++)for(int site=0;site<6;site++)
            if(d!=0||site!=5)check(!Realms.firstPalace(d,site,true,false,true),"普通据点或其他王庭 "+d+"/"+site);
    }

    public static void main(String[] args){
        lifecycle();
        tide();
        story();
        System.out.println("RealmBattleSignalCheck OK "+checks+" 项，王庭提示、潮汐方向和首胜资格");
    }
    private RealmBattleSignalCheck(){}
}
