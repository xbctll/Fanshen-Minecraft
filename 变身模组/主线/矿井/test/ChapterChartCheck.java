package fanshen.mine;

import java.util.*;
import static fanshen.mine.JourneyData.GRAPH;

/** 以任务表和服务端结算为准，核对行卷的节点、直接前置与首屏。无需创建客户端或世界。 */
public final class ChapterChartCheck {
    private static final List<String> LABELS=List.of("第一章","第二章","第三章","第四章","第五章","第六章",
        "第七章","第八章","第九章","第十章","第十一章");
    private record Edge(int from,int to){}

    private static void check(boolean ok,String why){
        if(!ok)throw new AssertionError(why);
    }

    // 从显示的规则推断玩家会选哪些前置，再与实际结算逐种组合对照，不依赖画图时的分支分类。
    private static void rule(int id){
        var spec=GRAPH.get(id);
        int[] parents=spec.before();
        if(parents.length<2)return;
        String label=ChapterChart.rule(id);
        int tablet=-1;
        if("读碑＋二选一".equals(label)){
            for(int p:parents)if(p>=Trails.BASE&&Trails.step(p).key().matches("d[0-4]clue")){
                check(tablet<0,"遗迹有多个读碑前置 "+id);
                tablet=p;
            }
            check(tablet>=0,"遗迹缺读碑前置 "+id);
        }
        boolean[] done=new boolean[GRAPH.size()];
        for(int mask=0;mask<(1<<parents.length);mask++){
            for(int i=0;i<parents.length;i++)done[parents[i]]=(mask&(1<<i))!=0;
            int n=Integer.bitCount(mask);
            boolean shown=switch(label){
                case "任选" -> n>=1;
                case "全部" -> n==parents.length;
                case "五选三" -> parents.length==5&&n>=3;
                case "四选三" -> parents.length==4&&n>=3;
                case "读碑＋二选一" -> parents.length==3&&done[tablet]&&n>=2;
                default -> throw new AssertionError("未知前置说明 "+id+" "+label);
            };
            check(shown==JourneyData.complete(id,spec,done),
                "图示与结算不符 "+id+" "+label+" 前置 "+Arrays.toString(parents)+" 组合 "+Integer.toBinaryString(mask));
        }
    }

    private static int chapter(int c,boolean[] seen,Set<Edge> missing){
        String name=LABELS.get(c);
        check(name.equals(ChapterChart.label(c)),"章节标签应为 "+name);
        var chart=ChapterChart.of(c);
        // 入口可复用同一个任务号。连线要落在本图的具体坐标，不能只比任务号。
        var points=new HashSet<>(chart.points);
        var visible=new ArrayList<ChapterChart.Point>();
        for(var p:chart.points){
            int id=p.id();
            check(id>=0&&id<seen.length,name+" 未知节点 "+id);
            if(p.portal())continue;
            check(Trails.chapter(id)==c,name+" 混入别章任务 "+id);
            check(!seen[id],name+" 重复任务 "+id);
            seen[id]=true;
            if(p.x()<0||p.x()>672||p.y()<-161||p.y()>161)continue;
            for(var q:visible){
                if(Math.hypot(p.x()-q.x(),p.y()-q.y())<17)
                    throw new AssertionError(name+" 首屏中心距不足 17 格 "+p+" 与 "+q);
            }
            visible.add(p);
        }
        check(visible.size()==102,name+" 首屏只有 "+visible.size()+" 个真实任务");
        for(var link:chart.links){
            var a=link.from();
            var b=link.to();
            check(points.contains(a)&&points.contains(b),name+" 端点未在图中 "+a+" → "+b);
            var edge=new Edge(a.id(),b.id());
            check(!b.portal(),name+" 连线终点不能是入口 "+edge);
            check(a.portal()||Trails.chapter(a.id())==c,name+" 跨章来源必须用入口 "+edge);
            check(missing.remove(edge),name+" 重复或非直接前置 "+edge);
            int[] xy=link.xy();
            check(xy!=null&&xy.length>=4&&xy.length%2==0,name+" 线段坐标不完整 "+edge);
            check(xy[0]==a.x()&&xy[1]==a.y()&&xy[xy.length-2]==b.x()&&xy[xy.length-1]==b.y(),
                name+" 端点未对准中心 "+edge+" "+Arrays.toString(xy));
        }
        return visible.size();
    }

    public static void main(String[] args){
        check(GRAPH.size()==1122,"任务总数变为 "+GRAPH.size());
        boolean[] seen=new boolean[GRAPH.size()];
        var missing=new LinkedHashSet<Edge>();
        int cross=0;
        for(int to=0;to<seen.length;to++)for(int from:GRAPH.get(to).before()){
            var edge=new Edge(from,to);
            check(missing.add(edge),"任务表重复前置 "+edge);
            if(Trails.chapter(from)!=Trails.chapter(to))cross++;
        }
        int edges=missing.size();
        check(edges==1337,"直接前置总数变为 "+edges);
        int[] counts=new int[LABELS.size()];
        for(int c=0;c<counts.length;c++)counts[c]=chapter(c,seen,missing);
        if(!missing.isEmpty())throw new AssertionError("遗漏 "+missing.size()+" 条前置，首条 "+missing.iterator().next());
        for(int id=0;id<seen.length;id++){
            check(seen[id],"遗漏真实任务 "+id);
            rule(id);
        }
        System.out.println("ChapterChartCheck OK 任务 "+seen.length+"，直接前置 "+edges+
            "，其中跨章 "+cross+"，各章首屏 "+Arrays.toString(counts));
    }
    private ChapterChartCheck(){}
}
