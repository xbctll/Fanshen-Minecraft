package fanshen.mine;

import java.util.*;
import java.util.function.BiPredicate;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.*;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.*;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;
import net.minecraftforge.event.level.BlockEvent;
import net.minecraftforge.event.level.ExplosionEvent;
import net.minecraftforge.event.level.PistonEvent;
import net.minecraftforge.eventbus.api.*;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.server.ServerLifecycleHooks;
import org.joml.Vector3f;
import static fanshen.mine.VaultPlans.*;
import static fanshen.mine.Realms.key;

/** 遗迹归世界，线索、机关和答谢归各自的玩家。旧据点的数据格式不变。 */
@Mod.EventBusSubscriber(modid="fanshen_mine")
public final class RealmVault {
    static final String[] NAME={"回水船坞","百窑风井","栖羽雪桥","换火车间","失轨天仪"};
    private static final String[] INSCRIPTION={
        "船娘拿刀刻了两道水痕。「两边都到第二道，才好抬我爹的船。」",
        "窑工的手印从见天的井口，一路蹭到两道白箍的窑边。",
        "小的先过。桥板边一盏灯、两盏灯、三盏灯，雪里还有半枚脚印。",
        "「我守铜风轮，你看中间那把锤。锤响了，再开蓝轮放水。」",
        "学徒在石板背面抄了两行。西轨转到第三星，东轨停在第一星。"};
    private static final String[] END={
        "水退到龙骨以下，船底露出两只小小的鞋印。",
        "窑门里整整齐齐，码着一百只写了人名的饭碗。",
        "风停了。桥的另一头，两行蹄印一深一浅，拐进了松林。",
        "水汽一散，铁砧上留着一把没开刃的剃刀。师父说他明早就要用。",
        "最后一点星光落在铜盘背面。那一处用歪歪扭扭的字刻了个「家」。"};
    private static final String[] GIFT={"prismarine_shard","gold_ingot","packed_ice","blaze_powder","chorus_fruit"};
    private static final String[] GIFT_NAME={"海晶碎片","金锭","浮冰","烈焰粉","紫颂果"};
    static final int[] GOAL={4,2,3,3,7};
    private static final DustParticleOptions[] SPARK={
        color(.14f,.96f,.87f),color(1,.72f,.08f),color(.58f,.9f,1),color(1,.32f,.08f),color(.86f,.5f,1)};
    private static DustParticleOptions color(float r,float g,float b){
        return new DustParticleOptions(new Vector3f(r,g,b),1.2f);
    }
    // 全部中心位于区块内部，最远的拱顶、桥栏仍在 Mooring 准备的 5×5 区块内。
    static int x(int d){return 248+64*d;}
    static int z(int d){return 168-32*d;}
    private static BlockPos at(int d,int y,Cell c){return new BlockPos(x(d)+c.x(),y+c.y(),z(d)+c.z());}
    static String id(int d){return "realm_vault_"+d;}
    static boolean matches(Waymarks.Entry e){
        int d=Realms.index(e.world());
        return d>=0&&id(d).equals(e.id());
    }
    static void entries(CompoundTag t,List<Waymarks.Entry> out){
        // 地点簿是打开时的快照。抵达和点击时再取本界的服务端时间。
        var server=ServerLifecycleHooks.getCurrentServer();
        for(int d=0;d<NAME.length;d++){
            var level=server==null?null:server.m_129880_(ResourceKey.m_135785_(Registries.f_256858_,new ResourceLocation(Realms.world(d))));
            String info=level==null?"":status(t,d,level.m_46467_());
            if(info.isEmpty())info=t.m_128451_(key(d,"clue"))>0?"碑文已读 · 高台心灯":"遗迹 · 空手读门碑";
            out.add(new Waymarks.Entry(id(d),Realms.TITLE[d]+" · "+NAME[d],info,Realms.world(d),
                new BlockPos(x(d),0,z(d)),Realms.gate(t,d)));
        }
    }
    private static final class Site extends SavedData {
        int height;
        boolean built;
        static Site load(CompoundTag t){
            Site s=new Site();s.built=t.m_128441_("floor");s.height=t.m_128451_("floor");return s;
        }
        @Override public CompoundTag m_7176_(CompoundTag t){
            if(built)t.m_128405_("floor",height);
            return t;
        }
        private static final String DATA="fanshen_vault_v1";
        static Site get(ServerLevel l){
            return l.m_8895_().m_164861_(Site::load,Site::new,DATA);
        }
        private static boolean clear(ServerLevel l,int d,int y,Map<Cell,String> plan){
            for(Cell c:plan.keySet())if(c.y()>=0&&!l.m_46859_(at(d,y,c)))return false;
            return true;
        }
        // 烬海使用原版下界噪声，最高非空气面是基岩顶。先在顶下的自然洞穴里试放。
        private static int cavern(ServerLevel l,Map<Cell,String> plan){
            int upper=Math.min(96,l.m_151558_()-27);
            search:for(int y=upper;y>=40;y--){
                for(int dx=-20;dx<=20;dx+=10)for(int dz=-20;dz<=20;dz+=10)
                    if(!l.m_46859_(new BlockPos(x(3)+dx,y+2,z(3)+dz)))continue search;
                if(!clear(l,3,y,plan))continue;
                for(Cell c:plan.keySet())if(c.y()==0||c.y()==4&&c.z()>=14)
                    for(int h=1;h<=3;h++)if(!l.m_46859_(at(3,y+h,c)))continue search;
                return y;
            }
            return -1;
        }
        boolean ready(ServerLevel l,int d){
            if(built)return true;
            if(!Mooring.ready(l,new ChunkPos(new BlockPos(x(d),0,z(d)))))return false;
            // 选最高实物上方的空间。只往空气里建，不掏地形、不覆盖旧屋或箱子。
            int y=d==4?62:64;
            for(int a=-27;a<=27;a++)for(int c=-27;c<=27;c++){
                if(!l.m_6857_().m_61937_(new BlockPos(x(d)+a,64,z(d)+c)))return false;
                y=Math.max(y,l.m_6924_(Heightmap.Types.WORLD_SURFACE,x(d)+a,z(d)+c));
            }
            var plan=VaultPlans.draw(d);
            if(d==3){
                int cave=cavern(l,plan);
                if(cave>=0)y=cave;
                else plan=VaultPlans.casing(plan);
            }
            if(y+26>=l.m_151558_()||!clear(l,d,y,plan))return false;
            for(var tile:plan.entrySet())Haven.Mason.place(l,at(d,y,tile.getKey()),tile.getValue());
            // 脚柱在起伏地形与岛边逐根收短，遇到实物即停止。
            for(int a:new int[]{-15,-5,5,15})for(int c:new int[]{-9,0,9}){
                for(int h=4;h<=24;h++){
                    BlockPos foot=new BlockPos(x(d)+a,y-h,z(d)+c);
                    if(!l.m_46859_(foot))break;
                    Haven.Mason.place(l,foot,Haven.SETS[d][h==6?2:1]);
                }
            }
            height=y;built=true;m_77762_();
            return true;
        }
    }
    static BlockPos destination(ServerLevel l,Waymarks.Entry e){
        int d=Realms.index(e.world());
        var site=Site.get(l);
        // 无法建造时交给地点簿的世界边界检查取消，不能把玩家送入空中。
        if(!site.ready(l,d))return new BlockPos(31000000,0,31000000);
        return at(d,site.height,LAND);
    }
    static BlockPos habitat(ServerLevel l,int d,int side){
        if(d<0||d>=NAME.length||side<0||side>=NESTS.length||
            !Realms.world(d).equals(l.m_46472_().m_135782_().toString()))return null;
        Site site=Site.get(l);
        if(!site.built)return null;
        var feet=at(d,site.height,NESTS[side]);
        if(!l.m_46805_(feet)||!CompassTravel.solid(l,feet.m_7495_()))return null;
        for(int j=0;j<3;j++)if(!l.m_46859_(feet.m_7918_(0,j,0)))return null;
        return feet;
    }
    static void arrive(ServerPlayer p,int d){
        var t=JourneyData.data(p);
        if(t.m_128451_(key(d,"visit"))>0){
            String hint=status(t,d,p.m_284548_().m_46467_());
            if(!hint.isEmpty())flash(p,hint);
            return;
        }
        t.m_128405_(key(d,"in"),1);t.m_128405_(key(d,"visit"),1);
        JourneyData.save(p,t);
        Realms.tell(p,NAME[d]+" · 门前的碑还留着字。");
    }
    static int turn(int d,int state,int dial){
        if(state==GOAL[d]||dial<0||dial>2)return state;
        return switch(d){
            // 左闸升水，右闸泄水，回绕时只改本侧。
            case 0->dial==0?state/3*3+(state+1)%3:dial==2?(state+3)%9:state;
            case 1->dial==1?1:state==1&&dial==2?2:0;
            // 雪桥和车间依次触发三处。停在上一块踏板或按住刚用过的轮，不重复计步。
            case 2,3->{
                if(dial==state)yield state+1;
                if(dial==state-1)yield state;
                yield dial==0?1:0;
            }
            case 4->dial==0?state/4*4+(state+1)%4:dial==2?(state+4)%16:state;
            default->throw new IllegalArgumentException("未知界域");
        };
    }
    static String readout(int d,int state){
        if(state==GOAL[d])return "高台心灯已亮，空手右击领取。";
        return switch(d){
            case 0->"西闸水位 "+(1+state%3)+"　东闸水位 "+(3-state/3);
            case 1->state==1?"手里捧着一簇日光。":"一点冷灰从指缝里漏了下去。";
            case 2->state==0?"雪盖住了脚印。":"脚底响了第"+state+"声。";
            case 3->state==1?"铜轮送风，锤头抬起来了。":state==2?"趁热，开水。":"火熄了。铜轮又停在原处。";
            default->"西轨 "+(state%4)+" 星　东轨 "+(state/4)+" 星";
        };
    }
    private static final long INTERVAL=24000;
    static long remaining(boolean paid,long last,long now){
        if(!paid)return 0;
        // 旧档时钟回退时也要等到上次领取后的第 24000 刻。避免直接相加溢出。
        if(now<last){
            long gap=last-now;
            return gap<0||gap>Long.MAX_VALUE-INTERVAL?Long.MAX_VALUE:gap+INTERVAL;
        }
        long elapsed=now-last;
        return elapsed<0?0:Math.max(0,INTERVAL-elapsed);
    }
    static boolean due(boolean paid,long last,long now){return remaining(paid,last,now)==0;}
    private static long remaining(CompoundTag t,int d,long now){
        return remaining(t.m_128451_(key(d,"vault"))>0,t.m_128454_(key(d,".vault.paid")),now);
    }
    private static String duration(long ticks){
        long seconds=1+(ticks-1)/20;
        if(seconds%60==0)return seconds/60+"分钟";
        return (seconds>=60?seconds/60+"分":"")+seconds%60+"秒";
    }
    static String status(CompoundTag t,int d,long now){
        int step=t.m_128451_(key(d,".vault.step"));
        long left=remaining(t,d,now);
        if(left>0){
            String time=duration(left);
            if(step==GOAL[d])return "心灯已亮，"+time+"后可领。";
            return step==0?"已领过，"+time+"后可再解。":"进度已保留，"+time+"后可继续。";
        }
        if(step==GOAL[d])return readout(d,step);
        return step==0&&t.m_128451_(key(d,"vault"))>0?"机关已复位，可再解一次。":"";
    }
    enum Claim {
        UNLIT, COOLING, FULL, FIRST(3,30), REPEAT(1,0);
        final int count,xp;
        Claim(){this(0,0);}
        Claim(int count,int xp){this.count=count;this.xp=xp;}
    }
    // 只有整份回礼入包后才销掉本次解谜进度，满包时保留已亮的心灯供重试。
    static Claim claim(CompoundTag t,int d,long now,BiPredicate<String,Integer> deliver){
        String done=key(d,"vault"),slot=key(d,".vault.step");
        if(remaining(t,d,now)>0)return Claim.COOLING;
        if(t.m_128451_(key(d,"clue"))==0||t.m_128451_(slot)!=GOAL[d])return Claim.UNLIT;
        Claim reward=t.m_128451_(done)>0?Claim.REPEAT:Claim.FIRST;
        if(!deliver.test("minecraft:"+GIFT[d],reward.count))return Claim.FULL;
        t.m_128405_(done,1);t.m_128356_(key(d,".vault.paid"),now);t.m_128405_(slot,0);
        return reward;
    }
    private static void tone(ServerPlayer p,float pitch){
        var s=ForgeRegistries.SOUND_EVENTS.getValue(new ResourceLocation("minecraft","block.note_block.chime"));
        if(s!=null)p.m_6330_(s,SoundSource.PLAYERS,.7f,pitch);
    }
    private static void flash(ServerPlayer p,String line){p.m_5661_(Component.m_237113_("§e"+line),true);}
    static int nextStep(CompoundTag t,int d,int dial,long now){
        int step=t.m_128451_(key(d,".vault.step"));
        return remaining(t,d,now)>0||t.m_128451_(key(d,"clue"))==0?step:turn(d,step,dial);
    }
    private static void move(ServerPlayer p,int d,int dial,long now){
        var t=JourneyData.data(p);String slot=key(d,".vault.step");
        int before=t.m_128451_(slot),after=nextStep(t,d,dial,now);
        if(before!=after){
            t.m_128405_(slot,after);JourneyData.save(p,t);
            tone(p,after==GOAL[d]?1.8f:after==0?.55f:1.05f+after*.04f);
        }else if(remaining(t,d,now)>0){
            flash(p,status(t,d,now));return;
        }
        if(d!=2||before!=after)flash(p,readout(d,after));
    }
    private static void open(ServerPlayer p,int d,long now){
        var t=JourneyData.data(p);
        Claim reward=claim(t,d,now,(id,count)->TradeRoom.exchange(p,ItemStack.f_41583_,0,Delve.item(id,count)));
        if(reward==Claim.FULL){flash(p,"背包放不下。心灯还亮着，腾出空位再领。");return;}
        if(reward==Claim.COOLING||reward==Claim.UNLIT){
            String hint=status(t,d,now);
            flash(p,hint.isEmpty()?readout(d,t.m_128451_(key(d,".vault.step"))):hint);
            return;
        }
        JourneyData.save(p,t);
        if(reward.xp>0)p.m_6756_(reward.xp);
        tone(p,1.72f);
        Realms.tell(p,END[d]+"  §a"+GIFT_NAME[d]+" ×"+reward.count+"  §7"+duration(INTERVAL)+"后可再解。");
    }
    private static int realm(ServerPlayer p){
        if(!p.m_6084_()||p.m_5833_()||p.m_7500_())return -1;
        int d=Realms.index(Waymarks.dim(p));
        if(d<0||Math.abs(p.m_20185_()-x(d))>30||Math.abs(p.m_20189_()-z(d))>30)return -1;
        return Realms.gate(JourneyData.data(p),d).isEmpty()?d:-1;
    }
    private static boolean marker(ServerLevel l,BlockPos pos,String block){
        return ("minecraft:"+block).equals(String.valueOf(ForgeRegistries.BLOCKS.getKey(l.m_8055_(pos).m_60734_())));
    }
    private static boolean guarded(ServerLevel l,BlockPos pos){
        int d=Realms.index(l.m_46472_().m_135782_().toString());
        if(d<0||!l.m_46805_(pos))return false;
        int s=Realms.site(d,pos,0);
        if(s>=0)return Realms.altar(l,d,s,pos);
        int a=pos.m_123341_()-x(d),b=pos.m_123343_()-z(d);
        if(Math.abs(a)>13||Math.abs(b)>19)return false;
        Site site=l.m_8895_().m_164858_(Site::load,Site.DATA);
        if(site==null||!site.built)return false;
        String expected=critical(d,new Cell(a,pos.m_123342_()-site.height,b));
        return expected!=null&&marker(l,pos,expected);
    }
    @SubscribeEvent public static void mine(BlockEvent.BreakEvent e){
        if(e.getLevel() instanceof ServerLevel l&&guarded(l,e.getPos()))e.setCanceled(true);
    }
    @SubscribeEvent public static void blast(ExplosionEvent.Detonate e){
        if(e.getLevel() instanceof ServerLevel l&&Realms.index(l.m_46472_().m_135782_().toString())>=0)
            e.getAffectedBlocks().removeIf(pos->guarded(l,pos));
    }
    // 这里只筛选可能够得着机关的活塞，最终逐格核对它会移动或破坏的方块。
    static boolean nearMechanism(int d,BlockPos pos){
        return d>=0&&d<NAME.length&&(Realms.site(d,pos,15)>=0||
            Math.abs(pos.m_123341_()-x(d))<=28&&Math.abs(pos.m_123343_()-z(d))<=34);
    }
    @SubscribeEvent public static void push(PistonEvent.Pre e){
        if(!(e.getLevel() instanceof ServerLevel l))return;
        int d=Realms.index(l.m_46472_().m_135782_().toString());
        if(!nearMechanism(d,e.getPos()))return;
        var move=e.getStructureHelper();
        if(move!=null&&move.m_60422_()&&(move.m_60436_().stream().anyMatch(pos->guarded(l,pos))||
            move.m_60437_().stream().anyMatch(pos->guarded(l,pos))))e.setCanceled(true);
    }
    @SubscribeEvent(priority=EventPriority.LOW)
    public static void touch(PlayerInteractEvent.RightClickBlock e){
        if(e.getHand()!=InteractionHand.MAIN_HAND||!e.getItemStack().m_41619_()||!(e.getEntity() instanceof ServerPlayer p))return;
        int d=realm(p);if(d<0)return;
        var l=p.m_284548_();Site site=Site.get(l);if(!site.built)return;
        var pos=e.getPos();
        if(p.m_20275_(pos.m_123341_()+.5,pos.m_123342_()+.5,pos.m_123343_()+.5)>36)return;
        int dial=-1;
        boolean tablet=pos.equals(at(d,site.height,TABLET))&&marker(l,pos,STELA[d]);
        boolean heart=pos.equals(at(d,site.height,HEART))&&marker(l,pos,LIGHT[d]);
        if(!tablet&&!heart){
            if(d==2||!marker(l,pos,MARK[d]))return;
            for(int i=0;i<3;i++)if(pos.equals(at(d,site.height,DIALS[i])))dial=i;
            if(dial<0||dial==1&&(d==0||d==4))return;
        }
        e.setCanceled(true);e.setCancellationResult(InteractionResult.SUCCESS);
        var t=JourneyData.data(p);long now=l.m_46467_();
        if(tablet){
            arrive(p,d);t=JourneyData.data(p);
            if(t.m_128451_(key(d,"clue"))==0){
                t.m_128405_(key(d,"clue"),1);JourneyData.save(p,t);
            }
            Realms.tell(p,INSCRIPTION[d]);tone(p,.82f);
        }else if(t.m_128451_(key(d,"clue"))==0)flash(p,"门碑上刻着同样的花纹。");
        else if(heart)open(p,d,now);
        else move(p,d,dial,now);
    }
    private static void sparkle(ServerPlayer viewer,int d,int y,Cell c){
        var p=at(d,y,c);
        // 同处一座遗迹的玩家可能正在解不同的一步，各自只看见自己的线索。
        viewer.m_284548_().m_8624_(viewer,SPARK[d],false,p.m_123341_()+.5,p.m_123342_()+1.2,p.m_123343_()+.5,4,.14,.15,.14,.01);
    }
    @SubscribeEvent public static void tick(TickEvent.PlayerTickEvent e){
        if(e.phase!=TickEvent.Phase.END||!(e.player instanceof ServerPlayer p)||p.f_19797_%4!=0)return;
        int d=realm(p);if(d<0)return;
        var l=p.m_284548_();var site=Site.get(l);
        if(!site.built&&(p.f_19797_%80!=0||!site.ready(l,d)))return;
        int y=site.height;
        if(p.m_20186_()<y||p.m_20186_()>y+22)return;
        var t=JourneyData.data(p);
        if(t.m_128451_(key(d,"visit"))==0)arrive(p,d);
        int state=t.m_128451_(key(d,".vault.step"));
        boolean clue=t.m_128451_(key(d,"clue"))>0;
        long now=l.m_46467_();
        boolean cooling=remaining(t,d,now)>0;
        if(d==2&&clue&&state!=GOAL[d]&&p.m_20096_()){
            var below=p.m_20183_().m_7495_();
            for(int i=0;i<3;i++)if(below.equals(at(d,y,STEPS[i]))&&marker(l,below,MARK[d])){
                move(p,d,i,now);state=t.m_128451_(key(d,".vault.step"));break;
            }
        }
        if(cooling)return;
        if(p.f_19797_%20!=0)return;
        if(!clue)sparkle(p,d,y,TABLET);
        else if(state==GOAL[d])sparkle(p,d,y,HEART);
        else if(d==2)for(int i=state;i<3;i++)sparkle(p,d,y,STEPS[i]);
        else for(int i=0;i<3;i++)if(i!=1||d==1||d==3)sparkle(p,d,y,DIALS[i]);
    }
    private RealmVault(){}
}
