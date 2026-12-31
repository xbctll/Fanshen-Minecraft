package fanshen.mine;

import java.util.*;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.*;
import net.minecraft.server.level.*;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.event.server.ServerStoppedEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/** 只在当前单人的集成服务器上工作。请求只有记录号，传送时再读角色的坐标簿。 */
@Mod.EventBusSubscriber(modid="fanshen_mine")
public final class Waymarks {
    static final String KEY="fanshen.waymarks.v1";
    record Entry(String id,String name,String type,String world,BlockPos pos,String locked){
        boolean own(){return id.startsWith("pin_");}
        String dimension(){return switch(world){
            case "minecraft:overworld"->"主世界";case "minecraft:the_nether"->"下界";case "minecraft:the_end"->"末地";
            case "fanshen_mine:terminus"->"终焉";case "fanshen_mine:hexi"->"河西";case "twilightforest:twilight_forest"->"暮色森林";
            default->Realms.title(world);};}
        String where(){return dimension()+"   "+pos.m_123341_()+"  "+pos.m_123342_()+"  "+pos.m_123343_();}
    }
    record Page(List<Entry> entries,String note,String focus){}
    record Intent(String act,String id,String name,String world){}
    static final Map<UUID,Intent> requests=new ConcurrentHashMap<>();
    static final Map<UUID,Page> pages=new ConcurrentHashMap<>();
    static final Map<UUID,List<Entry>> minimap=new ConcurrentHashMap<>();
    static String dim(ServerPlayer p){return p.m_9236_().m_46472_().m_135782_().toString();}
    static String clean(String text){
        String value=text==null?"":text.strip();
        if(value.isEmpty()||value.codePointCount(0,value.length())>24||value.codePoints().anyMatch(c->c==167||Character.isISOControl(c)||Character.getType(c)==Character.FORMAT))return "";
        return value;
    }
    static void remember(ServerPlayer p,String key,String name){
        if(!p.m_6084_()||Shaft.inside(p.m_9236_())||VoidArena.here(p.m_9236_()))return;
        var tag=JourneyData.data(p);var root=tag.m_128469_(KEY);
        store(root,key,name,dim(p),p.m_20183_());
        tag.m_128365_(KEY,root);JourneyData.save(p,tag);
    }
    static String entrance(String world){
        if("fanshen_mine:hexi".equals(world))return "河西矿井";
        if("fanshen_mine:terminus".equals(world))return "终焉星庭";
        return "";
    }
    static void recordFall(CompoundTag root,String world,BlockPos pos){
        // 新死亡取代旧足迹。副本只能走专用入口，不能把上一次野外死亡留给空手返程。
        root.m_128473_("rescued");
        if(entrance(world).isEmpty())store(root,"fall","上次倒下的地方",world,pos);
        else root.m_128473_("fall");
    }
    static Entry latestFall(CompoundTag root,String lastWorld,BlockPos lastPos,boolean emptyHand){
        if(emptyHand&&root.m_128471_("rescued"))return null;
        Entry fall=get(root,"fall");
        if(fall==null||!entrance(fall.world).isEmpty())return null;
        // 旧版在副本内倒下时没有更新足迹。若原版保留了最近死亡位置，用它核对，绝不用它新建传送点。
        if(lastWorld!=null&&(!fall.world.equals(lastWorld)||!fall.pos.equals(lastPos)))return null;
        return fall;
    }
    static Entry latestFall(ServerPlayer p,CompoundTag root,boolean emptyHand){
        var last=p.m_219759_().orElse(null);
        return latestFall(root,last==null?null:last.m_122640_().m_135782_().toString(),
            last==null?null:last.m_122646_(),emptyHand);
    }
    static boolean finishFall(CompoundTag root,Entry entry,BlockPos dest,String world,BlockPos actual){
        if(dest==null||!dest.equals(actual)||!world.equals(entry.world)||!entry.equals(get(root,"fall")))return false;
        root.m_128379_("rescued",true);
        return true;
    }
    static void store(CompoundTag root,String id,String name,String world,BlockPos pos){
        CompoundTag data=new CompoundTag();data.m_128359_("n",name);data.m_128359_("d",world);data.m_128356_("p",pos.m_121878_());root.m_128365_(id,data);
    }
    static Entry get(CompoundTag root,String id){
        if(!root.m_128441_(id))return null;
        var t=root.m_128469_(id);String world=t.m_128461_("d"),name=clean(t.m_128461_("n"));
        if(!t.m_128441_("p")||ResourceLocation.m_135820_(world)==null||name.isEmpty())return null;
        return new Entry(id,name,id.startsWith("pin_")?"我的传送点":"足迹",world,BlockPos.m_122022_(t.m_128454_("p")),"");
    }
    static List<Entry> list(ServerPlayer p){
        var out=new ArrayList<Entry>();
        var t=JourneyData.data(p);var root=t.m_128469_(KEY);
        boolean inside=Shaft.inside(p.m_9236_()),finale=VoidArena.here(p.m_9236_());
        if(inside||finale){
            String back=inside?Delve.ROOT+"home":JourneyData.P+"origin";
            if(t.m_128441_(back))out.add(new Entry("exit","返回出发地","归途","minecraft:overworld",BlockPos.m_122022_(t.m_128454_(back)),""));
        }
        for(var key:new TreeSet<>(root.m_128431_()))if(key.startsWith("pin_")){
            var e=get(root,key);if(e!=null)out.add(e);
        }
        Entry back=get(root,"back"),fall=latestFall(p,root,false);
        if(back!=null)out.add(back);
        if(fall!=null)out.add(fall);
        BlockPos bed=p.m_8961_();
        if(bed!=null)out.add(new Entry("home","床或重生锚","归途",p.m_8963_().m_135782_().toString(),bed,""));
        out.add(new Entry("spawn","出生地","归途","minecraft:overworld",p.m_20194_().m_129783_().m_220360_(),""));
        boolean mine=t.m_128471_(JourneyData.P+"done.5")||t.m_128471_(JourneyData.P+"done.12");
        out.add(new Entry("hexi","河西矿井 · 制图台","自建建筑","fanshen_mine:hexi",new BlockPos(0,32,0),
            !mine?"先完成猎人出发":inside?"已经在井下":!dim(p).equals("minecraft:overworld")?"回主世界再下井":""));
        String note=!t.m_128471_(JourneyData.P+"done.47")?"先完成第八章裂界前路":
            Mine.get(p,VoidArena.WORM)==0&&Mine.get(p,VoidArena.PACT)==0?"先取得蠕虫的裂界资格":
            !t.m_128471_(JourneyData.P+"done.56")?"查看百炼、终焉两途，完成破开星门":
            !dim(p).equals("minecraft:overworld")?"从主世界开启星庭":"";
        for(boolean flesh:new boolean[]{true,false}){
            var item=Delve.item(flesh?"minecraft:ender_pearl":"minecraft:amethyst_shard",1);
            String missing=!note.isEmpty()?note:p.m_150109_().m_18947_(item.m_41720_())<1?"随身带"+item.m_41786_().getString():"";
            out.add(new Entry(flesh?"feast":"rally","终焉星庭 · "+(flesh?"肢体掠夺":"肉身成圣"),"自建建筑","fanshen_mine:terminus",new BlockPos(0,96,-16),missing));
        }
        Realms.entries(p,out);
        out.addAll(minimap.getOrDefault(p.m_20148_(),List.of()).stream().filter(v->v.world.equals(dim(p))).toList());
        waystones(p,out);
        return List.copyOf(out);
    }
    private static void waystones(ServerPlayer p,List<Entry> out){
        if(!net.minecraftforge.fml.ModList.get().isLoaded("waystones"))return;
        try{
            Class<?> manager=Class.forName("net.blay09.mods.waystones.core.PlayerWaystoneManager");
            Class<?> stone=Class.forName("net.blay09.mods.waystones.api.IWaystone");
            var owned=manager.getMethod("isWaystoneActivated",Player.class,stone);
            for(Object s:(List<?>)manager.getMethod("getWaystones",Player.class).invoke(null,p)){
                if(!(boolean)owned.invoke(null,p,s)||!(boolean)stone.getMethod("isValid").invoke(s))continue;
                var name=clean((String)stone.getMethod("getName").invoke(s));
                var world=((ResourceKey<?>)stone.getMethod("getDimension").invoke(s)).m_135782_().toString();
                var pos=(BlockPos)stone.getMethod("getPos").invoke(s);
                if(!name.isEmpty()&&pos!=null)out.add(new Entry("stone_"+stone.getMethod("getWaystoneUid").invoke(s),name,"传送石碑",world,pos,""));
            }
        }catch(ReflectiveOperationException|LinkageError|RuntimeException ignored){ /* 可选模组升级时，保留内置传送点。 */ }
    }
    static String edit(ServerPlayer p,Intent cmd){
        var t=JourneyData.data(p);var root=t.m_128469_(KEY);
        boolean create=cmd.act.equals("add");
        String id=create?"pin_"+UUID.randomUUID():cmd.id;
        Entry old=create?null:get(root,id);
        if(!create&&(old==null||!old.own()))return "只能编辑自己的传送点";
        String name=clean(cmd.name);
        String tip;
        if(cmd.act.equals("remove")){
            if(!old.name.equals(name))return "记录已变化，请重新选择";
            root.m_128473_(id);tip="已删除记录，原地的建筑保留";
        }else{
            if(name.isEmpty())return "请输入 1 到 24 个字的名称";
            if(create&&(Shaft.inside(p.m_9236_())||VoidArena.here(p.m_9236_())))return "副本请使用内置入口";
            for(var k:root.m_128431_()){
                Entry v=get(root,k);if(v!=null&&v.own()&&!k.equals(id)&&v.name.equalsIgnoreCase(name))return "已有同名传送点，请换个名字";
            }
            if(create&&root.m_128431_().size()>=130)return "传送点已满，请整理旧点";
            store(root,id,name,create?dim(p):old.world,create?p.m_20183_():old.pos);
            tip=create?"已记下 "+name:"已改名为 "+name;
        }
        t.m_128365_(KEY,root);JourneyData.save(p,t);return tip;
    }
    private static boolean footing(ServerLevel world,BlockPos base,boolean recovery){
        if(CompassTravel.solid(world,base))return true;
        if(!recovery)return false;
        // 暮色的硬化树叶是不会自然腐烂的实心方块。仅死亡返程允许在这片树冠落脚。
        var state=world.m_8055_(base);
        return state.m_60819_().m_76178_()&&state.m_60783_(world,base,net.minecraft.core.Direction.UP)
            &&"twilightforest:hardened_dark_leaves".equals(String.valueOf(net.minecraftforge.registries.ForgeRegistries.BLOCKS.getKey(state.m_60734_())));
    }
    static BlockPos landing(ServerLevel world,ServerPlayer p,BlockPos origin){
        return landing(world,p,origin,false);
    }
    private static BlockPos landing(ServerLevel world,ServerPlayer p,BlockPos origin,boolean recovery){
        int y0=Math.max(world.m_141937_()+1,Math.min(world.m_151558_()-3,origin.m_123342_()));
        if(!world.m_6857_().m_61937_(origin))return null;
        for(int r=0;r<=10;r++){
            BlockPos best=null;int price=Integer.MAX_VALUE;
            for(int dx=-r;dx<=r;dx++)for(int dz=-r;dz<=r;dz++){
                if(Math.max(Math.abs(dx),Math.abs(dz))!=r)continue;
                int x=origin.m_123341_()+dx,z=origin.m_123343_()+dz;
                var base=new BlockPos(x,y0,z);
                if(!world.m_6857_().m_61937_(base))continue;
                for(int dy:new int[]{0,1,-1,2,-2,3,-3,4,-4,5,-5,6,-6}){
                    int y=y0+dy;
                    if(y<=world.m_141937_()||y+2>=world.m_151558_()||world.m_46472_()==Level.f_46429_&&y>125)continue;
                    var q=new BlockPos(x,y,z);
                    if(!footing(world,q.m_7495_(),recovery)||!CompassTravel.clear(world,q)||!CompassTravel.clear(world,q.m_7494_()))continue;
                    var box=new AABB(x+.14,y,z+.14,x+.86,y+1.94,z+.86);
                    if(!world.m_45756_(p,box)||!world.m_45976_(Monster.class,box.m_82400_(3.0)).isEmpty())continue;
                    int exits=0;
                    for(int a=0;a<4;a++){
                        var side=q.m_7918_(CompassRule.DIRS[a][0],0,CompassRule.DIRS[a][1]);
                        if(footing(world,side.m_7495_(),recovery)&&CompassTravel.clear(world,side)&&CompassTravel.clear(world,side.m_7494_()))exits++;
                    }
                    int cost=Math.abs(dy)*4+Math.abs(dx)+Math.abs(dz)-exits;
                    if(exits>=1&&cost<price){best=q;price=cost;}
                }
            }
            if(best!=null)return best;
        }
        return null;
    }
    static void go(ServerPlayer p,Entry entry){
        if(entry==null){message(p,"地点已变化，请重新打开指南针");return;}
        if(!entry.locked.isEmpty()){message(p,entry.locked);return;}
        if(!p.m_6084_()||p.m_5833_()||p.m_20159_()||p.m_5803_()){message(p,"请先起身或下坐骑");return;}
        if(entry.id.equals("hexi")){Delve.travelIn(p);return;}
        if(entry.id.equals("feast")||entry.id.equals("rally")){VoidArena.enter(p,entry.id.equals("feast"));return;}
        if(entry.world.startsWith("fanshen_mine:")&&Realms.index(entry.world)<0){message(p,"副本只通过内置入口到达");return;}
        var to=p.m_20194_().m_129880_(ResourceKey.m_135785_(Registries.f_256858_,new ResourceLocation(entry.world)));
        if(to==null){message(p,"该维度未加载");return;}
        int realm=Realms.index(entry.world);
        if(realm>=0){
            String why=Realms.gate(JourneyData.data(p),realm);
            if(!why.isEmpty()){message(p,why);return;}
        }
        if(Mooring.queue(p,to,entry))return;
        BlockPos dest=landing(to,p,Realms.destination(to,entry),entry.id.equals("fall"));
        if(dest==null){message(p,"附近没有可站立并能离开的安全位置，取消传送");return;}
        if(Shaft.inside(p.m_9236_()))Delve.clear(p);
        if(VoidArena.here(p.m_9236_())){VoidArena.cleanup(p);Mine.put(p,JourneyData.P+"fighting",0);}
        remember(p,"back","刚才的出发地");
        p.m_8999_(to,dest.m_123341_()+.5,dest.m_123342_(),dest.m_123343_()+.5,entry.id.startsWith("realm_")?0:p.m_146908_(),0);
        p.m_20334_(0,0,0);p.f_19789_=0;
        if(entry.id.equals("fall")){
            var t=JourneyData.data(p);var root=t.m_128469_(KEY);
            if(!finishFall(root,entry,dest,dim(p),p.m_20183_())){message(p,"未能抵达上次倒下的地点。");return;}
            t.m_128365_(KEY,root);JourneyData.save(p,t);
        }
        Realms.arrival(p,entry);
        if(!entry.id.startsWith("realm_"))message(p,"抵达 "+entry.name+"   "+dest.m_123341_()+"  "+dest.m_123342_()+"  "+dest.m_123343_());
    }
    static void message(ServerPlayer p,String s){p.m_5661_(Component.m_237113_("§6地点簿 §r"+s),false);}
    @SubscribeEvent public static void tick(TickEvent.PlayerTickEvent e){
        if(e.phase!=TickEvent.Phase.END||!(e.player instanceof ServerPlayer p))return;
        UUID id=p.m_20148_();var cmd=requests.remove(id);
        if(cmd==null||!p.m_6084_()||p.m_5833_()||!cmd.world.equals(dim(p)))return;
        if(cmd.act.equals("recover")){
            // 空手只允许返回上次倒下的地点。无需信任客户端传入的位置。
            var root=JourneyData.data(p).m_128469_(KEY);
            var death=latestFall(p,root,true);
            if(!p.m_21205_().m_41619_()||Shaft.inside(p.m_9236_())||VoidArena.here(p.m_9236_()))return;
            if(death==null){message(p,"当前没有未使用的返程机会。");return;}
            go(p,death);return;
        }
        if(!CompassTravel.matches(p.m_21205_()))return;
        if(cmd.act.equals("travel")){
            Entry goal=list(p).stream().filter(v->v.id.equals(cmd.id)).findFirst().orElse(null);
            go(p,goal);pages.remove(id);minimap.remove(id);return;
        }
        String info=Set.of("add","rename","remove").contains(cmd.act)?edit(p,cmd):"";
        pages.put(id,new Page(list(p),info,cmd.name));
    }
    @SubscribeEvent(priority=net.minecraftforge.eventbus.api.EventPriority.LOWEST) public static void death(LivingDeathEvent e){
        if(!(e.getEntity() instanceof ServerPlayer p))return;
        UUID id=p.m_20148_();
        requests.remove(id);pages.remove(id);minimap.remove(id);
        var t=JourneyData.data(p);var root=t.m_128469_(KEY);
        recordFall(root,dim(p),p.m_20183_());
        t.m_128365_(KEY,root);JourneyData.save(p,t);
    }
    @SubscribeEvent public static void tips(PlayerEvent.PlayerLoggedInEvent e){
        if(e.getEntity() instanceof ServerPlayer p)remind(p);
    }
    @SubscribeEvent public static void respawn(PlayerEvent.PlayerRespawnEvent e){
        if(!(e.getEntity() instanceof ServerPlayer p)||e.isEndConquered())return;
        String via=p.m_219759_().map(last->entrance(last.m_122640_().m_135782_().toString())).orElse("");
        if(!via.isEmpty())message(p,"重返"+via+"，请使用地点簿中的副本入口。");
        else remind(p);
    }
    static void remind(ServerPlayer p){
        var root=JourneyData.data(p).m_128469_(KEY);
        if(!Shaft.inside(p.m_9236_())&&!VoidArena.here(p.m_9236_())&&latestFall(p,root,true)!=null)
            message(p,"主手留空，按指南针传送键（默认 Insert），可返回上次倒下的地方一次。");
    }
    @SubscribeEvent public static void leave(PlayerEvent.PlayerLoggedOutEvent e){
        UUID id=e.getEntity().m_20148_();requests.remove(id);pages.remove(id);minimap.remove(id);
    }
    @SubscribeEvent public static void stop(ServerStoppedEvent e){requests.clear();pages.clear();minimap.clear();}
}
