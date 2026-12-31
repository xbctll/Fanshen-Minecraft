package fanshen.mine;

import java.util.UUID;
import net.minecraft.nbt.CompoundTag;

/** 用本地标签核对吹哨选信和提示。实际追兵与实物交付另由游戏复验。 */
public final class RelayWhistleCheck {
    private static final String READ="fanshen.relay.read",DONE="fanshen.roadmap.done.";
    private static final int[] GATES={0,5,16,22,25,35,47,59};
    private static int checks;

    private static void check(boolean ok,String reason){
        if(!ok)throw new AssertionError(reason);
        checks++;
    }
    private static CompoundTag available(int mask){
        var t=new CompoundTag();
        for(int i=0;i<GATES.length;i++)if((mask&1<<i)!=0)t.m_128379_(DONE+GATES[i],true);
        return t;
    }
    private static void firstRoad(){
        // 普通角色已取回前三封，第四封还没有开放。提示不能代为记信、发奖或消耗冷却。
        var t=available(7);
        t.m_128405_(READ,7);
        t.m_128356_("fanshen.relay.wait",1200L);
        var before=t.m_6426_();
        check(Relay.whistlePage(t,false)==Relay.NO_NEW,"前三封已读，普通吹哨不能擅自重战");
        check(Relay.whistlePage(t,true)==2,"潜行可重战第三封");
        check(t.equals(before),"选信改动了角色记录");
        t.m_128379_(DONE+25,true);
        check(Relay.whistlePage(t,false)==4,"先去下界时能跳到第五封");
        t.m_128379_(DONE+22,true);
        check(Relay.whistlePage(t,false)==3&&Relay.whistlePage(t,true)==3,"巫塔开放后未读的第四封优先");
        check(Relay.whistlePage(available(0),true)==Relay.LOCKED,"无一开放时不能重战");
    }
    private static void allOrders(){
        check(Dispatch.PAGES.size()==GATES.length,"请核对驿路入口");
        for(int open=0;open<256;open++){
            var t=available(open);
            for(int read=0;read<256;read++){
                t.m_128405_(READ,read);
                int unread=open&~read;
                int first=unread==0?-1:Integer.numberOfTrailingZeros(unread);
                int normal=unread!=0?first:open==0?Relay.LOCKED:Relay.NO_NEW;
                int sneak=unread!=0?first:open==0?Relay.LOCKED:31-Integer.numberOfLeadingZeros(open);
                if(Relay.whistlePage(t,false)!=normal||Relay.whistlePage(t,true)!=sneak)
                    throw new AssertionError("吹哨选信异常，开放 "+open+"，已读 "+read);
                checks++;
            }
        }
    }
    private static void messages(){
        check(Relay.CAUGHT_UP.contains("暂无新信")&&Relay.CAUGHT_UP.contains("潜行")&&
            Relay.CAUGHT_UP.contains("重战"),"无新信时须说明主动重战入口");
        for(int i=0;i<GATES.length;i++){
            var page=Dispatch.PAGES.get(i);
            check(Relay.encounter(i,0).equals(page.title()),"首战标题变化 "+i);
            check(Relay.encounter(i,1<<i).equals("重战 · "+page.title()),"重战冒充新信 "+i);
            check(!Relay.CAUGHT_UP.contains(page.title())&&!Relay.CAUGHT_UP.contains(page.first())&&
                !Relay.CAUGHT_UP.contains(page.second()),"提示提前透露信件 "+i);
        }
        var a=new UUID(48,1);
        var b=new UUID(48,2);
        check(Relay.allowReminder(a,100,Relay.CAUGHT_UP),"首次提示");
        for(long tick=104;tick<=220;tick+=4)
            check(!Relay.allowReminder(a,tick,Relay.CAUGHT_UP),"持续按住重复提示");
        check(Relay.allowReminder(b,220,Relay.CAUGHT_UP),"两个角色的提示互不影响");
        check(Relay.allowReminder(a,260,Relay.CAUGHT_UP),"松开两秒后可以再提示");
        check(Relay.allowReminder(a,261,"上一队的脚步声还没散。"),"不能吞掉不同原因的提示");
        check(Relay.allowReminder(a,1,"上一队的脚步声还没散。"),"时钟回退后应能提示");
        // 玩家可以在驿路主动选旧信。不能因已有新信或提示限频而丢掉这次请求。
        Relay.request(a,1);
        Relay.request(a,4);
        check(Integer.valueOf(1).equals(Relay.ask.remove(a)),"主动选信被覆盖");
    }
    public static void main(String[] args){
        firstRoad();
        allOrders();
        messages();
        System.out.println("RelayWhistleCheck OK "+checks+" 项，来信顺序、主动重战与重复提示");
    }
    private RelayWhistleCheck(){}
}
