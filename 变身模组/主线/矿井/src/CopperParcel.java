package fanshen.mine;

import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;

/** 铜匣只交付整份材料。副手、盔甲、背包模组内页都不作为空位。 */
final class CopperParcel {
    static boolean fits(int empty,int berryRoom,int shardRoom){
        return empty>=1+(berryRoom>=1?0:1)+(shardRoom>=4?0:1);
    }
    private static int room(ItemStack have,ItemStack gift){
        return ItemStack.m_150942_(have,gift)?Math.max(0,have.m_41741_()-have.m_41613_()):0;
    }
    static boolean deliver(Inventory bag){
        var berry=Delve.item("minecraft:glow_berries",1);
        var shards=Delve.item("minecraft:amethyst_shard",4);
        var scope=Delve.item("minecraft:spyglass",1);
        int empty=0,berryRoom=0,shardRoom=0;
        var slots=new ItemStack[36];
        for(int i=0;i<slots.length;i++){
            var s=bag.m_8020_(i);
            slots[i]=s;
            if(s.m_41619_())empty++;
            else{
                berryRoom+=room(s,berry);
                shardRoom+=room(s,shards);
            }
        }
        if(!fits(empty,berryRoom,shardRoom))return false;
        // 先在副本上分好每种物品，全部能放入后再一次写入本次变化的格子。
        for(var gift:new ItemStack[]{berry,shards,scope}){
            for(int i=0;i<slots.length&&!gift.m_41619_();i++){
                int add=Math.min(gift.m_41613_(),room(slots[i],gift));
                if(add<=0)continue;
                slots[i]=slots[i].m_41777_();
                slots[i].m_41769_(add);gift.m_41774_(add);
            }
            if(gift.m_41619_())continue;
            int i=0;
            while(i<slots.length&&!slots[i].m_41619_())i++;
            if(i==slots.length)return false;
            slots[i]=gift;
        }
        for(int i=0;i<slots.length;i++)if(slots[i]!=bag.m_8020_(i))bag.m_6836_(i,slots[i]);
        bag.m_6596_();
        return true;
    }
    private CopperParcel(){}
}
