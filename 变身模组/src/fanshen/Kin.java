package fanshen;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.player.Player;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.nbt.CompoundTag;
import net.minecraftforge.event.entity.living.*;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(modid="fanshen")
public final class Kin {
    static final Map<UUID,Growth> cache=new ConcurrentHashMap<>();
    static final String KEY="fanshen.growth.v1";
    static Growth read(ServerPlayer p){
        return Growth.read(p.getPersistentData().m_128469_(Player.PERSISTED_NBT_TAG).m_128461_(KEY));
    }
    static void commit(ServerPlayer p,Growth g){
        CompoundTag tag=p.getPersistentData().m_128469_(Player.PERSISTED_NBT_TAG);
        tag.m_128359_(KEY,g.encode());
        p.getPersistentData().m_128365_(Player.PERSISTED_NBT_TAG,tag);
        Morph.apply(p,Morph.VIEW.lookup(p.m_20148_()));
    }
    static boolean same(Player p,Entity mob){
        return Morph.type(Morph.VIEW.lookup(p.m_20148_()))==mob.m_6095_();
    }
    @SubscribeEvent public static void target(LivingChangeTargetEvent e){
        if(e.getNewTarget() instanceof Player p && same(p,e.getEntity())) e.setNewTarget(null);
    }
    @SubscribeEvent public static void hit(LivingAttackEvent e){
        if(e.getEntity() instanceof Player p && e.getSource().m_7639_() instanceof Mob mob && same(p,mob)){
            e.setCanceled(true);
            if(mob.m_5448_()==p) mob.m_6710_(null);
        }
    }
    static String gift(Form f){
        return switch(f){
            case ZOMBIE -> "rotten_flesh";
            case WOLF -> "bone";
            case COW -> "wheat";
            case CHICKEN -> "wheat_seeds";
            case SPIDER -> "string";
            case RABBIT -> "carrot";
            case IRON_GOLEM -> "iron_ingot";
            default -> "";
        };
    }
    static String offeringText(Form form){
        String name=switch(form){
            case ZOMBIE -> "腐肉"; case WOLF -> "骨头"; case COW -> "小麦";
            case SPIDER -> "线"; case RABBIT -> "胡萝卜"; case CHICKEN -> "小麦种子";
            case IRON_GOLEM -> "铁锭"; case HUMAN -> "";
        };
        return name.isEmpty()?"":name+" × 8";
    }
    // 客户端只决定是否开页，服务端在交互和确认时各自读取当前形态。
    static Form tradeForm(Player player){
        return player instanceof ServerPlayer p?Morph.load(p).active:Morph.VIEW.lookup(player.m_20148_());
    }
    static boolean sharedGift(Form active,Species target){
        return active!=Form.HUMAN&&active==target.legacy()&&gift(active).equals(target.offering());
    }
    // 只有新增认可才产生扣料，重复确认或材料不符均保留原物。
    static int accept(Growth growth,Form form,String held,int count){
        if(form==Form.HUMAN||!("minecraft:"+gift(form)).equals(held))return 0;
        return growth.offer(form,count)?8:0;
    }
    @SubscribeEvent public static void trade(PlayerInteractEvent.EntityInteract e){
        Player player=e.getEntity();
        if(e.getHand()!=InteractionHand.MAIN_HAND || !player.m_6144_() || player.m_5833_() ||
           !player.m_6084_() || !e.getTarget().m_6084_() ||
           Morph.type(tradeForm(player))!=e.getTarget().m_6095_()) return;
        e.setCancellationResult(InteractionResult.SUCCESS);
        e.setCanceled(true);
        if(player.m_9236_().f_46443_) FormsScreen.trade(player,e.getTarget());
    }
    static void exchange(ServerPlayer p,int id){
        Entity target=p.m_9236_().m_6815_(id);
        Form f=tradeForm(p);
        if(target==null || Morph.type(f)!=target.m_6095_() || !target.m_6084_() || !p.m_6084_() ||
           p.m_5833_() || !Deal.inRange(p.m_20280_(target)) || !p.m_142582_(target)){
            Morph.tell(p,"交易对象已离开或不符合条件。"); return;
        }
        Growth g=read(p);
        var stack=p.m_21205_();
        if(g.respect.contains(f)){ Morph.tell(p,"这个族群已经认可你了。"); return; }
        String held=String.valueOf(ForgeRegistries.ITEMS.getKey(stack.m_41720_()));
        int cost=accept(g,f,held,stack.m_41613_());
        if(cost==0){
            Morph.tell(p,"主手需要"+offeringText(f)+"。"); return;
        }
        if(!p.m_7500_()) stack.m_41774_(cost);
        commit(p,g);
        Morph.tell(p,"获得"+f.title+"的认可，恢复人形后生效。");
    }
    static void hunt(ServerPlayer p,LivingEntity victim){
        Growth g=read(p);
        Form f=Morph.VIEW.lookup(p.m_20148_());
        if(Morph.human(p) && victim instanceof net.minecraft.world.entity.monster.Monster && g.training<100){
            g.training++;
            if(g.training%10==0) Morph.tell(p,"肉身锻炼：攻击 +0.25");
        }else if(f!=Form.HUMAN && same(p,victim) && !g.grafts.contains(f) && g.parts.add(f)){
            Morph.tell(p,"获得"+Growth.part(f)+"。恢复人形后可主动移植。");
        }else return;
        commit(p,g);
    }
    static String names(Set<Form> forms){
        StringJoiner s=new StringJoiner("、");
        for(Form f:forms) s.add(f.title+"("+f.id()+")");
        return s.setEmptyValue("无").toString();
    }
    static int status(ServerPlayer p){
        Growth g=read(p);
        Morph.tell(p,"肉身锻炼 "+g.training+"/100  认可："+names(g.respect)+"\n部位："+names(g.parts)+"\n移植："+names(g.grafts)+"  可用意识 "+Harvest.free(p.m_20148_(),FleshRules.account(g,Loadout.read(p),WildBook.slot(p)).free())+"/100");
        return 1;
    }
    static int graft(ServerPlayer p,Form f){
        Growth g=read(p);
        if(!Morph.human(p)||p.m_5833_()||!p.m_6084_()){Morph.tell(p,"请先恢复人形。");return 0;}
        String block=Harvest.graftWhy(p.m_20148_(),g,Loadout.read(p),WildBook.slot(p),f);
        if(!block.isEmpty()){Morph.tell(p,block);return 0;}
        if(!Deal.canGraft(g,Morph.VIEW.lookup(p.m_20148_()),f) || !g.graft(f)){
            Morph.tell(p,"需要保持人形并拥有"+Growth.part(f)); return 0;
        }
        commit(p,g);
        BeastArts.refresh(p);
        Morph.tell(p,"已移植"+Growth.part(f)+"，意识 -10，"+FleshRules.permanent(f)+"。");
        return status(p);
    }
}
