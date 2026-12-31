package fanshen.mine;

import java.util.*;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.*;
import net.minecraft.world.*;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.effect.*;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.item.*;
import net.minecraftforge.event.entity.living.*;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;
import net.minecraftforge.eventbus.api.*;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.registries.ForgeRegistries;

import static fanshen.mine.JourneyData.*;

@Mod.EventBusSubscriber(modid="fanshen_mine")
public final class Disciplines {
    private static final String NEXT=P+"nextSpell";
    static void threaten(ServerPlayer p){danger.put(p.m_20148_(),p.m_9236_().m_46467_());}
    static void note(ServerPlayer p,String text){p.m_5661_(Component.m_237113_("§6远征 §r"+text),true);}
    static void taste(ServerPlayer p,ItemStack stack){
        if(!stack.m_41614_())return;
        var t=data(p);
        String mark=P+"food."+ForgeRegistries.ITEMS.getKey(stack.m_41720_());
        if(!t.m_128441_(mark)){
            t.m_128379_(mark,true);grow(t,"menu");save(p,t);
            note(p,"尝过 "+t.m_128451_(P+"menu")+" 种食物");
        }
        if(t.m_128451_(STYLE)==1){
            p.m_5634_(2);
            p.m_7292_(new MobEffectInstance(MobEffects.f_19596_,100,0));
        }
    }
    @SubscribeEvent public static void eaten(LivingEntityUseItemEvent.Finish e){
        if(e.getEntity() instanceof ServerPlayer p&&!p.m_5833_())taste(p,e.getItem());
    }
    @SubscribeEvent public static void use(PlayerInteractEvent.RightClickItem e){
        if(e.getHand()!=InteractionHand.MAIN_HAND||e.getEntity().m_5833_())return;
        var stack=e.getItemStack();Item item=stack.m_41720_();
        boolean spell=item==Items.f_42398_||item==Items.f_42585_||item==Items.f_151049_;
        boolean sample=stack.m_41614_()&&e.getEntity().m_6144_()&&e.getEntity().m_36324_().m_38702_()>=20;
        if(!spell&&!sample)return;
        var v=view(e.getEntity().m_20148_());
        if(v==null||v.style()!=(spell?2:1))return;
        e.setCanceled(true);e.setCancellationResult(InteractionResult.SUCCESS);
        if(!(e.getEntity() instanceof ServerPlayer p)||!p.m_6084_())return;
        var t=data(p);long now=p.m_9236_().m_46467_();
        if(t.m_128451_(STYLE)!=(spell?2:1))return;
        if(sample){
            if(stack.m_41782_()||item.m_41459_()!=64||item==Items.f_42436_||item==Items.f_42437_){
                note(p,"特殊食物请在饥饿时按正常方式食用");return;
            }
            String mark=P+"food."+ForgeRegistries.ITEMS.getKey(item);
            if(t.m_128441_(mark)){note(p,"已尝过这道菜，食物保留");return;}
            taste(p,stack);
            if(!p.m_7500_())stack.m_41774_(1);
            return;
        }
        if(t.m_128454_(NEXT)>now){note(p,"法杖回气中");return;}
        boolean fire=item==Items.f_42585_, arc=item==Items.f_151049_;
        List<LivingEntity> targets=new ArrayList<>();
        var from=p.m_146892_();var look=p.m_20154_();
        for(var mob:p.m_9236_().m_45976_(LivingEntity.class,p.m_20191_().m_82400_(15))){
            if(!enemy(p,mob)||mob==p||!mob.m_6084_()||!p.m_142582_(mob)||p.m_20280_(mob)>225)continue;
            var offset=mob.m_146892_().m_82546_(from);
            if(offset.m_82541_().m_82526_(look)<(arc?.81:.91))continue;
            targets.add(mob);
        }
        if(targets.isEmpty()){note(p,"对准十五格内可见的敌怪");return;}
        targets.sort(Comparator.comparingDouble(x->p.m_20280_(x)));
        int level=Math.min(3,t.m_128451_(P+"casts")/15);
        t.m_128356_(NEXT,now+(fire?32:arc?35:17));
        grow(t,"casts");save(p,t);threaten(p);
        p.m_6330_(SoundEvents.f_12317_,SoundSource.PLAYERS,.65f,1.5f);
        for(int i=0;i<Math.min(arc?3:1,targets.size());i++){
            LivingEntity target=targets.get(i);
            var d=target.m_146892_().m_82546_(from);
            for(int j=1;j<=12;j++)p.m_284548_().m_8767_(fire?ParticleTypes.f_123744_:arc?ParticleTypes.f_175830_:ParticleTypes.f_123809_,
                from.f_82479_+d.f_82479_*j/12,from.f_82480_+d.f_82480_*j/12,from.f_82481_+d.f_82481_*j/12,1,.035,.035,.035,.01);
            if(fire)target.m_20254_(3);
            target.m_6469_(p.m_269291_().m_269104_(p,p),(fire?9:arc?4:5)+level);
        }
        note(p,(fire?"灼焰":arc?"连锁雷光":"灵矢")+" · "+(level+1)+"阶");
    }
    private static boolean enemy(ServerPlayer p,LivingEntity mob){
        if(mob.m_20147_()||p.m_7307_(mob)||mob.m_7307_(p))return false;
        if(mob instanceof NeutralMob&&mob instanceof Mob m&&m.m_5448_()!=p)return false;
        return mob instanceof net.minecraft.world.entity.monster.Enemy||mob.m_6095_()==EntityType.f_20565_;
    }
    @SubscribeEvent public static void defense(ShieldBlockEvent e){
        if(e.getEntity() instanceof ServerPlayer p&&e.getBlockedDamage()>0&&e.getDamageSource().m_7640_() instanceof Monster){
            threaten(p);if(Mine.get(p,STYLE)==0)Letters.speed(p);
        }
    }
    @SubscribeEvent(priority=EventPriority.LOW)
    public static void strike(LivingHurtEvent e){
        if(!(e.getAmount()>0))return;
        if(e.getEntity() instanceof ServerPlayer d&&e.getSource().m_7639_() instanceof LivingEntity)threaten(d);
        if(!(e.getSource().m_7640_() instanceof ServerPlayer p)||p.m_5833_()||!enemy(p,e.getEntity()))return;
        threaten(p);
        boolean blade=e.getSource().m_276093_(DamageTypes.f_268464_);
        var t=data(p);
        if(blade&&t.m_128451_(P+"swords")<12){grow(t,"swords");save(p,t);}
        int style=t.m_128451_(STYLE);
        int bonus=0;
        if(style==0&&blade)bonus=1;
        if(style==1&&blade)bonus=Math.min(4,t.m_128451_(P+"menu")/3);
        if(style==3&&(!t.m_128461_("fanshen.bestiary.form").isEmpty()||
           (t.m_128461_("fanshen.progress.v1").contains("|")&&!t.m_128461_("fanshen.progress.v1").startsWith("human|")))){
            int n=t.m_128451_("fanshen.bestiary.total");
            bonus=n>=24?4:n>=12?3:n>=5?2:1;
        }
        if(bonus>0)e.setAmount(e.getAmount()+bonus);
    }
}
