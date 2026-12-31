package fanshen.mine;

/** 图面内部使用逻辑像素。缩放前后将指针压住的同一位置留在原处。 */
final class ChartCamera {
    private int left,right,top,bottom;
    private ChapterChart chart;
    private double sx,sy,cx=ChapterChart.CENTER,cy,zoom=1;
    private static final double LIMIT=ChapterChart.HALF_HEIGHT;
    private double middleX(){return (left+right)*.5;}
    private double middleY(){return (top+bottom)*.5;}
    private double width(){return (right-left)/(2*sx);}
    private double height(){return (bottom-top)/(2*sy);}
    private static double limit(double v,double a,double b){return Math.max(a,Math.min(b,v));}
    private void clamp(){
        double half=width();
        double margin=Math.max(0,ChapterChart.CENTER-half);
        cx=limit(cx,ChapterChart.CENTER-margin,ChapterChart.CENTER+margin);
        double bound=Math.max(0,LIMIT-height());
        cy=limit(cy,-bound,bound);
    }
    private void scale(){
        double dx=(right-left-2)/(2.0*ChapterChart.CENTER),dy=(bottom-top-1)/(2.0*LIMIT);
        sx=Math.min(dx,dy*1.28)*zoom;
        sy=Math.min(dy,dx*1.18)*zoom;
    }
    void layout(ChapterChart chart,int l,int t,int r,int b){
        this.chart=chart;
        left=l;right=r;top=t;bottom=b;
        scale();clamp();
    }
    void center(ChapterChart.Point point){
        zoom=1;scale();
        cx=ChapterChart.CENTER;
        cy=0;
        clamp();
    }
    void focus(ChapterChart.Point p){
        zoom=2;scale();cx=p.x();cy=p.y();clamp();
    }
    void move(double dx,double dy){cx-=dx/sx;cy-=dy/sy;clamp();}
    void zoom(double x,double y,double delta){
        ChapterChart.Point target=nearest(chart,x,y);
        double ax=(x-middleX())/sx+cx,ay=(y-middleY())/sy+cy;
        zoom=limit(zoom*Math.pow(1.2,delta),1,3.5);
        scale();cx=ax-(x-middleX())/sx;cy=ay-(y-middleY())/sy;clamp();
        // 图标随着缩放而变大。贴边时只移动被裁掉的那几像素，避免目标突然消失。
        if(target!=null&&!visible(target)){
            int r=radius(target)+2,u=x(target.x()),v=y(target.y());
            cx+=(u-limit(u,left+r,right-1-r))/sx;
            cy+=(v-limit(v,top+r,bottom-1-r))/sy;
            clamp();
        }
    }
    int x(int x){return (int)Math.round(middleX()+(x-cx)*sx);}
    int y(int y){return (int)Math.round(middleY()+(y-cy)*sy);}
    int radius(ChapterChart.Point p){
        return p.portal()?Math.max(2,(int)Math.round(5*Math.min(sx,sy))):
            Math.max(p.id()<Trails.BASE?5:4,(int)Math.round((p.id()<Trails.BASE?11:8.4)*Math.min(sx,sy)));
    }
    int hit(ChapterChart.Point p){return Math.max(radius(p),Math.min(13,(int)Math.round(10*Math.min(sx,sy))));}
    boolean inside(double x,double y){return x>=left&&x<right&&y>=top&&y<bottom;}
    boolean visible(ChapterChart.Point p){
        int x=x(p.x()),y=y(p.y()),r=radius(p);
        return x-r>=left&&x+r<right&&y-r>=top&&y+r<bottom;
    }
    int thumbStart(){return top+(int)Math.round((bottom-top)*Math.max(0,cy+LIMIT-height())/(2*LIMIT));}
    int thumbEnd(){return bottom-(int)Math.round((bottom-top)*Math.max(0,LIMIT-cy-height())/(2*LIMIT));}
    ChapterChart.Point nearest(ChapterChart chart,double mx,double my){
        if(!inside(mx,my))return null;
        ChapterChart.Point best=null;double score=Double.MAX_VALUE;
        for(var p:chart.points){
            if(!visible(p))continue;
            double dx=mx-x(p.x()),dy=my-y(p.y()),d=dx*dx+dy*dy;
            if(Math.max(Math.abs(dx),Math.abs(dy))>hit(p))continue;
            // 入口书签的扩大热区不能抢走真实图标。相邻图标再以圆心距离消歧。
            double rank=d;
            if(!p.portal()&&d<=radius(p)*radius(p))rank-=10000;
            if(rank<score){best=p;score=rank;}
        }
        return best;
    }
    int percent(){return (int)Math.round(zoom*100);}
}
