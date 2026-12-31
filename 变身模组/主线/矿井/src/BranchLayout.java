package fanshen.mine;

/** 章节图的六个目标。第七个位置只用于核对入口线，不占任务编号。 */
final class BranchLayout {
    private static final int ENTRY=6;
    private static final int[][] CACHE=new int[Trails.ROUTES.size()][];

    // 同一套点位的线段避让和交叉只算一次。每条有向线用起点 × 6 加终点编号。
    private static final class Shape {
        final int[] xy;
        final int[] cost=new int[42];
        final long[] crossings=new long[42];
        int x(int i){return i==ENTRY?0:xy[2*i];}
        int y(int i){return i==ENTRY?0:xy[2*i+1];}
        int side(int a,int b,int p){
            return (x(b)-x(a))*(y(p)-y(a))-(y(b)-y(a))*(x(p)-x(a));
        }
        Shape(int... xy){
            this.xy=xy;
            for(int a=0;a<=ENTRY;a++)for(int b=0;b<6;b++){
                int dx=x(b)-x(a),dy=y(b)-y(a),line=a*6+b;
                if(dx<18)continue;
                int score=dx+3*Math.abs(dy)+2*Math.max(0,dx-60);
                for(int i=0;i<6;i++)if(i!=a&&i!=b){
                    int u=x(i)-x(a),v=y(i)-y(a);
                    double t=Math.max(0,Math.min(1,(double)(u*dx+v*dy)/(dx*dx+dy*dy)));
                    double d=Math.hypot(u-t*dx,v-t*dy);
                    if(d<12)score+=(int)((12-d)*(12-d)*100);
                    if(d<7)score+=50_000;
                }
                cost[line]=score;
                for(int u=0;u<=ENTRY;u++)for(int v=0;v<6;v++)
                    if(side(a,b,u)*side(a,b,v)<0&&side(u,v,a)*side(u,v,b)<0)
                        crossings[line]|=1L<<(u*6+v);
            }
        }
    }

    private static final Shape[] SHAPES={
        new Shape(24,-12, 24,12, 52,0, 81,-12, 81,12, 138,0),
        new Shape(24,-12, 24,12, 52,0, 81,0, 110,0, 138,0),
        new Shape(24,-12, 24,12, 53,-12, 53,12, 88,0, 138,0),
        new Shape(24,-12, 47,12, 70,-12, 92,12, 115,-12, 138,12),
        new Shape(24,0, 47,0, 70,-4, 92,4, 115,0, 138,0),
        new Shape(24,-12, 47,12, 70,0, 92,-12, 115,12, 138,0),
        new Shape(24,-12, 47,0, 70,12, 92,-12, 115,0, 138,12),
        new Shape(24,-12, 24,12, 90,0, 113,-12, 113,12, 138,0),
        new Shape(35,-12, 35,12, 69,0, 103,-12, 103,12, 138,0),
        new Shape(24,-12, 24,12, 47,0, 82,12, 116,1, 138,-12),
        new Shape(24,-12, 47,0, 70,12, 93,-12, 116,1, 138,-11),
        new Shape(24,-12, 24,12, 60,-12, 84,0, 110,-12, 138,0),
        new Shape(24,12, 47,-12, 68,4, 90,-4, 118,12, 138,-12),
        new Shape(24,0, 48,-12, 48,12, 114,-12, 114,12, 138,0),
        new Shape(24,-12, 28,12, 53,-12, 53,12, 74,0, 138,0),
        new Shape(24,-12, 42,12, 82,-3, 104,12, 109,-12, 138,0)
    };

    // 返回值按任务原序排列，由绘制方只读复用。
    static synchronized int[] positions(int route){
        // 壁龛结晶：玄武岩和紫水晶上下合流，闪长岩支线与发光浆果各留入口。
        if(CACHE[route]==null)CACHE[route]=route==39
            ?new int[]{82,-8, 24,12, 24,-12, 48,12, 105,5, 138,0}
            :new BranchLayout(route).best;
        return CACHE[route];
    }

    private final int[][] parents=new int[6][];
    private final int[] slot={0,0,0,0,0,0,ENTRY};
    private final int[] best=new int[12];
    private int limit=Integer.MAX_VALUE;

    private BranchLayout(int route){
        int base=Trails.first(route),gate=Trails.ROUTES.get(route).gate();
        for(int i=0;i<6;i++){
            int[] ids=JourneyData.GRAPH.get(base+i).before().clone();
            for(int j=0;j<ids.length;j++)ids[j]=ids[j]==gate?ENTRY:ids[j]-base;
            parents[i]=ids;
        }
        for(Shape shape:SHAPES)place(shape,0,0,0L,0);
    }

    // 任务表保证前置编号更小。只扩展真正向右且尚有机会改进的排法。
    private void place(Shape shape,int i,int used,long lines,int score){
        if(i==6){
            limit=score;
            for(int j=0;j<6;j++){best[2*j]=shape.x(slot[j]);best[2*j+1]=shape.y(slot[j]);}
            return;
        }
        candidate:for(int j=0;j<6;j++){
            if((used&(1<<j))!=0)continue;
            int next=score+4*Math.abs(i-j)+(i==5?9*(138-shape.x(j)):0);
            long added=lines;
            for(int parent:parents[i]){
                int edge=slot[parent]*6+j;
                if(shape.cost[edge]==0)continue candidate;
                next+=shape.cost[edge]+14_000*Long.bitCount(lines&shape.crossings[edge]);
                added|=1L<<edge;
            }
            if(next>=limit)continue;
            slot[i]=j;
            place(shape,i+1,used|(1<<j),added,next);
        }
    }
}
