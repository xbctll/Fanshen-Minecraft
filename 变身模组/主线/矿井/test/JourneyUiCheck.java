package fanshen.mine;

import java.util.*;
import static fanshen.mine.JourneyData.*;
import static fanshen.mine.JourneyUi.*;

/** 只用任务表和内存快照。校验切页、回执时间与窄窗尺寸，不初始化客户端。 */
public final class JourneyUiCheck {
    private static int checks;
    private static void check(boolean ok,String what){
        if(!ok)throw new AssertionError(what);
        checks++;
    }

    private static View fixture(int end,boolean completed,String reward){
        var nodes=new ArrayList<Node>();
        for(int i=0;i<=end;i++){
            boolean done=i==end?completed:i==0||i==5;
            nodes.add(new Node(i,Trails.chapter(i),0,0,title(i),"minecraft:paper","",
                i==end?reward:"",done?1:0,1,new int[0],false,true,done));
        }
        return new View(CHAPTERS,List.copyOf(nodes),0,-1,STYLES,PERKS,"",null);
    }
    private static void pages(){
        var book=fixture(65,false,"");
        int ready=gates(book);
        check(ready==3&&firstLetter(ready,1)==1,"第一封已读，第二封可接");
        check(gates(null)==-1&&gates(fixture(5,true,""))==-1,"临时缺失和未完整的快照");
        check(!open(-1,0)&&!open(-1,7)&&!open(ready,-1)&&!open(ready,8),"无效快照或页码不得迎战");
        check(open(gates(book),1)&&!open(gates(book),2),"驿路消息没变，进度恢复后仍可重开");
        check(firstLetter(0,0)==0&&firstLetter(255,255)==7,"尚未启程或八封已读");
        check(firstLetter(0b1011,0b0011)==3,"跳过河西先过巫塔，应打开第四封");
        check(firstLetter(gates(fixture(22,true,"")),3)==0,"不完整的快照不推断开放页");
        // 用最低未读位和最高开放位独立核算所有八封信的跳读组合。
        for(int mask=0;mask<256;mask++)for(int read=0;read<256;read++){
            int unread=mask&~read;
            int expected=unread!=0?Integer.numberOfTrailingZeros(unread):mask==0?0:31-Integer.numberOfLeadingZeros(mask);
            if(firstLetter(mask,read)!=expected)throw new AssertionError("错选信件 "+mask+"/"+read);
        }
        for(var group:Orders.BOOK)for(var job:group)for(var goal:job.goals()){
            if(goal.kind()=='q')check(!title(Integer.parseInt(goal.key())).isBlank(),"缺少委托目标标题 "+job.key());
        }
        for(int id:Orders.GATE)if(id>=0)check(!title(id).isBlank(),"缺少委托前置 "+id);
        var stale=new Orders.Report(1,Map.of(),1,"上次交付");
        var next=new Orders.Report(1,Map.of(),1,"上次交付");
        check(!fresh(null,stale,null,1)&&!fresh(stale,stale,null,1),"不复用旧报告");
        check(!fresh(next,stale,null,2)&&fresh(next,stale,null,1)&&!fresh(next,null,next,1),"按分组与报告身份刷新");
        check(!takeable(null)&&takeable(new Orders.Info(List.of(1),false,true,true)),"核对完才能交付");
        check(!takeable(new Orders.Info(List.of(1),true,true,true))&&
              !takeable(new Orders.Info(List.of(1),false,false,true))&&
              !takeable(new Orders.Info(List.of(0),false,true,false)),"已领、未开放、缺件时禁止交付");
    }
    private static Node sample(int id,int peak,boolean open,boolean done,String reward){
        var s=GRAPH.get(id);
        int have=JourneyData.progress(id,s.need(),0,peak,0,done);
        return new Node(id,Trails.chapter(id),s.col(),s.row(),s.name(),s.icon(),s.tip(),reward,
            have,s.need(),s.before(),s.any(),open,done);
    }
    private static void earlyGoals(){
        var none=new ChapterRoad.Progress(0L,0,0,0,0);
        var diamonds=sample(21,2,false,false,"");
        var bucket=sample(149,1,false,false,"经验 +14 · 火把 ×16");
        check(progressState(diamonds,false).line(diamonds).equals("已记 2/4"),"钻石已花掉仍保留峰值");
        check(progressState(bucket,false).line(bucket).equals("已记 1/1"),"先拿熔岩桶，后做铁桶");
        check(!waitsForParents(diamonds,progressState(diamonds,false),none)&&
              waitsForParents(bucket,progressState(bucket,false),none),"仅数量已齐才提示等前置");
        check(!bucket.done()&&!bucket.unlocked()&&!FolioRoute.claimable(bucket),"提前记录不解锁、不发奖");
        var empty=sample(149,0,false,false,"经验 +14 · 火把 ×16");
        check(progressState(empty,false)==Progress.LOCKED,"只看到目标或奖励不算已经取得熔岩桶");
        check(progressState(sample(167,0,false,false,""),false)==Progress.LOCKED,"只看图鉴不算已试用");
        check(progressState(sample(21,2,true,false,""),false)==Progress.OPEN,"前置完成后继续收集");
        var lantern=sample(5,1,false,false,"");
        check(progressState(lantern,true)==Progress.SEAL,"缺章印的提示优先");
        check(!waitsForParents(lantern,progressState(lantern,false),none),"普通前置和章印都缺时不提前承诺结算");
        var done=sample(149,1,true,true,"经验 +14 · 火把 ×16");
        var paid=sample(149,1,true,true,"经验 +14 · 已领");
        check(progressState(done,false)==Progress.DONE&&FolioRoute.claimable(done),"末项完成且补给可领");
        check(progressState(paid,false)==Progress.PAID&&detailReward(paid).equals("经验 +14"),"领过后仍保留经验");
        var old=sample(443,1,false,false,"旧功保留 · 旧奖待领");
        check(FolioRoute.claimable(old)&&detailReward(old).contains("旧奖待领")&&!old.done(),"旧奖可领与新目标分开");
        check(!waitsForParents(old,progressState(old,false),none),"旧功重做不承诺再次发奖");
        var oldPaid=sample(443,0,false,false,"旧功保留 · 已领");
        check(progressState(oldPaid,false)==Progress.LOCKED&&detailReward(oldPaid).equals("旧奖已领"),"已领旧奖不抵新进度");
        for(int body:new int[]{247,327})for(var state:Progress.values()){
            int status=state.label.length()*9+4+5*6;
            int name=detailNameWidth(body,160,status);
            check(name>=66&&name+7+status+75<=body,"长标题不得挤掉两位数进度 "+state);
        }
    }
    private static void chapters(){
        int base=Trails.first(39),end=base+5;
        var nodes=new ArrayList<>(fixture(end,false,"").nodes());
        var paid=sample(end,1,true,true,"经验 +16 · 已领");
        nodes.set(base,sample(base,1,true,true,""));
        nodes.set(end,paid);
        var shortRoute=FolioRoute.read(nodes,base,false);
        check(paid.any()&&paid.index()==305&&shortRoute.count()==2&&!shortRoute.met(),"壁龛结晶走单支可领，尚差一项计组");
        check(ending(paid).equals(RouteStory.after(39))&&ending(paid).startsWith("灯往北照")&&rule(paid).isEmpty(),
            "已领末项保留原结语，不再拼任选");
        check(finished(paid,shortRoute).contains("1项")&&!FolioRoute.claimable(paid),"领完仍可查计组差额");
        nodes.set(base+2,sample(base+2,1,true,true,""));
        check(finished(paid,FolioRoute.read(nodes,base,false)).equals("已计入本组"),"三项含末项已计组");
        var ready=sample(end,1,true,true,"经验 +16 · 铜锭 ×2");
        nodes.set(end,ready);
        check(ending(ready).isEmpty()&&rule(ready).isEmpty()&&finished(ready,FolioRoute.read(nodes,base,false)).contains("待领"),
            "补给待领取时不提前揭示结语");
        var redo=sample(end,0,false,false,"旧功保留 · 已领");
        check(ending(redo).isEmpty()&&rule(redo).equals("任选"),"旧奖不能冲掉新目标的前置");
        check(rule(sample(41,1,true,true,"")).isEmpty(),"已完成的集结不再拼全部");
        for(int mask=0;mask<8;mask++){
            String goal=CourtState.realms(mask);
            check(goal.contains("任选两境")&&goal.contains("击败")&&goal.contains("首领")&&goal.contains("暮色章印"),
                "三境目标与各境进度同时显示 "+mask);
            check(goal.length()*9<=2*238,"三境说明须能放进窄屏正文 "+mask);
        }
        for(int r=0;r<Trails.ROUTES.size();r++){
            var last=sample(Trails.first(r)+5,1,true,true,"经验 +12 · 已领");
            check(ending(last).equals(RouteStory.after(r))&&rule(last).isEmpty(),"结语与计组条件分离 "+r);
            check(ending(last).length()*9<=2*238,"结语超出窄屏 "+r);
        }
    }
    private static void gatesAndParents(){
        var nodes=new ArrayList<>(fixture(41,false,"").nodes());
        var nether=sample(29,0,false,false,"");
        nodes.set(26,sample(26,1,true,true,""));
        boolean seal=Dispatch.needsSeal(nether,nodes);
        check(seal&&statusBadge(false,true,false,seal)==6,"下界缺印且已追踪，右上保留章印");
        check(statusBadge(false,true,false,false)==1&&statusBadge(true,true,true,false)==3,
            "普通追踪星与可领补给不变");
        var gate=sample(41,0,false,false,"");
        check(gate.before().length==9,"战前集结为九项前置");
        for(int mask=0;mask<512;mask++){
            var missing=new ArrayList<String>();
            for(int j=0;j<9;j++){
                int id=gate.before()[j];
                boolean done=(mask&1<<j)!=0;
                nodes.set(id,sample(id,0,true,done,""));
                if(!done)missing.add(title(id));
            }
            if(missing.isEmpty()){
                check(Dispatch.needsSeal(gate,nodes),"九项齐全后应提示缺集结章印");
                continue;
            }
            check(FolioRoute.prerequisite(gate,nodes).name().equals(missing.get(0)),"查看前置入口与清单首项相同");
            for(int width:new int[]{111,138,238,248,600}){
                String line=parents(gate,nodes,width,s->s.length()*9);
                String prefix="还差"+missing.size()+"项  ";
                check(line.length()*9<=width&&line.startsWith(prefix+missing.get(0)),"窄屏保留数量和首项 "+line);
                boolean exact=false;
                for(int i=1;i<=missing.size();i++){
                    String option=prefix+String.join("、",missing.subList(0,i))+(i<missing.size()?"等":"");
                    if(option.equals(line))exact=true;
                }
                check(exact,"必须在任务名之间收尾 "+line);
                if(width==600)check(line.equals(prefix+String.join("、",missing)),"宽屏列全缺项");
            }
        }
    }
    private static void lamps(){
        for(int r:ChapterRoad.EXPLORATION){
            int base=Trails.first(r),end=base+5;
            var nodes=new ArrayList<>(fixture(end,false,"").nodes());
            check(!lit(sample(end,0,false,false,"旧功保留 · 已领")),"旧奖不代表点亮心灯 "+r);
            for(int mask=0;mask<8;mask++){
                for(int j=0;j<3;j++){
                    boolean done=(mask&1<<j)!=0;
                    nodes.set(base+2+j,sample(base+2+j,done?1:0,true,done,""));
                }
                boolean read=(mask&1)!=0,met=(mask&6)!=0;
                var lamp=sample(end,1,read&&met,read&&met,"");
                String guide=lampGuide(lamp,nodes),need=voyageNeed(lamp,nodes);
                check(lit(lamp)&&guide.startsWith("心灯已开")&&!guide.contains(lamp.text()),"已点亮不重做机关 "+r);
                check(guide.contains(nodes.get(base+3).name())==!met&&guide.contains(nodes.get(base+4).name())==!met,
                    "只在互动缺失时列出两路 "+r+"/"+mask);
                check(need.contains("碑")==!read&&need.contains("狩猎")==!met&&need.contains("和平")==!met,
                    "按实绩列出缺项 "+r+"/"+mask);
                check(guide.length()*9<=2*238&&need.length()*9<=111,"心灯正文或缺项超出窄屏 "+r);
            }
        }
    }
    private static void receipts(){
        UUID player=new UUID(34,1);
        try{
            var parcel=new JourneyNotice.Event(149,JourneyNotice.Kind.PARCEL,1,14,100);
            var ready=fixture(149,true,"经验 +14 · 火把 ×16");
            var taken=fixture(149,true,"经验 +14 · 已领");
            check(!current(null,parcel)&&!current(ready,null)&&!paid(null,13),"切页期间不误报");
            check(current(ready,parcel)&&!paid(ready,13),"未领、背包未腾空时仍保留资格");
            check(!current(taken,parcel)&&paid(taken,13),"成功后先读到旧回执也不再报可领");
            check(!current(ready,new JourneyNotice.Event(148,JourneyNotice.Kind.PARCEL,1,2,100)),"普通节点不是末项");
            var old=new JourneyNotice.Event(443,JourneyNotice.Kind.PARCEL,1,0,100);
            check(current(fixture(443,false,"旧功保留 · 旧奖待领"),old),"保留合法旧奖");
            check(!current(fixture(443,false,"旧功保留 · 已领"),old),"旧奖也只提示一次");
            JourneyNotice.post(player,parcel);
            JourneyNotice.claimed(player,13);
            JourneyNotice.claimed(player,13);
            check(JourneyNotice.visible(player,101,true)==null,"重复确认后无旧回执");

            var chapter=new JourneyNotice.Event(23,JourneyNotice.Kind.CHAPTER,1,65,120);
            JourneyNotice.post(player,chapter);
            for(int tick=120;tick<213;tick++){
                var scene=scene(0,-1,tick==120,(tick-120)*50_000_000L);
                check(JourneyNotice.visible(player,tick,noticeAllowed(scene,false,false))==null,"题签应先显示");
            }
            var free=scene(0,-1,false,4_650_000_000L);
            var resumed=JourneyNotice.visible(player,213,noticeAllowed(free,false,false));
            check(resumed!=null&&resumed.id()==23&&resumed.tick()==213,"让位 93 刻后回执应从头显示");
            check(JourneyNotice.visible(player,213,true).tick()==213,"同刻重复绘制不消耗回执");
            check(JourneyNotice.visible(player,292,true)!=null&&JourneyNotice.visible(player,293,true)==null,"恢复后显示完整 80 刻");
        }finally{JourneyNotice.remove(player);}
    }
    private static void layout(){
        var title=scene(0,-1,true,9_000_000_000L);
        check(!trackVisible(title,295)&&trackVisible(title,296),"题签与追踪高度分界");
        check(!noticeAllowed(title,false,false),"大窗保留追踪，回执仍让位");
        for(int hazard:new int[]{-1,0,Realms.COUNTER}){
            var fight=scene(1,hazard,false,6_000_000_000L);
            check(!noticeAllowed(fight,false,false)&&trackVisible(fight,240),"预警不挡右侧追踪");
        }
        check(!noticeAllowed(Scene.CLEAR,true,false)&&!noticeAllowed(Scene.CLEAR,false,true),"铜匣和星庭优先");
        for(int w:new int[]{320,359,360,400,417,418,560}){
            int x=w>=418?134:103;
            int available=briefWidth(w,x,fullBag(w).length()*9+26);
            check(available>=fullBag(w).length()*9+10&&x+available<=w-151,w+" 满包操作文字与导航分隔");
            for(int h:new int[]{240,253,275,295,296,350}){
                int box=Math.max(33,Math.min(176,w/2-10)*112/512);
                check(hudY(h,box,false)+box<=h-133&&hudY(h,31,false)+31<=h-133,"十行聊天净空");
                check(hudY(h,31,true)==Math.max(42,Math.min(h/2-34,h-152)),"铜壁应答时保持追踪位置");
            }
        }
    }
    public static void main(String[] args){
        pages();earlyGoals();chapters();gatesAndParents();lamps();receipts();layout();
        System.out.println("JourneyUiCheck OK "+checks+" 项，切页、回执与窄窗");
    }
    private JourneyUiCheck(){}
}
