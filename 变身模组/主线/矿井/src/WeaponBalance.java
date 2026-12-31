package fanshen.mine;

import java.util.UUID;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraftforge.event.ItemAttributeModifierEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/** 仅新锻成的主手剑斧生效，交给 Better Combat 按实际攻速播放。 */
@Mod.EventBusSubscriber(modid="fanshen_mine")
public final class WeaponBalance {
    private static final UUID SPEED=UUID.fromString("1f6e199c-a061-4439-b8a7-064887102450");
    @SubscribeEvent public static void speed(ItemAttributeModifierEvent e){
        if(e.getSlotType()!=EquipmentSlot.MAINHAND)return;
        GearRules gear=Arsenal.read(e.getItemStack());
        if(gear==null)return;
        double rate=switch(gear.code){
            case 1 -> .35;
            case 2 -> .34;
            case 3 -> .14;
            default -> 0;
        };
        if(rate>0)e.addModifier(Attributes.f_22283_,new AttributeModifier(SPEED,"fanshen.weapon.tempo",rate,AttributeModifier.Operation.ADDITION));
    }
}
