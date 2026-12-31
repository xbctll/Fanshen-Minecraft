package fanshen.mine;

import java.util.*;

/**
 * 一页六枚章印。按本页实际依赖连线选位，先避开其他章印与题字，再照顾阅读方向。
 * 几种常见骨架的曲线碰撞只算一次。结果按拓扑缓存，不在游戏每帧里枚举。
 */
final class RouteLayout {
    private static final int HIT=1_000_000;
    private static final Map<Integer,int[]> cache=new HashMap<>();
    private static final class Paper {
        final int[] xy;
        final int[][] cost=new int[6][6];
        Paper(int... points){
            xy=points;
            for(int a=0;a<6;a++)for(int b=0;b<6;b++)if(a!=b){
                int dx=x(b)-x(a),dy=y(b)-y(a);
                int weight=2*Math.abs(dx)+Math.abs(dy);
                if(dx<0)weight+=430;
                if(dx==0)weight+=dy<0?170:55;
                cost[a][b]=weight+(pierces(a,b)?HIT:0);
            }
        }
        int x(int i){return xy[i*2];}
        int y(int i){return xy[i*2+1];}
        private boolean pierces(int a,int b){
            int lo=100,hi=0;for(int i=0;i<6;i++){lo=Math.min(lo,y(i));hi=Math.max(hi,y(i));}
            // 坐标百分比上的安全余量，取窄窗口与宽窗口的并集。
            double ht=hi-lo,limit=lo==0?.26:.51;
            for(int t=1;t<64;t++){
                double u=t/64.0;
                double x=x(a)+(x(b)-x(a))*u,y=y(a)+(y(b)-y(a))*u*u*(3-2*u);
                for(int j=0;j<6;j++)if(j!=a&&j!=b&&Math.abs(x-x(j))<=11.9&&
                    y>=y(j)-ht*(lo==0?.19:.35)&&y<=y(j)+ht*limit)return true;
            }
            return false;
        }
        private int side(int a,int b,int p){return (x(p)-x(a))*(y(b)-y(a))-(x(b)-x(a))*(y(p)-y(a));}
        boolean cross(int a,int b,int u,int v){
            return side(a,b,u)*side(a,b,v)<0&&side(u,v,a)*side(u,v,b)<0;
        }
    }
    private static final Paper[] PAPERS={
        new Paper(10,13,10,87,36,13,36,87,64,50,90,50),
        new Paper(10,13,10,87,50,13,50,87,90,13,90,87),
        new Paper(10,50,36,13,36,87,64,13,64,87,90,50),
        new Paper(10,13,10,87,36,50,64,13,64,87,90,50),
        new Paper(10,50,36,0,36,50,36,100,64,50,90,50),
        new Paper(10,0,10,50,10,100,40,50,65,50,90,50),
        new Paper(10,0,10,50,10,100,55,50,90,0,90,100),
        new Paper(10,0,10,50,10,100,90,0,90,50,90,100),
        new Paper(10,0,10,100,36,50,64,0,64,100,90,50),
        new Paper(10,0,34,0,64,0,90,0,23,100,76,100),
        new Paper(10,0,36,0,64,0,36,100,64,100,90,100),
        new Paper(10,50,36,50,64,0,64,100,90,0,90,100),
        new Paper(10,0,10,100,36,0,36,100,65,0,90,0),
        new Paper(10,0,10,100,48,0,48,50,48,100,90,50),
        new Paper(10,50,36,0,36,100,64,0,64,50,90,100),
        new Paper(10,0,10,100,36,50,64,50,90,0,90,100)
    };
    private final int[] pos=new int[6],best=new int[12];
    private final int[] from=new int[6];
    private int cost=Integer.MAX_VALUE;
    static int[] choose(int links){return cache.computeIfAbsent(links,v->new RouteLayout(v).best);}
    private RouteLayout(int links){
        for(int j=1;j<6;j++)from[j]=(links>>>(j*(j-1)/2))&((1<<j)-1);
        for(Paper p:PAPERS)place(p,0,0,0);
    }
    private void place(Paper p,int id,int used,int score){
        if(score>=cost)return;
        if(id==6){
            cost=score;
            for(int i=0;i<6;i++){best[2*i]=p.x(pos[i]);best[2*i+1]=p.y(pos[i]);}
            return;
        }
        for(int slot=0;slot<6;slot++){
            int bit=1<<slot;if((used&bit)!=0)continue;
            int n=score+Math.abs(slot-id)*5;
            if(id==0)n+=p.x(slot)*4+p.y(slot);
            if(id==5)n+=(100-p.x(slot))*6;
            for(int a=0;a<id;a++)if((from[id]&(1<<a))!=0){
                n+=p.cost[pos[a]][slot];
                for(int j=1;j<id;j++)if(j!=a)for(int k=0;k<j;k++)if(k!=a&&(from[j]&(1<<k))!=0&&p.cross(pos[a],slot,pos[k],pos[j]))n+=2500;
            }
            if(n<cost){pos[id]=slot;place(p,id+1,used|bit,n);}
        }
    }
}
