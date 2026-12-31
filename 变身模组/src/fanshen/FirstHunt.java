package fanshen;

import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.world.entity.player.Player;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.npc.Villager;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.*;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.network.chat.Component;
import net.minecraftforge.event.entity.player.*;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.eventbus.api.*;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(modid="fanshen")
public final class FirstHunt {
    private static final String KEY="fanshen.trail.v1";
    private static final ConcurrentHashMap<UUID,Trail> journal=new ConcurrentHashMap<>();
    static Trail view(UUID id){return journal.getOrDefault(id,Trail.START);}
    private static Trail read(ServerPlayer p){
        return Trail.read(p.getPersistentData().m_128469_(Player.PERSISTED_NBT_TAG).m_128461_(KEY));
    }
    private static void save(ServerPlayer p,Trail next){
        var root=p.getPersistentData();
        var tag=root.m_128469_(Player.PERSISTED_NBT_TAG);
        tag.m_128359_(KEY,next.name());
        root.m_128365_(Player.PERSISTED_NBT_TAG,tag);
        journal.put(p.m_20148_(),next);
    }
    @SubscribeEvent public static void login(PlayerEvent.PlayerLoggedInEvent e){
        if(e.getEntity() instanceof ServerPlayer p){
            journal.put(p.m_20148_(),read(p));
            if(read(p)!=Trail.DONE) Morph.tell(p,"栅栏外的脚印 · 按 J 查看手记");
        }
    }
    @SubscribeEvent public static void logout(PlayerEvent.PlayerLoggedOutEvent e){
        if(e.getEntity() instanceof ServerPlayer p) journal.remove(p.m_20148_());
    }
    // 万灵谱化形时旧槽仍是 HUMAN。只有辨认暗号这一步以旧槽中的僵尸形态为准。
    static Trail hunted(Trail stage,boolean human,boolean melee){
        return human?stage.kill(Form.HUMAN,true,melee):stage;
    }
    static Trail spoken(Trail stage,Form legacy,boolean human,boolean room){
        if(stage==Trail.DISGUISE)return stage.talk(legacy,room);
        return human?stage.talk(Form.HUMAN,room):stage;
    }
    @SubscribeEvent(priority=EventPriority.LOWEST)
    public static void death(LivingDeathEvent e){
        var source=e.getSource();
        if(!(source.m_7639_() instanceof ServerPlayer p) || source.m_7640_()!=p ||
            e.getEntity().m_6095_()!=Morph.type(Form.ZOMBIE)) return;
        Trail t=read(p);
        Trail next=hunted(t,Morph.human(p),source.m_276093_(DamageTypes.f_268464_));
        if(next!=t){ save(p,next); Morph.tell(p,"手记更新 · "+next.goal); }
    }
    @SubscribeEvent public static void talk(PlayerInteractEvent.EntityInteract e){
        Player player=e.getEntity();
        if(e.getHand()!=InteractionHand.MAIN_HAND || !player.m_6144_() ||
           !e.getItemStack().m_41619_() || player.m_5833_() ||
           !(e.getTarget() instanceof Villager v) || v.m_6162_() || !v.m_6084_()) return;
        e.setCancellationResult(InteractionResult.SUCCESS);
        e.setCanceled(true);
        if(!(player instanceof ServerPlayer p) || !Deal.inRange(p.m_20280_(v)) || !p.m_142582_(v)) return;
        Trail t=read(p);
        boolean human=Morph.human(p);
        var bag=p.m_150109_();
        int slot=bag.m_36062_();
        Trail next=spoken(t,Morph.load(p).active,human,slot>=0);
        if(next==t){
            Morph.tell(p,t==Trail.RETURN && human?"腾出一个背包空位再来领罗盘。":t.goal);
            return;
        }
        if(next==Trail.DONE){
            var reward=new ItemStack(Items.f_42522_).m_41714_(Component.m_237113_("归途 · 村民的罗盘"));
            bag.m_6836_(slot,reward);
        }
        save(p,next);
        Morph.tell(p,switch(next){
            case HUNT -> "昨夜有东西在篱笆外转了一宿。能帮我去看看吗？";
            case RETURN -> "别过来！……等等，你还记得我们约好的暗号？变回去让我看看。";
            default -> "拿着这枚罗盘。无论换了几张脸，都别忘了回来的路。";
        });
        Morph.tell(p,"手记更新 · "+next.goal);
    }
}
