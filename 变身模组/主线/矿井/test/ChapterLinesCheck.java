package fanshen.mine;

import java.awt.geom.Line2D;
import java.util.*;
import fanshen.mine.ChapterChart.Link;
import fanshen.mine.ChapterChart.Point;

/** 独立用标准库计算线段与圆心的距离，入口和真实任务即使同号也要各算一次。 */
public final class ChapterLinesCheck {
    private static void check(boolean ok,String why){
        if(!ok)throw new AssertionError(why);
    }
    private static void verify(Link edge,List<Point> points){
        int[] a=edge.xy();
        Point s=edge.from(),t=edge.to();
        check(a.length>=4&&a.length%2==0&&a[0]==s.x()&&a[1]==s.y()
            &&a[a.length-2]==t.x()&&a[a.length-1]==t.y(),"连线端点");
        for(int i=2;i<a.length;i+=2){
            int x=a[i-2],y=a[i-1],u=a[i],v=a[i+1];
            check(x!=u||y!=v,"零长线段");
            for(Point p:points){
                if(p.equals(s)||p.equals(t))continue;
                int r=p.portal()?6:p.id()<66?9:7;
                if(Line2D.ptSegDistSq(x,y,u,v,p.x(),p.y())<=r*r)
                    throw new AssertionError(s+" → "+t+" 穿过 "+p+" "+Arrays.toString(a));
            }
        }
    }
    private static int[] sample(Point a,Point b,List<Point> points,List<Link> earlier){
        var path=ChapterLines.route(a,b,points,earlier);
        verify(new Link(a,b,path),points);
        check(Arrays.equals(path,ChapterLines.route(a,b,points,earlier)),"相同输入走线不稳定");
        return path;
    }
    public static void main(String[] args){
        Point a=new Point(2,-24,-12,true),b=new Point(80,72,-12,false);
        Point sameId=new Point(2,24,-12,false);
        check(sample(a,b,List.of(a,b),List.of()).length==4,"空旷处应当直连");
        check(sample(a,b,List.of(a,b,sameId),List.of()).length>4,"入口与同号任务");
        Point c=new Point(81,24,-50,false),d=new Point(82,24,32,false);
        int[] previous={-24,-12,72,-12};
        var edge=new Link(a,b,previous);
        check(sample(c,d,List.of(c,d),List.of(edge)).length==4,"正常交叉不必绕路");
        Point e=new Point(83,-5,-12,false);
        check(sample(e,b,List.of(a,b,e),List.of(edge)).length>4,"异源共线要错开");
        check(sample(a,e,List.of(a,b,e),List.of(edge)).length==4,"同源短干可复用");
        var wall=new ArrayList<>(List.of(a,b));
        for(int i=-2;i<=2;i++)wall.add(new Point(i+3,24,-12+i*18,false));
        sample(b,a,wall,List.of());
        int count=0,max=0;
        for(int i=0;i<11;i++){
            var chart=ChapterChart.of(i);
            for(var lines:List.of(chart.links,chart.stems))for(Link link:lines){
                verify(link,chart.points);
                count++;max=Math.max(max,link.xy().length/2-2);
            }
        }
        System.out.println("ChapterLinesCheck OK 连线 "+count+"，最多折点 "+max);
    }
    private ChapterLinesCheck(){}
}
