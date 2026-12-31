package fanshen.mine;

import java.util.Arrays;
import java.util.List;
import fanshen.mine.ChapterChart.Link;
import fanshen.mine.ChapterChart.Point;

/** 在图坐标中连两个圆心。先试直线和对称折线，只有密集分支才在整数网格上找通道。 */
final class ChapterLines {
    private final Point from,to;
    private final List<Point> points;
    private final List<Link> earlier;

    private ChapterLines(Point from,Point to,List<Point> points,List<Link> earlier){
        this.from=from;this.to=to;this.points=points;this.earlier=earlier;
    }
    static int[] route(Point from,Point to,List<Point> points,List<Link> earlier){
        int[] path=new ChapterLines(from,to,points,earlier).path();
        // 整数坐标取整可能让相邻的两个拐点落在同一像素。
        int n=2;
        for(int i=2;i<path.length;i+=2){
            if(path[i]==path[n-2]&&path[i+1]==path[n-1])continue;
            path[n++]=path[i];path[n++]=path[i+1];
        }
        if(n<4)throw new IllegalArgumentException("重合节点 "+from+" / "+to);
        return n==path.length?path:Arrays.copyOf(path,n);
    }
    private int radius(Point p){return p.portal()?6:p.id()<66?9:7;}
    private boolean endpoint(Point p){return p.equals(from)||p.equals(to);}

    // 比较投影到线段上的最近距离。用平方值，避免斜线在相邻采样点之间擦过图标。
    private boolean clear(int ax,int ay,int bx,int by,int gap){
        int dx=bx-ax,dy=by-ay,len=dx*dx+dy*dy;
        int l=Math.min(ax,bx),r=Math.max(ax,bx),t=Math.min(ay,by),b=Math.max(ay,by);
        for(Point p:points){
            int rad=radius(p)+gap;
            if(p.x()<l-rad||p.x()>r+rad||p.y()<t-rad||p.y()>b+rad||endpoint(p))continue;
            int x=p.x()-ax,y=p.y()-ay,dot=x*dx+y*dy;
            if(dot>=len){x-=dx;y-=dy;}
            if(dot<=0||dot>=len){
                if(x*x+y*y<=rad*rad)return false;
            }else{
                long cross=x*dy-y*dx;
                if(cross*cross<=(long)rad*rad*len)return false;
            }
        }
        // 同一起点的分叉可以共用一段。异源线仅限制共线长度，普通交叉不挡路。
        if(len<=100)return true;
        for(Link link:earlier){
            if(link.from().equals(from))continue;
            int[] v=link.xy();
            for(int i=2;i<v.length;i+=2){
                int x=v[i-2]-ax,y=v[i-1]-ay;
                if(x*dy!=y*dx)continue;
                int u=v[i]-ax,w=v[i+1]-ay;
                if(u*dy!=w*dx)continue;
                int a=x*dx+y*dy,c=u*dx+w*dy;
                long overlap=Math.min(len,Math.max(a,c))-Math.max(0,Math.min(a,c));
                if(overlap>0&&overlap*overlap>100L*len)return false;
            }
        }
        return true;
    }

    private int[] path(){
        int x=from.x(),y=from.y(),u=to.x(),v=to.y();
        if(clear(x,y,u,v,1))return new int[]{x,y,u,v};
        double len=Math.hypot(u-x,v-y);
        if(len==0)return new int[]{x,y,u,v};
        double dx=(u-x)/len,dy=(v-y)/len;
        for(int h=4;h<=24;h+=4){
            for(int side=-1;side<=1;side+=2){
                int ox=(int)Math.round(-dy*h*side),oy=(int)Math.round(dx*h*side);
                int mx=(x+u)/2+ox,my=(y+v)/2+oy;
                if(clear(x,y,mx,my,1)&&clear(mx,my,u,v,1))return new int[]{x,y,mx,my,u,v};
                if(len<32)continue;
                double run=Math.min(h,len*.25);
                int ix=(int)Math.round(dx*run),iy=(int)Math.round(dy*run);
                int a=x+ix+ox,b=y+iy+oy,c=u-ix+ox,d=v-iy+oy;
                if(clear(x,y,a,b,1)&&clear(a,b,c,d,1)&&clear(c,d,u,v,1))
                    return new int[]{x,y,a,b,c,d,u,v};
            }
        }
        int[] route=grid(1,false);
        if(route==null)route=grid(0,true);
        // 仅在图标本身围成封闭圈时退让一个像素，仍保留可见连线。
        if(route==null)route=grid(-1,true);
        return route!=null?route:new int[]{x,y,u,v};
    }

    private int[] grid(int gap,boolean full){
        int l=Math.min(from.x(),to.x()),r=Math.max(from.x(),to.x());
        int t=Math.min(from.y(),to.y()),b=Math.max(from.y(),to.y());
        if(full)for(Point p:points){
            l=Math.min(l,p.x());r=Math.max(r,p.x());t=Math.min(t,p.y());b=Math.max(b,p.y());
        }
        int pad=full?12:24;
        l-=pad;t-=pad;
        int w=r+pad-l+1,h=b+pad-t+1;
        int[] prev=new int[w*h],queue=new int[w*h];
        // 预留一圈边界，搜索时只访问内部。-1 为障碍，0 为未访问。
        Arrays.fill(prev,0,w,-1);Arrays.fill(prev,prev.length-w,prev.length,-1);
        for(int i=w;i<prev.length;i+=w)prev[i-1]=prev[i]=-1;
        for(Point p:points){
            if(endpoint(p))continue;
            int x=p.x()-l,y=p.y()-t,rad=radius(p)+gap;
            if(x+rad<1||x-rad>=w-1||y+rad<1||y-rad>=h-1)continue;
            for(int j=Math.max(1,y-rad);j<=Math.min(h-2,y+rad);j++){
                int half=(int)Math.sqrt(rad*rad-(j-y)*(j-y));
                int lo=Math.max(1,x-half),hi=Math.min(w-2,x+half);
                if(lo<=hi)Arrays.fill(prev,j*w+lo,j*w+hi+1,-1);
            }
        }
        int start=(from.y()-t)*w+from.x()-l,end=(to.y()-t)*w+to.x()-l;
        if(prev[start]!=0||prev[end]!=0)return null;
        int[] step={1,-1,w,-w,w+1,w-1,1-w,-w-1};
        queue[0]=prev[start]=start;
        for(int read=0,tail=1;read<tail&&prev[end]==0;read++){
            int here=queue[read];
            for(int delta:step){
                int next=here+delta;
                if(prev[next]!=0)continue;
                prev[next]=here;queue[tail++]=next;
            }
        }
        if(prev[end]==0)return null;
        // 复用队列倒存路径。每次直达最远的可见点，删掉像素阶梯。
        int n=0;
        for(int i=end;i!=start;i=prev[i])queue[n++]=i;
        int[] out=new int[2*n+2];int count=0,x=from.x(),y=from.y();
        out[count++]=x;out[count++]=y;
        while(n>0){
            int j=0;
            while(j<n-1&&!clear(x,y,l+queue[j]%w,t+queue[j]/w,gap))j++;
            x=l+queue[j]%w;y=t+queue[j]/w;
            out[count++]=x;out[count++]=y;
            n=j;
        }
        return Arrays.copyOf(out,count);
    }
}
