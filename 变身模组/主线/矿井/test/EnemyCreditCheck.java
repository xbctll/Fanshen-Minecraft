package fanshen.mine;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.entity.animal.Cow;
import net.minecraft.world.entity.animal.IronGolem;
import net.minecraft.world.entity.monster.*;

/** 用实际实体类检查继承关系，独立覆盖归属过滤和巫妖分身，不生成世界。 */
public final class EnemyCreditCheck {
    public record Lich(boolean isShadowClone){}
    private static int tested;
    private static void check(boolean ok,String text){
        if(!ok)throw new AssertionError(text);
        tested++;
    }
    public static void main(String[] args){
        for(var type:new Class<?>[]{Slime.class,MagmaCube.class,Phantom.class,Zombie.class}){
            check(JourneyData.hostileType(type),"遗漏敌怪 "+type.getSimpleName());
        }
        check(!JourneyData.hostileType(Cow.class)&&!JourneyData.hostileType(IronGolem.class),"误计被动或友善实体");
        CompoundTag flags=new CompoundTag();
        String lich="twilightforest:lich";
        check(!JourneyData.claimDefeat(flags,"minecraft:zombie",new Object(),true),"误计友军");
        check(!JourneyData.claimDefeat(flags,lich,new Lich(true),false),"误计巫妖分身");
        check(!JourneyData.claimDefeat(flags,lich,new Object(),false),"无法识别分身时不可算本体");
        check(!flags.m_128441_(JourneyData.P+"counted"),"无效击杀标记了已结算");
        check(JourneyData.claimDefeat(flags,lich,new Lich(false),false),"遗漏巫妖本体");
        check(!JourneyData.claimDefeat(flags,lich,new Lich(false),false),"重复结算");
        check(JourneyData.claimDefeat(new CompoundTag(),"minecraft:phantom",new Object(),false),"幻翼不等于分身");
        System.out.println("EnemyCreditCheck OK "+tested);
    }
}
