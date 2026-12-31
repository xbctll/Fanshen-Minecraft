package fanshen.worn;

import java.util.*;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.eventbus.api.*;
import net.minecraftforge.event.entity.living.*;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.effect.*;
import net.minecraft.world.damagesource.DamageTypes;
import top.theillusivec4.curios.api.CuriosApi;
import top.theillusivec4.curios.api.type.capability.ICuriosItemHandler;

@Mod("fanshen_worn")
public final class Worn {
    public Worn(net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext context){Charms.register(context); MinecraftForge.EVENT_BUS.register(new Signals()); MinecraftForge.EVENT_BUS.register(this);}
    static Set<String> worn(ICuriosItemHandler bag){
        Set<String> ids=new HashSet<>();
        for(var handler:bag.getCurios().values()){
            var stacks=handler.getStacks();
            for(int i=0;i<stacks.getSlots();i++){
                var item=stacks.getStackInSlot(i);
                if(!item.m_41619_())ids.add(String.valueOf(ForgeRegistries.ITEMS.getKey(item.m_41720_())));
            }
        }
        return ids;
    }
    private static boolean activate(ServerPlayer p,Set<String> ids,Resonance r){
        var tag=p.getPersistentData().m_128469_(net.minecraft.world.entity.player.Player.PERSISTED_NBT_TAG);
        String key="fanshen.worn."+r.name();
        long now=p.m_9236_().m_46467_();
        long stamp=tag.m_128454_(key);
        if(!r.ready(ids,now,stamp-1))return false;
        tag.m_128356_(key,now+1);
        p.getPersistentData().m_128365_(net.minecraft.world.entity.player.Player.PERSISTED_NBT_TAG,tag);
        p.m_5661_(Component.m_237113_("饰品共鸣 · "+r.title),true);
        return true;
    }
    @SubscribeEvent public void hint(net.minecraftforge.event.entity.player.ItemTooltipEvent e){
        String item=String.valueOf(ForgeRegistries.ITEMS.getKey(e.getItemStack().m_41720_()));
        String tip=switch(item){
            case Oath.RING,Oath.SCROLL -> "七咒同契：装备七咒与任一千咒卷轴，近战讨伐怪物触发。双卷只算一次。";
            case "fanshen_worn:reed" -> "从 6 格以上落下时抵消摔伤并加速 3 秒，冷却 30 秒";
            case "fanshen_worn:bell" -> "举盾挡住怪物近战后反制，令其减速并发光，冷却 6 秒";
            case "fanshen_worn:salt" -> "中毒时击杀怪物，清除中毒，冷却 8 秒";
            case "fanshen_worn:wick" -> "水中击杀怪物，获得 8 秒水下呼吸，冷却 12 秒";
            default -> "";
        };
        if(!tip.isEmpty())e.getToolTip().add(Component.m_237113_("§b"+tip));
        for(Resonance r:Resonance.values()){
            if(!r.first.equals(item) && !r.second.equals(item))continue;
            String other=r.first.equals(item)?r.second:r.first;
            String description=switch(r){
                case FROST -> "近战命中怪物，使其减速并发光";
                case VEIL -> "生命降至 35% 时隐身并加速";
                case ECHO -> "击杀怪物，标记尸体附近的威胁";
                case EMBER -> "生命降至 35% 时抗火并再生";
            };
            var pair=Component.m_237113_("§6同契 · "+r.title+"  §7搭配 ");
            pair.m_7220_(Component.m_237115_("item."+other.replace(':','.')));
            e.getToolTip().add(pair);
            e.getToolTip().add(Component.m_237113_("§b"+description+" §7冷却 "+r.delay/20.0+" 秒"));
        }
    }
    @SubscribeEvent public void login(PlayerEvent.PlayerLoggedInEvent e){
        if(e.getEntity() instanceof ServerPlayer p)
            CuriosApi.getCuriosInventory(p).ifPresent(bag->{
                int slots=bag.getCurios().values().stream().mapToInt(s->s.getSlots()).sum();
                p.m_5661_(Component.m_237113_("实物饰品 · Curios 当前 "+slots+" 格，背包内查看。G 菜单保留独立收藏。"),false);
            });
    }
    @SubscribeEvent(priority=EventPriority.LOWEST)
    public void damage(LivingDamageEvent e){
        if(!(e.getAmount()>0))return;
        var victim=e.getEntity();
        if(victim instanceof ServerPlayer p && Resonance.threshold(p.m_21223_(),p.m_21233_(),e.getAmount())){
            CuriosApi.getCuriosInventory(p).ifPresent(bag->{
                var ids=worn(bag);
                if(activate(p,ids,Resonance.VEIL)){
                    p.m_7292_(new MobEffectInstance(MobEffects.f_19609_,80,0));
                    p.m_7292_(new MobEffectInstance(MobEffects.f_19596_,80,1));
                }
                if(activate(p,ids,Resonance.EMBER)){
                    p.m_7292_(new MobEffectInstance(MobEffects.f_19607_,160,0));
                    p.m_7292_(new MobEffectInstance(MobEffects.f_19605_,80,1));
                }
            });
        }
        if(victim instanceof Monster && e.getSource().m_7639_() instanceof ServerPlayer p &&
           e.getSource().m_276093_(DamageTypes.f_268464_)){
            CuriosApi.getCuriosInventory(p).ifPresent(bag->{
                if(activate(p,worn(bag),Resonance.FROST)){
                    victim.m_7292_(new MobEffectInstance(MobEffects.f_19597_,50,2));
                    victim.m_7292_(new MobEffectInstance(MobEffects.f_19619_,100,0));
                }
            });
        }
    }
    @SubscribeEvent(priority=EventPriority.LOWEST)
    public void death(LivingDeathEvent e){
        if(!(e.getEntity() instanceof Monster) || !(e.getSource().m_7639_() instanceof ServerPlayer p))return;
        CuriosApi.getCuriosInventory(p).ifPresent(bag->{
            if(activate(p,worn(bag),Resonance.ECHO)){
                for(var m:p.m_9236_().m_45976_(Monster.class,e.getEntity().m_20191_().m_82400_(8)))
                    if(m.m_6084_())m.m_7292_(new MobEffectInstance(MobEffects.f_19619_,100,0));
            }
        });
    }
}
