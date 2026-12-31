package fanshen.mine;

import java.util.List;
import java.util.UUID;
import net.minecraft.nbt.CompoundTag;
import static fanshen.mine.HalfSpan.*;

/** 只用内存角色标签和制图台菜单。重读用标签副本，未启动游戏或给真实角色物品。 */
public final class HalfSpanCheck {
    private static int checks;
    private static void check(boolean ok,String why){
        if(!ok)throw new AssertionError(why);
        checks++;
    }
    private static final String PORT_KEY="fanshen.chronicle.v1.record";
    private static final Delve.Menu BOX=new Delve.Menu(Delve.Page.TROPHY,19,null,6,"护符","",List.of("甲","乙"));
    private static CompoundTag room(int stage){
        var t=new CompoundTag();
        t.m_128405_("hexi.run",8);
        t.m_128405_("hexi.clear",3);
        t.m_128405_("hexi.phase",6);
        t.m_128405_("hexi.shelf",1);
        t.m_128405_("fanshen.mine.stage.v1",stage);
        return t;
    }
    private static void counterexamples(){
        var t=room(7);
        var before=t.m_6426_();
        check(offer(t,null)==null,"没有点开护符匣");
        for(var type:Delve.Page.values()){
            if(type==Delve.Page.TROPHY)continue;
            check(offer(t,new Delve.Menu(type,1,null,6,"","",List.of("甲")))==null,"其他菜单 "+type);
        }
        var o=offer(t,BOX);
        check(o!=null&&!confirm(t,o)&&before.equals(t),"开匣、取消、背包满不得记账");
        t.m_128405_("hexi.phase",7);
        var old=t.m_6426_();
        check(offer(t,BOX)==null&&!confirm(t,null)&&departure(t,true,true).isEmpty()&&t.equals(old),
            "旧档进场已有护符、胜场及阶段七，不补播");
        for(String key:List.of("hexi.run","hexi.clear","hexi.shelf","hexi.phase")){
            var bad=t.m_6426_();
            bad.m_128405_(key,key.equals("hexi.shelf")?256:9);
            var saved=bad.m_6426_();
            check(!confirm(bad,o)&&bad.equals(saved),"不能用另一趟或无效护符核销 "+key);
        }
    }
    private static void pending(boolean duplicate){
        var id=new UUID(19,duplicate?1:2);
        var t=room(5);
        Delve.publish(id,BOX);
        try{
            var o=offer(t,Delve.active.get(id));
            check(o!=null&&Delve.take(id,new Delve.Pick(18,0))==null,"旧按钮不能领新匣");
            check(Delve.active.containsKey(id)&&!confirm(t,o),"未点选时不应入账");
            check(Delve.take(id,new Delve.Pick(19,0))==BOX,"有效选择");
            if(!duplicate)t.m_128405_("hexi.shelf",3);
            t.m_128405_("hexi.phase",7);
            var expected=t.m_6426_();expected.m_128405_(PENDING,8);
            check(confirm(t,o)&&!confirm(t,o)&&t.equals(expected),"新护符和重复护符都只记一次");
            for(boolean restarted:new boolean[]{false,true}){
                var loaded=t.m_6426_();
                if(restarted){
                    loaded.m_128405_("hexi.run",9);
                    loaded.m_128405_("hexi.phase",1);
                }
                var saved=loaded.m_6426_();
                check(departure(loaded,false,true).isEmpty()&&departure(loaded,true,false).isEmpty()
                    &&saved.equals(loaded),"别的门、死亡不应播报或吞掉已确认的剧情");
                var line=departure(loaded,true,true);
                check(line.contains("吊笼")&&!loaded.m_128441_(PENDING),"大厅重登或再开一趟后回地面 "+restarted);
                check(departure(loaded.m_6426_(),true,true).isEmpty(),"回地面重读不重播");
            }
        }finally{
            Delve.active.remove(id);Delve.view.remove(id);Delve.requests.remove(id);
        }
    }
    private static void tide(){
        for(int seen:new int[]{0,32,64,96,97,97|256})for(int past=0;past<4;past++){
            var t=room(0);
            t.m_128405_(PORT_KEY,seen);
            t.m_128405_("fanshen.trails.d1lord",7);
            if((past&1)!=0)t.m_128405_("fanshen.trails.d0lord",2);
            if((past&2)!=0)t.m_128405_("fanshen.trails.d0loot",1);
            var saved=t.m_6426_();
            boolean ready=(seen&1)!=0&&past!=0;
            check(answered(t)==ready&&recall(t).isEmpty()!=ready&&t.equals(saved),"重读只看苔潮灯塔与本界旧凭据");
        }
    }
    private static void order(String order,int stage){
        var t=room(stage);
        int exits=0,replies=0;
        for(char event:order.toCharArray()){
            if(event=='井'){
                var opened=offer(t,BOX);
                t.m_128405_("hexi.phase",7);
                check(confirm(t,opened),"真实领护符");
                String line=departure(t,true,true);
                check(!line.isEmpty(),"离井漏播");
                if(replies>0)check(line.contains("自己的名字"),"先得回应再离井");
                else check(line.contains("老六")== (stage==7||stage==8),"未听过应声不能引用老六");
                exits++;
            }else{
                if(event=='灯')t.m_128405_(PORT_KEY,97);
                else Realms.recordLordWin(t,0);
                String line=reply(t);
                if(!line.isEmpty()){
                    check(line.contains("上岸")&&line.equals(recall(t)),"回应应可重读");
                    replies++;
                }
            }
            t=t.m_6426_();
        }
        check(exits==1&&replies==1&&t.m_128451_(STORY)==(OUT|ANSWER),"跨事件互不挤占 "+order);
        Realms.recordLordWin(t,0);
        var saved=t.m_6426_();
        check(reply(t).isEmpty()&&!recall(t).isBlank()&&t.equals(saved),"再战或翻阅不能重复发放");
    }
    public static void main(String[] args){
        counterexamples();pending(true);pending(false);tide();
        for(int stage=0;stage<=9;stage++)for(String order:List.of("井灯王","井王灯","灯井王","灯王井","王井灯","王灯井"))
            order(order,stage);
        System.out.println("HalfSpanCheck OK "+checks+" 项，出井待发、两桅、旧档、乱序与重读");
    }
    private HalfSpanCheck(){}
}
