package fanshen.mine;

import java.util.Arrays;
import java.util.UUID;
import net.bettercombat.api.AttributesContainer;
import net.bettercombat.api.WeaponAttributes;
import net.bettercombat.api.WeaponAttributes.Attack;
import net.bettercombat.api.WeaponAttributes.HitBoxShape;
import net.bettercombat.api.WeaponAttributesHelper;
import net.minecraft.ChatFormatting;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.particles.SimpleParticleType;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.StringTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.*;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.effect.*;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.ai.attributes.*;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraftforge.event.ItemAttributeModifierEvent;
import net.minecraftforge.event.entity.living.*;
import net.minecraftforge.eventbus.api.*;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.registries.ForgeRegistries;
import static fanshen.mine.WildRule.*;
import static net.bettercombat.api.WeaponAttributes.HitBoxShape.*;

/** 兽猎套系只认专属标签与实物底材。事件在所属角色的服务端结算。 */
@Mod.EventBusSubscriber(modid="fanshen_mine")
public final class WildGear {
    private static final String TAG="fanshen.wild.gear.v1";
    private static final UUID SPEED=UUID.fromString("dc0a611b-00f4-4322-84c8-71b77d8671b0");
    private static final UUID DAMAGE=UUID.fromString("c7442d30-3c56-4a17-91f7-845c09ef18e2");
    private WildGear(){}

    public static String[] names(){return Arrays.stream(ORDER).map(r->r.name).toArray(String[]::new);}
    public static String base(int i){return at(i)==null?"minecraft:air":at(i).base;}
    public static String[] detail(int i){
        return at(i)==null?new String[]{"未知装备","",""}:at(i).description.clone();
    }
    public static ItemStack create(int i){
        WildRule r=at(i);
        if(r==null)return ItemStack.f_41583_;
        ItemStack s=Delve.item(r.base,1);
        if(s.m_41619_())return s;
        s.m_41714_(Component.m_237113_(r.name).m_130940_(ChatFormatting.LIGHT_PURPLE));
        s.m_41784_().m_128405_(TAG,i+1);
        s.m_41663_(Enchantments.f_44986_,3);
        if(r==FORK)s.m_41663_(Enchantments.f_44955_,2);
        if(r==PLATE)s.m_41663_(Enchantments.f_44965_,2);
        if(r==BOOTS)s.m_41663_(Enchantments.f_44967_,3);
        ListTag lore=new ListTag();
        for(String text:r.description){
            var line=Component.m_237113_(text).m_130940_(ChatFormatting.AQUA).m_130938_(style->style.m_131155_(false));
            lore.add(StringTag.m_129297_(Component.Serializer.m_130703_(line)));
        }
        s.m_41698_("display").m_128365_("Lore",lore);
        if(i<3)WeaponAttributesHelper.writeToNBT(s,combo(r));
        return s;
    }

    private static Attack swing(String motion,HitBoxShape box,int arc,double start,double multiplier,String sound){
        return new Attack(null,box,multiplier,arc,start,"bettercombat:"+motion,
                new WeaponAttributes.Sound("bettercombat:"+sound),null);
    }
    private static AttributesContainer combo(WildRule r){
        WeaponAttributes a=switch(r){
            case FORK -> new WeaponAttributes(3.3,"",null,false,"trident",new Attack[]{
                swing("one_handed_stab",FORWARD_BOX,0,.36,.88,"sword_slash"),
                swing("one_handed_uppercut_right",VERTICAL_PLANE,65,.42,.94,"sword_slash"),
                swing("one_handed_stab",FORWARD_BOX,0,.47,1.12,"sword_slash")});
            case REAP -> new WeaponAttributes(3.05,"bettercombat:pose_two_handed_scythe",null,true,"scythe",new Attack[]{
                swing("two_handed_slash_horizontal_left",HORIZONTAL_PLANE,140,.42,.94,"scythe_slash"),
                swing("two_handed_spin",HORIZONTAL_PLANE,190,.48,.90,"scythe_slash"),
                swing("two_handed_slash_horizontal_right",HORIZONTAL_PLANE,150,.47,1.15,"scythe_slash")});
            case MAUL -> new WeaponAttributes(2.7,"bettercombat:pose_two_handed_heavy",null,true,"hammer",new Attack[]{
                swing("two_handed_slash_vertical_left",VERTICAL_PLANE,80,.53,.95,"hammer_slam"),
                swing("two_handed_slash_horizontal_right",HORIZONTAL_PLANE,115,.52,.98,"hammer_slam"),
                swing("two_handed_slam_heavy",VERTICAL_PLANE,85,.61,1.24,"hammer_slam")});
            default -> throw new IllegalArgumentException("防具没有武器动作");
        };
        return new AttributesContainer(null,a);
    }

    private static WildRule worn(ItemStack s){
        if(s.m_41619_() || !s.m_41782_())return null;
        int code=s.m_41783_().m_128451_(TAG);
        if(code==0)return null;
        return read(code,String.valueOf(ForgeRegistries.ITEMS.getKey(s.m_41720_())));
    }

    @SubscribeEvent public static void stats(ItemAttributeModifierEvent e){
        if(e.getSlotType()!=EquipmentSlot.MAINHAND)return;
        WildRule r=worn(e.getItemStack());
        if(r!=FORK && r!=REAP && r!=MAUL)return;
        // 以原版底材的面板为基准，避免工具当武器时继承锄头的高攻速、低伤害。
        e.addModifier(Attributes.f_22283_,new AttributeModifier(SPEED,"fanshen.wild.tempo",
                r==FORK?.25:r==REAP?-2.5:-.1,AttributeModifier.Operation.ADDITION));
        if(r!=FORK)e.addModifier(Attributes.f_22281_,new AttributeModifier(DAMAGE,"fanshen.wild.force",
                r==REAP?6:4,AttributeModifier.Operation.ADDITION));
    }

    private static boolean ready(ServerPlayer p,WildRule r,boolean commit){
        var root=p.getPersistentData();
        var data=root.m_128469_(Player.PERSISTED_NBT_TAG);
        String key=TAG+".ready."+r.name();
        long now=p.m_9236_().m_46467_();
        if(!WildRule.ready(now,data.m_128454_(key)))return false;
        if(commit){
            data.m_128356_(key,now+r.cooldown);
            root.m_128365_(Player.PERSISTED_NBT_TAG,data);
        }
        return true;
    }
    private static boolean enemy(ServerPlayer p,Monster m){
        return p.m_6084_() && !p.m_5833_() && m.m_9236_()==p.m_9236_() &&
                !p.m_7307_(m) && !m.m_7307_(p) && !(m instanceof NeutralMob) && m.m_6095_()!=EntityType.f_20511_;
    }
    private static ServerPlayer melee(DamageSource d){
        return d.m_276093_(DamageTypes.f_268464_) && d.m_7640_() instanceof ServerPlayer p && d.m_7639_()==p?p:null;
    }
    private static void impact(ServerPlayer p,LivingEntity where,SimpleParticleType particle,SoundEvent fx,float pitch){
        p.m_284548_().m_8624_(p,particle,false,where.m_20185_(),
                where.m_20186_()+Math.min(1.3,where.m_20206_()*.5),where.m_20189_(),9,.25,.18,.25,.065);
        p.m_6330_(fx,SoundSource.PLAYERS,.4F,pitch);
    }

    @SubscribeEvent(priority=EventPriority.LOWEST)
    public static void strike(LivingDamageEvent e){
        if(!(e.getAmount()>0))return;
        var d=e.getSource();
        if(e.getEntity() instanceof Monster m){
            ServerPlayer p=melee(d);
            if(p==null || !enemy(p,m))return;
            WildRule r=worn(p.m_21205_());
            if(r==FORK && range(p.m_20280_(m)) && ready(p,r,true)){
                e.setAmount(e.getAmount()+2);
                impact(p,m,ParticleTypes.f_175830_,SoundEvents.f_12514_,1.15F);
            }else if(r==MAUL && falling((float)p.m_20184_().f_82480_,p.m_20096_(),p.m_20072_(),
                    p.m_20159_(),p.m_21255_()||p.m_150110_().f_35935_,p.m_6147_())&&ready(p,r,true)){
                e.setAmount(e.getAmount()+3);
                impact(p,m,ParticleTypes.f_123797_,SoundEvents.f_12057_,.8F);
            }
        }else if(e.getEntity() instanceof ServerPlayer p && d.m_7640_() instanceof Monster m && d.m_7639_()==m
                && enemy(p,m) && worn(p.m_6844_(EquipmentSlot.CHEST))==PLATE &&
                absorb(e.getAmount())<e.getAmount() && ready(p,PLATE,true)){
            e.setAmount(absorb(e.getAmount()));
            impact(p,p,ParticleTypes.f_175830_,SoundEvents.f_11744_,.78F);
        }
    }

    @SubscribeEvent(priority=EventPriority.LOWEST)
    public static void block(ShieldBlockEvent e){
        if(e.getBlockedDamage()>0 && e.getEntity() instanceof ServerPlayer p &&
                e.getDamageSource().m_7640_() instanceof Monster m && enemy(p,m) &&
                p.m_21254_() && worn(p.m_21211_())==SHELL && ready(p,SHELL,true)){
            m.m_147240_(.60,p.m_20185_()-m.m_20185_(),p.m_20189_()-m.m_20189_());
            m.m_7292_(new MobEffectInstance(MobEffects.f_19613_,60,0));
            impact(p,m,ParticleTypes.f_123808_,SoundEvents.f_12346_,.72F);
        }
    }

    @SubscribeEvent(priority=EventPriority.LOWEST)
    public static void kill(LivingDeathEvent e){
        ServerPlayer p=melee(e.getSource());
        if(p==null || !(e.getEntity() instanceof Monster source) || !enemy(p,source))return;
        if(worn(p.m_6844_(EquipmentSlot.FEET))==BOOTS && p.m_36324_().m_38702_()<20 && ready(p,BOOTS,true)){
            p.m_36324_().m_38707_(2,.2F);
            impact(p,p,ParticleTypes.f_123748_,SoundEvents.f_11871_,1.35F);
        }
        if(worn(p.m_21205_())!=REAP || !ready(p,REAP,false))return;
        int count=0;
        for(Monster other:p.m_9236_().m_45976_(Monster.class,source.m_20191_().m_82400_(4))){
            if(other==source || !other.m_6084_() || !enemy(p,other) || source.m_20280_(other)>16 ||
                    other.m_5448_()!=p || !p.m_142582_(other))continue;
            other.m_7292_(new MobEffectInstance(MobEffects.f_19597_,60,1));
            if(++count==4)break;
        }
        if(count>0){
            ready(p,REAP,true);
            impact(p,source,ParticleTypes.f_123766_,SoundEvents.f_12317_,.85F);
        }
    }
}
