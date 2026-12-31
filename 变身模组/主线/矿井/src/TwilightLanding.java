package fanshen.mine;

import java.util.*;
import java.util.function.IntBinaryOperator;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.levelgen.structure.BoundingBox;

/** 暮色 4.3.2508 的三处远落点。先按真实分件排候选列，再逐个取得完整区块。 */
final class TwilightLanding {
    enum Site { YETI, NAGA, HYDRA }
    static Site site(String id){
        return switch(id){
            case "twilightforest:yeti_cave"->Site.YETI;
            case "twilightforest:naga_courtyard"->Site.NAGA;
            case "twilightforest:hydra_lair"->Site.HYDRA;
            default->null;
        };
    }
    interface Terrain {
        boolean inside(int x,int z);
        boolean loaded(int cx,int cz);
        // 区块内坐标，返回最高阻挡方块上方一格的高度。
        IntBinaryOperator open(int cx,int cz);
        int safety(BlockPos feet);
    }
    static final int NEAR=35;
    static int safety(int exits,boolean close,boolean near){
        return exits<2||close?-1:(4-exits)*3+(near?NEAR:0);
    }
    private record Column(int x,int z,int bias){}
    private static final int[][] AXES={{1,0},{-1,0},{0,-1},{0,1}};
    // 九头蛇的山体向西北挖开，娜迦庭院保留四面。均维持原有 18 到 34 格范围。
    private static final int[][] HYDRA={{-1,-1},{-1,0},{0,-1},{1,0},{0,1}};
    private static final int[] MOUTH={34,33,32,31,30},RING={30,32,28,34,26},INNER={20,18};
    private static final int[] OFFSETS={0,1,-1,2,-2};
    static BlockPos find(Site site,BoundingBox main,BoundingBox bounds,int bottom,int limit,Terrain terrain){
        var center=main.m_162394_();
        int x=center.m_123341_(),z=center.m_123343_(),floor=main.m_162396_()+2;
        boolean cave=site==Site.YETI;
        // 雪怪洞以分件底面上两格为海平面。洞内浮冰在下方，山顶和下层矿洞均不入选。
        int low=Math.max(bottom+1,Math.max(bounds.m_162396_()-4,floor-(cave?3:1)));
        int high=Math.min(limit-3,Math.min(bounds.m_162400_()+5,floor+(site==Site.NAGA?1:3)));
        if(low>high)return null;
        var groups=new LinkedHashMap<ChunkPos,List<Column>>();
        int[][] bands=cave?new int[][]{MOUTH}:new int[][]{RING,INNER};
        for(int[] band:bands)for(int[] dir:site==Site.HYDRA?HYDRA:AXES)for(int r:band)for(int offset:OFFSETS){
            if(dir[0]!=0&&dir[1]!=0&&offset!=0)continue;
            int i=x+dir[0]*r+dir[1]*offset,k=z+dir[1]*r-dir[0]*offset;
            if(i<bounds.m_162395_()||i>bounds.m_162399_()||k<bounds.m_162398_()||k>bounds.m_162401_())continue;
            // 侧向退路和碰撞检查也留在同一块，不能为一列再加载隔壁区块。
            if((i&15)<2||(i&15)>13||(k&15)<2||(k&15)>13||!terrain.inside(i,k))continue;
            groups.computeIfAbsent(new ChunkPos(i>>4,k>>4),p->new ArrayList<>())
                .add(new Column(i,k,Math.abs(r-(cave?34:30))*4+Math.abs(offset)*2));
        }
        // 已就绪的区块先看。一个区块内有安全落点就返回，最多另取四块。
        var ready=new HashSet<ChunkPos>();
        for(var chunk:groups.keySet())if(terrain.loaded(chunk.f_45578_,chunk.f_45579_))ready.add(chunk);
        BlockPos fallback=null;
        int price=Integer.MAX_VALUE,opened=0;
        for(int pass=0;pass<2;pass++)for(var entry:groups.entrySet()){
            var chunk=entry.getKey();
            if(ready.contains(chunk)!=(pass==0))continue;
            if(pass==1&&opened++>=4)break;
            var height=terrain.open(chunk.f_45578_,chunk.f_45579_);
            if(height==null)continue;
            BlockPos best=null;
            int cost=Integer.MAX_VALUE;
            for(var column:entry.getValue()){
                int top=height.applyAsInt(column.x&15,column.z&15);
                for(int y=low;y<=Math.min(high,top);y++){
                    var at=new BlockPos(column.x,y,column.z);
                    int risk=terrain.safety(at);
                    if(risk<0)continue;
                    int score=column.bias+Math.abs(y-floor)*3+risk;
                    if(risk>=NEAR){
                        if(score<price){price=score;fallback=at;}
                    }else if(score<cost){cost=score;best=at;}
                }
            }
            if(best!=null)return best;
        }
        return fallback;
    }
    private TwilightLanding(){}
}
