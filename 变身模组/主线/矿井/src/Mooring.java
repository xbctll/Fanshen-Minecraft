package fanshen.mine;

import java.util.*;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.*;
import net.minecraft.world.level.ChunkPos;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.event.server.ServerStoppedEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/** 区块未就绪时高度图返回世界下界。先申请服务器正常加载地块，再在主线程选址，不阻塞刻循环等待。 */
@Mod.EventBusSubscriber(modid="fanshen_mine")
public final class Mooring {
    private static final TicketType<UUID> LAND=TicketType.m_9465_("fanshen_landfall",UUID::compareTo,800);
    private record Passage(ServerLevel from,ServerLevel to,Waymarks.Entry entry,ChunkPos region,long started,double x,double y,double z,float health){}
    private static final Map<UUID,Passage> crossings=new HashMap<>();
    static boolean ready(ServerLevel level,ChunkPos center){
        var chunks=level.m_7726_();
        for(int i=-2;i<=2;i++)for(int j=-2;j<=2;j++)if(chunks.m_7131_(center.f_45578_+i,center.f_45579_+j)==null)return false;
        return true;
    }
    static boolean queue(ServerPlayer p,ServerLevel target,Waymarks.Entry e){
        UUID id=p.m_20148_();
        release(id);
        if(!e.id().startsWith("realm_"))return false;
        ChunkPos region=new ChunkPos(e.pos());
        if(ready(target,region))return false;
        target.m_7726_().m_8387_(LAND,region,3,id);
        crossings.put(id,new Passage(p.m_284548_(),target,e,region,p.m_9236_().m_46467_(),p.m_20185_(),p.m_20186_(),p.m_20189_(),p.m_21223_()));
        hint(p,"正在找落脚点 · 换下指南针取消");
        return true;
    }
    static void release(UUID id){
        var travel=crossings.remove(id);
        if(travel!=null)travel.to.m_7726_().m_8438_(LAND,travel.region,3,id);
    }
    static void hint(ServerPlayer p,String s){p.m_5661_(Component.m_237113_("§e"+s),true);}
    @SubscribeEvent public static void tick(TickEvent.PlayerTickEvent e){
        if(crossings.isEmpty()||e.phase!=TickEvent.Phase.END||!(e.player instanceof ServerPlayer p))return;
        UUID id=p.m_20148_();var trip=crossings.get(id);if(trip==null)return;
        long age=p.m_9236_().m_46467_()-trip.started;
        if(!p.m_6084_()||p.m_5833_()||p.m_21223_()<trip.health||!CompassTravel.matches(p.m_21205_())||
            p.m_9236_()!=trip.from||p.m_20275_(trip.x,trip.y,trip.z)>36||age>600){
            release(id);if(p.m_6084_())Waymarks.message(p,age>600?"目的地尚未就绪。稍后再试。":"已中止传送。");return;
        }
        if(age%20==0)hint(p,"寻找落脚点 · "+trip.entry.name());
        if(age<2||!ready(trip.to,trip.region))return;
        var entry=Waymarks.list(p).stream().filter(v->v.id().equals(trip.entry.id())).findFirst();
        try{entry.ifPresent(value->Waymarks.go(p,value));}finally{release(id);}
    }
    @SubscribeEvent public static void leave(PlayerEvent.PlayerLoggedOutEvent e){release(e.getEntity().m_20148_());}
    @SubscribeEvent public static void stop(ServerStoppedEvent e){crossings.clear();}
    private Mooring(){}
}
