package fanshen.mine;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.fml.ModList;

/** 仅在矿监本体死亡时读取对方模组的判定。旧核心缺少查询接口时不给新凭证。 */
final class QuarryProof {
    static boolean active(ServerPlayer player){
        if(player==null)return false;
        try{
            if(!ModList.get().isLoaded("fanshen"))return false;
            return Boolean.TRUE.equals(Class.forName("fanshen.HarvestAccess")
                .getMethod("active",ServerPlayer.class).invoke(null,player));
        }catch(ReflectiveOperationException|LinkageError|RuntimeException ex){
            return false;
        }
    }
    // 清场时只用死亡瞬间的快照。晚装不能补票，卸下也不会撤销已获得的凭证。
    static boolean record(CompoundTag tag,boolean eligible){
        if(!eligible||tag.m_128471_(JourneyData.FOREMAN_GRAFT))return false;
        tag.m_128379_(JourneyData.FOREMAN_GRAFT,true);
        return true;
    }
    static void finish(ServerPlayer player,boolean eligible){
        var tag=JourneyData.data(player);
        if(record(tag,eligible))JourneyData.save(player,tag);
    }
    private QuarryProof(){}
}
