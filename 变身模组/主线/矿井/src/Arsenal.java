package fanshen.mine;

import java.util.Arrays;
import java.util.Map;
import java.util.WeakHashMap;
import net.minecraft.ChatFormatting;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.StringTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraftforge.event.entity.living.LivingDamageEvent;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.event.entity.living.LivingEquipmentChangeEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.registries.ForgeRegistries;
import static fanshen.mine.GearRules.*;

@Mod.EventBusSubscriber(modid="fanshen_mine")
public final class Arsenal {
    private static final String MARK="fanshen.battle.seals";
    private static final String GEAR="fanshen.arsenal.v1";
    private static final Map<ServerPlayer,Streak> streaks=new WeakHashMap<>();

    private Arsenal(){}
    public static String[] names(){
        return Arrays.stream(values()).map(r->r.title).toArray(String[]::new);
    }
    public static String base(int index){
        GearRules rule=at(index);
        return rule!=null?rule.base:"minecraft:air";
    }
    public static String[] detail(int index){
        GearRules rule=at(index);
        return rule!=null?rule.detail():new String[]{"没有这张锻造图纸","",""};
    }

    private static ItemStack make(GearRules r){
        ItemStack result=Delve.item(r.base,1);
        result.m_41714_(Component.m_237113_(r.title).m_130940_(r.seals>0?ChatFormatting.LIGHT_PURPLE:ChatFormatting.GOLD));
        result.m_41663_(switch(r){
            case WIND,ANCHOR,RIFT -> Enchantments.f_44977_;
            case LAMP -> Enchantments.f_44969_;
            case LEVEE -> Enchantments.f_44965_;
            case TIDE -> Enchantments.f_44967_;
        },r.level);
        result.m_41663_(Enchantments.f_44986_,2);
        result.m_41784_().m_128405_(GEAR,r.code);
        ListTag lore=new ListTag();
        for(String text:new String[]{"对怪物生效"+r.coolText(),r.effect}){
            var line=Component.m_237113_(text).m_130940_(ChatFormatting.AQUA).m_130938_(s->s.m_131155_(false));
            lore.add(StringTag.m_129297_(Component.Serializer.m_130703_(line)));
        }
        result.m_41698_("display").m_128365_("Lore",lore);
        return result;
    }

    // 菜单校验交由调用处。材料、余额和空间均在服务端现查，不接受客户端报价。
    public static String craft(ServerPlayer p,int index){
        GearRules r=at(index);
        if(r==null)return "没有这张锻造图纸";
        if(p==null || p.m_20194_()==null || !p.m_20194_().m_18695_() || !p.m_6084_() || p.m_5833_())return "当前无法锻造";
        var bag=p.m_150109_();
        var part=ForgeRegistries.ITEMS.getValue(new ResourceLocation(r.part));
        if(part==null)return "找不到图纸材料";
        int ore=Mine.get(p,Delve.ORE),seals=Mine.get(p,MARK);
        int[] stacks=new int[SLOTS];
        for(int i=0;i<SLOTS;i++){
            ItemStack stack=bag.m_8020_(i);
            if(stack.m_150930_(part) && !stack.m_41782_())stacks[i]=stack.m_41613_();
        }
        Plan plan=r.plan(ore,seals,bag.m_36062_(),stacks);
        if(!plan.valid())return plan.error();
        ItemStack result=make(r);
        if(index<3)Moveset.prepare(result,index);
        if(result.m_41619_() || !bag.m_8020_(plan.output()).m_41619_())return "请再试一次";
        // 单次事件内只写原版背包的空槽和预检过的材料槽，避免自动分配覆盖副手或钩子吞物品。
        bag.m_6836_(plan.output(),result);
        for(int i=0;i<SLOTS;i++)if(plan.consume()[i]>0)bag.m_8020_(i).m_41774_(plan.consume()[i]);
        Mine.put(p,Delve.ORE,ore-r.ore);
        if(r.seals>0)Mine.put(p,MARK,seals-r.seals);
        bag.m_6596_();
        return "已打造 "+r.title;
    }

    static GearRules read(ItemStack stack){
        var tag=stack.m_41783_();
        if(stack.m_41619_() || tag==null)return null;
        GearRules r=byCode(tag.m_128451_(GEAR));
        return r!=null && r.base.equals(String.valueOf(ForgeRegistries.ITEMS.getKey(stack.m_41720_())))?r:null;
    }

    // 冷却按角色和装备种类记录。更换另一件同款、换维度或重登不重置冷却。
    private static boolean use(ServerPlayer p,GearRules r){
        var root=p.getPersistentData();
        var data=root.m_128469_(Player.PERSISTED_NBT_TAG);
        String key=GEAR+".ready."+r.code;
        long now=p.m_9236_().m_46467_();
        if(now<data.m_128454_(key))return false;
        data.m_128356_(key,now+r.cooldown);
        root.m_128365_(Player.PERSISTED_NBT_TAG,data);
        return true;
    }
    private static ServerPlayer melee(DamageSource source){
        return source.m_276093_(DamageTypes.f_268464_) && source.m_7640_() instanceof ServerPlayer p &&
            source.m_7639_()==p && p.m_6084_() && !p.m_5833_()?p:null;
    }

    private static void attack(ServerPlayer p,Monster mob,LivingDamageEvent e){
        GearRules r=read(p.m_21205_());
        if(r!=RIFT)streaks.remove(p);
        if(r==WIND && mob.m_21223_()>=mob.m_21233_() && use(p,WIND)){
            p.m_7292_(new MobEffectInstance(MobEffects.f_19596_,40,1));
        }else if(r==ANCHOR && use(p,ANCHOR)){
            mob.m_7292_(new MobEffectInstance(MobEffects.f_19597_,40,2));
        }else if(r==RIFT){
            long now=p.m_9236_().m_46467_();
            Streak before=streaks.getOrDefault(p,Streak.EMPTY);
            Streak next=before.hit(mob.m_20148_(),now);
            if(next==before)return;
            if(next.count()<3){
                streaks.put(p,next);
                return;
            }
            streaks.remove(p);
            if(use(p,RIFT)){
                // 当前伤害事件已完成护甲结算。直接加在此击，避免再触发一次击中或击杀。
                e.setAmount(e.getAmount()+3F);
                p.m_284548_().m_8624_(p,ParticleTypes.f_123808_,false,mob.m_20185_(),
                    mob.m_20186_()+Math.min(1.2,mob.m_20206_()*0.55),mob.m_20189_(),12,0.2,0.2,0.2,0.12);
            }
        }
    }

    @SubscribeEvent(priority=EventPriority.LOWEST)
    public static void damage(LivingDamageEvent e){
        if(!(e.getAmount()>0))return;
        if(e.getEntity() instanceof Monster target){
            ServerPlayer attacker=melee(e.getSource());
            if(attacker!=null)attack(attacker,target,e);
        }else if(e.getEntity() instanceof ServerPlayer p && !p.m_5833_() && e.getSource().m_7639_() instanceof Monster mob){
            if(read(p.m_6844_(EquipmentSlot.LEGS))==LEVEE)e.setAmount(guarded(p.m_21223_(),p.m_21233_(),e.getAmount()));
            if(e.getSource().m_269533_(DamageTypeTags.f_268524_) && read(p.m_6844_(EquipmentSlot.HEAD))==LAMP && use(p,LAMP)){
                mob.m_7292_(new MobEffectInstance(MobEffects.f_19619_,100,0));
            }
        }
    }

    @SubscribeEvent(priority=EventPriority.LOWEST)
    public static void death(LivingDeathEvent e){
        if(e.getEntity() instanceof ServerPlayer dead)streaks.remove(dead);
        if(!(e.getEntity() instanceof Monster))return;
        ServerPlayer p=melee(e.getSource());
        if(p!=null && read(p.m_6844_(EquipmentSlot.FEET))==TIDE && use(p,TIDE)){
            p.m_7292_(new MobEffectInstance(MobEffects.f_19596_,80,1));
            p.m_7292_(new MobEffectInstance(MobEffects.f_19603_,80,0));
        }
    }
    @SubscribeEvent public static void swap(LivingEquipmentChangeEvent e){
        if(e.getEntity() instanceof ServerPlayer p && e.getSlot()==EquipmentSlot.MAINHAND &&
            read(e.getTo())!=RIFT)streaks.remove(p);
    }
    @SubscribeEvent public static void travel(PlayerEvent.PlayerChangedDimensionEvent e){
        if(e.getEntity() instanceof ServerPlayer p)streaks.remove(p);
    }
    @SubscribeEvent public static void logout(PlayerEvent.PlayerLoggedOutEvent e){
        if(e.getEntity() instanceof ServerPlayer p)streaks.remove(p);
    }
}
