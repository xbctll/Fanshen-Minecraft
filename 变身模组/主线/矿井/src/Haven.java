package fanshen.mine;

import java.util.*;
import java.util.function.IntBinaryOperator;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.LadderBlock;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraftforge.registries.ForgeRegistries;

/** 每座遗迹只在首次到访建造，地基高度跟随当地地形。重进不重置建筑、灯或玩家改动。 */
final class Haven extends SavedData {
    private static final int UNKNOWN=Integer.MIN_VALUE;
    private final int[] levels=new int[6];
    private int mask;
    static Haven load(CompoundTag tag){
        var h=new Haven();h.mask=tag.m_128451_("built");
        for(int i=0;i<6;i++)h.levels[i]=tag.m_128441_("y"+i)?tag.m_128451_("y"+i):UNKNOWN;
        return h;
    }
    public CompoundTag m_7176_(CompoundTag t){
        t.m_128405_("built",mask);
        for(int i=0;i<6;i++)if(levels[i]!=UNKNOWN)t.m_128405_("y"+i,levels[i]);
        return t;
    }
    private static final String DATA="fanshen_outposts_v1";
    static Haven get(ServerLevel l){return l.m_8895_().m_164861_(Haven::load,Haven::new,DATA);}
    static Haven existing(ServerLevel l){return l.m_8895_().m_164858_(Haven::load,DATA);}
    private boolean recorded(int site){return site>=0&&site<levels.length&&(mask&(1<<site))!=0;}
    boolean built(int site){return recorded(site)&&levels[site]!=UNKNOWN;}
    // 只查本维度已经记下的高度。破坏和交互事件不能顺带建造据点。
    boolean altar(int d,int s,BlockPos pos,String block){
        return built(s)&&matchesAltar(d,s,levels[s]+1,pos,block);
    }
    static boolean matchesAltar(int d,int s,int y,BlockPos pos,String block){
        return "minecraft:lodestone".equals(block)&&d>=0&&d<Realms.ID.length&&s>=0&&s<Realms.POS.length
            &&pos.m_123341_()==Realms.x(d,s)&&pos.m_123343_()==Realms.z(d,s)&&pos.m_123342_()==y;
    }
    static final Map<String,BlockState> blocks=new HashMap<>();
    static final String[][] SETS={
        {"prismarine_bricks","dark_prismarine","oxidized_copper","sea_lantern","warped_planks","cyan_stained_glass"},
        {"cut_red_sandstone","brown_terracotta","orange_terracotta","shroomlight","smooth_sandstone","orange_stained_glass"},
        {"stone_bricks","deepslate_tiles","packed_ice","sea_lantern","snow_block","light_blue_stained_glass"},
        {"polished_blackstone_bricks","basalt","red_nether_bricks","shroomlight","polished_blackstone","red_stained_glass"},
        {"end_stone_bricks","polished_deepslate","purpur_pillar","pearlescent_froglight","purpur_block","purple_stained_glass"}
    };
    static final class Mason{
        final int x,z,y,d,s;final String[] pal;
        Mason(BlockPos o,int d,int s){
            this.d=d;this.s=s;pal=SETS[d];x=o.m_123341_();y=o.m_123342_();z=o.m_123343_();
        }
        // 地砖、镶边与纹样可在图纸上叠加，落地时一格只写一次，不清空旧方块。
        private final Map<BlockPos,String> plan=new LinkedHashMap<>();
        void put(int a,int b,int c,String key){plan.put(new BlockPos(x+a,y+b,z+c),key);}
        static void place(ServerLevel l,BlockPos at,String key){
            var existing=l.m_8055_(at);
            if(!existing.m_60795_()||existing.m_155947_())return;
            var state=blocks.computeIfAbsent(key,k->{
                boolean ladder=k.startsWith("ladder:");
                var id=new ResourceLocation("minecraft",ladder?"ladder":k);
                var base=Objects.requireNonNull(ForgeRegistries.BLOCKS.getValue(id),k).m_49966_();
                return ladder?base.m_61124_(LadderBlock.f_54337_,k.equals("ladder:south")?Direction.SOUTH:Direction.NORTH):base;
            });
            if(key.startsWith("ladder:")&&!state.m_60710_(l,at))return;
            l.m_7731_(at,state,2|16);
        }
        void p(int a,int b,int c,int k){put(a,b,c,pal[k]);}
        void ring(int x,int z,int y,int r,int color){
            for(int a=-r;a<=r;a++)for(int b=-r;b<=r;b++)if(Math.abs(Math.hypot(a,b)-r)<.6)p(x+a,y,z+b,color);
        }
        void spire(int a,int c,int h){
            for(int i=1;i<=h;i++){
                int w=i<=2||i==h||i==h-2?2:1;
                for(int dx=-w;dx<=w;dx++)for(int dz=-w;dz<=w;dz++){
                    if(Math.abs(dx)+Math.abs(dz)>w+1)continue;
                    int ink=i==h-1||i==3?2:Math.abs(dx)==1&&Math.abs(dz)==1?0:1;
                    if(i%5==0&&(dx==0||dz==0))ink=3;
                    p(a+dx,i,c+dz,ink);
                }
            }
            for(int i=1;i<=3;i++)p(a,h+i,c,i==2?3:2);
        }
        void rim(int side,int r){
            for(int t=-r+3;t<r-2;t++){
                if(Math.abs(t)<4)continue;
                int a=side==0?t:side==1?r:side==2?-t:-r,c=side==0?-r:side==1?t:side==2?r:-t;
                if(!footprint(r,a,c))continue;
                p(a,1,c,t%4==0?2:1);if(t%4==0)p(a,2,c,3);
            }
        }
        // 只裁本次图纸，赤砂高台和无昼星环下保留三格宽的通道。
        void bridge(int r,int side,HavenBridge.Terrain terrain){
            var route=HavenBridge.plan(r,side,terrain);
            for(int c=1;c<=r;c++)for(int a=-1;a<=1;a++)for(int h=1;h<=4;h++)
                plan.remove(new BlockPos(x+a,y+h,z+side*c));
            int[] deck=route.deck();
            int end=deck.length-1,top=deck[end],lip=side*(r+end);
            for(int i=0;i<=end;i++){
                int c=side*(r+i),h=deck[i],rail=route.rail(i);
                for(int a=-2;a<=2;a++)p(a,h,c,Math.abs(a)==2?1:4);
                for(int a:new int[]{-2,2}){
                    p(a,h+1,c,i%5==0?3:2);
                    for(int j=h+2;j<=rail;j++)p(a,j,c,i%5==0?(j==rail?2:1):5);
                    if(i==0)for(int j=1;j<=rail;j++)p(a+a/2,j,c,j==2?3:1);
                    if(i>0&&i%5==0){
                        int ground=terrain.column(a,c).reserved();
                        for(int j=1;j<=10&&h-j>ground;j++)p(a,h-j,c,j==2?2:1);
                    }
                }
            }
            boolean closed=route.exit()==HavenBridge.Exit.CLOSED;
            int crest=route.rail(end);
            // 桥尾两肩封到梯井侧墙，只留中间一格接岸或上下梯。
            for(int a=-1;a<=1;a++)if(closed||a!=0){
                p(a,top+1,lip,1);p(a,top+2,lip,a==0?5:3);
                for(int h=top+3;h<=crest;h++)p(a,h,lip,2);
            }
            if(closed||route.exit()==HavenBridge.Exit.PATH)return;
            int base=route.bottom(),shaft=lip+side,outer=shaft+side;
            String ladder=side>0?"ladder:south":"ladder:north";
            // 梯背先于梯子落地，顶层能退回桥面。玻璃护墙封住其余三面。
            for(int h=base+1;h<top;h++)p(0,h,lip,1);
            for(int c:new int[]{shaft,outer}){
                for(int a=-1;a<=1;a++)p(a,base,c,a==0?4:1);
                for(int a:new int[]{-1,1})for(int h=base+1;h<=crest;h++)
                    p(a,h,c,h==crest||h==base+1?2:(h-base)%6==0?3:5);
            }
            int start=route.exit()==HavenBridge.Exit.LOOKOUT?base+1:base+4;
            for(int h=start;h<=crest;h++)p(0,h,outer,h==crest?3:5);
            for(int h=base+1;h<=top;h++)put(0,h,shaft,ladder);
            // 码头外再留一级贴着水面的登船梯，水下不放方块。
            if(route.exit()==HavenBridge.Exit.PIER)put(0,base,outer+side,ladder);
        }
        Map<BlockPos,String> layout(Air air,HavenBridge.Terrain terrain){
            int r=radius(s);
            for(int a=-r;a<=r;a++)for(int c=-r;c<=r;c++){
                if(!footprint(r,a,c))continue;
                int dist=Math.abs(a)+Math.abs(c);
                int edge=Math.max(Math.abs(a),Math.abs(c));
                int tone=edge==r||dist==r?1:(Math.abs(a)<=1||Math.abs(c)<=1)?4:0;
                if(dist%7==0&&edge<r-2)tone=2;
                if((a==0||c==0)&&edge%4==0)tone=3;
                p(a,0,c,tone);
                if((edge>=r-1||dist>2*r-7)&&air.clear(x+a,y-1,z+c))p(a,-1,c,1);
                if(edge==r||a%6==0&&c%6==0){
                    for(int b=-2;b>=-24;b--){
                        if(!air.clear(x+a,y+b,z+c))break;
                        p(a,b,c,b==-3?2:1);
                        if(edge==r&&b<=-4)break;
                    }
                }
            }
            ring(0,0,0,6,2);ring(0,0,0,11,1);
            for(int a=-1;a<=1;a++)for(int c=-1;c<=1;c++)p(a,0,c,3);
            for(int side=0;side<4;side++)rim(side,r);
            for(int da:new int[]{-1,1})for(int dc:new int[]{-1,1}){
                int h=6+s+(dc>0?4:0)+(da<0?2:0);
                spire(da*(r-4),dc*(r-4),h);
            }
            // 六个据点依次使用栈道、钟楼、回廊、断桥、观测台与内殿轮廓。
            int rise=s==5?19:8+s;
            if(s==1||s==4){
                int q=r-5;
                for(int i=-5;i<=5;i++)for(int j=-5;j<=5;j++)if(Math.abs(i)+Math.abs(j)<9)p(i,rise+2,q+j,1);
                for(int i:new int[]{-4,4})spire(i,q,rise+1);
                for(int i=0;i<=rise;i++)for(int a=0;a<2;a++)p(r-5+a,i+1,q-rise+i,4);
                for(int a=4;a<=r-4;a++)for(int k=-1;k<=1;k++)p(a,rise+2,q+k,0);
                ring(0,q,rise+3,4,2);p(0,rise+3,q,3);
            }
            if(s==2||s==5){
                for(int i=-10;i<=10;i+=5)for(int side:new int[]{-1,1}){
                    for(int b=1;b<=rise;b++)p(side*(r-2),b,i,b%6==1?3:2);
                    for(int k=-2;k<=2;k++)p(side*(r-2),rise,i+k,0);
                }
            }
            switch(d){
                case 0->{
                    // 铜肋沿潮沟交叉，蓝光从地板下透上来。
                    for(int c:new int[]{-9,0,9})for(int a=-15;a<=15;a++){
                        int b=6+(int)(11*Math.sqrt(Math.max(0,1-a*a/225.)));
                        for(int j=0;j<3;j++)p(a,b+j,c,j==1?5:2);
                        if(a%5==0){for(int k=1;k<=3;k++)put(a,b-k,c,"chain");p(a,b-4,c,3);}
                    }
                    for(int a:new int[]{-8,8})for(int c=-12;c<=12;c++)if(Math.abs(c)>2){p(a,-1,c,3);p(a,0,c,5);}
                }
                case 1->{
                    for(int b=0;b<7;b++)for(int a=-10+b;a<=10-b;a++)
                        for(int c=r-7+b;c<=r;c++)p(a,b,c,b%2==0?4:2);
                    for(int dir:new int[]{-1,1})for(int k=0;k<6;k++){
                        int a=dir*(r-2-k);for(int b=0;b<=10-k;b++)p(a,b,0,b==10-k?3:1);
                    }
                }
                case 2->{
                    for(int side:new int[]{-1,1})for(int j=-8;j<=8;j+=4){
                        int h=rise+6-Math.abs(j)/2;
                        for(int b=0;b<h;b++){int a=side*(r-3-Math.max(0,b-h+6));p(a,b,j,b%4==0?3:2);p(a+side,b,j,5);}
                    }
                    for(int a=-12;a<=12;a++)for(int c=r-6;c<=r;c++)p(a,9+Math.abs(a)/3,c,4);
                }
                case 3->{
                    for(int c=-12;c<=12;c+=6)for(int a=-15;a<=15;a++){
                        int b=7+Math.min(5,15-Math.abs(a));p(a,b,c,1);
                        if(a!=0&&a%6==0){for(int h=1;h<=4;h++)put(a,b-h,c,"chain");p(a,b-5,c,3);}
                    }
                    for(int a:new int[]{-11,11})for(int c=-10;c<=10;c++){
                        if(air.clear(x+a,y-1,z+c))p(a,-1,c,3);
                        p(a,0,c,5);
                    }
                }
                case 4->{
                    for(int i=0;i<144;i++){
                        double f=i*Math.PI/72;int a=(int)Math.round(12*Math.cos(f)),b=(int)Math.round(12*Math.sin(f));
                        p(a,15+b,r-2,i%9==0?3:2);p(a,15+b,r-1,1);
                        p(b,14+a,5+b/3,i%12==0?3:5);
                    }
                    for(int i=0;i<4;i++)ring(0,0,17+i*2,7+i,2);
                }
            }
            if(s==5)for(int k=0;k<3;k++)ring(0,0,22+k*2,11+k*2,k==1?3:2);
            RealmDetails.dress(this);
            if(d!=3)for(int side:new int[]{-1,1})bridge(r,side,terrain);
            put(0,1,0,"lodestone");
            return plan;
        }
        private HavenBridge.Column column(ServerLevel l,IntBinaryOperator heights,int a,int c){
            if(!l.m_6857_().m_61937_(new BlockPos(x+a,y,z+c)))
                return new HavenBridge.Column(1000,HavenBridge.Surface.OTHER);
            int h=heights.applyAsInt(a,c);
            if(h<l.m_141937_())return new HavenBridge.Column(-1000,HavenBridge.Surface.OTHER);
            var at=new BlockPos(x+a,h,z+c);
            var b=l.m_8055_(at);
            var kind=HavenBridge.Surface.OTHER;
            if(b.m_155947_())kind=HavenBridge.Surface.DEVICE;
            else if(CompassTravel.solid(l,at)&&b.m_60783_(l,at,Direction.UP))
                kind=HavenBridge.Surface.LAND;
            else if(b.m_60819_().m_76170_()&&"minecraft:water".equals(String.valueOf(ForgeRegistries.BLOCKS.getKey(b.m_60734_()))))
                kind=HavenBridge.Surface.WATER;
            return new HavenBridge.Column(h-y,kind);
        }
        void build(ServerLevel l){
            var heights=HavenBridge.heights(x,z,(cx,cz)->{
                // 区块高度图直接给出最上层方块的 Y，不再减一。未加载时也按需取得完整区块。
                var chunk=l.m_6325_(cx,cz);
                return (u,v)->chunk.m_5885_(Heightmap.Types.WORLD_SURFACE,u,v);
            });
            layout((a,h,c)->{
                var foot=new BlockPos(a,h,c);
                return l.m_46859_(foot)&&!l.m_8055_(foot.m_7495_()).m_155947_();
            },(a,c)->column(l,heights,a,c));
            plan.forEach((at,key)->place(l,at,key));
        }
    }
    static int radius(int s){return s==5?23:17+s%3;}
    static boolean footprint(int r,int a,int c){
        return Math.abs(a)<=r&&Math.abs(c)<=r&&Math.abs(a)+Math.abs(c)<=2*r-4;
    }
    // 屋顶最高在地面上方 32 格，世界上界本身不可放置。
    private static final int TOP=32;
    static int surface(int r,int peak,int limit,IntBinaryOperator height){
        for(int a=-r;a<=r;a++)for(int c=-r;c<=r;c++)if(footprint(r,a,c))
            peak=Math.max(peak,height.applyAsInt(a,c));
        return peak+1+TOP<limit?peak+1:-1;
    }
    interface Air {boolean clear(int a,int y,int c);}
    // 自上而下寻找六格通高的洞厅。已查过的空格不重读，遇阻后直接跳到障碍下方。
    static int cavern(int r,int limit,Air air){
        int upper=Math.min(93,limit-TOP-1),width=2*r+1;
        int[] checked=new int[width*width];
        Arrays.fill(checked,upper+6);
        search:for(int y=upper;y>=40;y--){
            for(int a=-r;a<=r;a++)for(int c=-r;c<=r;c++){
                if(!footprint(r,a,c))continue;
                int i=(a+r)*width+c+r,end=Math.min(checked[i],y+6);
                checked[i]=y;
                for(int h=y;h<end;h++)if(!air.clear(a,h,c)){
                    y=h-5; // 下一轮最高查到 h-1。
                    continue search;
                }
            }
            return y;
        }
        return -1;
    }
    BlockPos floor(ServerLevel l,int d,int s){
        if(!l.m_46472_().m_135782_().toString().equals(Realms.world(d)))throw new IllegalArgumentException("遗迹维度不符");
        int x=Realms.x(d,s),z=Realms.z(d,s);
        if(recorded(s))return built(s)?new BlockPos(x,levels[s],z):null;
        int radius=radius(s),limit=l.m_151558_();
        int y=d==3?cavern(radius,limit,(a,h,c)->l.m_46859_(new BlockPos(x+a,h,z+c))):-1;
        if(y<0){
            // 逐列查最高实物，避免三格抽样漏掉细柱、火把和箱子。先按区块加载。
            for(int a=(x-radius)>>4;a<=((x+radius)>>4);a++)
                for(int c=(z-radius)>>4;c<=((z+radius)>>4);c++)l.m_6325_(a,c);
            y=surface(radius,d==4?61:64,limit,(a,c)->l.m_6924_(Heightmap.Types.WORLD_SURFACE,x+a,z+c));
        }
        if(y<0||!l.m_46859_(new BlockPos(x,y+1,z)))return null;
        BlockPos center=new BlockPos(x,y,z);
        new Mason(center,d,s).build(l);levels[s]=y;mask|=1<<s;m_77762_();
        return center;
    }
}
