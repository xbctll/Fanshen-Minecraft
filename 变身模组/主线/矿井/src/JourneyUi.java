package fanshen.mine;

import java.util.List;
import java.util.function.ToIntFunction;
import static fanshen.mine.JourneyData.*;

/** 行卷与子页只读同一份进度。标题来自目标表，不能把暂缺的玩家进度缓存成标题。 */
final class JourneyUi {
    private JourneyUi(){}

    static String title(int id){return GRAPH.get(id).name();}
    static Node node(View view,int index){
        return view!=null&&index>=0&&index<view.nodes().size()?view.nodes().get(index):null;
    }
    // -1 表示尚无完整快照，0 表示已有快照但没有信件开放。
    static int gates(View view){
        if(view==null)return -1;
        int result=0;
        for(int i=0;i<Dispatch.PAGES.size();i++){
            var gate=node(view,Dispatch.PAGES.get(i).gate());
            if(gate==null)return -1;
            if(gate.done())result|=1<<i;
        }
        return result;
    }
    static boolean open(int gates,int page){
        return gates>=0&&Dispatch.valid(page)&&(gates&1<<page)!=0;
    }
    static int firstLetter(int gates,int read){
        int page=0;
        // 各封信独立开放。没有未读信时回到最后一封可读信，全部未开时保留首页。
        for(int i=0;i<Dispatch.PAGES.size();i++){
            if(!open(gates,i))continue;
            page=i;
            if((read&1<<i)==0)break;
        }
        return page;
    }
    static boolean fresh(Orders.Report next,Orders.Report previous,Orders.Report current,int group){
        return next!=null&&next!=previous&&next!=current&&next.group()==group;
    }
    static boolean takeable(Orders.Info info){
        return info!=null&&info.open()&&info.met()&&!info.paid();
    }

    enum Progress {
        LOCKED("未开"),EARLY("已记"),SEAL("缺章印"),OPEN("可做"),DONE("已完成"),PAID("已领奖");
        final String label;
        Progress(String label){this.label=label;}
        String line(Node n){return label+" "+n.have()+"/"+n.need();}
    }
    // 只用本目标的服端峰值。旧奖和新目标分别判断，不能从收录、图标或领奖资格推断进度。
    static Progress progressState(Node n,boolean needsSeal){
        if(n.done())return collected(n)?Progress.PAID:Progress.DONE;
        if(needsSeal)return Progress.SEAL;
        if(n.unlocked())return Progress.OPEN;
        return n.have()>0?Progress.EARLY:Progress.LOCKED;
    }
    private static boolean collected(Node n){
        return n!=null&&n.index()>=Trails.BASE&&n.index()%6==5&&n.reward().endsWith(" · 已领");
    }
    static String detailReward(Node n){
        if(!collected(n))return n.reward();
        return n.done()?n.reward().substring(0,n.reward().length()-" · 已领".length()):"旧奖已领";
    }
    // 结语与章印进度分开。领过旧奖的重做目标仍显示本次要求。
    static String rule(Node n){
        return n.done()||n.unlocked()?"":ChapterChart.rule(n.index());
    }
    // 普通前置按任务表顺序列出，首项和“查看前置”指向同一目标。特殊门槛由各自的提示处理。
    static String parents(Node n,List<Node> nodes,int width,ToIntFunction<String> measure){
        int count=0;
        for(int id:n.before()){
            if(!nodes.get(id).done())count++;
            else if(n.any())return "前置已达成";
        }
        if(count==0)return "前置已达成";
        String line=n.any()?"任选一项":n.before().length>2?"还差"+count+"项":"前置";
        int shown=0;
        for(int id:n.before()){
            Node parent=nodes.get(id);
            if(parent.done())continue;
            String next=line+(shown==0?"  ":"、")+parent.name();
            if(measure.applyAsInt(shown+1<count?next+"等":next)>width)break;
            line=next;shown++;
        }
        return shown>0&&shown<count?line+"等":line;
    }
    static int statusBadge(boolean prize,boolean tracked,boolean done,boolean seal){
        return prize?3:seal?6:tracked?1:done?2:0;
    }
    static boolean highlights(ChapterChart.Link link,ChapterChart.Point selected){
        return link.from().id()!=link.to().id()&&(selected==link.from()||selected==link.to());
    }
    static String group(FolioRoute row){
        if(row.later())return "星门后计组";
        if(row.met())return "已计入本组";
        return row.end()?"再做"+(3-row.count())+"项计入本组":"";
    }
    static String ending(Node n){
        return n.done()&&collected(n)?RouteStory.after(Trails.route(n.index())):"";
    }
    static String finished(Node n,FolioRoute row){
        if(row==null)return "已完成";
        if(n.index()%6==5&&(!row.gift()||!row.met()))return group(row);
        return row.gift()?(row.end()?"路线补给待领":"旧奖待领"):"已完成";
    }
    static boolean lit(Node n){
        return n.index()>=Trails.BASE&&n.index()%6==5&&ChapterRoad.voyage(Trails.route(n.index()))
            &&n.have()>=n.need();
    }
    static String lampGuide(Node n,List<Node> nodes){
        int b=n.index()-5;
        if(n.done()||nodes.get(b+3).done()||nodes.get(b+4).done())return "心灯已开。";
        return "心灯已开。"+nodes.get(b+3).name()+"，或"+nodes.get(b+4).name()+"。";
    }
    static String voyageNeed(Node n,List<Node> nodes){
        int base=n.index()-5;
        boolean read=nodes.get(base+2).done(),met=nodes.get(base+3).done()||nodes.get(base+4).done();
        if(!read&&!met)return "读碑，并选狩猎或和平互动";
        if(!read)return "还需读入口碑文";
        return met?"前置已达成":"狩猎或和平互动任选一项";
    }
    static boolean waitsForParents(Node n,Progress state,ChapterRoad.Progress roads){
        return state==Progress.EARLY&&n.have()==n.need()&&!n.reward().contains("旧功保留")
            &&roads.open(ChapterRoad.chapter(n.index()));
    }
    static int detailNameWidth(int body,int name,int status){
        // 预留名称间隔 7、右侧操作区 75，优先保证状态和进度数字不截断。
        return Math.max(0,Math.min(name+4,Math.min(Math.max(66,body-144),body-82-status)));
    }
    static boolean paid(View view,int route){
        if(route<0||route>=Trails.ROUTES.size())return false;
        var end=node(view,Trails.first(route)+5);
        return end!=null&&end.reward().contains("已领");
    }
    static boolean current(View view,JourneyNotice.Event ticket){
        if(view==null||ticket==null)return false;
        if(ticket.kind()!=JourneyNotice.Kind.PARCEL)return true;
        int id=ticket.id();
        var end=node(view,id);
        return end!=null&&id>=Trails.BASE&&id%6==5&&FolioRoute.claimable(end);
    }

    // 选中时圆盘放大一格，金环再伸出两格。只收进点位，留白内仍能缩放、拖动和复位。
    record ChartFrame(int left,int top,int right,int detail){
        private static final int RIM=3;
        static ChartFrame fit(int w,int h,int sidebar){
            return new ChartFrame(sidebar+3,h>=282?56:48,w-3,h-(h>=280?62:57));
        }
        int bottom(){return detail-2;}
        int innerTop(){return top+RIM;}
        int innerBottom(){return bottom()-RIM;}
        void layout(ChartCamera camera,ChapterChart chart){
            camera.layout(chart,left,innerTop(),right,innerBottom());
        }
        boolean inside(double x,double y){return x>=left&&x<right&&y>=top&&y<bottom();}
        boolean scrollable(ChartCamera camera){
            return camera.thumbEnd()-camera.thumbStart()<innerBottom()-innerTop()-1;
        }
        static int selectedRadius(int radius){return radius+RIM;}
        static int hoverRadius(int radius){return radius+1;}
    }

    // 开页、跳转和拖动后，先记住指针位置。进度快照刷新本身不打断悬停。
    static final class Hover {
        private boolean anchored,active;
        private int x,y;
        private ChapterChart.Point point;
        private long since;
        void reset(){anchored=active=false;point=null;}
        ChapterChart.Point update(int mx,int my,ChapterChart.Point target,long now){
            if(!anchored){anchored=true;x=mx;y=my;return null;}
            if(mx!=x||my!=y)active=true;
            if(!active)return null;
            if(target!=point){point=target;since=now;}
            return point;
        }
        boolean show(long now){return point!=null&&now-since>=250_000_000L;}
    }
    static boolean showAction(int radius,int zoom,boolean inspecting){
        return radius>=6&&(inspecting||zoom>100||radius>=12);
    }

    static final long TITLE_NS=4_650_000_000L;
    enum Scene { CLEAR,TITLE,BATTLE }
    static Scene scene(int phase,int hazard,boolean fresh,long elapsed){
        if(phase>0||hazard>=0||hazard==Realms.COUNTER)return Scene.BATTLE;
        return fresh||elapsed<TITLE_NS?Scene.TITLE:Scene.CLEAR;
    }
    static boolean noticeAllowed(Scene scene,boolean copper,boolean arena){
        return scene==Scene.CLEAR&&!copper&&!arena;
    }
    static boolean trackVisible(Scene scene,int height){
        return scene!=Scene.TITLE||height>=296;
    }
    // 聊天最多按默认十行留位。铜壁提示在矮窗中已按追踪框原位置避让。
    static int hudY(int height,int boxHeight,boolean copper){
        int y=Math.max(42,Math.min(height/2-34,height-152));
        return copper?y:Math.max(42,Math.min(y,height-130-boxHeight-3));
    }
    static int briefWidth(int width,int start,int desired){
        return Math.min(Math.max(0,width-151-start),Math.max(72,desired));
    }
    static String fullBag(int width){return width<360?"先腾一格":"补给还在，先腾一格";}
}
