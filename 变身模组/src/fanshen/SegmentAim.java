package fanshen;

import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.*;
import net.minecraft.world.*;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.*;
import net.minecraftforge.common.extensions.IForgeEntity;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;
import net.minecraftforge.eventbus.api.*;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.registries.ForgeRegistries;

/** 九头蛇和末影龙由子碰撞箱受击，命中时交还原首领处理张嘴、断头和伤害折减。 */
@Mod.EventBusSubscriber(modid="fanshen")
public final class SegmentAim {
    record Hit(Entity part,Vec3 point,boolean hydra){}
    private static final String ROAD="fanshen.roadmap.";
    static Hit aim(ServerPlayer p,double reach){
        String realm=p.m_9236_().m_46472_().m_135782_().toString();
        boolean hydra=realm.equals("twilightforest:twilight_forest");
        if(!hydra&&!realm.equals("minecraft:the_end"))return null;
        var eye=p.m_146892_();var dir=p.m_20154_();
        var end=eye.m_82549_(dir.m_82490_(reach));Hit best=null;
        double nearest=reach*reach;
        boolean parentInCone=false;
        for(var mob:p.m_9236_().m_45976_(LivingEntity.class,p.m_20191_().m_82400_(reach+13))){
            if(!mob.m_6084_()||p.m_7307_(mob)||mob.m_7307_(p)||mob.m_20147_()||mob==p)continue;
            IForgeEntity forge=mob;
            if(!forge.isMultipartEntity())continue;
            String key=String.valueOf(ForgeRegistries.ENTITY_TYPES.getKey(mob.m_6095_()));
            if(!key.equals(hydra?"twilightforest:hydra":"minecraft:ender_dragon"))continue;
            if(p.m_20280_(mob)<=reach*reach&&mob.m_146892_().m_82546_(eye).m_82541_().m_82526_(dir)>.91&&p.m_142582_(mob))parentInCone=true;
            var parts=forge.getParts();if(parts==null)continue;
            for(Entity part:parts){
                if(part==null||!part.m_6084_()||!part.m_6087_()||part.m_20205_()<.05f)continue;
                var box=part.m_20191_();
                Vec3 impact=box.m_82390_(eye)?eye:box.m_82400_(.12).m_82371_(eye,end).orElse(null);
                if(impact==null)continue;
                double distance=eye.m_82557_(impact);if(distance>nearest)continue;
                if(p.m_9236_().m_45547_(new ClipContext(eye,impact,ClipContext.Block.COLLIDER,ClipContext.Fluid.NONE,p)).m_6662_()!=HitResult.Type.MISS)continue;
                nearest=distance;best=new Hit(part,impact,hydra);
            }
        }
        if(!parentInCone&&best==null)return null;
        for(var other:p.m_9236_().m_45976_(Monster.class,p.m_20191_().m_82400_(reach))){
            if(other.m_6084_()&&p.m_142582_(other)&&other.m_20191_().m_82371_(eye,end).map(pt->eye.m_82557_(pt)).orElse(Double.MAX_VALUE)<nearest)return null;
        }
        return best!=null?best:new Hit(null,null,hydra);
    }
    static void beam(ServerPlayer p,Hit hit,boolean fire,boolean arc){
        var from=p.m_146892_();var d=hit.point.m_82546_(from);
        for(int i=1;i<=13;i++){
            var a=from.m_82549_(d.m_82490_(i/13.0));
            p.m_284548_().m_8767_(fire?ParticleTypes.f_123744_:arc?ParticleTypes.f_175830_:ParticleTypes.f_123809_,a.f_82479_,a.f_82480_,a.f_82481_,1,.045,.045,.045,.03);
        }
    }
    static void hint(ServerPlayer p,boolean hydra){
        p.m_5661_(Component.m_237113_(hydra?"§6瞄准张开的蛇口，别对着躯干空放。":"§6等龙头压低再出手。"),true);
    }
    @SubscribeEvent(priority=EventPriority.HIGH)
    public static void cast(PlayerInteractEvent.RightClickItem e){
        if(e.getHand()!=InteractionHand.MAIN_HAND||!(e.getEntity() instanceof ServerPlayer p)||p.m_5833_()||!p.m_6084_())return;
        var item=e.getItemStack().m_41720_();
        boolean fire=item==Items.f_42585_,arc=item==Items.f_151049_;
        if(!fire&&!arc&&item!=Items.f_42398_)return;
        var t=WildBook.data(p);long now=p.m_9236_().m_46467_();
        if(t.m_128451_(ROAD+"style")!=2||t.m_128454_(ROAD+"nextSpell")>now||!net.minecraftforge.fml.ModList.get().isLoaded("fanshen_mine"))return;
        Hit hit=aim(p,15);if(hit==null)return;
        e.setCanceled(true);e.setCancellationResult(InteractionResult.SUCCESS);
        if(hit.part==null){hint(p,hit.hydra);return;}
        int casts=t.m_128451_(ROAD+"casts");
        float amount=(fire?9:arc?4:5)+Math.min(3,casts/15);
        var target=((net.minecraftforge.entity.PartEntity<?>)hit.part).getParent();
        float prior=target instanceof LivingEntity mob?mob.m_21223_():0;
        boolean ok=hit.part.m_6469_(p.m_269291_().m_269104_(p,p),amount);
        float dealt=target instanceof LivingEntity mob?prior-mob.m_21223_():0;
        // 首领死亡时其他模组会同步写任务和战利品，结算后重新读取，不能覆盖它们。
        t=WildBook.data(p);
        t.m_128356_(ROAD+"nextSpell",now+(ok?(fire?32:arc?35:17):6));
        if(ok&&dealt>0)t.m_128405_(ROAD+"casts",Math.min(100000,casts+1));
        WildBook.store(p,t);
        beam(p,hit,fire,arc);
        p.m_6330_(SoundEvents.f_12317_,SoundSource.PLAYERS,.68f,dealt>2?1.47f:.68f);
        if(!ok||dealt<=0)hint(p,hit.hydra);
        else p.m_5661_(Component.m_237113_(dealt>2?"§6命中弱点":"§7擦过硬鳞，等它张嘴"),true);
    }
    private SegmentAim(){}
}
