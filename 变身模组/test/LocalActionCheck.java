package fanshen;

import java.lang.invoke.MethodHandles;
import java.lang.reflect.Constructor;
import java.lang.reflect.Method;
import java.net.SocketAddress;
import java.util.*;
import java.util.function.Consumer;
import org.objectweb.asm.ClassReader;
import org.objectweb.asm.ClassWriter;
import org.objectweb.asm.Type;
import org.objectweb.asm.commons.ClassRemapper;
import org.objectweb.asm.commons.SimpleRemapper;
import org.objectweb.asm.tree.ClassNode;
import fanshen.FormsScreen.Page;

/** 在内存里执行成品的排队、身份复核和形态页提交分支。用替身隔离游戏对象与最终业务调用。 */
public final class LocalActionCheck {
    private static final UUID OWNER=new UUID(42,1),OTHER=new UUID(42,2);
    private static final SocketAddress ADDRESS=new SocketAddress(){};
    private static int checks;
    private static void check(boolean ok,String message){
        if(!ok)throw new AssertionError(message);
        checks++;
    }

    interface Text {static Text m_237113_(String ignored){return null;}}
    interface Port {SocketAddress localAddress();}
    static final class Wire {
        boolean local=true,open=true;
        SocketAddress address=ADDRESS;
        Link listener;
        boolean m_129531_(){return local;}
        boolean m_129536_(){return open;}
        Link m_129538_(){return listener;}
        SocketAddress m_129523_(){return address;}
        Port channel(){return ()->address;}
    }
    static final class Link {
        Wire f_9742_=new Wire();
        Actor f_9743_;
        List<String> commands=new ArrayList<>();
        Link(){f_9742_.listener=this;}
        Wire m_104910_(){return f_9742_;}
        boolean m_6198_(){return f_9742_.open;}
        void m_246623_(String command){commands.add(command);}
    }
    static final class World {
        Object dimension=OWNER;
        Actor mob;
        Object m_46472_(){return dimension;}
        Actor m_6815_(int id){return mob!=null&&mob.entity==id?mob:null;}
    }
    record Profile(UUID getId){}
    record Event(Actor getEntity,Server getServer){}
    static final class Actor {
        UUID id=OWNER;
        int entity=3;
        boolean dead,removed,spectator,disconnected;
        World world=new World();
        Link f_8906_=new Link(),f_108617_=new Link();
        Actor(){f_8906_.f_9743_=this;}
        Server m_20194_(){return game.server;}
        UUID m_20148_(){return id;}
        int m_19879_(){return entity;}
        World m_9236_(){return world;}
        Profile m_36316_(){return new Profile(id);}
        boolean m_6084_(){return !dead;}
        boolean m_5833_(){return spectator;}
        boolean m_213877_(){return removed;}
        boolean m_9232_(){return disconnected;}
        void m_5661_(Text text,boolean bar){}
    }
    static final class Server {
        Actor player=new Actor();
        Profile owner=new Profile(OWNER);
        boolean running=true,dedicated,thread;
        final ArrayDeque<Runnable> queue=new ArrayDeque<>();
        boolean m_6982_(){return dedicated;}
        boolean m_130010_(){return running;}
        boolean m_18695_(){return thread;}
        Profile m_236731_(){return owner;}
        boolean m_7779_(Profile ignored){return true;} // 故意允许同名，仍须核对主人编号。
        Server m_6846_(){return this;}
        Actor m_11259_(UUID id){
            check(thread,"客户端线程读取了服务端玩家表");
            return player!=null&&id.equals(player.id)?player:null;
        }
        void execute(Runnable action){queue.add(action);}
        void drain(){
            thread=true;
            try{while(!queue.isEmpty())queue.remove().run();}
            finally{thread=false;}
        }
    }
    static class Pane {
        Pane(Text title){}
        void m_7379_(){game.f_91080_=null;}
    }
    static final class Client {
        Server server=new Server();
        Actor f_91074_=new Actor();
        World f_91073_=f_91074_.world;
        Pane f_91080_=new Pane(null);
        boolean local=true;
        static Client m_91087_(){check(!game.server.thread,"服务端回读客户端页面");return game;}
        boolean m_18695_(){return !server.thread;}
        boolean m_91090_(){return local;}
        boolean m_91091_(){return local;}
        Server m_91092_(){return local?server:null;}
        Link m_91403_(){return f_91074_==null?null:f_91074_.f_108617_;}
    }

    private static Client game;
    private static Progress saved;
    private static int choices,grafts,trades;
    static Progress load(Actor p){return Progress.decode(saved.encode());}
    static void tell(Actor p,String text){}
    static void select(Actor p,Species species){
        check(game.server.thread&&p==game.server.player,"形态操作执行对象错误");
        saved.active=species==null?Form.HUMAN:species.legacy();choices++;
    }
    static int graft(Actor p,Form f){check(p==game.server.player&&f==Form.WOLF,"移植对象错误");grafts++;return 1;}
    static Form tradeForm(Actor p){return saved.active;}
    static void exchange(Actor p,int id){check(p==game.server.player&&id==22,"交易对象错误");trades++;}

    private static Class<?> gate;
    private static Constructor<?> page,partner;
    private static Method submit,press;
    private static String name(Class<?> c){return Type.getInternalName(c);}
    private static Class<?> copy(String owner,Map<String,String> map)throws Exception{
        var c=new ClassNode();
        try(var in=Objects.requireNonNull(LocalActionCheck.class.getResourceAsStream("/"+owner+".class"))){
            new ClassReader(in).accept(c,ClassReader.SKIP_DEBUG);
        }
        if(owner.equals("fanshen/FormsScreen")){
            c.methods.removeIf(m->!List.of("<init>","current","submit").contains(m.name));
            c.fields.removeIf(f->f.name.equals("OPEN"));
        }
        c.innerClasses.clear();c.nestMembers=null;c.nestHostClass=null;
        var out=new ClassWriter(0);
        c.accept(new ClassRemapper(out,new SimpleRemapper(map)));
        return MethodHandles.lookup().defineClass(out.toByteArray());
    }
    private static void wire()throws Exception{
        var map=new HashMap<String,String>();
        String prefix=name(LocalActionCheck.class)+"$";
        String forms="fanshen/FormsScreen",local="fanshen/LocalAction";
        map.put(local,prefix+"Gate");
        map.put(forms,prefix+"Menu");
        map.put(forms+"$Partner",prefix+"Partner");
        map.put(forms+"$Request",prefix+"Request");
        for(String cls:List.of("Morph","Kin","WildBook"))map.put("fanshen/"+cls,name(LocalActionCheck.class));
        map.put("net/minecraft/client/Minecraft",name(Client.class));
        map.put("net/minecraft/client/gui/screens/Screen",name(Pane.class));
        map.put("net/minecraft/network/Connection",name(Wire.class));
        map.put("net/minecraft/resources/ResourceKey","java/lang/Object");
        map.put("io/netty/channel/Channel",name(Port.class));
        map.put("com/mojang/authlib/GameProfile",name(Profile.class));
        for(String s:List.of("world/entity/player/Player","world/entity/Entity","server/level/ServerPlayer",
                "client/player/LocalPlayer","world/entity/LivingEntity"))map.put("net/minecraft/"+s,name(Actor.class));
        for(String s:List.of("server/MinecraftServer","client/server/IntegratedServer","server/players/PlayerList"))
            map.put("net/minecraft/"+s,name(Server.class));
        for(String s:List.of("network/PacketListener","server/network/ServerGamePacketListenerImpl","client/multiplayer/ClientPacketListener"))
            map.put("net/minecraft/"+s,name(Link.class));
        for(String s:List.of("client/multiplayer/ClientLevel","world/level/Level"))map.put("net/minecraft/"+s,name(World.class));
        for(String s:List.of("Component","MutableComponent"))map.put("net/minecraft/network/chat/"+s,name(Text.class));
        for(String suffix:List.of("","$PlayerLoggedInEvent","$PlayerRespawnEvent","$PlayerLoggedOutEvent","$PlayerChangedDimensionEvent"))
            map.put("net/minecraftforge/event/entity/player/PlayerEvent"+suffix,name(Event.class));
        map.put("net/minecraftforge/event/server/ServerStoppedEvent",name(Event.class));
        map.put("net/minecraftforge/event/server/ServerLifecycleEvent",name(Event.class));
        gate=copy(local,map);
        submit=gate.getDeclaredMethod("submit",Pane.class,Consumer.class);
        var who=copy(forms+"$Partner",map);
        partner=who.getDeclaredConstructor(int.class,UUID.class);
        copy(forms+"$Request",map);
        var screen=copy(forms,map);
        page=screen.getDeclaredConstructor(Page.class,Form.class,who);page.setAccessible(true);
        press=screen.getDeclaredMethod("submit",Form.class);press.setAccessible(true);
    }

    private static void fire(String method,Actor actor)throws Exception{
        gate.getDeclaredMethod(method,Event.class).invoke(null,new Event(actor,game.server));
    }
    private static void start()throws Exception{
        game=new Client();saved=new Progress();
        fire("login",game.server.player);
    }
    private static boolean queue(Pane origin,Consumer<Actor> action)throws Exception{
        return (boolean)submit.invoke(null,origin,action);
    }
    private static void sessions()throws Exception{
        start();
        var s=game.server;
        var origin=game.f_91080_;
        int[] count={0};
        Consumer<Actor> action=p->{check(s.thread&&s.player==p,"必须在原服线程对主人执行");count[0]++;};
        check(!queue(new Pane(null),action)&&!queue(null,action)&&!queue(origin,null),"失效页面或空任务");
        var wire=game.m_91403_().f_9742_;
        wire.local=false;check(!queue(origin,action),"外部连接");wire.local=true;
        wire.open=false;check(!queue(origin,action),"断线");wire.open=true;
        wire.address=new SocketAddress(){};
        check(!queue(origin,action),"不是同一次本机连接");wire.address=ADDRESS;
        game.f_91074_.id=OTHER;check(!queue(origin,action),"来客冒用");game.f_91074_.id=OWNER;
        check(s.queue.isEmpty(),"拒绝的请求进入队列");
        for(int i=0;i<16;i++)check(queue(origin,action),"暂停时连续提交 "+i);
        check(count[0]==0&&s.queue.size()==16,"意外同步执行或丢请求");
        game.f_91080_=null;s.drain();
        check(count[0]==16,"关页后已排入的任务应继续完成");

        for(String reason:List.of("登出","重登","重生","换维度","停服","来客","断线","已移除","旁观","死亡",
                "实体号","换连接","远端","跨世界","替身","停机中","主人改变")){
            start();
            var server=game.server;
            var actor=server.player;
            check(queue(game.f_91080_,p->{throw new AssertionError("过期任务执行 "+reason);}),"未排队 "+reason);
            switch(reason){
                case "登出"->fire("logout",actor);
                case "重登"->{fire("logout",actor);fire("login",actor);}
                case "重生"->fire("respawn",actor);
                case "换维度"->fire("travel",actor);
                case "停服"->fire("stop",actor);
                case "来客"->actor.id=OTHER;
                case "断线"->actor.f_8906_.f_9742_.open=false;
                case "已移除"->actor.removed=true;
                case "旁观"->actor.spectator=true;
                case "死亡"->actor.dead=true;
                case "实体号"->actor.entity++;
                case "换连接"->actor.f_8906_=new Link();
                case "远端"->actor.f_8906_.f_9742_.local=false;
                case "跨世界"->actor.world.dimension=OTHER;
                case "替身"->server.player=new Actor();
                case "停机中"->server.running=false;
                case "主人改变"->server.owner=new Profile(OTHER);
            }
            server.drain();
        }
        start();
        game.server.dedicated=true;
        fire("stop",game.server.player);fire("login",game.server.player);
        check(!queue(game.f_91080_,p->{}),"独立服不能接管本机入口");
    }
    private static Pane open(Page mode,Form form)throws Exception{
        var mob=game.f_91073_.mob;
        var target=mode==Page.TRADE?partner.newInstance(mob.entity,mob.id):null;
        return game.f_91080_=(Pane)page.newInstance(mode,form,target);
    }
    private static void click(Page mode,Form form)throws Exception{
        var screen=open(mode,form);
        press.invoke(screen,form);
        press.invoke(screen,form);
    }
    private static Actor wolf(){
        var wolf=new Actor();wolf.id=OTHER;wolf.entity=22;return wolf;
    }
    private static void forms()throws Exception{
        start();
        var s=game.server;
        var link=game.m_91403_();
        saved.unlock(Form.WOLF);
        click(Page.FORMS,Form.WOLF);
        saved.known.remove(Form.WOLF);s.drain();
        check(choices==0&&saved.active==Form.HUMAN,"排队后失去解锁仍换形");
        saved.unlock(Form.WOLF);
        click(Page.FORMS,Form.WOLF);s.drain();
        check(choices==1&&saved.active==Form.WOLF,"换形未执行或同页连点");
        s.player.world.mob=wolf();game.f_91073_.mob=wolf();
        click(Page.TRADE,Form.WOLF);
        s.player.world.mob.id=OWNER;s.drain();
        check(trades==0,"旧编号指向另一只同族");
        s.player.world.mob=wolf();
        click(Page.TRADE,Form.WOLF);
        saved.active=Form.HUMAN;s.drain();
        check(trades==0,"交易前已恢复人形");
        saved.active=Form.WOLF;
        click(Page.TRADE,Form.WOLF);s.drain();
        check(trades==1,"正确的交易对象未收到确认");
        click(Page.FORMS,Form.HUMAN);s.drain();
        press.invoke(open(Page.CONFIRM,Form.WOLF),Form.COW);
        check(s.queue.isEmpty(),"确认页替换了移植部位");
        click(Page.CONFIRM,Form.WOLF);s.drain();
        check(choices==2&&saved.active==Form.HUMAN&&grafts==1,"恢复人形或永久移植分流错误");
        var old=open(Page.CONFIRM,Form.WOLF);
        game.f_91074_=new Actor();game.f_91074_.world=game.f_91073_;
        press.invoke(old,Form.WOLF);
        check(s.queue.isEmpty(),"同编号的新登录不能复用旧页");
        fire("logout",s.player);
        click(Page.FORMS,Form.WOLF);
        check(s.queue.isEmpty()&&link.commands.isEmpty()&&game.m_91403_().commands.isEmpty(),"本机拒绝后改发指令");
        var localPage=open(Page.CONFIRM,Form.WOLF);
        game.local=false;
        game.m_91403_().f_9742_.local=false;
        press.invoke(localPage,Form.WOLF);
        check(game.m_91403_().commands.isEmpty(),"已打开的本机页面不能切到远程发指令");
        game.m_91403_().f_9742_.local=true;
        click(Page.CONFIRM,Form.WOLF);
        check(game.m_91403_().commands.isEmpty(),"本机连接尚在时不能降级");
        game.m_91403_().f_9742_.local=false;
        click(Page.FORMS,Form.WOLF);click(Page.CONFIRM,Form.WOLF);click(Page.TRADE,Form.WOLF);
        check(game.m_91403_().commands.equals(List.of("fanshen wolf","fanshen graft wolf","fanshen exchange 22")),
            "远程服务器原有指令发生变化");
    }
    public static void main(String[] args)throws Exception{
        wire();sessions();forms();
        System.out.println("LocalActionCheck OK "+checks+" 项，本机排队、会话隔离、形态、移植与同族目标");
    }
    private LocalActionCheck(){}
}
