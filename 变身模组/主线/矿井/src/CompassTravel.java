package fanshen.mine;

import java.util.*;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.IntBinaryOperator;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.*;
import net.minecraft.sounds.*;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.*;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.structure.*;
import net.minecraft.world.level.levelgen.structure.structures.StrongholdPieces;
import net.minecraft.world.phys.AABB;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.event.server.ServerStoppedEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.registries.ForgeRegistries;

/** 单人旅行功能。只消耗一次按键请求，目标须由服务端主手指南针和此维度的结构同时证明。 */
@Mod.EventBusSubscriber(modid="fanshen_mine")
public final class CompassTravel {
    static final ResourceLocation COMPASS=new ResourceLocation("explorerscompass","explorerscompass");
    static final Set<UUID> pending=ConcurrentHashMap.newKeySet();
    static final Map<UUID,Long> last=new HashMap<>();
    record Place(ResourceLocation key,int x,int z){}
    static boolean matches(ItemStack s){return COMPASS.equals(ForgeRegistries.ITEMS.getKey(s.m_41720_()));}
    static Place target(ItemStack s){
        if(!matches(s))return null;
        return current(s.m_41783_());
    }
    static Place current(net.minecraft.nbt.CompoundTag tag){
        if(!CompassHistory.complete(tag))return null;
        ResourceLocation key=ResourceLocation.m_135820_(tag.m_128461_("StructureKey"));
        return key==null?null:new Place(key,tag.m_128451_("FoundX"),tag.m_128451_("FoundZ"));
    }
    private static void note(ServerPlayer p,String text){p.m_5661_(Component.m_237113_("§6探险家指南针 §r"+text),false);}
    static StructureStart locate(ServerLevel level,Place place){
        var type=level.m_9598_().m_175515_(Registries.f_256944_).m_6612_(place.key());
        if(type.isEmpty())return null;
        int cx=place.x()>>4,cz=place.z()>>4;
        for(int[] dp:new int[][]{{0,0},{1,0},{0,1},{-1,0},{0,-1},{1,1},{1,-1},{-1,1},{-1,-1}}){
            ChunkPos chunk=new ChunkPos(cx+dp[0],cz+dp[1]);
            if(!level.m_6857_().m_61937_(new BlockPos((cx+dp[0])*16+8,64,(cz+dp[1])*16+8)))continue;
            level.m_6325_(cx+dp[0],cz+dp[1]);
            for(var start:level.m_215010_().m_220477_(chunk,s->s==type.get())){
                if(start.m_73603_())return start;
            }
        }
        return null;
    }
    static boolean clear(ServerLevel w,BlockPos p){
        var s=w.m_8055_(p);
        if(!s.m_60819_().m_76178_())return false;
        if(s.m_60795_())return true;
        // 仅放行无碰撞的浅雪和地表草。火、细雪及流体即使无碰撞也不能站。
        var key=ForgeRegistries.BLOCKS.getKey(s.m_60734_());
        return key!=null&&key.m_135827_().equals("minecraft")
            &&Set.of("snow","grass","tall_grass","fern","large_fern").contains(key.m_135815_())
            &&s.m_60812_(w,p).m_83281_();
    }
    static boolean solid(ServerLevel w,BlockPos base){
        var state=w.m_8055_(base);
        if(!state.m_280555_()||!state.m_60819_().m_76178_())return false;
        var key=ForgeRegistries.BLOCKS.getKey(state.m_60734_());
        if(key==null)return false;
        String name=key.m_135815_();
        return !name.endsWith("_leaves")&&!Set.of("cactus","magma_block","fire","soul_fire","powder_snow","sweet_berry_bush","campfire","soul_campfire","pointed_dripstone","bedrock").contains(name);
    }
    // 灾变 3.16 的罗盘点是拼图起始区块，旋转以后可能在建筑之外。
    // 以起始大厅为准。锻造厂的熔炉和入口上下叠放，取同一占地下层的中段走廊。
    private static final ResourceLocation PYRAMID_FLOOR=new ResourceLocation("minecraft","smooth_sandstone");
    // 灾变 3.16 的两座门塔贴在地宫外侧。通道穿过两塔接缝，脚下是平滑砂岩。
    static BoundingBox pyramidGate(List<BoundingBox> parts){
        var towers=parts.stream().filter(b->b.m_162400_()-b.m_162396_()==47&&
            (b.m_162399_()-b.m_162395_()==12&&(b.m_162401_()-b.m_162398_()==24||b.m_162401_()-b.m_162398_()==23)||
             (b.m_162399_()-b.m_162395_()==24||b.m_162399_()-b.m_162395_()==23)&&b.m_162401_()-b.m_162398_()==12)).toList();
        if(towers.size()!=2)return null;
        var a=towers.get(0);var b=towers.get(1);
        if(a.m_162396_()!=b.m_162396_())return null;
        int x=Math.min(a.m_162395_(),b.m_162395_()),z=Math.min(a.m_162398_(),b.m_162398_());
        int dx=Math.max(a.m_162399_(),b.m_162399_())-x,dz=Math.max(a.m_162401_(),b.m_162401_())-z;
        if(!(dx==12&&dz==48||dx==48&&dz==12))return null;
        // 初次生成时门塔共用中线，重新读档时一侧短一格。两种情况下只取入口高度。
        int y=a.m_162396_()+4;
        return new BoundingBox(x+dx/2-9,y-2,z+dz/2-9,x+dx/2+9,y+2,z+dz/2+9);
    }
    static BoundingBox room(String key,List<BoundingBox> parts){
        if(key.equals("cataclysm:cursed_pyramid"))return pyramidGate(parts);
        if(parts.isEmpty())return null;
        var first=parts.get(0);
        if(key.equals("cataclysm:acropolis"))return first;
        if(key.equals("cataclysm:soul_black_smith")){
            for(var b:parts)if(b.m_162395_()==first.m_162395_()&&b.m_162399_()==first.m_162399_()
                    &&b.m_162398_()==first.m_162398_()&&b.m_162401_()==first.m_162401_()
                    &&b.m_162400_()==first.m_162396_()-1)return b;
        }
        return null;
    }
    private static boolean supported(ServerLevel w,BlockPos feet){
        var base=feet.m_7495_();
        return w.m_8055_(base).m_60783_(w,base,net.minecraft.core.Direction.UP);
    }
    // 要塞总包围盒包含天然洞穴和层间夹缝。只搜入口一带的平层，保留寻找门房的探索过程。
    static boolean passage(Class<?> type){
        return type==StrongholdPieces.FiveCrossing.class||type==StrongholdPieces.Straight.class||
            type==StrongholdPieces.ChestCorridor.class||type==StrongholdPieces.RoomCrossing.class;
    }
    static boolean insidePassage(BoundingBox room,int x,int y,int z){
        return x>room.m_162395_()&&x<room.m_162399_()&&z>room.m_162398_()&&z<room.m_162401_()
            &&y>room.m_162396_()&&y+1<=room.m_162400_();
    }
    static boolean paved(String id){
        return id.equals("minecraft:stone_bricks")||id.equals("minecraft:cracked_stone_bricks")||
            id.equals("minecraft:mossy_stone_bricks")||id.equals("minecraft:infested_stone_bricks");
    }
    private static final class TwilightProbe implements TwilightLanding.Terrain {
        private final ServerPlayer player;
        private final ServerLevel world;
        private final boolean ice;
        TwilightProbe(ServerPlayer p,TwilightLanding.Site site){
            player=p;world=p.m_284548_();ice=site==TwilightLanding.Site.YETI;
        }
        public boolean inside(int x,int z){
            return world.m_6857_().m_61937_(new BlockPos(x,0,z));
        }
        public boolean loaded(int cx,int cz){return world.m_7726_().m_7131_(cx,cz)!=null;}
        public IntBinaryOperator open(int cx,int cz){
            // 未加载时 Level 的高度查询只给世界下界。先取得完整区块，再把最高实物换算到脚下。
            var chunk=world.m_6325_(cx,cz);
            return (a,b)->chunk.m_5885_(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,a,b)+1;
        }
        private boolean stand(BlockPos feet){
            var base=feet.m_7495_();
            if(!world.m_6857_().m_61937_(feet)||!solid(world,base)||!supported(world,feet)
                    ||!clear(world,feet)||!clear(world,feet.m_7494_()))return false;
            var id=ForgeRegistries.BLOCKS.getKey(world.m_8055_(base).m_60734_());
            if(ice)return "minecraft:packed_ice".equals(String.valueOf(id));
            return id!=null&&!id.m_135815_().endsWith("hedge")&&!id.m_135815_().endsWith("thorns");
        }
        private boolean enemies(AABB box){
            for(var mob:world.m_45976_(Mob.class,box))if(mob instanceof Enemy||mob.m_5448_()==player)return true;
            return false;
        }
        public int safety(BlockPos feet){
            if(!stand(feet))return -1;
            double x=feet.m_123341_()+.5,z=feet.m_123343_()+.5,y=feet.m_123342_();
            double half=Math.max(.34,player.m_20205_()/2.0);
            var box=new AABB(x-half,y,z-half,x+half,y+Math.max(1.92,player.m_20206_()),z+half);
            if(!world.m_45756_(player,box))return -1;
            int exits=0;
            for(int i=0;i<4;i++){
                var step=CompassRule.DIRS[i];
                if(stand(feet.m_7918_(step[0],0,step[1])))exits++;
            }
            if(exits<2)return -1;
            return TwilightLanding.safety(exits,enemies(box.m_82400_(4)),enemies(box.m_82400_(9)));
        }
    }
    static BlockPos landing(ServerPlayer p,StructureStart start,Place target){
        var site=TwilightLanding.site(target.key().toString());
        if(site!=null){
            var parts=start.m_73602_();
            if(parts.isEmpty())return null;
            var w=p.m_284548_();
            return TwilightLanding.find(site,parts.get(0).m_73547_(),start.m_73601_(),
                w.m_141937_(),w.m_151558_(),new TwilightProbe(p,site));
        }
        if(target.key().toString().equals("minecraft:stronghold")){
            var parts=start.m_73602_();
            if(parts.isEmpty())return null;
            var origin=parts.get(0).m_73547_().m_162394_();
            var halls=parts.stream().filter(s->passage(s.getClass())).map(StructurePiece::m_73547_)
                .sorted(Comparator.comparingDouble(b->b.m_162394_().m_123331_(origin))).limit(10).toList();
            for(var hall:halls){
                var pos=landing(p,start,target,hall,true);
                if(pos!=null)return pos;
            }
            return null;
        }
        var room=target.key().m_135827_().equals("cataclysm")?
            room(target.key().toString(),start.m_73602_().stream().map(piece->piece.m_73547_()).toList()):null;
        return landing(p,start,target,room,false);
    }
    private static BlockPos landing(ServerPlayer p,StructureStart start,Place target,BoundingBox room,boolean stronghold){
        var bounds=start.m_73601_();
        boolean pyramid=target.key().toString().equals("cataclysm:cursed_pyramid");
        if(pyramid&&room==null)return null;
        ServerLevel w=p.m_284548_();
        int low=Math.max(w.m_141937_()+1,bounds.m_162396_()-4);
        int high=Math.min(w.m_151558_()-3,bounds.m_162400_()+5);
        if(w.m_46472_()==Level.f_46429_)high=Math.min(123,high);
        if(low>high)return null;
        int x=Math.max(bounds.m_162395_(),Math.min(bounds.m_162399_(),target.x()+8));
        int z=Math.max(bounds.m_162398_(),Math.min(bounds.m_162401_(),target.z()+8));
        int floor=Math.max(low,Math.min(high,bounds.m_162396_()+2));
        if(room!=null){
            var center=room.m_162394_();
            x=center.m_123341_();z=center.m_123343_();
            low=Math.max(low,room.m_162396_());high=Math.min(high,room.m_162400_());
            if(target.key().m_135815_().equals("soul_black_smith")){
                floor=center.m_123342_()+3;
                low=Math.max(low,floor-3);high=Math.min(high,floor+3);
            }else floor=low+2;
        }
        BlockPos best=null;double closest=Double.MAX_VALUE;
        for(int d=0;d<=16;d+=room!=null?1:2)for(int[] dir:CompassRule.DIRS){
            if(d==0&&dir!=CompassRule.DIRS[0])continue;
            int i=x+dir[0]*d,k=z+dir[1]*d;
            if(room!=null&&(i<=room.m_162395_()||i>=room.m_162399_()||k<=room.m_162398_()||k>=room.m_162401_()))continue;
            if(!w.m_6857_().m_61937_(new BlockPos(i,floor,k)))continue;
            // 区块尚未载入时高度图只返回世界底部。半径 16，至多涉及 3×3 个候选区块。
            if(room!=null)w.m_6325_(i>>4,k>>4);
            int top=w.m_6924_(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,i,k);
            for(int y=low;y<=Math.min(high,top);y++){
                BlockPos v=new BlockPos(i,y,k);
                if(!solid(w,v.m_7495_())||!clear(w,v)||!clear(w,v.m_7494_()))continue;
                if(room!=null&&!supported(w,v))continue;
                if(stronghold&&(!insidePassage(room,i,y,k)||
                    !paved(String.valueOf(ForgeRegistries.BLOCKS.getKey(w.m_8055_(v.m_7495_()).m_60734_())))))continue;
                if(pyramid&&!PYRAMID_FLOOR.equals(ForgeRegistries.BLOCKS.getKey(w.m_8055_(v.m_7495_()).m_60734_())))continue;
                var box=new AABB(i+.16,y,k+.16,i+.84,y+1.92,k+.84);
                if(!w.m_45756_(p,box))continue;
                int adjacent=0;
                for(int a=0;a<4;a++){
                    BlockPos side=new BlockPos(i+CompassRule.DIRS[a][0],y,k+CompassRule.DIRS[a][1]);
                    if(solid(w,side.m_7495_())&&clear(w,side)&&clear(w,side.m_7494_())&&(room==null||supported(w,side)))adjacent++;
                }
                if(adjacent<(room==null?2:4))continue;
                // 地面入口比刷怪笼旁的空格优先。敌人仍会正常追击，不附送无敌。
                double score=CompassRule.score(i-x,k-z,y-floor,adjacent,top==y);
                if(room!=null)score=3*Math.abs(y-floor)+Math.hypot(i-x,k-z);
                if(room==null&&top>y+7&&bounds.m_162400_()-bounds.m_162396_()>15)score+=19;
                if(!w.m_45976_(net.minecraft.world.entity.monster.Monster.class,box.m_82400_(4)).isEmpty())continue;
                if(!w.m_45976_(net.minecraft.world.entity.monster.Monster.class,box.m_82400_(9)).isEmpty())score+=35;
                if(score<closest){closest=score;best=v;}
            }
        }
        return best;
    }
    // 首次传送到骑士要塞先找奖杯房。直接按整个建筑的最低层选点会把人放进尚未打开的地牢。
    private static BlockPos vestibule(ServerPlayer p,StructureStart start){
        var world=p.m_284548_();
        for(var piece:start.m_73602_()){
            if(!piece.getClass().getSimpleName().equals("StrongholdAccessChamberComponent"))continue;
            var b=piece.m_73547_();var center=b.m_162394_();
            BlockPos altar=null;
            for(int j=b.m_162396_()-1;j<=b.m_162400_()+1&&altar==null;j++)
                for(int i=b.m_162395_();i<=b.m_162399_()&&altar==null;i++)
                    for(int k=b.m_162398_();k<=b.m_162401_();k++){
                        var q=new BlockPos(i,j,k);
                        if("twilightforest:trophy_pedestal".equals(String.valueOf(ForgeRegistries.BLOCKS.getKey(world.m_8055_(q).m_60734_())))){altar=q;break;}
                    }
            if(altar==null)altar=new BlockPos(center.m_123341_(),b.m_162396_()+1,center.m_123343_());
            BlockPos best=null;double score=Double.MAX_VALUE;
            for(int dx=-6;dx<=6;dx++)for(int dz=-6;dz<=6;dz++){
                BlockPos q=altar.m_7918_(dx,0,dz);double v=Math.hypot(dx,dz);
                if(v<1.8||v>6||!solid(world,q.m_7495_())||!clear(world,q)||!clear(world,q.m_7494_()))continue;
                var box=new AABB(q).m_82400_(.01);
                if(!world.m_45976_(net.minecraft.world.entity.monster.Monster.class,box.m_82400_(3)).isEmpty())continue;
                if(!world.m_45756_(p,new AABB(q.m_123341_()+.15,q.m_123342_(),q.m_123343_()+.15,q.m_123341_()+.85,q.m_123342_()+1.9,q.m_123343_()+.85)))continue;
                int exits=0;for(int k=0;k<4;k++){
                    var side=q.m_7918_(CompassRule.DIRS[k][0],0,CompassRule.DIRS[k][1]);
                    if(solid(world,side.m_7495_())&&clear(world,side)&&clear(world,side.m_7494_()))exits++;
                }
                if(exits<2)continue;
                double price=Math.abs(v-3)*3+4-exits;
                if(price<score){score=price;best=q;}
            }
            return best;
        }
        return null;
    }
    // 旧版曾将暮色塔存到主世界。只用已有注册表和群系列表排除不可能的旧迹，不加载历史坐标。
    private static boolean possible(ServerLevel level,ResourceLocation id){
        if(level==null)return false;
        var structure=level.m_9598_().m_175515_(Registries.f_256944_).m_6612_(id);
        return structure.isPresent()&&level.m_7726_().m_8481_().m_62218_().m_207840_().stream()
            .anyMatch(structure.get().m_226559_()::m_203333_);
    }
    private static void transfer(ServerPlayer p,ResourceKey<Level> origin,ResourceKey<Level> destination){
        EchoPath.traces.remove(p.m_20148_());pending.remove(p.m_20148_());
        var level=p.m_284548_();
        if(origin.equals(destination)||!level.m_46472_().equals(destination))return;
        String from=origin.m_135782_().toString(),to=destination.m_135782_().toString();
        var old=p.m_20194_().m_129880_(origin);
        var bag=p.m_150109_();
        boolean changed=false;
        for(int i=0;i<bag.m_6643_();i++){
            var stack=bag.m_8020_(i);
            if(matches(stack)&&stack.m_41782_())
                changed|=CompassHistory.exchange(stack.m_41783_(),from,to,(dim,key)->possible(dim.equals(to)?level:old,key));
        }
        if(changed)bag.m_6596_();
    }
    @SubscribeEvent public static void switchWorld(PlayerEvent.PlayerChangedDimensionEvent e){
        if(e.getEntity() instanceof ServerPlayer p)transfer(p,e.getFrom(),e.getTo());
    }
    // Forge 47.3.22 的死亡重生先复制保留的物品，再触发 Clone，不走普通传送的换维事件。
    @SubscribeEvent(priority=EventPriority.LOWEST) public static void respawn(PlayerEvent.Clone e){
        if(!e.isWasDeath()||!(e.getEntity() instanceof ServerPlayer p)||!(e.getOriginal() instanceof ServerPlayer old))return;
        transfer(p,old.m_9236_().m_46472_(),p.m_284548_().m_46472_());
    }
    static void travel(ServerPlayer p){
        if(!p.m_6084_()||p.m_5833_()||p.m_20159_()||p.m_5803_()){note(p,"先起身或下坐骑，再启程。");return;}
        var held=p.m_21205_();
        Place place=target(held);
        if(place==null){note(p,"主手握住已找到建筑的探险家指南针。");return;}
        ServerLevel w=p.m_284548_();
        if(!w.m_6857_().m_61937_(new BlockPos(place.x(),64,place.z()))||Shaft.inside(w)||VoidArena.here(w)){
            note(p,"这里不能使用建筑传送。");return;}
        long now=w.m_46467_();
        if(now-last.getOrDefault(p.m_20148_(),-100L)<20)return;
        last.put(p.m_20148_(),now);
        StructureStart where=locate(w,place);
        if(where==null){note(p,"本维度没有对应的建筑，请在当前维度重新搜索。");return;}
        boolean maze=place.key().toString().equals("twilightforest:labyrinth");
        if(maze&&p.m_6144_()){EchoPath.start(p,where);return;}
        boolean knights=place.key().toString().equals("twilightforest:knight_stronghold");
        if(knights&&p.m_6144_()){EchoPath.listen(p,where);return;}
        BlockPos dest=knights?vestibule(p,where):landing(p,where,place);
        if(dest==null){note(p,"附近没有安全落脚点，保留指南针的路线。");return;}
        if(!p.m_6084_()||p.m_284548_()!=w||held!=p.m_21205_()||!place.equals(target(held)))return;
        Waymarks.remember(p,"back","刚才的出发地");
        p.m_8999_(w,dest.m_123341_()+.5,dest.m_123342_(),dest.m_123343_()+.5,p.m_146908_(),0);
        p.m_20334_(0,0,0);p.f_19789_=0;
        p.m_6330_(SoundEvents.f_11871_,SoundSource.PLAYERS,.85f,1.25f);
        Trails.visit(p,place.key().toString());
        EchoPath.traces.remove(p.m_20148_());
        if(knights)note(p,"把奖杯放上基座。开门后下井，潜行按传送键听铁靴声。");
        if(maze)EchoPath.hint(p,"捡到牛头人的遗蜕或地图核心后，手持指南针潜行按传送键，可以辨听井风。");
        note(p,"已抵达目标附近 · "+dest.m_123341_()+"  "+dest.m_123342_()+"  "+dest.m_123343_());
    }
    @SubscribeEvent public static void tick(TickEvent.PlayerTickEvent e){
        if(e.phase!=TickEvent.Phase.END||!(e.player instanceof ServerPlayer p))return;
        if(pending.remove(p.m_20148_()))travel(p);
        EchoPath.tick(p);
    }
    @SubscribeEvent public static void leave(PlayerEvent.PlayerLoggedOutEvent e){pending.remove(e.getEntity().m_20148_());last.remove(e.getEntity().m_20148_());EchoPath.traces.remove(e.getEntity().m_20148_());}
    @SubscribeEvent public static void end(ServerStoppedEvent e){pending.clear();last.clear();EchoPath.traces.clear();}
}
