package fanshen.mine;

import java.util.*;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.effect.*;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.event.entity.living.*;
import net.minecraftforge.event.entity.player.*;
import net.minecraftforge.event.server.ServerStoppedEvent;
import net.minecraftforge.eventbus.api.*;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.registries.ForgeRegistries;
import top.theillusivec4.curios.api.CuriosApi;
import top.theillusivec4.curios.api.event.CurioChangeEvent;
import static fanshen.mine.Resonance.*;

@Mod.EventBusSubscriber(modid="fanshen_mine")
public final class Relics {
    // 只缓存未完成的首击。装备、冷却和收藏都以服务端实际数据为准。
    private static final Map<UUID,Hit> first=new HashMap<>();

    private static int bitOf(ItemStack stack){
        if(stack.m_41619_())return 0;
        return bit(String.valueOf(ForgeRegistries.ITEMS.getKey(stack.m_41720_())));
    }

    static int mask(ServerPlayer p){
        return CuriosApi.getCuriosInventory(p).map(inventory->{
            var handler=inventory.getCurios().get("charm");
            if(handler==null)return 0;
            var stacks=handler.getStacks();
            int worn=0;
            for(int i=0;i<stacks.getSlots();i++)worn|=bitOf(stacks.getStackInSlot(i));
            return worn;
        }).orElse(0);
    }

    private static CompoundTag saved(ServerPlayer p){
        return p.getPersistentData().m_128469_(Player.PERSISTED_NBT_TAG);
    }

    static String[] lines(ServerPlayer p){
        int worn=mask(p);
        long now=p.m_9236_().m_46467_();
        CompoundTag data=saved(p);
        String[] out=new String[ORDER.length];
        for(Resonance r:ORDER)out[r.ordinal()]=r.line(worn,r.remaining(now,data.m_128454_(r.key)));
        return out;
    }

    @SubscribeEvent public static void pairing(ItemTooltipEvent event){
        int flag=bitOf(event.getItemStack());
        if(flag==0)return;
        Resonance r=ORDER[Integer.numberOfTrailingZeros(flag)%4];
        event.getToolTip().add(Component.m_237113_("§6"+r.name+" · 搭配"+(flag<16?r.seal:r.base)));
        event.getToolTip().add(Component.m_237113_("§b"+r.description));
        event.getToolTip().add(Component.m_237113_("§7冷却 "+r.seconds+" 秒，八件集齐后缩短 2 秒。最多启用两组。"));
    }

    private static boolean ready(ServerPlayer p,Resonance r){
        return r.remaining(p.m_9236_().m_46467_(),saved(p).m_128454_(r.key))==0 && r.active(mask(p));
    }

    private static void commit(ServerPlayer p,Resonance r,String message){
        CompoundTag data=saved(p);
        long now=p.m_9236_().m_46467_();
        data.m_128356_(r.key,now+r.duration(data.m_128451_(Delve.SHELF)));
        p.getPersistentData().m_128365_(Player.PERSISTED_NBT_TAG,data);
        p.m_5661_(Component.m_237113_("§6"+r.name+" §f"+message),true);
    }

    private static boolean hostile(ServerPlayer p,Monster m){
        return p.m_6084_()&&!p.m_5833_()&&p.m_9236_()==m.m_9236_()
            &&!(m instanceof NeutralMob)&&m.m_6095_()!=EntityType.f_20511_
            &&!p.m_7307_(m)&&!m.m_7307_(p);
    }

    // 仅在触发事件中查一次局部范围。原攻击者保留在剑盾反击距离内。
    private static void nearby(ServerPlayer p,Monster source,Resonance r){
        if(!hostile(p,source)||!ready(p,r))return;
        boolean guard=r==GUARD;
        Entity center=guard?p:source;
        int radius=guard?4:6;
        int count=0;
        for(Monster m:p.m_9236_().m_45976_(Monster.class,center.m_20191_().m_82400_(radius))){
            if(m==source||!m.m_6084_()||m.m_5448_()!=p||!hostile(p,m)
                ||center.m_20280_(m)>radius*radius||!p.m_142582_(m))continue;
            if(guard){
                m.m_147240_(1.2,p.m_20185_()-m.m_20185_(),p.m_20189_()-m.m_20189_());
            }else{
                m.m_7292_(new MobEffectInstance(MobEffects.f_19613_,80,0));
                m.m_7292_(new MobEffectInstance(MobEffects.f_19619_,80,0));
            }
            p.m_284548_().m_8624_(p,guard?ParticleTypes.f_175830_:ParticleTypes.f_123745_,false,
                m.m_20185_(),m.m_20186_()+0.8,m.m_20189_(),6,0.18,0.22,0.18,0.04);
            if(++count==6)break;
        }
        if(count>0)commit(p,r,(guard?"震退":"照出")+" "+count+" 名追兵");
    }

    @SubscribeEvent(priority=EventPriority.LOWEST)
    public static void guard(ShieldBlockEvent e){
        if(e.getBlockedDamage()>0&&e.getEntity() instanceof ServerPlayer p
            &&e.getDamageSource().m_7640_() instanceof Monster m)nearby(p,m,GUARD);
    }

    @SubscribeEvent(priority=EventPriority.LOWEST)
    public static void kill(LivingDeathEvent e){
        if(e.getEntity() instanceof ServerPlayer p)first.remove(p.m_20148_());
        if(e.getSource().m_7639_() instanceof ServerPlayer p&&e.getEntity() instanceof Monster m)
            nearby(p,m,LANTERN);
    }

    @SubscribeEvent(priority=EventPriority.LOWEST)
    public static void damage(LivingDamageEvent e){
        if(!(e.getAmount()>0))return;
        if(e.getEntity() instanceof ServerPlayer p&&e.getSource().m_7639_() instanceof Monster m
            &&hostile(p,m)&&wounded(p.m_21223_(),p.m_21233_(),e.getAmount())&&ready(p,SALVE)){
            p.m_21195_(MobEffects.f_19614_);
            p.m_21195_(MobEffects.f_19613_);
            p.m_7292_(new MobEffectInstance(MobEffects.f_19617_,120,0));
            commit(p,SALVE,"解除中毒与虚弱 · 伤害吸收");
        }
        if(!(e.getEntity() instanceof Monster m)||!(e.getSource().m_7640_() instanceof ServerPlayer p)
            ||!e.getSource().m_276093_(DamageTypes.f_268464_)||!hostile(p,m))return;
        UUID id=p.m_20148_();
        if(!ready(p,RUSH)){first.remove(id);return;}
        long now=p.m_9236_().m_46467_();
        Hit old=first.get(id);
        if(old!=null&&old.tick()==now)return;
        if(old==null||!old.matches(m.m_20148_(),now)){
            first.put(id,new Hit(m.m_20148_(),now));return;
        }
        first.remove(id);
        p.m_21195_(MobEffects.f_19597_);
        p.m_7292_(new MobEffectInstance(MobEffects.f_19596_,60,1));
        commit(p,RUSH,"解除缓慢 · 疾行");
    }

    @SubscribeEvent public static void changed(CurioChangeEvent e){
        if("charm".equals(e.getIdentifier())&&e.getEntity() instanceof ServerPlayer p
            &&bitOf(e.getFrom())!=bitOf(e.getTo()))first.remove(p.m_20148_());
    }
    @SubscribeEvent public static void leave(PlayerEvent.PlayerLoggedOutEvent e){first.remove(e.getEntity().m_20148_());}
    @SubscribeEvent public static void travel(PlayerEvent.PlayerChangedDimensionEvent e){first.remove(e.getEntity().m_20148_());}
    @SubscribeEvent public static void stop(ServerStoppedEvent e){first.clear();}
}
