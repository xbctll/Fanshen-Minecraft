package fanshen;

import java.util.List;
import net.minecraft.server.level.ServerPlayer;
import static fanshen.OrganRules.*;

/** 矿井仅在确认击杀归属后查询一次。不读界面缓存，也不刷新或修改玩家属性。 */
public final class HarvestAccess {
    public static boolean active(ServerPlayer player){
        if(player==null||!player.m_6084_()||player.m_5833_()||!Morph.human(player))return false;
        var rack=Harvest.read(player);
        return !rack.fitted().isEmpty()&&effective(Harvest.context(player),rack.fitted());
    }
    static boolean effective(Context context,List<Mount> fitted){
        return !resolve(context,fitted).active().isEmpty();
    }
    private HarvestAccess(){}
}
