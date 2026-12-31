package fanshen.mine;

import java.util.*;
import net.minecraft.nbt.CompoundTag;
import fanshen.mine.JourneyData.Node;

/** 用实际路线表和临时数据核对显示与记胜，绝不修改玩家存档。 */
public final class CourtStateCheck {
    private static int checks;
    private static void check(boolean ok,String reason){
        if(!ok)throw new AssertionError(reason);
        checks++;
    }
    private static Node node(int index,int have,boolean done,String reward){
        return new Node(index,Trails.chapter(index),0,0,"","","",reward,have,1,new int[0],false,done,done);
    }
    private static void court(int d){
        int route=63+16*d, end=Trails.first(route)+5;
        String after=RouteStory.after(route);
        check(Trails.stronghold(route)&&Trails.step(end).key().equals("d"+d+"lord"),"王庭对应 "+route);
        check(!after.isBlank()&&JourneyData.checked(end).equals(JourneyData.P+"done."+end),"保留旧王庭 "+route);
        for(int pattern=0;pattern<32;pattern++){
            int sites=Integer.bitCount(pattern);
            String count="任选三座据点 "+Math.min(3,sites)+"/3";
            // 据点全收、末项已有进度、旧奖可领或已领，都不能代替本次末项完成。
            for(String reward:List.of("经验 +18","旧功保留 · 旧奖待领","旧功保留 · 已领")){
                Node locked=node(end,1,false,reward);
                check(CourtState.status(route,sites,locked.done(),FolioRoute.claimable(locked)).equals(count),"提前揭晓 "+route);
            }
            // 已完成的旧档可能缺少据点记录，不能让计数盖住待领或结语。
            for(boolean paid:new boolean[]{false,true}){
                var t=new CompoundTag();
                t.m_128379_(JourneyData.checked(end),true);
                if(paid)t.m_128379_(Trails.taken(route),true);
                String reward=paid?Trails.bonus(end,t):" · 补给";
                Node won=node(end,1,t.m_128471_(JourneyData.checked(end)),reward);
                String status=CourtState.status(route,sites,won.done(),FolioRoute.claimable(won));
                check(status.equals(paid?after:"路线补给待领"),"领奖状态 "+route+"/"+pattern);
            }
        }
    }
    private static void wins(int d){
        String lord=Realms.key(d,"lord"),seal=Realms.key(d,"loot");
        for(boolean owned:new boolean[]{false,true})for(int old:new int[]{-1,0,1,4,99999,100000}){
            var t=new CompoundTag();
            if(owned)t.m_128405_(seal,1);
            if(old>=0)t.m_128405_(lord,old);
            t.m_128405_(Realms.key((d+1)%5,"lord"),7);
            t.m_128379_(Trails.taken(63+16*d),true);
            var expected=t.m_6426_();
            int again=Realms.metric(null,t,"d"+d+"again",Map.of());
            check(again==(old>=2?1:0)&&expected.equals(t),"无实战提前记胜 "+d);
            int n=old<=0?(owned?2:1):Math.min(100000,old+1);
            expected.m_128405_(lord,n);
            if(!owned)expected.m_128405_(seal,1);
            check(Realms.recordLordWin(t,d)==owned,"首胜与重胜 "+d);
            check(expected.equals(t),"胜场、王印或其他记录异常 "+d+"/"+old);
            check(Realms.metric(null,t,"d"+d+"again",Map.of())==(n>=2?1:0),"重胜判定 "+d);
            check(Realms.recordLordWin(t,d)&&t.m_128451_(lord)==Math.min(100000,n+1)&&t.m_128451_(seal)==1,"再胜不增印");
        }
    }
    private static void twilight(){
        var nodes=new ArrayList<Node>(Collections.nCopies(388,node(0,0,false,"")));
        String[] names={"","火沼","暗塔","火沼、暗塔","冰宫","冰宫、火沼","冰宫、暗塔","冰宫、火沼、暗塔"};
        for(int mask=0;mask<8;mask++){
            int bit=1;
            for(int index:new int[]{375,387,364}){
                nodes.set(index,node(index,(mask&bit)==0?0:1,false,""));
                bit<<=1;
            }
            check(CourtState.realmMask(nodes)==mask,"三境对应 "+mask);
            String text=CourtState.realms(mask);
            check(text.contains("任选两境")&&(mask==0?!text.contains("已通过"):text.contains("已通过"+names[mask]+"。")),"三境提示 "+mask);
        }
    }
    public static void main(String[] args){
        for(int d=0;d<5;d++){court(d);wins(d);}
        twilight();
        System.out.println("CourtStateCheck OK "+checks+" 项，王庭结语、旧档重胜与三境进度");
    }
    private CourtStateCheck(){}
}
