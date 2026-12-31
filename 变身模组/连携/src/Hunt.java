package fanshen.chain;

import java.util.*;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.effect.*;
import net.minecraft.world.item.Item;
import net.minecraft.network.chat.Component;
import net.minecraftforge.event.entity.living.*;
import net.minecraftforge.event.entity.player.*;
import net.minecraftforge.eventbus.api.*;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.registries.*;
import top.theillusivec4.curios.api.CuriosApi;
import top.theillusivec4.curios.api.event.CurioChangeEvent;
import top.theillusivec4.curios.api.type.capability.ICurioItem;

@Mod("fanshen_chain")
public final class Hunt {
    public static final class Seal extends Item implements ICurioItem {
        final int mode;
        Seal(int mode){super(new Item.Properties().m_41487_(1));this.mode=mode;}
    }
    private final Map<UUID,Chain[]> states=new HashMap<>();
    private static final String[] IDS={"shield","mark","pendulum","twins"};
    private static final String[] NAMES={"誓盾余烬","三连猎印","血偿钟摆","双魂锁链"};
    private static final String[] RULES={
        "挡住近战后 3 秒内命中怪物，点燃目标 4 秒",
        "连续三击同一怪物，令其缓慢 IV 并发光，间隔最多 2 秒",
        "受怪物伤害后 5 秒内击杀怪物，恢复 2 颗心",
        "5 秒内击杀两个不同怪物，获得 4 秒隐身和疾跑"
    };
    public Hunt(FMLJavaModLoadingContext ctx){
        DeferredRegister<Item> registry=DeferredRegister.create(ForgeRegistries.ITEMS,"fanshen_chain");
        for(int i=0;i<4;i++){
            final int mode=i;
            registry.register(IDS[i],()->new Seal(mode));
        }
        registry.register(ctx.getModEventBus());
        MinecraftForge.EVENT_BUS.register(this);
    }
    @SubscribeEvent public void tooltip(ItemTooltipEvent e){
        if(e.getItemStack().m_41720_() instanceof Seal s){
            e.getToolTip().add(Component.m_237113_("§b"+RULES[s.mode]));
            e.getToolTip().add(Component.m_237113_("§7佩戴于护符栏 · 触发后冷却 6 秒"));
        }
    }
    private void input(ServerPlayer p,Monster mob,int event){
        if(!p.m_6084_()||p.m_5833_())return;
        long tick=p.m_9236_().m_46467_();
        CuriosApi.getCuriosInventory(p).ifPresent(bag->{
            var charm=bag.getCurios().get("charm");
            if(charm==null)return;
            var stacks=charm.getStacks();
            for(int i=0;i<stacks.getSlots();i++){
                if(!(stacks.getStackInSlot(i).m_41720_() instanceof Seal s))continue;
                Chain[] chains=states.computeIfAbsent(p.m_20148_(),id->new Chain[]{new Chain(),new Chain(),new Chain(),new Chain()});
                if(!chains[s.mode].fire(s.mode,tick,event,mob.m_19879_()))continue;
                switch(s.mode){
                    case 0 -> mob.m_20254_(4);
                    case 1 -> {
                        mob.m_7292_(new MobEffectInstance(MobEffects.f_19597_,60,3));
                        mob.m_7292_(new MobEffectInstance(MobEffects.f_19619_,100,0));
                    }
                    case 2 -> p.m_5634_(4f);
                    case 3 -> {
                        p.m_7292_(new MobEffectInstance(MobEffects.f_19609_,80,0));
                        p.m_7292_(new MobEffectInstance(MobEffects.f_19596_,80,1));
                    }
                }
                p.m_5661_(Component.m_237113_("猎印 · "+NAMES[s.mode]),true);
            }
        });
    }
    @SubscribeEvent(priority=EventPriority.LOWEST) public void block(ShieldBlockEvent e){
        if(e.getBlockedDamage()>0 && e.getEntity() instanceof ServerPlayer p &&
            e.getDamageSource().m_7640_() instanceof Monster m)input(p,m,Chain.BLOCK);
    }
    @SubscribeEvent(priority=EventPriority.LOWEST) public void damage(LivingDamageEvent e){
        if(!(e.getAmount()>0))return;
        if(e.getSource().m_7639_() instanceof ServerPlayer p && e.getEntity() instanceof Monster m &&
            e.getSource().m_276093_(DamageTypes.f_268464_))input(p,m,Chain.HIT);
        if(e.getEntity() instanceof ServerPlayer p && e.getSource().m_7639_() instanceof Monster m)
            input(p,m,Chain.HURT);
    }
    @SubscribeEvent(priority=EventPriority.LOWEST) public void death(LivingDeathEvent e){
        if(e.getEntity() instanceof ServerPlayer dead)states.remove(dead.m_20148_());
        if(e.getSource().m_7639_() instanceof ServerPlayer p && e.getEntity() instanceof Monster m)
            input(p,m,Chain.KILL);
    }
    @SubscribeEvent public void remove(CurioChangeEvent e){
        if(e.getEntity() instanceof ServerPlayer p && e.getFrom().m_41720_() instanceof Seal s){
            Chain[] chains=states.get(p.m_20148_());
            if(chains!=null)chains[s.mode].fire(s.mode,p.m_9236_().m_46467_(),Chain.REMOVE,0);
        }
    }
    @SubscribeEvent public void leave(PlayerEvent.PlayerLoggedOutEvent e){
        if(e.getEntity() instanceof ServerPlayer p)states.remove(p.m_20148_());
    }
}
