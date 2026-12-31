package fanshen.mine;

import java.util.*;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.projectile.*;
import net.minecraft.world.item.*;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.living.*;
import net.minecraftforge.event.entity.player.*;
import net.minecraftforge.event.server.ServerStoppedEvent;
import net.minecraftforge.eventbus.api.*;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.registries.ForgeRegistries;

/** 只读战斗事件。与远征图共用完成记录，既不改伤害也不发额外奖励。 */
@Mod.EventBusSubscriber(modid="fanshen_mine")
public final class RouteFeats {
    static final String KEY="fanshen.trails.";
    private static final Map<UUID,RouteTiming> rhythm=new HashMap<>();

    private static boolean survival(ServerPlayer p){
        return p.m_6084_()&&!p.m_5833_()&&!p.m_7500_();
    }
    private static void mark(ServerPlayer p,String feat){
        CompoundTag t=JourneyData.data(p);
        String key=KEY+"feat_"+feat;
        if(t.m_128451_(key)>0)return;
        t.m_128405_(key,1);
        JourneyData.save(p,t);
    }
    private static int skills(CompoundTag t,String species){
        return t.m_128451_(KEY+"borrow.twilightforest:"+species)+t.m_128451_(KEY+"form.twilightforest:"+species);
    }
    private static RouteTiming sample(ServerPlayer p){
        var t=JourneyData.data(p);
        var s=rhythm.computeIfAbsent(p.m_20148_(),key->new RouteTiming());
        if(s.observe(p.m_9236_().m_46467_(),t.m_128451_("fanshen.bestiary.casts"),
            t.m_128451_("fanshen.bestiary.borrowed"),skills(t,"alpha_yeti"),skills(t,"knight_phantom"),
            skills(t,"hydra"),skills(t,"snow_queen")))mark(p,"change_form");
        return s;
    }
    private static boolean forged(ItemStack stack){
        if(!stack.m_41782_())return false;
        var tag=stack.m_41783_();
        return tag.m_128441_("hexi.forged")||tag.m_128441_("fanshen.arsenal.v1");
    }
    @SubscribeEvent public static void tick(TickEvent.PlayerTickEvent e){
        if(e.phase!=TickEvent.Phase.END||!(e.player instanceof ServerPlayer p))return;
        if(!survival(p)){rhythm.remove(p.m_20148_());return;}
        if(p.f_19797_%4==0){
            sample(p);
            if(p.m_20202_() instanceof net.minecraft.world.entity.monster.Strider)mark(p,"ride");
        }
    }
    @SubscribeEvent(priority=EventPriority.LOWEST)
    public static void block(ShieldBlockEvent e){
        if(e.getBlockedDamage()<=0||!(e.getEntity() instanceof ServerPlayer p)||!survival(p)
            ||!(e.getDamageSource().m_7639_() instanceof Enemy))return;
        sample(p).guard(p.m_9236_().m_46467_(),e.getDamageSource().m_7639_().m_20148_());
        mark(p,"block");
    }
    @SubscribeEvent(priority=EventPriority.LOWEST)
    public static void fish(ItemFishedEvent e){
        if(e.getEntity() instanceof ServerPlayer p&&survival(p)&&!e.getDrops().isEmpty())mark(p,"catch");
    }
    @SubscribeEvent(priority=EventPriority.LOWEST)
    public static void meal(LivingEntityUseItemEvent.Finish e){
        if(e.getEntity() instanceof ServerPlayer p&&survival(p)&&e.getItem().m_41720_().m_41472_())
            sample(p).meal(p.m_9236_().m_46467_());
    }
    @SubscribeEvent(priority=EventPriority.LOWEST)
    public static void hit(LivingDamageEvent e){
        if(e.getAmount()<=0||!(e.getSource().m_7639_() instanceof ServerPlayer p)||!survival(p)
            ||!(e.getEntity() instanceof Enemy)||p.m_7307_(e.getEntity()))return;
        var now=p.m_9236_().m_46467_();
        var s=sample(p);
        var victim=e.getEntity();
        var target=victim.m_20148_();
        var hand=p.m_21205_();
        var direct=e.getSource().m_7640_();
        boolean arrow=direct instanceof AbstractArrow;
        boolean melee=direct==p&&e.getSource().m_276093_(DamageTypes.f_268464_);
        if(victim instanceof EndWyrm dragon){
            if(dragon.exposed())mark(p,"chin");
            if(dragon.stage()==2)mark(p,"star");
            if(dragon.stage()==3)mark(p,"last_phase");
        }
        if(arrow){
            s.shoot(now,target);
            if(p.m_20280_(victim)>=196)mark(p,"long_shot");
            if(Shaft.inside(p.m_9236_()))mark(p,"pit_shot");
            if(direct instanceof ThrownTrident)mark(p,"trident");
        }
        if(p.m_20069_())mark(p,"in_water");
        if(s.fed(now))mark(p,"full");
        if(QuarryBoss.isForeman(victim))mark(p,"foreman");
        if(forged(hand)||forged(p.m_6844_(EquipmentSlot.CHEST)))mark(p,"forge");
        if(!melee)return;
        if(s.afterBlock(now,target))mark(p,"riposte");
        if(s.afterShot(now,target))mark(p,"close");
        if(s.loan(now))mark(p,"loan_hit");
        if(s.shifted(now))mark(p,"form_hit");
        if(s.icy(now))mark(p,"ice");
        if(s.ambush(now))mark(p,"ambush");
        if(s.burning(now))mark(p,"breath");
        if(s.frost(now))mark(p,"frost");
        if(hand.m_41720_() instanceof SwordItem||hand.m_41720_() instanceof AxeItem||hand.m_41720_() instanceof TridentItem){
            if(s.change(now,target,String.valueOf(ForgeRegistries.ITEMS.getKey(hand.m_41720_()))))mark(p,"switch");
        }
        if(hand.m_41720_() instanceof TridentItem)mark(p,"spear");
        var cut=Relay.cuts.get(p.m_20148_());
        if(cut!=null&&cut.enemy().equals(target)&&cut.last()==now&&cut.count()==0)mark(p,"three_cuts");
        var combo=Mine.fights.get(p.m_20148_());
        if(combo!=null&&combo.bonus()>0)mark(p,"finisher");
    }
    @SubscribeEvent(priority=EventPriority.LOWEST)
    public static void kill(LivingDeathEvent e){
        if(e.getEntity() instanceof ServerPlayer dead){rhythm.remove(dead.m_20148_());return;}
        if(!(e.getSource().m_7639_() instanceof ServerPlayer p)||!survival(p)||!(e.getEntity() instanceof Enemy)
            ||p.m_7307_(e.getEntity()))return;
        var s=sample(p);long now=p.m_9236_().m_46467_();
        if(s.hunt(now,String.valueOf(ForgeRegistries.ENTITY_TYPES.getKey(e.getEntity().m_6095_()))))mark(p,"mixed");
        if(s.loan(now))mark(p,"loan_kill");
        if(ShadowArt.scene(p.m_20148_())!=null&&e.getSource().m_276093_(DamageTypes.f_268464_))mark(p,"shadow_blade");
    }
    private static void reseed(PlayerEvent e){
        if(e.getEntity() instanceof ServerPlayer p){
            rhythm.remove(p.m_20148_());
            if(survival(p))sample(p);
        }
    }
    @SubscribeEvent public static void login(PlayerEvent.PlayerLoggedInEvent e){reseed(e);}
    @SubscribeEvent public static void respawn(PlayerEvent.PlayerRespawnEvent e){reseed(e);}
    @SubscribeEvent public static void travel(PlayerEvent.PlayerChangedDimensionEvent e){reseed(e);}
    @SubscribeEvent public static void logout(PlayerEvent.PlayerLoggedOutEvent e){rhythm.remove(e.getEntity().m_20148_());}
    @SubscribeEvent public static void stop(ServerStoppedEvent e){rhythm.clear();}
    private RouteFeats(){}
}
