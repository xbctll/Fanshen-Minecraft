package fanshen.mine;

import java.util.UUID;
import net.minecraft.network.syncher.*;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.projectile.AbstractArrow;
import net.minecraft.world.level.Level;
import net.minecraftforge.event.entity.EntityAttributeCreationEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.registries.*;
import static fanshen.mine.FaunaRules.*;

/** 同一套网络动作协议，五个独立注册的物种。临时相遇不跟随区块存盘。 */
@Mod.EventBusSubscriber(modid="fanshen_mine",bus=Mod.EventBusSubscriber.Bus.MOD)
public final class RealmFauna extends PathfinderMob implements Enemy,NeutralMob {
    static final int SIGNAL=1, ATTACK=2, YOUNG=4, TRUST=8;
    private static final EntityDataAccessor<Integer> ACTION=SynchedEntityData.m_135353_(RealmFauna.class,EntityDataSerializers.f_135028_);
    @SuppressWarnings("unchecked")
    private static final EntityType<RealmFauna>[] TYPES=(EntityType<RealmFauna>[])new EntityType<?>[KINDS.length];
    final int kind;
    UUID host;
    boolean hunted,finished;
    private int anger;
    private UUID attacker;
    // 中立生物接口让法术、借技和万影归刃只对已经迎战该玩家的成体自动索敌。
    // 相遇最长 2400 刻，随离场清理，仇恨不跨场次或写入存档。
    @Override public int m_6784_(){return anger;}
    @Override public void m_7870_(int ticks){anger=Math.max(0,ticks);}
    @Override public UUID m_6120_(){return attacker;}
    @Override public void m_6925_(UUID id){attacker=id;}
    @Override public void m_6825_(){anger=2400;}
    @Override public void m_6710_(LivingEntity target){
        if(target==null||hunted&&target instanceof ServerPlayer p&&p.m_20148_().equals(host))super.m_6710_(target);
    }
    static EntityType<RealmFauna> type(int d){return TYPES[d];}
    @SubscribeEvent public static void register(RegisterEvent e){
        for(int i=0;i<KINDS.length;i++){
            int d=i;var spec=KINDS[d];var id=new ResourceLocation("fanshen_mine",spec.id());
            e.register(ForgeRegistries.Keys.ENTITY_TYPES,id,()->{
                var builder=EntityType.Builder.<RealmFauna>m_20704_((t,l)->new RealmFauna(t,l,d),MobCategory.CREATURE)
                        .m_20699_(spec.width(),spec.height()).m_20716_().m_20698_().m_20702_(6);
                if(d==3)builder.m_20719_();
                return TYPES[d]=builder.m_20712_(id.toString());
            });
        }
    }
    @SubscribeEvent public static void attributes(EntityAttributeCreationEvent e){
        for(int i=0;i<KINDS.length;i++)e.put(type(i),Mob.m_21552_()
            .m_22268_(Attributes.f_22276_,KINDS[i].hp()).m_22268_(Attributes.f_22279_,.24)
            .m_22268_(Attributes.f_22278_,i==3?.85:.25).m_22265_());
    }
    private RealmFauna(EntityType<? extends RealmFauna> type,Level level,int d){
        super(type,level);kind=d;
        m_21530_();m_21553_(false);
        if(airborne())m_20242_(true);
    }
    boolean airborne(){return kind==0||kind==4;}
    @Override protected void m_8097_(){super.m_8097_();m_20088_().m_135372_(ACTION,0);}
    int state(){return m_20088_().m_135370_(ACTION);}
    void signal(int bits){if(state()!=bits)m_20088_().m_135381_(ACTION,bits);}
    boolean young(){return (state()&YOUNG)!=0;}
    @Override public boolean m_6469_(DamageSource src,float amount){
        if(amount<=0||!(src.m_7639_() instanceof ServerPlayer p)||!p.m_20148_().equals(host)||p.m_5833_())return false;
        boolean melee=src.m_7640_()==p&&src.m_276093_(DamageTypes.f_268464_);
        boolean shot=src.m_7640_() instanceof AbstractArrow;
        if(!acceptsHit(young(),finished,hunted,melee,shot))return false;
        float scale=(float)multiplier(kind,(state()&ATTACK)!=0,(state()&SIGNAL)!=0);
        boolean hit=super.m_6469_(src,amount*scale);
        if(hit&&m_6084_()&&!hunted){
            hunted=true;m_6925_(host);m_6825_();m_6710_(p);
        }
        return hit;
    }
}
