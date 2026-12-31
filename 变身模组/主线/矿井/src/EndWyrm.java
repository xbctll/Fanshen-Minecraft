package fanshen.mine;

import net.minecraft.network.syncher.*;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.*;
import net.minecraft.world.level.Level;
import net.minecraftforge.event.entity.EntityAttributeCreationEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.registries.*;

@Mod.EventBusSubscriber(modid="fanshen_mine",bus=Mod.EventBusSubscriber.Bus.MOD)
public final class EndWyrm extends Husk {
    private static final ResourceLocation ID=new ResourceLocation("fanshen_mine:dragon_emperor");
    private static EntityType<EndWyrm> type;
    private static final EntityDataAccessor<Integer> POSE=SynchedEntityData.m_135353_(EndWyrm.class,EntityDataSerializers.f_135028_);
    private static final EntityDataAccessor<Float> TARGET_X=SynchedEntityData.m_135353_(EndWyrm.class,EntityDataSerializers.f_135029_);
    private static final EntityDataAccessor<Float> TARGET_Z=SynchedEntityData.m_135353_(EndWyrm.class,EntityDataSerializers.f_135029_);
    public static EntityType<EndWyrm> type(){return type;}
    @SubscribeEvent public static void registerWyrm(RegisterEvent e){
        e.register(ForgeRegistries.Keys.ENTITY_TYPES,ID,()->type=EntityType.Builder.<EndWyrm>m_20704_(EndWyrm::new,MobCategory.MONSTER)
            .m_20699_(11,9).m_20719_().m_20716_().m_20698_().m_20702_(8).m_20712_(ID.toString()));
    }
    @SubscribeEvent public static void attributes(EntityAttributeCreationEvent e){
        e.put(type,Zombie.m_34328_().m_22268_(Attributes.f_22287_,0).m_22268_(Attributes.f_22276_,920)
            .m_22268_(Attributes.f_22284_,10).m_22268_(Attributes.f_22278_,1)
            .m_22268_(Attributes.f_22281_,12).m_22268_(Attributes.f_22279_,0).m_22265_());
    }
    public EndWyrm(EntityType<? extends Husk> type,Level level){
        super(type,level);
        m_21557_(true);m_20242_(true);m_21530_();m_20225_(true);
        m_21553_(false);m_6863_(false);
    }
    @Override protected void m_8097_(){
        super.m_8097_();
        m_20088_().m_135372_(POSE,1);
        m_20088_().m_135372_(TARGET_X,.5f);
        m_20088_().m_135372_(TARGET_Z,.5f);
    }
    public void aim(float x,float z){m_20088_().m_135381_(TARGET_X,x);m_20088_().m_135381_(TARGET_Z,z);}
    public float aimX(){return m_20088_().m_135370_(TARGET_X);}
    public float aimZ(){return m_20088_().m_135370_(TARGET_Z);}
    public int move(){return m_20088_().m_135370_(POSE)>>1&7;}
    public boolean exposed(){return (m_20088_().m_135370_(POSE)&1)!=0;}
    public float wind(){return (m_20088_().m_135370_(POSE)>>4)/1000f;}
    public int stage(){return m_21223_()<=m_21233_()*.32?3:m_21223_()<=m_21233_()*.66?2:1;}
    public void pose(int move,float wind,boolean open){
        int bits=(open?1:0)|(move&7)<<1|Math.round(Math.max(0,Math.min(1,wind))*1000)<<4;
        if(m_20088_().m_135370_(POSE)!=bits)m_20088_().m_135381_(POSE,bits);
    }
    @Override public boolean m_6094_(){return false;}
    @Override public boolean m_5801_(){return false;}
    @Override public boolean m_6469_(DamageSource source,float amount){
        if(!(source.m_7639_() instanceof net.minecraft.server.level.ServerPlayer p)||p.m_5833_()||
            !VoidArena.here(p.m_9236_())||!VoidArena.owned(p,this))return false;
        // 法术、武器和形态共享龙鳞减伤，避免单次异常数值跳过所有阶段。
        return super.m_6469_(source,Math.min(48,amount*(exposed()?1:.40f)*VoidArena.bonus(p)));
    }
}
