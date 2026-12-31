package fanshen.mine;

import net.bettercombat.api.AttributesContainer;
import net.bettercombat.api.WeaponAttributes;
import net.bettercombat.api.WeaponAttributesHelper;
import net.bettercombat.api.WeaponAttributes.Attack;
import net.bettercombat.api.WeaponAttributes.HitBoxShape;
import net.minecraft.world.item.ItemStack;

import static net.bettercombat.api.WeaponAttributes.HitBoxShape.*;

/** 只在新武器锻成时写入独立招式表，不覆盖其他模组或旧装备。 */
final class Moveset {
    private static Attack cut(String motion,HitBoxShape shape,int angle,double windup,double scale,boolean axe) {
        return new Attack(null,shape,scale,angle,windup,"bettercombat:one_handed_"+motion,
                new WeaponAttributes.Sound(axe?"bettercombat:axe_slash":"bettercombat:sword_slash"),null);
    }

    static AttributesContainer form(int index){
        Attack[] combo=switch(index){
            case 0 -> new Attack[]{
                cut("swipe_horizontal_right",HORIZONTAL_PLANE,110,.38,.90,false),
                cut("slash_horizontal_left",HORIZONTAL_PLANE,130,.43,.96,false),
                cut("uppercut_right",VERTICAL_PLANE,75,.47,1.03,false),
                cut("stab",FORWARD_BOX,0,.40,1.19,false)};
            case 1 -> new Attack[]{
                cut("slash_horizontal_right",HORIZONTAL_PLANE,105,.50,.94,true),
                cut("slash_horizontal_left",HORIZONTAL_PLANE,120,.46,.98,true),
                cut("slam",VERTICAL_PLANE,75,.64,1.26,true)};
            case 2 -> new Attack[]{
                cut("stab",FORWARD_BOX,0,.35,.90,false),
                cut("slash_horizontal_left",HORIZONTAL_PLANE,115,.45,.99,false),
                cut("slam",VERTICAL_PLANE,80,.56,1.13,false)};
            default -> throw new IllegalArgumentException("无对应剑斧动作");
        };
        return new AttributesContainer(null,new WeaponAttributes(index==1?2.55:2.65,null,null,false,index==1?"axe":"sword",combo));
    }
    static void prepare(ItemStack stack,int index){
        stack.m_41784_();
        WeaponAttributesHelper.writeToNBT(stack,form(index));
    }
}
