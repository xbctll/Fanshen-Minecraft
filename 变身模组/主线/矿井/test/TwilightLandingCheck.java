package fanshen.mine;

import java.util.*;
import java.util.function.IntBinaryOperator;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import static fanshen.mine.TwilightLanding.*;

/** 以 FirstRoad 的分件范围和冰面高度作样本，不请求真实世界区块。 */
public final class TwilightLandingCheck {
    private static final BoundingBox CAVE=new BoundingBox(-842,-2,-3354,-774,15,-3286);
    private static final BlockPos EAST=new BlockPos(-774,0,-3320),WEST=new BlockPos(-842,0,-3320);
    private static int checks;
    private static void check(boolean ok,String why){
        if(!ok)throw new AssertionError(why);
        checks++;
    }
    private static final class Probe implements Terrain {
        final Set<ChunkPos> warm=new HashSet<>(),opened=new LinkedHashSet<>();
        final Set<BlockPos> seen=new HashSet<>();
        final Map<BlockPos,Integer> candidates=new HashMap<>();
        boolean border=true;
        int top=24;
        public boolean inside(int x,int z){return border;}
        public boolean loaded(int cx,int cz){return warm.contains(new ChunkPos(cx,cz));}
        public IntBinaryOperator open(int cx,int cz){
            check(opened.add(new ChunkPos(cx,cz)),"重复取同一区块");
            return (a,b)->{
                check(a>=0&&a<16&&b>=0&&b<16,"高度图须使用区块内坐标");
                if(cx==-49&&cz==-208&&a==10&&b==8)return Math.min(19,top);
                return top;
            };
        }
        public int safety(BlockPos p){
            check(opened.contains(new ChunkPos(p)),"候选区块尚未就绪");
            check((p.m_123341_()&15)>=2&&(p.m_123341_()&15)<=13&&
                (p.m_123343_()&15)>=2&&(p.m_123343_()&15)<=13,"邻格复核跨界");
            seen.add(p);
            return candidates.getOrDefault(p,-1);
        }
        BlockPos cave(){return find(Site.YETI,CAVE,CAVE,-32,256,this);}
    }
    private static void mouths(){
        var p=new Probe();
        p.candidates.put(EAST,safety(2,false,false));
        p.candidates.put(new BlockPos(-778,-3,-3320),safety(4,false,false));
        check(EAST.equals(p.cave()),"真正洞口优先于更深的冰室");
        check(p.opened.equals(Set.of(new ChunkPos(-49,-208))),"首个洞口只应补一个区块");
        var warm=new Probe();
        warm.candidates.put(WEST,0);warm.warm.add(new ChunkPos(WEST));
        check(WEST.equals(warm.cave())&&warm.opened.equals(warm.warm),"优先已载入的安全入口");
        var side=new Probe();
        var lateral=EAST.m_7918_(0,0,-2);
        side.candidates.put(lateral,0);
        check(lateral.equals(side.cave())&&side.opened.size()==1,"中线被挡，先查同一洞口的侧格");
        for(int risk:new int[]{safety(1,false,false),safety(4,true,true),safety(4,false,true)}){
            var alt=new Probe();
            alt.candidates.put(EAST,risk);alt.candidates.put(WEST,0);
            check(WEST.equals(alt.cave()),"缺退路或附近有敌时应换洞口");
        }
        var blocked=new Probe();
        blocked.candidates.put(new BlockPos(-808,-1,-3320),0);
        blocked.candidates.put(new BlockPos(-778,24,-3320),0);
        blocked.candidates.put(new BlockPos(-778,-6,-3320),0);
        blocked.candidates.put(new BlockPos(-778,-3,-3290),0);
        check(blocked.cave()==null&&blocked.opened.size()==4,"不能落在中心、山顶、地下或斜角");
        for(BlockPos q:blocked.seen){
            int dx=Math.abs(q.m_123341_()+808),dz=Math.abs(q.m_123343_()+3320);
            check(Math.min(dx,dz)<=2&&Math.max(dx,dz)>=30&&Math.max(dx,dz)<=34&&
                Math.abs(q.m_123342_())<=3,"候选必须在洞口带");
        }
        blocked.opened.clear();blocked.candidates.put(EAST,0);
        check(EAST.equals(blocked.cave()),"上次失败不应锁死重试");
        var missing=new Probe();missing.top=-32;
        check(missing.cave()==null&&missing.seen.isEmpty(),"无地表时不能假定安全");
        var border=new Probe();border.border=false;
        check(border.cave()==null&&border.opened.isEmpty(),"边界外不能取区块");
        var shifted=new BoundingBox(102,38,198,170,55,266);
        var moved=new Probe();moved.top=64;
        BlockPos target=new BlockPos(170,40,232);moved.candidates.put(target,0);
        check(target.equals(find(Site.YETI,shifted,shifted,-32,256,moved)),"必须使用分件实际中心和相对高度");
    }
    private static void arenas(){
        var court=new BoundingBox(-270,4,-2062,-226,14,-2018);
        var full=new BoundingBox(-295,4,-2087,-201,15,-1993);
        var naga=new Probe();
        var path=new BlockPos(-218,5,-2040);naga.candidates.put(path,0);
        check(path.equals(find(Site.NAGA,court,full,-32,256,naga))&&naga.opened.size()==1,"娜迦庭院按主件定位，允许走到外圈");
        var hill=new BoundingBox(-26,0,-26,42,17,42);
        var hydra=new Probe();
        var edge=new BlockPos(-22,1,-22);hydra.candidates.put(edge,0);
        check(edge.equals(find(Site.HYDRA,hill,hill,-32,256,hydra))&&hydra.opened.size()==1,"九头蛇西北开口");
        for(Site site:new Site[]{Site.NAGA,Site.HYDRA}){
            var none=new Probe();none.candidates.put(new BlockPos(8,1,8),0);
            check(find(site,hill,hill,-32,256,none)==null&&none.opened.size()<=4,"失败不能退到中央或无限加载");
            for(BlockPos p:none.seen){
                int r=Math.max(Math.abs(p.m_123341_()-8),Math.abs(p.m_123343_()-8));
                check(r>=18&&r<=34,"不能离开原竞技场范围");
            }
        }
        check(site("twilightforest:yeti_cave")==Site.YETI&&site("twilightforest:naga_courtyard")==Site.NAGA&&
            site("twilightforest:hydra_lair")==Site.HYDRA,"三类远落点入口");
        for(String key:List.of("minecraft:stronghold","cataclysm:cursed_pyramid","cataclysm:soul_black_smith",
                "twilightforest:knight_stronghold","twilightforest:lich_tower","other:yeti_cave"))
            check(site(key)==null,"不能接管 "+key);
    }
    public static void main(String[] args){
        mouths();arenas();
        System.out.println("TwilightLandingCheck OK "+checks);
    }
    private TwilightLandingCheck(){}
}
