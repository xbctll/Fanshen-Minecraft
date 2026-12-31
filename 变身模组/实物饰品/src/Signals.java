package fanshen.worn;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.network.chat.Component;
import net.minecraft.world.effect.*;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraftforge.event.entity.living.*;
import net.minecraftforge.eventbus.api.*;
import top.theillusivec4.curios.api.CuriosApi;

public final class Signals {
    private static boolean trigger(ServerPlayer p,String key,int cd){
        var root=p.getPersistentData();
        var data=root.m_128469_(Player.PERSISTED_NBT_TAG);
        long now=p.m_9236_().m_46467_();
        String k="fanshen.worn.special."+key;
        if(now<data.m_128454_(k))return false;
        if(!CuriosApi.getCuriosInventory(p).map(b->Worn.worn(b).contains("fanshen_worn:"+key)).orElse(false))return false;
        data.m_128356_(k,now+cd);
        root.m_128365_(Player.PERSISTED_NBT_TAG,data);
        return true;
    }
    @SubscribeEvent public void attack(LivingHurtEvent e){
        if(!(e.getAmount()>0) || !(e.getSource().m_7639_() instanceof ServerPlayer p) ||
           !e.getSource().m_276093_(DamageTypes.f_268464_) || !(e.getEntity() instanceof Monster))return;
        CuriosApi.getCuriosInventory(p).ifPresent(b->{
            var ids=Worn.worn(b);
            if(!ids.contains(Oath.RING))return;
            String raw=p.getPersistentData().m_128469_(Player.PERSISTED_NBT_TAG).m_128461_("fanshen.equipment.v1");
            double factor=Oath.factor(true,ids.contains(Oath.SCROLL),raw);
            if(factor>1){
                e.setAmount((float)(e.getAmount()*factor));
                p.m_5661_(Component.m_237113_("七咒同契 · 逆命"),true);
            }
        });
    }
    @SubscribeEvent(priority=EventPriority.LOWEST) public void block(ShieldBlockEvent e){
        if(e.getEntity() instanceof ServerPlayer p && e.getBlockedDamage()>0 &&
            e.getDamageSource().m_7640_() instanceof Monster m && trigger(p,"bell",120)){
            m.m_7292_(new MobEffectInstance(MobEffects.f_19597_,45,3));
            m.m_7292_(new MobEffectInstance(MobEffects.f_19619_,100,0));
        }
    }
    @SubscribeEvent(priority=EventPriority.LOWEST) public void fall(LivingFallEvent e){
        if(e.getEntity() instanceof ServerPlayer p && e.getDistance()>=6 && e.getDamageMultiplier()>0 && trigger(p,"reed",600)){
            e.setDamageMultiplier(0);
            p.m_7292_(new MobEffectInstance(MobEffects.f_19596_,60,1));
        }
    }
    @SubscribeEvent(priority=EventPriority.LOWEST) public void hunt(LivingDeathEvent e){
        if(!(e.getEntity() instanceof Monster) || !(e.getSource().m_7639_() instanceof ServerPlayer p))return;
        if(p.m_21023_(MobEffects.f_19614_) && trigger(p,"salt",160))p.m_21195_(MobEffects.f_19614_);
        if(p.m_20069_() && trigger(p,"wick",240))p.m_7292_(new MobEffectInstance(MobEffects.f_19608_,160,0));
    }
}
