package fanshen.mine;

import java.util.*;

/** 直接按成品任务图复核入口和每条真连线。只检查直线几何，不推断实际画面的避让效果。 */
public final class BranchLayoutCheck {
    private record Line(int a,int b){}
    private static int edges,crosses;
    private static void check(boolean ok,int route,String why){
        if(!ok)throw new AssertionError("路线 "+route+" "+why);
    }
    private static int area(int[] xy,Line line,int i){
        int a=line.a*2,b=line.b*2;
        return (xy[b]-xy[a])*(xy[2*i+1]-xy[a+1])-(xy[b+1]-xy[a+1])*(xy[2*i]-xy[a]);
    }
    private static void inspect(int route){
        int first=Trails.first(route),gate=Trails.ROUTES.get(route).gate();
        int[] points=BranchLayout.positions(route);
        check(points.length==12&&points==BranchLayout.positions(route),route,"未复用六点坐标");
        int[] xy=Arrays.copyOf(points,14); // 第六号位置是入口 (0,0)。
        var lines=new ArrayList<Line>();
        for(int i=0;i<6;i++){
            int x=xy[2*i],y=xy[2*i+1];
            check(x>=24&&x<=138&&Math.abs(y)<=12,route,"越界 "+i);
            for(int j=0;j<i;j++){
                int dx=Math.abs(x-xy[2*j]),dy=Math.abs(y-xy[2*j+1]);
                check(Math.max(dx,dy)>=20&&dx*dx+dy*dy>=23*23,route,"图标过近 "+j+"/"+i);
            }
            for(int id:JourneyData.GRAPH.get(first+i).before()){
                int parent=id==gate?6:id-first;
                check(parent==6||parent>=0&&parent<i,route,"来源异常 "+id);
                int dx=x-xy[parent*2],dy=y-xy[parent*2+1],length=dx*dx+dy*dy;
                check(dx>=18,route,"连线未向右展开 "+id);
                var edge=new Line(parent,i);
                for(int k=0;k<6;k++)if(k!=parent&&k!=i){
                    int dot=(x-xy[2*k])*dx+(y-xy[2*k+1])*dy;
                    int twice=area(xy,edge,k);
                    if(dot>0&&dot<length)check(twice*twice>=49*length,route,"连线压到图标 "+k);
                }
                for(var prior:lines)if(area(xy,prior,parent)*area(xy,prior,i)<0
                    &&area(xy,edge,prior.a)*area(xy,edge,prior.b)<0)crosses++;
                lines.add(edge);
            }
        }
        edges+=lines.size();
        if(route==39){
            check(xy[1]<xy[11]&&xy[9]>xy[11]&&xy[3]==xy[7]&&xy[5]<xy[3],route,"壁龛结晶分支位置");
            check(lines.equals(List.of(new Line(6,0),new Line(6,1),new Line(6,2),
                new Line(1,3),new Line(6,4),new Line(0,5),new Line(4,5))),route,"手排路线依赖已变");
        }
    }
    public static void main(String[] args){
        int routes=Trails.ROUTES.size(),clear=0;
        for(int r=0;r<routes;r++){
            int start=crosses;
            inspect(r);
            if(crosses==start)clear++;
            else check(r!=39,r,"壁龛结晶有交叉");
        }
        check(routes==176&&edges==1242,-1,"路线或入口线数量有变");
        check(clear>=160&&crosses<=24,-1,"直线交叉增加 "+crosses);
        System.out.println("BranchLayoutCheck OK "+routes+" 条路线，"+edges+" 条线，"+clear+" 条路线无直线交叉");
    }
}
