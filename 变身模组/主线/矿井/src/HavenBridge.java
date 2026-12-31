package fanshen.mine;

import java.util.HashMap;
import java.util.function.IntBinaryOperator;

/** 坐标相对地基中心。地表高度含树冠、竹子和玩家方块，只能在它们上方架桥。 */
final class HavenBridge {
    enum Surface { LAND, WATER, DEVICE, OTHER }
    record Column(int top,Surface surface){
        // 箱盖和上方操作空间也算作已有建筑，桥面、桥柱和梯井一并避让。
        int reserved(){return surface==Surface.DEVICE?top+2:top;}
    }
    interface Terrain {Column column(int x,int z);}
    enum Exit { PATH, PIER, SHORE, LOOKOUT, CLOSED }
    // deck[0] 是平台边缘。梯井在最后一排外侧，bottom 是下层踏板的方块高度。
    record Route(int[] deck,Exit exit,int bottom){
        // 斜着下坡或从高岸返回时，按相邻最高一步计算，不能只看本排桥面。
        int rail(int i){
            int peak=deck[i];
            if(i>0)peak=Math.max(peak,deck[i-1]);
            if(i+1<deck.length)peak=Math.max(peak,deck[i+1]);
            else if(exit==Exit.PATH)peak=Math.max(peak,bottom);
            return peak+3;
        }
    }
    // 据点中心在区块内的 (8,8)。正负 39 格都在地点簿预载的 5×5 区块里。
    static final int LIMIT=39;
    interface Chunks {IntBinaryOperator load(int cx,int cz);}
    // 步行和地点簿首访使用同一组桥列。每个区块首次用到时取得一次，读区块内的高度。
    static IntBinaryOperator heights(int x,int z,Chunks chunks){
        var loaded=new HashMap<Integer,IntBinaryOperator>();
        return (a,c)->{
            int cx=(x+a)>>4,cz=(z+c)>>4,dx=cx-(x>>4),dz=cz-(z>>4);
            if(Math.abs(a)>2||Math.abs(c)>LIMIT||Math.abs(dx)>2||Math.abs(dz)>2)
                throw new IllegalArgumentException("桥列超出预载区");
            var height=loaded.computeIfAbsent(dx+5*dz,k->chunks.load(cx,cz));
            return height.applyAsInt((x+a)&15,(z+c)&15);
        };
    }
    private final Column[][] rows;

    private HavenBridge(int radius,int side,Terrain terrain){
        rows=new Column[LIMIT-radius+1][5];
        for(int i=1;i<rows.length;i++)for(int x=-2;x<=2;x++)
            rows[i][x+2]=terrain.column(x,side*(radius+i));
    }
    private boolean landing(int i,Surface kind){
        // 不能在断崖前最后一格收桥。桥尾沿行进方向还须有一格能往返的落脚点。
        Column at=rows[i][2],next=rows[i+1][2];
        return at.surface==kind&&next.surface==kind&&Math.abs(next.top-at.top)<=1;
    }
    private int highest(int i,int half){
        int top=rows[i][2].reserved();
        for(int x=1;x<=half;x++)top=Math.max(top,Math.max(rows[i][2-x].reserved(),rows[i][2+x].reserved()));
        return top;
    }
    // 先按每格最多下降一级铺坡，再从岸边倒推需要抬高的桥段，避免撞上反坡。
    private int[] ramp(int end,int minimum){
        int[] deck=new int[end+1];
        for(int i=1;i<=end;i++)deck[i]=Math.max(deck[i-1]-1,highest(i,2)+1);
        deck[end]=Math.max(deck[end],minimum);
        for(int i=end-1;i>=0;i--)deck[i]=Math.max(deck[i],deck[i+1]-1);
        return deck[0]==0?deck:null;
    }
    static Route plan(int radius,int side,Terrain terrain){
        return new HavenBridge(radius,side,terrain).choose();
    }
    private Route choose(){
        int last=rows.length-1;
        for(int i=1;i<last;i++)if(landing(i,Surface.LAND)){
            int shore=rows[i][2].top;
            int[] deck=ramp(i-1,shore-1);
            if(deck!=null&&Math.abs(deck[i-1]-shore)<=1)return new Route(deck,Exit.PATH,shore);
        }
        // 梯背、梯井、下层平台、出入口和去路均须留在探测范围内。
        for(Exit exit:new Exit[]{Exit.SHORE,Exit.PIER,Exit.LOOKOUT}){
            for(int i=last-4;i>=1;i--){
                if(exit!=Exit.LOOKOUT&&!landing(i+3,exit==Exit.SHORE?Surface.LAND:Surface.WATER))continue;
                int bottom=rows[i+3][2].top+1;
                int[] deck=ramp(i,exit==Exit.LOOKOUT?-i:bottom+4);
                if(deck==null)continue;
                if(exit==Exit.LOOKOUT)bottom=deck[i]-7;
                if(bottom<deck[i]-128||deck[i]-bottom<4)continue;
                if(rows[i][2].reserved()>bottom||highest(i+1,1)>=bottom||highest(i+2,1)>=bottom)continue;
                return new Route(deck,exit,bottom);
            }
        }
        // 岩壁贴脸或预载区不足，不能借玩家屋顶做梯背，也不留下断口。
        return new Route(new int[]{0},Exit.CLOSED,0);
    }
}
