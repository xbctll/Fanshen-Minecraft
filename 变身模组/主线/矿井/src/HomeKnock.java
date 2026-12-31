package fanshen.mine;

import java.util.*;
import static fanshen.mine.RouteTiming.*;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.event.entity.player.*;
import net.minecraftforge.event.level.BlockEvent;
import net.minecraftforge.event.server.ServerStoppedEvent;
import net.minecraftforge.eventbus.api.*;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.registries.ForgeRegistries;

/** 叩门只听玩家主动按下的那一下。普通开门、拆门和放花盆都交给游戏本身。 */
@Mod.EventBusSubscriber(modid="fanshen_mine")
public final class HomeKnock {
    static final String ROOT="fanshen.trails.",MARK=ROOT+"feat_door",PLACE=ROOT+"door.pos",
        ARRIVE=ROOT+"feat_home",ANSWER=ROOT+"feat_answer",POT=ROOT+"door.pot";
    static final Map<UUID,Knock> pending=new HashMap<>();
    static boolean here(ServerPlayer p){
        return !p.m_7500_()&&!p.m_5833_()&&p.m_6084_()&&p.m_9236_().m_46472_()==Level.f_46428_;
    }
    static boolean done(CompoundTag t,int n){return t.m_128471_(JourneyData.P+"done."+n);}
    static void tell(ServerPlayer p,String line){p.m_5661_(Component.m_237113_(line),false);}
    static void cue(ServerPlayer p,String name,float pitch){
        var sound=ForgeRegistries.SOUND_EVENTS.getValue(new ResourceLocation("minecraft",name));
        if(sound!=null)p.m_6330_(sound,SoundSource.PLAYERS,.65f,pitch);
    }
    @SubscribeEvent public static void tick(TickEvent.PlayerTickEvent e){
        if(e.phase!=TickEvent.Phase.END||!(e.player instanceof ServerPlayer p)||p.f_19797_%20!=0||!here(p))return;
        var t=JourneyData.data(p);
        if(!done(t,59)||t.m_128451_(ARRIVE)>0)return;
        t.m_128405_(ARRIVE,1);JourneyData.save(p,t);
        tell(p,"§6归家 §r「到门口，记得敲啊。」§7\n主世界 · 空手潜行，左键轻敲同一扇木门三次。");
    }
    @SubscribeEvent(priority=EventPriority.LOWEST)
    public static void knock(PlayerInteractEvent.LeftClickBlock e){
        if(e.getAction()!=PlayerInteractEvent.LeftClickBlock.Action.START||
            !(e.getEntity() instanceof ServerPlayer p)||!here(p)||!p.m_6144_()||!p.m_21205_().m_41619_())return;
        BlockPos at=e.getPos();var state=p.m_9236_().m_8055_(at);
        if(!(state.m_60734_() instanceof DoorBlock))return;
        var key=ForgeRegistries.BLOCKS.getKey(state.m_60734_());
        if(key==null||!key.m_135827_().equals("minecraft")||key.m_135815_().equals("iron_door"))return;
        if(p.m_20275_(at.m_123341_()+.5,at.m_123342_()+.5,at.m_123343_()+.5)>36)return;
        if(state.m_61143_(DoorBlock.f_52730_)==DoubleBlockHalf.UPPER)at=at.m_7495_();
        long place=at.m_121878_();var t=JourneyData.data(p);
        if(t.m_128451_(ANSWER)>0)return;
        boolean known=t.m_128451_(MARK)>0;
        if(!known){t.m_128405_(MARK,1);t.m_128356_(PLACE,place);JourneyData.save(p,t);}
        if(!done(t,59)){
            if(!known)tell(p,"§6绯雪 §r「两下短的，一下长的。你在外头报不上名，就这么敲。我给你开门。」");
            else if(done(t,41)&&!t.m_128441_(ROOT+"door.stool")){
                t.m_128379_(ROOT+"door.stool",true);JourneyData.save(p,t);
                tell(p,"门里传来凳子拖过地面的声音。§6「爹，慢点儿！我还差一点就够着闩了。」");
            }else if(done(t,22)&&!done(t,41)&&!t.m_128441_(ROOT+"door.cough")){
                t.m_128379_(ROOT+"door.cough",true);JourneyData.save(p,t);
                tell(p,"门里有人咳了一声，替你答了「到」。绯雪按住门闩。§6「我知道你还没开口。」");
            }
            return;
        }
        var id=p.m_20148_();var old=pending.get(id);var now=tap(old,place,p.m_9236_().m_46467_());
        if(now==old)return;
        pending.put(id,now);
        cue(p,"block.wood.hit",now.taps()==3?.72f:1.2f);
        if(now.taps()==1){
            String door=known&&place==t.m_128454_(PLACE)?"还是那扇门，闩却装低了一截。":"门里有人搬来一只小板凳。";
            tell(p,door+"§6「娘，外面有人。」§7  再轻敲两下。");
        }else if(now.taps()==2){
            tell(p,"绯雪刚要开口，女儿拉住了她。§6「这回等爹自己说。」§7  准备好了，再敲最后一下。");
        }else{
            pending.remove(id);t.m_128405_(ANSWER,1);t.m_128405_(ARRIVE,1);JourneyData.save(p,t);
            String breath=t.m_128451_(JourneyData.P+"summit")==1?"借来的嗓子都歇下了。":"跟我回来的那些人，谁也没抢先。";
            tell(p,breath+"\n§f「到。」\n§6绯雪 §r「鞋子脱在外面。饭刚热好。」");
            cue(p,"block.note_block.chime",.88f);
        }
    }
    @SubscribeEvent(priority=EventPriority.LOWEST)
    public static void flower(BlockEvent.EntityPlaceEvent e){
        if(!(e.getPlacedBlock().m_60734_() instanceof FlowerPotBlock)||!(e.getEntity() instanceof ServerPlayer p)||!here(p))return;
        var t=JourneyData.data(p);
        if(!t.m_128471_(Trails.taken(175))||t.m_128451_(ANSWER)==0||t.m_128441_(POT))return;
        t.m_128379_(POT,true);JourneyData.save(p,t);
        tell(p,"女儿往盆沿画了个歪歪扭扭的圈。§6「明年要是发芽慢，就多等它两天。」");
    }
    @SubscribeEvent public static void travel(PlayerEvent.PlayerChangedDimensionEvent e){pending.remove(e.getEntity().m_20148_());}
    @SubscribeEvent public static void leave(PlayerEvent.PlayerLoggedOutEvent e){pending.remove(e.getEntity().m_20148_());}
    @SubscribeEvent public static void death(LivingDeathEvent e){if(e.getEntity() instanceof ServerPlayer p)pending.remove(p.m_20148_());}
    @SubscribeEvent public static void stop(ServerStoppedEvent e){pending.clear();}
    private HomeKnock(){}
}
