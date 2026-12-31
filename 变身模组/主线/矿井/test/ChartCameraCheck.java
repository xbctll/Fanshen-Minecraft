package fanshen.mine;

import java.util.*;

/** 以屏幕实际裁切边界检查全章显示、拾取命中、缩放锚点和复位。 */
public final class ChartCameraCheck {
    private static void check(boolean good,String msg){
        if(!good)throw new AssertionError(msg);
    }
    private static void outline(JourneyUi.ChartFrame frame,ChartCamera cam,ChapterChart.Point p){
        int r=cam.radius(p),y=cam.y(p.y());
        int hover=JourneyUi.ChartFrame.hoverRadius(r);
        // 悬停圈按含端点的扫描行绘制，选中金环使用右下端点不含在内的贴图矩形。
        check(hover==r+1&&y-hover>=frame.top()&&y+hover<frame.bottom(),"悬停越界 "+p);
        if(p.portal())return;
        int gold=JourneyUi.ChartFrame.selectedRadius(r);
        check(gold==r+3&&y-gold>=frame.top()&&y+gold<=frame.bottom(),"选中外环越界 "+p);
    }
    private static void tower(int w){
        var chart=ChapterChart.of(3);
        var trophy=chart.task(413);
        var lower=chart.task(431);
        // run2077：旧镜头认为首尾都可见，加上选中装饰后却同时侵入上下边界。
        var old=new ChartCamera();
        old.layout(chart,55,48,w-3,181);
        old.center(trophy);
        check(old.visible(trophy)&&old.visible(lower),"旧视口本体应完整");
        check(old.y(trophy.y())-old.radius(trophy)-3<48,"未覆盖巫妖奖杯贴页眉");
        check(old.y(lower.y())+old.radius(lower)+3>181,"未覆盖底排贴详情栏");

        var frame=JourneyUi.ChartFrame.fit(w,240,52);
        var cam=new ChartCamera();
        frame.layout(cam,chart);cam.center(trophy);
        check(frame.top()==48&&frame.detail()==183&&frame.bottom()==181,"不能移动页眉或详情栏");
        check(frame.inside(55,48)&&frame.inside(w-4,180)&&!frame.inside(55,181),"留白仍接收滚轮和复位");
        for(var p:chart.points){
            check(cam.radius(p)==old.radius(p)&&cam.hit(p)==old.hit(p),"窄窗图标或点击半径改变 "+p);
        }
        for(var p:List.of(trophy,lower)){
            outline(frame,cam,p);
            int x=cam.x(p.x()),y=cam.y(p.y());
            check(cam.nearest(chart,old.x(p.x()),old.y(p.y()))==p,"原中心未命中 "+p);
            check(!frame.scrollable(cam),"内边距不应产生滚动条");
            cam.zoom(x,y,4);
            check(cam.visible(p)&&frame.scrollable(cam),"贴边放大后目标或滚动条消失 "+p);
            outline(frame,cam,p);
            cam.center(p);
            check(cam.x(p.x())==x&&cam.y(p.y())==y&&!frame.scrollable(cam),"复位后图面或滚动条残留");
        }
    }
    private static void tallWindow(){
        var frame=JourneyUi.ChartFrame.fit(320,540,52);
        var chart=ChapterChart.of(3);
        var cam=new ChartCamera();
        frame.layout(cam,chart);cam.center(chart.task(413));
        cam.zoom(180,240,1);
        check(cam.percent()>100&&!frame.scrollable(cam),"窄长窗放大后纵向仍容得下整章");
        cam.zoom(180,240,8);
        cam.move(0,10000);
        check(frame.scrollable(cam)&&cam.thumbStart()==frame.innerTop(),"滑块上沿偏移");
        cam.move(0,-10000);
        check(frame.scrollable(cam)&&cam.thumbEnd()==frame.innerBottom(),"滑块下沿偏移");
    }
    private static void inspect(int w,int h,int c){
        var chart=ChapterChart.of(c);
        var cam=new ChartCamera();
        var frame=JourneyUi.ChartFrame.fit(w,h,52);
        frame.layout(cam,chart);
        cam.center(chart.task(6*c));
        check(!frame.scrollable(cam),"整章出现滚动条 "+w+"×"+h);
        int count=0;
        Set<Long> centers=new HashSet<>();
        for(var p:chart.points){
            int x=cam.x(p.x()),y=cam.y(p.y());
            check(cam.visible(p),"首屏被裁切 "+w+"×"+h+" "+p);
            outline(frame,cam,p);
            check(centers.add(((long)x<<32)|(y&0xffffffffL)),"点击中心重叠 "+p);
            if(!p.portal()){
                count++;
                int off=Math.max(1,cam.radius(p)-1);
                for(int j:new int[]{-off,off}){
                    check(!cam.nearest(chart,x+j,y).portal(),"书签抢占水平图标 "+p);
                    check(!cam.nearest(chart,x,y+j).portal(),"书签抢占垂直图标 "+p);
                }
            }
            check(cam.nearest(chart,x,y)==p,"点错节点 "+p);
        }
        check(count==102,"首屏缺少任务");
        check(cam.nearest(chart,54,frame.innerTop())==null&&cam.nearest(chart,55,frame.bottom())==null,"视口以外响应");
        for(var p:chart.points){
            int x=cam.x(p.x()),y=cam.y(p.y());
            cam.zoom(x,y,3);
            check(cam.visible(p),"放大后丢失目标 "+p);
            outline(frame,cam,p);
            check(cam.percent()>100,"未放大");
            check(cam.nearest(chart,cam.x(p.x()),cam.y(p.y()))==p,"放大命中偏移 "+p);
            cam.move(-10000,-10000);cam.move(20000,20000);
            cam.focus(p);
            check(cam.visible(p),"跳转未定位 "+p);
            outline(frame,cam,p);
            cam.center(p);
            check(cam.x(p.x())==x&&cam.y(p.y())==y&&cam.percent()==100,"复位偏移 "+p);
        }
    }
    private static void hover(){
        var pointer=new JourneyUi.Hover();
        var chart=ChapterChart.of(2);
        var a=chart.task(305);var b=chart.task(300);
        check(pointer.update(160,120,a,0)==null&&pointer.update(160,120,a,2_000_000_000L)==null,
            "静止指针开页不应立即占据中线");
        check(!pointer.show(3_000_000_000L),"停多久也不自动展开");
        check(pointer.update(161,120,a,4_000_000_000L)==a,"移动即有悬停圈");
        check(!pointer.show(4_249_999_999L)&&pointer.show(4_250_000_000L),"稳定悬停后才弹出");
        check(pointer.update(170,120,b,4_300_000_000L)==b&&!pointer.show(4_300_000_000L),"换点重新计时");
        check(pointer.update(170,150,null,4_600_000_000L)==null&&!pointer.show(5_000_000_000L),"移出立即隐藏");
        pointer.reset();
        check(pointer.update(170,120,b,6_000_000_000L)==null&&!pointer.show(7_000_000_000L),"缩放、拖图或切章后不自动弹框");
    }
    private static int badge(int id){
        int extra=QuestSymbols.chapterBadge(id);
        return extra==0?QuestSymbols.actionSymbol(QuestSymbols.action(id)):extra;
    }
    private static void actions(){
        for(int[] pair:new int[][]{{260,261},{265,290},{281,333},{349,350}}){
            int a=pair[0],b=pair[1];
            check(Trails.step(a).icon().equals(Trails.step(b).icon())&&Trails.step(a).kind()!=Trails.step(b).kind(),
                "实际同图不同动作 "+a+"/"+b);
            check(badge(a)>0&&badge(b)>0&&badge(a)!=badge(b),"动作角标未区分 "+a+"/"+b);
        }
        check(QuestSymbols.action(265)==0&&QuestSymbols.chapterBadge(265)!=0,"跨路线标记不影响单线图");
        check(!JourneyUi.showAction(4,100,true)&&!JourneyUi.showAction(7,100,false),"小图与总览不堆角标");
        var chart=ChapterChart.of(2);
        var cam=new ChartCamera();
        JourneyUi.ChartFrame.fit(320,240,52).layout(cam,chart);
        for(int id:new int[]{260,261,265,290,281,333,349,350}){
            var p=chart.task(id);cam.center(p);
            cam.zoom(cam.x(p.x()),cam.y(p.y()),4);
            check(cam.visible(p)&&JourneyUi.showAction(cam.radius(p),cam.percent(),false),
                "320×240 放大后无须逐个悬停 "+id);
        }
    }
    private static void links(){
        int shared=0;
        for(int c=0;c<11;c++){
            var chart=ChapterChart.of(c);
            for(var e:chart.stems){
                check(!JourneyUi.highlights(e,e.from())&&!JourneyUi.highlights(e,e.to()),"同入口的连接不应染金 "+e.from());
                if(e.from()==chart.task(0))shared++;
            }
            for(var e:chart.links){
                check(JourneyUi.highlights(e,e.to())&&JourneyUi.highlights(e,e.from()),"真实相邻前置应能高亮 "+e.to());
            }
        }
        check(shared>0,"覆盖伐木扎营连至共用入口的线段");
    }
    private static void wiring() throws java.io.IOException{
        var screen=new org.objectweb.asm.tree.ClassNode();
        try(var in=ChartCameraCheck.class.getResourceAsStream("/fanshen/mine/JourneyScreen.class")){
            new org.objectweb.asm.ClassReader(Objects.requireNonNull(in)).accept(screen,0);
        }
        var connected=new HashSet<String>();
        var frameCalls=new HashSet<String>();
        int clicks=0,sounds=0;
        for(var m:screen.methods)for(var op:m.instructions){
            if(!(op instanceof org.objectweb.asm.tree.MethodInsnNode call))continue;
            if(m.name.equals("routes"))check(!call.name.equals("clear"),"查看路线不能丢掉两途返回位置");
            if(call.name.equals("m_7435_")||call.name.equals("m_5691_")){
                check(m.name.equals("m_6348_"),"按下、拖动与缩放不得触发节点按钮");
                if(call.name.equals("m_7435_"))sounds++;else clicks++;
            }
            if(call.owner.equals("fanshen/mine/JourneyUi")&&call.name.equals("progressState"))connected.add(m.name);
            if(call.owner.equals("fanshen/mine/JourneyUi$ChartFrame"))frameCalls.add(m.name+"."+call.name);
        }
        check(frameCalls.containsAll(List.of("m_7856_.fit","m_7856_.layout","onMap.inside","network.scrollable")),
            "实机镜头、输入和滚动条必须使用同一套边界 "+frameCalls);
        var tile=new org.objectweb.asm.tree.ClassNode();
        try(var in=ChartCameraCheck.class.getResourceAsStream("/fanshen/mine/JourneyScreen$Tile.class")){
            new org.objectweb.asm.ClassReader(Objects.requireNonNull(in)).accept(tile,0);
        }
        var radii=new HashSet<String>();
        for(var m:tile.methods)if(m.name.equals("m_87963_"))for(var op:m.instructions){
            if(op instanceof org.objectweb.asm.tree.MethodInsnNode call&&call.owner.equals("fanshen/mine/JourneyUi$ChartFrame"))
                radii.add(call.name);
        }
        check(radii.containsAll(List.of("selectedRadius","hoverRadius")),"节点实际绘制没有使用受检的外环半径");
        check(clicks==1&&sounds==1,"节点松开时只触发一次原版音效与按钮动作");
        check(connected.containsAll(List.of("chartTip","detail")),"悬停与详情必须使用同一进度判定");
    }
    public static void main(String[] args) throws java.io.IOException{
        tower(384);tower(320);tallWindow();hover();actions();links();wiring();
        for(int c=0;c<11;c++)for(int[] d:new int[][]{{320,240},{384,240},{384,295},{384,296},{480,270},{640,360},{854,480},{960,540}})inspect(d[0],d[1],c);
        System.out.println("ChartCameraCheck OK 11 章 × 8 档尺寸，整章可见、点击、缩放、定位、复位");
    }
    private ChartCameraCheck(){}
}
