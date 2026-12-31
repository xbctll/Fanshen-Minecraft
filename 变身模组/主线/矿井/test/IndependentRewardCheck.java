package fanshen.mine;

import java.util.ArrayList;
import net.minecraft.nbt.CompoundTag;
import static fanshen.mine.JourneyData.*;

/** 用标签副本模拟重新加载，只核对领取资格、经验记账和旧关口，不创建玩家或物品。 */
public final class IndependentRewardCheck {
    private static int checks;
    private static void check(boolean ok,String message){
        if(!ok)throw new AssertionError(message);
        checks++;
    }

    // 用旧存档的实际键名构造输入，避免新实现改错键名时测试跟着一起变。
    private static String old(int n){return "fanshen.roadmap.done."+n;}
    private static String paid(int route){return "fanshen.trails.paid."+route;}
    private static boolean[] read(CompoundTag tag){
        boolean[] done=new boolean[GRAPH.size()];
        for(int i=0;i<done.length;i++)done[i]=tag.m_128471_(CHECKED[i]);
        return done;
    }

    // 路线 65 的旧六格是赤砂探点。旧奖待领与已领分支均不需要查询物品注册表。
    private static void redrift(boolean collected){
        var save=new CompoundTag();
        for(int n=456;n<=461;n++)save.m_128379_(old(n),true);
        if(collected)save.m_128379_(paid(65),true);
        save.m_128379_(paid(64),true);
        check(Trails.first(65)==456&&Trails.taken(65).equals(paid(65)),"旧奖编号变化");
        for(int login=0;login<2;login++){
            var tag=save.m_6426_();
            boolean[] done=read(tag);
            var roads=ChapterRoad.scan(tag,n->done[n]);
            var nodes=new ArrayList<Node>();
            for(int n=456;n<=461;n++){
                var s=GRAPH.get(n);
                check(!done[n]&&tag.m_128471_(old(n)),"旧探点不能代做新行动 "+n);
                int value=progress(n,s.need(),0,0,s.need(),done[n]);
                check(value==0,"无名旧峰值串入新行动 "+n);
                String bonus=Trails.bonus(n,tag);
                if(n<461)check(bonus.isEmpty(),"中间节点不能领取路线补给 "+n);
                nodes.add(new Node(n,Trails.chapter(n),s.col(),s.row(),s.name(),s.icon(),s.tip(),
                    bonus,value,s.need(),s.before(),s.any(),canOpen(n,done,roads),done[n]));
            }
            var row=FolioRoute.read(nodes,0,false);
            check(!row.met()&&row.count()==0&&!row.end(),"旧奖不得换取新章印");
            check(FolioRoute.claimable(nodes.get(5))==!collected&&row.gift()==!collected,"待领与已领混淆");
            var gate=GRAPH.get(Trails.ROUTES.get(65).gate());
            var locked=new Node(Trails.ROUTES.get(65).gate(),4,gate.col(),gate.row(),gate.name(),
                gate.icon(),gate.tip(),"",0,gate.need(),gate.before(),gate.any(),false,false);
            if(!collected)check(new FolioEntry(row,locked).target(461)==461,"新前置未开时仍能进入旧奖页");
            check(tag.equals(save),"浏览旧档不能修改进度");
            save=tag;
        }
        // 模拟已成功交付后的持久化结果，重做换义格不能再给经验或清掉领取位。
        save.m_128379_(paid(65),true);
        for(int n=456;n<=461;n++)check(!record(save,n),"重做旧格重复计奖 "+n);
        var reload=save.m_6426_();
        for(int n=456;n<=461;n++){
            check(reload.m_128471_(old(n))&&reload.m_128471_(CHECKED[n]),"新旧记录未共存 "+n);
            check(!record(reload,n),"重登后重复计奖 "+n);
        }
        check(reload.m_128471_(paid(64))&&reload.m_128471_(paid(65)),"重做覆盖领取位");
        var end=GRAPH.get(461);
        var settled=new Node(461,Trails.chapter(461),end.col(),end.row(),end.name(),end.icon(),end.tip(),
            Trails.bonus(461,reload),end.need(),end.need(),end.before(),end.any(),true,reload.m_128471_(CHECKED[461]));
        check(settled.done()&&!FolioRoute.claimable(settled),"新行动已经完成，不能重领旧奖");
    }

    private static void gates(){
        var save=new CompoundTag();
        for(int n:ChapterRoad.GATES)save.m_128379_(old(n),true);
        save.m_128379_(old(55),true);
        var tag=save.m_6426_();
        boolean[] done=read(tag);
        var roads=ChapterRoad.scan(tag,n->done[n]);
        for(int n=0;n<Trails.BASE;n++)if(ChapterRoad.chapter(n)>=0){
            check(done[n]&&canOpen(n,done,roads),"旧通关被重新锁住 "+n);
            check(!record(tag,n),"重登重复发放关口奖励 "+n);
        }
        check(!roads.proof(2,true)&&tag.equals(save),"旧通关不得推断矿监装配或更改角色记录");
    }

    public static void main(String[] args){
        redrift(false);
        redrift(true);
        gates();
        for(int n:new int[]{17,461}){
            var fresh=new CompoundTag();
            check(record(fresh,n)&&fresh.m_128471_(old(n)),"新档首次结算失败 "+n);
            check(!record(fresh.m_6426_(),n),"新档重登重复结算 "+n);
        }
        System.out.println("IndependentRewardCheck OK "+checks);
    }
    private IndependentRewardCheck(){}
}
