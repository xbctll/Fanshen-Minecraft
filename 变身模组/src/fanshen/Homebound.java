package fanshen;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.ai.attributes.*;
import net.minecraftforge.event.entity.living.LivingEquipmentChangeEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.common.ForgeMod;

@Mod.EventBusSubscriber(modid="fanshen")
public final class Homebound {
    static int pieces(ServerPlayer p){
        int count=0;
        for(EquipmentSlot slot:new EquipmentSlot[]{EquipmentSlot.HEAD,EquipmentSlot.CHEST,EquipmentSlot.LEGS,EquipmentSlot.FEET}){
            var tag=p.m_6844_(slot).m_41783_();
            if(tag!=null && tag.m_128471_("FanshenHome")) count++;
        }
        return count;
    }
    static void apply(ServerPlayer p, Growth g, boolean human){
        int count=human?pieces(p):0;
        var add=AttributeModifier.Operation.ADDITION;
        Morph.bonus(p,ForgeMod.STEP_HEIGHT_ADDITION.get(),human?PathPower.step(g.training):0,add);
        Morph.bonus(p,Attributes.f_22285_,PathPower.toughness(g.training,count),add);
    }
    @SubscribeEvent public static void change(LivingEquipmentChangeEvent e){
        if(e.getEntity() instanceof ServerPlayer p && e.getSlot().m_20743_()==EquipmentSlot.Type.ARMOR &&
           Kin.cache.containsKey(p.m_20148_())) Morph.apply(p,Morph.VIEW.lookup(p.m_20148_()));
    }
}
