package fanshen.mine;

import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.*;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.effect.*;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.*;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.living.*;
import net.minecraftforge.event.entity.player.ItemTooltipEvent;
import net.minecraftforge.eventbus.api.*;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.registries.*;
import top.theillusivec4.curios.api.CuriosApi;
import top.theillusivec4.curios.api.type.capability.ICurioItem;

@Mod.EventBusSubscriber(modid="fanshen_mine")
public final class Trophies {
    static final String[] IDS={"fang","moss","carapace","plume"};
    static final String[] RULES={"近战命中半血以下的怪物，追加 2 点实伤 · 5 秒",
        "近战击杀后恢复 2 点生命并解除中毒 · 8 秒",
        "盾挡近战时获得 4 秒伤害吸收 · 12 秒","高处坠落时将摔伤降到四分之一 · 10 秒"};
    static final int[] COST={3,5,8,12,16,20,24,30,36,45};
    static final int[] PICKS={0,6,1,7,2,8,3,9,4,5};
    static final String CLAIM="fanshen.bestiary.claims";
    private static final class Charm extends Item implements ICurioItem {
        final int k;
        Charm(int k){super(new Item.Properties().m_41487_(1));this.k=k;}
    }
    @Mod.EventBusSubscriber(modid="fanshen_mine",bus=Mod.EventBusSubscriber.Bus.MOD)
    public static final class TrophyItems {
        @SubscribeEvent public static void registerTrophies(RegisterEvent event){
            for(int i=0;i<IDS.length;i++){
                int n=i;
                event.register(ForgeRegistries.Keys.ITEMS,new ResourceLocation("fanshen_mine",IDS[i]),()->new Charm(n));
            }
        }
    }
    @SubscribeEvent public static void hint(ItemTooltipEvent e){
        if(e.getItemStack().m_41720_() instanceof Charm c){
            e.getToolTip().add(Component.m_237113_("§6万灵谱收藏 · K 护符功能栏"));
            e.getToolTip().add(Component.m_237113_("§b"+RULES[c.k]));
        }
    }
    @SubscribeEvent public static void award(TickEvent.PlayerTickEvent e){
        if(e.phase!=TickEvent.Phase.END||!(e.player instanceof ServerPlayer p)||p.f_19797_%20!=0||p.m_5833_()||!p.m_6084_())return;
        int count=Mine.get(p,"fanshen.bestiary.total"),n=Mine.get(p,CLAIM);
        if(n<0||n>=32)return;
        int need=n<COST.length?COST[n]:45+10*(n-9);
        if(count<need)return;
        if(p.m_150109_().m_36062_()<0){
            if(p.f_19797_%160==0)p.m_5661_(Component.m_237113_("§6万灵谱 · 背包腾出一格即可补领奖励"),true);
            return;
        }
        int index=PICKS[n%PICKS.length];
        ItemStack item=index<6?WildGear.create(index):Delve.item("fanshen_mine:"+IDS[index-6],1);
        var name=item.m_41786_().getString();
        if(!item.m_41619_()&&p.m_150109_().m_36054_(item)){
            Mine.put(p,CLAIM,n+1);
            p.m_5661_(Component.m_237113_("§6万灵谱 · 收录 "+need+" 种   §b"+name+" §f已入包"),false);
            p.m_6330_(SoundEvents.f_11871_,SoundSource.PLAYERS,.8F,1.2F);
        }
    }
    static boolean trigger(ServerPlayer p,int i,int cd){
        if(!p.m_6084_()||p.m_5833_())return false;
        long now=p.m_9236_().m_46467_();
        String key="fanshen.trophy."+IDS[i];
        var root=p.getPersistentData();var tag=root.m_128469_(Player.PERSISTED_NBT_TAG);
        if(now<tag.m_128454_(key))return false;
        boolean active=CuriosApi.getCuriosInventory(p).map(inv->{
            var slot=inv.getCurios().get("charm");if(slot==null)return false;
            var items=slot.getStacks();
            for(int k=0;k<items.getSlots();k++)if(items.getStackInSlot(k).m_41720_() instanceof Charm c&&c.k==i)return true;
            return false;
        }).orElse(false);
        if(!active)return false;
        tag.m_128356_(key,now+cd);root.m_128365_(Player.PERSISTED_NBT_TAG,tag);
        return true;
    }
    @SubscribeEvent public static void fang(LivingDamageEvent e){
        if(e.getAmount()>0&&e.getEntity() instanceof Monster m&&m.m_21223_()<=m.m_21233_()*.5f
          &&e.getSource().m_276093_(DamageTypes.f_268464_)&&e.getSource().m_7640_() instanceof ServerPlayer p
          &&!p.m_7307_(m)&&trigger(p,0,100))e.setAmount(e.getAmount()+2);
    }
    @SubscribeEvent(priority=EventPriority.LOWEST) public static void moss(LivingDeathEvent e){
        if(e.getEntity() instanceof Monster m&&e.getSource().m_276093_(DamageTypes.f_268464_)
          &&e.getSource().m_7640_() instanceof ServerPlayer p&&!p.m_7307_(m)&&trigger(p,1,160)){
            p.m_5634_(2);p.m_21195_(MobEffects.f_19614_);
        }
    }
    @SubscribeEvent(priority=EventPriority.LOWEST) public static void conch(ShieldBlockEvent e){
        if(e.getBlockedDamage()>0&&e.getDamageSource().m_7640_() instanceof Monster&&e.getEntity() instanceof ServerPlayer p
          &&trigger(p,2,240))p.m_7292_(new MobEffectInstance(MobEffects.f_19617_,80,0));
    }
    @SubscribeEvent(priority=EventPriority.LOWEST) public static void plume(LivingFallEvent e){
        if(e.getEntity() instanceof ServerPlayer p&&e.getDistance()>=5&&e.getDamageMultiplier()>0&&trigger(p,3,200))
            e.setDamageMultiplier(e.getDamageMultiplier()*.25F);
    }
}
