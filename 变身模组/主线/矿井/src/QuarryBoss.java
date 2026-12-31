package fanshen.mine;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.attributes.Attributes;

final class QuarryBoss {
    static boolean isForeman(LivingEntity entity){
        return Shaft.inside(entity.m_9236_()) && entity.m_19880_().contains(Quarry.ENEMY)
                && entity.m_6095_()==EntityType.f_20458_
                && entity.m_21051_(Attributes.f_22276_).m_22115_()>=56;
    }
}
