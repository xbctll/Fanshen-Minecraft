package fanshen.mine;

import java.util.*;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.*;
import net.minecraft.world.level.levelgen.structure.StructureStart;
import net.minecraftforge.registries.ForgeRegistries;

/** 先亲自拿到线索，再用指南针听方向。只读本座迷宫的房间，不读箱子，不替玩家走迷宫。 */
final class EchoPath {
    record Echo(BlockPos destination,boolean cellar,boolean knights,long until){}
    static final Map<UUID,Echo> traces=new HashMap<>();
    static final String[] WIND={"东","东南","南","西南","西","西北","北","东北"};
    static int direction(double dx,double dz){
        return Math.floorMod((int)Math.round(Math.atan2(dz,dx)*4/Math.PI),8);
    }
    static boolean eligible(ServerPlayer p){
        var t=JourneyData.data(p);
        var stock=t.m_128469_("fanshen.harvest.v1").m_128469_("stock");
        for(String k:stock.m_128431_())if(k.startsWith("twilightforest:minotaur/")&&stock.m_128451_(k)>0)return true;
        for(String name:List.of("maze_map_focus","maze_map","filled_maze_map","filled_ore_map")){
            var item=ForgeRegistries.ITEMS.getValue(new ResourceLocation("twilightforest",name));
            if(item!=null&&p.m_150109_().m_18947_(item)>0)return true;
        }
        return false;
    }
    static void hint(ServerPlayer p,String text){p.m_5661_(Component.m_237113_("§6牛头人迷宫  §r"+text),false);}
    static void start(ServerPlayer p,StructureStart start){
        var id=p.m_20148_();
        if(traces.remove(id)!=null){hint(p,"收起指针，脚步声又远了。");return;}
        if(!eligible(p)){hint(p,"捡到牛头人的遗蜕，或带上迷宫地图核心，再潜行按传送键辨路。");return;}
        BlockPos pit=null,boss=null;
        for(var piece:start.m_73602_()){
            String name=piece.getClass().getSimpleName();
            if(name.equals("MazeRoomExitComponent"))pit=piece.m_73547_().m_162394_();
            else if(name.equals("MazeRoomBossComponent"))boss=piece.m_73547_().m_162394_();
        }
        if(pit==null||boss==null){hint(p,"附近没有能辨认的回声，指针仍可带你回入口。");return;}
        if(Math.hypot(p.m_20185_()-pit.m_123341_(),p.m_20189_()-pit.m_123343_())>175){
            hint(p,"这枚指针认的是另一座迷宫。先重新定位。");return;
        }
        boolean below=Math.abs(p.m_20186_()+1.5-boss.m_123342_())<Math.abs(p.m_20186_()+1.5-pit.m_123342_());
        traces.put(id,new Echo(below?boss:pit,below,false,p.m_9236_().m_46467_()+1800));
        hint(p,below?"风里有股蘑菇汤的味道。往那边找栅栏。":"有风顺着井口往下走。到了下层，再听一遍。");
        p.m_6330_(SoundEvents.f_11871_,SoundSource.PLAYERS,.4f,below?1.24f:.8f);
    }
    static void listen(ServerPlayer p,StructureStart start){
        var id=p.m_20148_();
        if(traces.remove(id)!=null){Waymarks.message(p,"脚步声远了。");return;}
        var adv=p.m_20194_().m_129889_().m_136041_(new ResourceLocation("twilightforest:progress_trophy_pedestal"));
        if(adv==null||!p.m_8960_().m_135996_(adv).m_8193_()){
            Waymarks.message(p,"还听不见回声。先把奖杯放在基座上。");return;
        }
        for(var piece:start.m_73602_()){
            if(!piece.getClass().getSimpleName().equals("StrongholdBossRoomComponent"))continue;
            BlockPos b=piece.m_73547_().m_162394_();
            if(p.m_20275_(b.m_123341_()+.5,b.m_123342_(),b.m_123343_()+.5)>175*175)break;
            traces.put(id,new Echo(b,true,true,p.m_9236_().m_46467_()+1800));
            Waymarks.message(p,"有人在石墙背后列队。跟着铁靴声走，留心上下层。");
            p.m_6330_(SoundEvents.f_12316_,SoundSource.PLAYERS,.47f,.83f);return;
        }
        Waymarks.message(p,"没听见铁靴声，请确认指针认的是这座要塞。");
    }
    static void tick(ServerPlayer p){
        if(traces.isEmpty()||p.f_19797_%12!=0)return;
        var id=p.m_20148_();Echo v=traces.get(id);if(v==null)return;
        var at=v.destination;
        if(!p.m_6084_()||p.m_9236_().m_46467_()>=v.until||!Waymarks.dim(p).equals("twilightforest:twilight_forest")
            ||(!v.cellar&&p.m_20186_()<at.m_123342_()-5)){traces.remove(id);return;}
        var place=CompassTravel.target(p.m_21205_());
        if(place==null)return;
        if(!place.key().m_135815_().equals(v.knights?"knight_stronghold":"labyrinth")){traces.remove(id);return;}
        double x=at.m_123341_()+.5-p.m_20185_(),z=at.m_123343_()+.5-p.m_20189_(),r=Math.hypot(x,z);
        if(r>175){traces.remove(id);return;}
        if(v.knights){
            int dy=at.m_123342_()-p.m_146904_()-2;
            String height=dy>5?"上层":dy< -5?"下层":"同层";
            String heading=r<8?"就在脚边":WIND[direction(x,z)]+"  ·  "+(r<20?"近了":r<42?"能听清了":"还很远");
            p.m_5661_(Component.m_237113_("§6铁靴声  §f"+height+"  "+heading),true);return;
        }
        String path=r<7?(v.cellar?"听见汤锅咕嘟响了。":"脚下有风，小心井口。"):
            WIND[direction(x,z)]+"  ·  "+(r<18?"就在附近":r<42?"越来越近了":"隔了好几道墙");
        p.m_5661_(Component.m_237113_("§b"+(v.cellar?"菌香":"井风")+"   §f"+path),true);
    }
    private EchoPath(){}
}
