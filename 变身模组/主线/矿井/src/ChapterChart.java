package fanshen.mine;

import java.util.*;
import static fanshen.mine.JourneyData.GRAPH;

/** 每章一张图。任务只有一个真实位置，菱形只是指回同一入口的书签。 */
final class ChapterChart {
    static final int CENTER=336, HALF_HEIGHT=161;
    static final String[] NUM={"一","二","三","四","五","六","七","八","九","十","十一"};
    static String label(int c){return "第"+NUM[c]+"章";}
    record Point(int id,int x,int y,boolean portal){}
    record Link(Point from,Point to,int[] xy){}
    // 主干按本章的叙事次序放置。连线另外根据前置生成，空间相邻不表示有依赖。
    private static final int[][] MAIN={
        {49,-11,131,11, 433,-11,356,11, 541,0,623,0},
        {192,-17,192,17, 357,-11,357,11, 541,0,623,0},
        {281,0, 446,-12,399,12, 623,-12,542,12,623,12},
        {49,-11,131,11, 213,-11,295,11, 377,-11,623,0},
        {131,0, 224,-16, 345,0,388,-16,388,16,623,0},
        {192,-17,357,-11, 192,17,357,11, 541,0,623,0},
        {131,-12,131,12, 499,-11,499,11, 543,0,623,0},
        {213,0, 295,0,131,12,377,0,459,12,623,0},
        {194,-15,340,-15, 194,15,340,15,456,0,623,0},
        {213,-12,213,12, 541,0,582,-12,582,12,640,0},
        {170,-13,170,13, 229,0,294,0,554,-12,554,12}
    };
    // 只为入口安排走向，不在这里定义前置。相同入口共用一段干线。
    private static final int[][] ABOVE={
        {0,0,0,0,0,0,0,2}, {4,4,4,4,4,4,4,4},
        {5,5,5,5,5,5,13,13}, {18,18,18,20,22,22,22,22},
        {11,24,24,24,24,24,24,24}, {22,22,22,22,22,22,22,22},
        {11,11,11,11,11,17,29,29}, {41,41,42,43,43,43,45,45},
        {47,47,47,47,47,47,47,47}, {47,47,47,47,47,47,56,56},
        {35,35,35,63,47,47,47,59}
    };
    private static Point source(int chapter,int id,int fallback){
        int x=49,y=0;
        switch(chapter){
            case 3 -> x=21;
            case 5 -> y=id==22?-12:12;
            case 6 -> {
                x=switch(id){case 11->49;case 17,19->459;case 15->214;case 23->267;case 25->320;case 29->575;default->373;};
                y=switch(id){case 17,15,29,25->-11;case 19,23,35->11;default->0;};
            }
            case 8 -> {x=id==47?49:410+36*(id-6);y=id==47?0:id%2==0?-14:14;}
            case 10 -> {
                x=switch(id){case 35->49;case 40->131;case 16->96;case 44->252;case 59->477;default->374;};
                y=switch(id){case 35->-11;case 40,44->11;default->0;};
            }
            default -> x=49+fallback*24;
        }
        return new Point(id,x,y,true);
    }
    static String rule(int id){
        if(id>=Trails.BASE&&id%6==5){
            int r=Trails.route(id);
            if(ChapterRoad.voyage(r))return "读碑＋二选一";
            if(ChapterRoad.stars(r))return "四选三";
            if(Trails.stronghold(r))return "五选三";
        }
        var spec=GRAPH.get(id);
        if(spec.before().length<2)return "";
        return spec.any()?"任选":"全部";
    }
    private static final ChapterChart[] CACHE=new ChapterChart[11];
    static synchronized ChapterChart of(int chapter){
        if(CACHE[chapter]==null)CACHE[chapter]=new ChapterChart(chapter);
        return CACHE[chapter];
    }
    final List<Point> points;
    final List<Link> links,stems;
    private final Map<Integer,Point> tasks=new LinkedHashMap<>();
    private final Map<Integer,Point> entries=new HashMap<>();
    Point task(int id){return tasks.get(id);}
    private final ArrayList<Point> origins=new ArrayList<>();
    private record Stem(Point from,Point to){}
    // 同一个入口的任务在同一段主干两侧生长。每支的交汇点不表示额外任务。
    private void wing(int[] routes,int sign,Map<Integer,Point> sources,Set<Stem> joins){
        for(int start=0;start<routes.length;){
            int gate=Trails.ROUTES.get(routes[start]).gate(),end=start+1;
            while(end<routes.length&&Trails.ROUTES.get(routes[end]).gate()==gate)end++;
            Point source=sources.get(gate),closest=null,previous=null;
            for(int col=start;col<end;col++){
                int r=routes[col],base=Trails.first(r);
                int x=49+82*col,y=sign*31;
                if(gate>=0){
                    Point pin=new Point(gate,x,y,true);
                    entries.put(r,pin);origins.add(pin);
                    if(previous!=null)joins.add(new Stem(previous,pin));
                    previous=pin;
                    if(source!=null&&(closest==null||Math.abs(x-source.x)<Math.abs(closest.x-source.x)))closest=pin;
                }
                int[] p=BranchLayout.positions(r);
                for(int i=0;i<6;i++){
                    int id=base+i;
                    int u=x+(col%2==0?2:-2)*p[2*i+1];
                    int v=sign*(52+(int)Math.round((p[2*i]-24)*.85));
                    tasks.put(id,new Point(id,u,v,false));
                }
            }
            if(closest!=null)joins.add(new Stem(source,closest));
            start=end;
        }
    }

    // 集结要求九项同时满足。远端前置共用一段线，避免从九个方向穿过任务中心。
    private static int[] assembly(Point from,Point to){
        int x=from.x(),y=from.y();
        if(to.id()!=41)return null;
        return switch(from.id()){
            case 36,37->new int[]{x,y,171,0,400,0,427,-22,573,-22,to.x(),to.y()};
            case 15,23,25,35->new int[]{x,y,x,0,400,0,427,-22,573,-22,to.x(),to.y()};
            case 17->new int[]{x,y,x,-22,573,-22,to.x(),to.y()};
            case 29->new int[]{x,y,573,-22,to.x(),to.y()};
            default->null;
        };
    }

    private ChapterChart(int c){
        Map<Integer,Point> distant=new LinkedHashMap<>();
        Set<Integer> parents=new LinkedHashSet<>();
        for(int id=c*6;id<c*6+6;id++)for(int p:GRAPH.get(id).before())if(Trails.chapter(p)!=c)parents.add(p);
        int k=0;
        for(int parent:parents){
            var pin=source(c,parent,k++);
            distant.put(parent,pin);origins.add(pin);
        }
        for(int i=0;i<6;i++)tasks.put(c*6+i,new Point(c*6+i,MAIN[c][2*i],MAIN[c][2*i+1],false));
        var sources=new HashMap<>(distant);sources.putAll(tasks);
        var routes=new ArrayList<Integer>();
        for(int r=16*c;r<16*c+16;r++)routes.add(r);
        int[] above=new int[8],below=new int[8];
        for(int i=0;i<8;i++){
            int goal=ABOVE[c][i],chosen=routes.get(0);
            for(int route:routes)if(Trails.ROUTES.get(route).gate()==goal){chosen=route;break;}
            above[i]=chosen;routes.remove(Integer.valueOf(chosen));
        }
        routes.sort(Comparator.comparingInt(r->{
            int gate=Trails.ROUTES.get(r).gate();
            Point p=sources.get(gate);
            if(gate<0)return 700;
            return p==null?320+gate:p.x();
        }));
        for(int i=0;i<8;i++)below[i]=routes.get(i);
        var joins=new LinkedHashSet<Stem>();
        wing(above,-1,sources,joins);wing(below,1,sources,joins);
        var all=new ArrayList<>(tasks.values());all.addAll(origins);
        points=List.copyOf(all);
        var paths=new ArrayList<Link>();
        for(Point to:tasks.values())for(int id:GRAPH.get(to.id).before()){
            Point origin=to.id>=Trails.BASE?entries.get(Trails.route(to.id)):null;
            Point from=origin!=null&&id==origin.id?origin:tasks.getOrDefault(id,distant.get(id));
            if(from==null)throw new IllegalStateException("任务图缺少前置 "+id+" / "+to.id);
            int[] merge=assembly(from,to);
            paths.add(new Link(from,to,merge==null?ChapterLines.route(from,to,points,paths):merge));
        }
        links=List.copyOf(paths);
        var trunks=new ArrayList<Link>();
        for(Stem e:joins)trunks.add(new Link(e.from,e.to,ChapterLines.route(e.from,e.to,points,paths)));
        stems=List.copyOf(trunks);
    }
}
