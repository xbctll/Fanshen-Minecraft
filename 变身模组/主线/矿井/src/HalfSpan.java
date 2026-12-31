package fanshen.mine;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.level.Level;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;
import net.minecraftforge.event.server.ServerStoppedEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/** 留半尺。河西和苔潮可以各自先到。只记录已经说过的两句话，不参与通行和奖励。 */
@Mod.EventBusSubscriber(modid="fanshen_mine")
public final class HalfSpan {
    static final String STORY="fanshen.story.half_span.v1";
    static final String PENDING="fanshen.story.half_span.pending.v1";
    static final int OUT=1,ANSWER=2;
    private static final String REPLY="我松出半尺绳。雾里有人喊我。「拉绳的那个，你上岸了没？」";

    // 开匣仅是意向，不能写进角色。成功入包后才记一条能跨趟、跨重登的待发记录。
    record Offer(int run,int clears){}
    private static final Map<UUID,Offer> offers=new HashMap<>();

    static Offer offer(CompoundTag t,Delve.Menu menu){
        if(menu==null||menu.kind()!=Delve.Page.TROPHY||menu.phase()!=6||
                t.m_128451_(Delve.PHASE)!=6||t.m_128451_(PENDING)>0||(t.m_128451_(STORY)&OUT)!=0)return null;
        int run=t.m_128451_(Delve.RUN),clears=t.m_128451_(Delve.CLEAR);
        return run>0&&clears>0?new Offer(run,clears):null;
    }

    static boolean answered(CompoundTag t){
        // 旧档可能只留胜场或只留王印。两根桅杆的记录不能代替灯塔见闻。
        return (t.m_128451_(RealmChronicle.RECORD)&RealmChronicle.PORT)!=0&&
            (t.m_128451_(Realms.key(0,"lord"))>0||Realms.hasSeal(t,0));
    }
    static boolean confirm(CompoundTag t,Offer opened){
        // Delve 只有在实物入包后才从 6 进到 7。重复护符也会入包，不能要求收藏数增加。
        if(opened==null||t.m_128451_(Delve.PHASE)!=7||t.m_128451_(PENDING)>0||
                (t.m_128451_(STORY)&OUT)!=0||(t.m_128451_(Delve.SHELF)&255)==0||
                opened.run()!=t.m_128451_(Delve.RUN)||opened.clears()!=t.m_128451_(Delve.CLEAR))return false;
        t.m_128405_(PENDING,opened.run());
        return true;
    }
    static String departure(CompoundTag t,boolean surface,boolean alive){
        int flags=t.m_128451_(STORY);
        if(!surface||!alive||t.m_128451_(PENDING)<=0||(flags&OUT)!=0)return "";
        t.m_128473_(PENDING);
        t.m_128405_(STORY,flags|OUT);
        if(answered(t))return "出井单末尾空着一行。我把自己的名字也写了上去。";
        return switch(t.m_128451_(Mine.STAGE)){
            case 7,8 -> "老六把绳子往下送了半尺。「绷这么紧，我在底下怎么回你？」";
            case 5,6 -> "吊笼稳了。我把绳子放松半尺，等着底下那声「到」。";
            default -> "井口的木牌上有一行小字。「绳留半尺，等底下回话。」";
        };
    }
    static String reply(CompoundTag t){
        int flags=t.m_128451_(STORY);
        if((flags&ANSWER)!=0||!answered(t))return "";
        t.m_128405_(STORY,flags|ANSWER);
        return REPLY;
    }
    static String recall(CompoundTag t){return answered(t)?REPLY:"";}
    static String recall(ServerPlayer p){return recall(JourneyData.data(p));}
    private static void show(ServerPlayer p,CompoundTag t,String text){
        if(text.isEmpty())return;
        JourneyData.save(p,t);
        p.m_5661_(Component.m_237113_("§6留半尺  §r"+text),false);
    }
    private static void meet(ServerPlayer p){
        CompoundTag t=JourneyData.data(p);
        show(p,t,reply(t));
    }
    // 只由见闻首次结算、苔潮王庭首次胜利在各自保存后调用。读档与重读不走这里。
    static void port(ServerPlayer p){meet(p);}
    static void palace(ServerPlayer p){meet(p);}

    // Delve.touch 在最高优先级打开菜单并取消原版交互。这里仅旁听该菜单，不截获点击。
    @SubscribeEvent(priority=EventPriority.LOWEST,receiveCanceled=true)
    public static void chest(PlayerInteractEvent.RightClickBlock e){
        if(e.getHand()!=InteractionHand.MAIN_HAND||!(e.getEntity() instanceof ServerPlayer p)||
                !Shaft.inside(p.m_9236_())||!Shaft.REWARD[2].equals(e.getPos()))return;
        UUID id=p.m_20148_();
        var menu=Delve.active.get(id);
        if(menu==null||!e.getPos().equals(menu.pos()))return;
        var opened=offer(JourneyData.data(p),menu);
        if(opened!=null)offers.put(id,opened);
    }
    // Delve.take 接受选择后才移除活动菜单。等玩家看完，不在打开菜单那一刻丢掉记录。
    static void afterPick(ServerPlayer p){
        if(offers.isEmpty())return;
        UUID id=p.m_20148_();
        if(!offers.containsKey(id)||Delve.active.containsKey(id))return;
        settle(p);
    }
    private static void settle(ServerPlayer p){
        var opened=offers.remove(p.m_20148_());
        if(opened==null)return;
        CompoundTag t=JourneyData.data(p);
        if(confirm(t,opened))JourneyData.save(p,t);
    }
    @SubscribeEvent public static void travel(PlayerEvent.PlayerChangedDimensionEvent e){
        if(!(e.getEntity() instanceof ServerPlayer p)||e.getFrom().equals(e.getTo()))return;
        if(!Shaft.KEY.equals(e.getFrom())){offers.remove(p.m_20148_());return;}
        // 地点簿可能在本刻发奖后、最低优先级的监听前就完成了传送。
        settle(p);
        if(!Level.f_46428_.equals(e.getTo()))return;
        CompoundTag t=JourneyData.data(p);
        show(p,t,departure(t,true,p.m_6084_()&&!p.m_5833_()));
    }
    @SubscribeEvent(priority=EventPriority.LOWEST)
    public static void death(LivingDeathEvent e){
        if(e.getEntity() instanceof ServerPlayer p)offers.remove(p.m_20148_());
    }
    @SubscribeEvent public static void logout(PlayerEvent.PlayerLoggedOutEvent e){
        if(e.getEntity() instanceof ServerPlayer p)offers.remove(p.m_20148_());
    }
    @SubscribeEvent public static void stop(ServerStoppedEvent e){offers.clear();}
    private HalfSpan(){}
}
