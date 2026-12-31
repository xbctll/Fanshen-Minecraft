package fanshen;

import java.net.SocketAddress;
import java.util.UUID;
import java.util.function.Consumer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.Connection;
import net.minecraft.network.PacketListener;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.network.ServerGamePacketListenerImpl;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.event.server.ServerStoppedEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/** 仅在客户端发行环境注册。本机服发布当前主人的身份，页面不提供玩家编号或命令。 */
@Mod.EventBusSubscriber(modid="fanshen",value=Dist.CLIENT)
public final class LocalAction {
    private static volatile LocalAction current;
    private final MinecraftServer server;
    private final ServerPlayer player;
    private final ServerGamePacketListenerImpl link;
    private final UUID id;
    private final SocketAddress peer;

    private LocalAction(MinecraftServer server,ServerPlayer player){
        this.server=server;
        this.player=player;
        link=player.f_8906_;
        id=player.m_20148_();
        peer=link.f_9742_.m_129523_();
    }
    private static boolean owner(MinecraftServer server,ServerPlayer p){
        if(server==null||server.m_6982_()||!server.m_130010_())return false;
        var profile=server.m_236731_();
        return profile!=null&&p.m_20148_().equals(profile.getId())&&server.m_7779_(p.m_36316_());
    }
    private static boolean local(Connection channel,PacketListener listener){
        return channel!=null&&channel.m_129531_()&&channel.m_129536_()&&channel.m_129538_()==listener;
    }
    private static void bind(PlayerEvent event){
        if(!(event.getEntity() instanceof ServerPlayer p))return;
        var server=p.m_20194_();
        if(owner(server,p)&&p.f_8906_!=null&&local(p.f_8906_.f_9742_,p.f_8906_))
            current=new LocalAction(server,p);
    }
    @SubscribeEvent public static void login(PlayerEvent.PlayerLoggedInEvent e){bind(e);}
    @SubscribeEvent public static void respawn(PlayerEvent.PlayerRespawnEvent e){bind(e);}
    @SubscribeEvent public static void travel(PlayerEvent.PlayerChangedDimensionEvent e){bind(e);}
    @SubscribeEvent public static void logout(PlayerEvent.PlayerLoggedOutEvent e){
        var active=current;
        if(active!=null&&active.player==e.getEntity())current=null;
    }
    @SubscribeEvent public static void stop(ServerStoppedEvent e){
        var active=current;
        if(active!=null&&active.server==e.getServer())current=null;
    }

    // true 仅表示已排队。暂停时仍由集成服执行，不等下一次玩家刻，也不在客户端等待结果。
    static boolean submit(Screen origin,Consumer<ServerPlayer> task){
        var mc=Minecraft.m_91087_();
        var active=current;
        if(origin==null||task==null||active==null||!mc.m_18695_()||mc.f_91080_!=origin
            ||!mc.m_91091_()||mc.m_91092_()!=active.server||!active.server.m_130010_())return false;
        var p=mc.f_91074_;
        var client=mc.m_91403_();
        if(p==null||mc.f_91073_==null||p.m_9236_()!=mc.f_91073_||!p.m_6084_()||p.m_5833_()
            ||!active.id.equals(p.m_20148_())||client==null||p.f_108617_!=client)return false;
        var channel=client.m_104910_();
        // 本机连接两端共享同一个临时地址对象，重登后即使角色编号相同也不能复用。
        if(!local(channel,client)||active.peer==null||active.peer!=channel.channel().localAddress())return false;
        int entity=p.m_19879_();
        var dimension=p.m_9236_().m_46472_();
        active.server.execute(()->{
            var actor=active.resolve();
            if(actor!=null&&actor.m_19879_()==entity&&actor.m_9236_().m_46472_()==dimension)task.accept(actor);
        });
        return true;
    }

    private ServerPlayer resolve(){
        if(current!=this||!server.m_18695_()||!server.m_130010_())return null;
        var p=server.m_6846_().m_11259_(id);
        if(p!=player||p.m_20194_()!=server||!id.equals(p.m_20148_())||!owner(server,p)
            ||p.f_8906_!=link||link.f_9743_!=p||!local(link.f_9742_,link)||link.f_9742_.m_129523_()!=peer
            ||p.m_9232_()||p.m_213877_()||!p.m_6084_()||p.m_5833_())return null;
        return p;
    }
}
