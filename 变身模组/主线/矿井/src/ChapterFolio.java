package fanshen.mine;

import com.mojang.blaze3d.systems.RenderSystem;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.registries.ForgeRegistries;
import java.util.List;
import java.util.function.IntConsumer;
import java.util.function.ToIntFunction;
import fanshen.mine.JourneyData.Node;

/** 结清末项即可领补给，能否计入本页另看已完成项数。界面只读现有进度。 */
record FolioRoute(int count,int missing,boolean end,boolean gift,boolean later,boolean legacy){
    static Node prerequisite(Node n,List<Node> nodes){
        Node first=null;
        for(int id:n.before()){
            Node parent=nodes.get(id);
            if(parent.done()){
                if(n.any())return null;
            }else if(first==null)first=parent;
        }
        return first;
    }
    static boolean claimable(Node end){
        return (end.done()||end.reward().contains("旧奖待领"))&&!end.reward().contains("已领");
    }
    static FolioRoute read(List<Node> nodes,int start,boolean later){
        int count=0,missing=-1;
        boolean legacy=false;
        for(int i=start;i<start+6;i++){
            Node n=nodes.get(i);
            if(n.done())count++;
            else if(n.unlocked()&&missing<0)missing=i;
            if(n.reward().contains("旧功保留"))legacy=true;
        }
        var end=nodes.get(start+5);
        return new FolioRoute(count,missing,end.done(),claimable(end),later,legacy);
    }
    static FolioRoute read(JourneyData.View view,int r){
        return read(view.nodes(),Trails.first(r),ChapterRoad.later(r)&&!view.nodes().get(56).done());
    }
    boolean met(){return !later&&ChapterRoad.contributes(count,end);}
    // 只在从两途找可补目标时改焦点；普通路线页仍可直接查看末项领取补给。
    int focus(int normal){return end&&!met()&&!later&&missing>=0?missing:normal;}
    String status(){
        if(later)return "门后";
        if(met())return gift?"已成 · 可领":"已达成";
        if(missing<0)return gift?"未开 · 可领":"未开";
        if(end)return "差 "+(3-count)+" 项"+(gift?" · 可领":"");
        return gift?"旧奖可领":"";
    }
    // 末项未完成却可领的是旧奖，保留当前路线进度和领取来源。
    String displayStatus(){
        if(later&&gift)return end?"门后 · 可领":"门后 · 旧奖可领";
        if(gift&&!end){
            if(met())return "已成 · 旧奖可领";
            if(missing<0)return "未开 · 旧奖可领";
        }
        return status();
    }
}

/** 整组共用入口才在标题里写前置。混排时各行分别定位，不替玩家选一条。 */
record FolioEntry(FolioRoute row,Node gate){
    static FolioEntry read(JourneyData.View view,int route){
        int id=Trails.ROUTES.get(route).gate();
        return new FolioEntry(FolioRoute.read(view,route),id<0?null:view.nodes().get(id));
    }
    boolean locked(){return !row.later()&&!row.met()&&row.missing()<0&&gate!=null&&!gate.done();}
    int target(int normal){
        // 有补给的旧线仍须能进入原路线领取。
        return locked()&&!row.gift()?gate.index():row.focus(normal);
    }
    static String group(FolioEntry[] entries,int start,boolean earned){
        if(earned)return "已达成";
        int options=0,open=0;
        Node shared=null;
        boolean mixed=false;
        for(int i=start;i<start+4;i++){
            var entry=entries[i];
            if(entry.row.later())continue;
            options++;
            if(!entry.locked()){open++;continue;}
            if(shared==null)shared=entry.gate;
            else if(shared.index()!=entry.gate.index())mixed=true;
        }
        if(options==0)return "星门后开启";
        if(open==0){
            if(mixed)return "点路线看前置";
            return "先过"+shared.name()+(shared.need()>1?" "+shared.have()+"/"+shared.need():"");
        }
        return open==options?options+" 选 1":"任选一条 · 已开 "+open+"/"+options;
    }
}

/** 一行有两本账。左侧对勾只看分组条件，右侧礼盒只看末项的补给。 */
record FolioLine(int bits,String label,String detail,boolean paid){
    static FolioLine read(FolioEntry entry,List<Node> nodes,int start){
        var row=entry.row();
        var last=nodes.get(start+5);
        int bits=0;
        for(int i=0;i<6;i++)if(nodes.get(start+i).done())bits|=1<<i;
        boolean paid=last.reward().contains("已领");
        String progress;
        if(row.later())progress="星门后计入";
        else if(row.met())progress="已计入本组";
        else if(entry.locked())progress=(row.gift()?"新目标需":"先过")+"「"+entry.gate().name()+"」";
        else if(row.missing()<0)progress="路线尚未开放";
        else if(row.end())progress="再做 "+(3-row.count())+" 项计入本组";
        else progress="已做 "+row.count()+"/6";
        String reward=paid?(row.end()?"已领":"旧奖已领"):
                      row.gift()?(row.end()?"可领":"旧奖可领"):"";
        String label=!reward.isEmpty()?reward:row.later()?"门后":row.met()?"已计入":
                     row.missing()<0?"未开":row.count()+"/6";
        return new FolioLine(bits,label,progress+"   ·   "+(reward.isEmpty()?"末项补给":reward),paid);
    }
    boolean done(int i){return (bits&(1<<i))!=0;}
}

/** 所有位置都用界面像素。固定页眉页尾的净空，余下的高度分给八行，点击区跟着文字走。 */
record FolioLayout(int x,int y,int width,int height){
    static FolioLayout fit(int screenWidth,int screenHeight){
        int w=Math.min(512,screenWidth-8)&~1,h=Math.min(272,screenHeight-42);
        return new FolioLayout((screenWidth-w)/2,(screenHeight-h)/2,w,h);
    }
    int left(int page){return x+page*(width/2);}
    int paper(){return width/2-1;}
    int edge(){return (paper()+13)/14;}
    int inside(){return paper()-2*edge();}
    // 五个短刻度和末项的菱形始终对齐。最窄时也让六字路线、四字旧奖各自完整显示。
    int nameStart(){return inside()<156?11:14;}
    int pitch(){return inside()<156?3:inside()<185?4:5;}
    int tagWidth(){return inside()<156?36:51;}
    int ticksStart(){return inside()-tagWidth()-4-5*pitch()-7;}
    int nameWidth(){return ticksStart()-nameStart()-2;}
    int sealX(){return inside()<156?66:77;}
    int sealWidth(){return Math.min(58,paper()-paper()/7-edge()-sealX());}
    static int parts(ChapterRoad.Progress state,int chapter,boolean flesh){
        int side=flesh?0:2;
        return (state.proof(chapter,flesh)?1:0)+(state.band(chapter,side)?1:0)+(state.band(chapter,side+1)?1:0);
    }
    static String seal(ChapterRoad.Progress state,int chapter,boolean flesh){
        return state.ready(chapter,flesh)?"已得章印":"章印 "+parts(state,chapter,flesh)+"/3";
    }
    private static String remaining(ChapterRoad.Progress state,int chapter,boolean flesh){
        if(parts(state,chapter,flesh)!=2)return "";
        int side=flesh?0:2;
        String missing=state.proof(chapter,flesh)?
            ChapterRoad.BOOK[chapter].title(state.band(chapter,side)?side+1:side):"页首目标";
        return (flesh?"掠夺":"成圣")+"差「"+missing+"」";
    }
    static String summary(ChapterRoad.Progress state,int chapter,boolean legacy,int room,ToIntFunction<String> measure){
        if(legacy)return "旧功保留，新行动待完成";
        if(state.open(chapter))return state.ready(chapter,true)&&state.ready(chapter,false)?"两枚章印已得":"已有章印，另一途可选";
        String a=remaining(state,chapter,true),b=remaining(state,chapter,false);
        if(!a.isEmpty()&&!b.isEmpty()){
            String both=a+"   "+b;
            return measure.applyAsInt(both)<=room?both:"两途各差一项";
        }
        if(!a.isEmpty()||!b.isEmpty())return a+b;
        return "任选一途";
    }
    static String shortName(String name,int limit,ToIntFunction<String> measure){
        int split=name.indexOf(" · ");
        return split>0&&measure.applyAsInt(name)>limit?name.substring(0,split):name;
    }
    record Heading(String title,String status,int titleWidth,int statusWidth){}
    // 只在两栏放不下时收短状态，保留前置名称、分子与分母。
    static String compactGroup(String status){
        if(status.startsWith("任选一条 · "))return status.substring("任选一条 · ".length());
        if(status.startsWith("先过")){
            String gate=status.substring(2);
            int space=gate.lastIndexOf(' ');
            if(space>=0&&gate.indexOf('/',space)>space)gate=gate.substring(0,space)+gate.substring(space+1);
            return "需"+gate;
        }
        if(status.equals("点路线看前置"))return "看前置";
        if(status.equals("星门后开启"))return "星门后";
        return status.replace(" 选 ","选");
    }
    static Heading headingText(String title,String status,int width,ToIntFunction<String> measure){
        int room=Math.max(0,width-4),name=measure.applyAsInt(title),tag=measure.applyAsInt(status);
        if(name+tag>room){
            status=compactGroup(status);
            if(status.startsWith("需")&&name+measure.applyAsInt(status)>room)status=status.substring(1);
            tag=measure.applyAsInt(status);
        }
        // 六字组名在最窄页也有原字号的空间。遇到特别长的名称，至少留半栏给状态。
        int left=Math.min(name,Math.max(room/2,room-tag));
        return new Heading(title,status,left,Math.min(tag,room-left));
    }
    int title(){return y+height/16;}
    int proof(){return Math.max(title()+(height>=228?17:14),y+paper()/9+2);}
    // 页首条件优先在分句处换行，不把“以人形”“成年”等条件缩成小字。
    String[] objective(String text,ToIntFunction<String> measure){
        int room=inside()-12;
        if(measure.applyAsInt(text)<=room)return new String[]{text};
        int cut=text.length()/2,best=Integer.MAX_VALUE;
        for(int i=1;i<text.length();i++){
            if("，、。".indexOf(text.charAt(i))>=0)continue;
            int a=measure.applyAsInt(text.substring(0,i)),b=measure.applyAsInt(text.substring(i));
            if(Math.max(a,b)>room)continue;
            if(text.charAt(i-1)=='。')return new String[]{text.substring(0,i),text.substring(i)};
            int score=Math.abs(a-b)-(text.charAt(i-1)=='，'?room:0);
            if(score<best){cut=i;best=score;}
        }
        return new String[]{text.substring(0,cut),text.substring(cut)};
    }
    boolean overGuard(int mx,int my){
        int start=left(1)+edge();
        return mx>=start&&mx<start+inside()&&my>=title()-3&&my<heading(0);
    }
    static String supportHint(int chapter,ChapterRoad.Progress state){
        var s=state.support();
        if(chapter!=9||s==null)return "";
        return "驿信 "+s.letters()+"/3   族群认可 "+s.kin()+"/3   三界救助 "+s.aid()+"/3（每界和平互动只计一次）";
    }
    int line(){return height>=228?14:12;}
    int gap(){return height>=228?9:4;}
    int rule(){return y+height-(height>=228?34:28);}
    int gift(){return rule()+(height>=228?7:5);}
    int heading(int group){
        int top=proof()+21;
        return group==0?top:top+(rule()-3-top+gap())/2;
    }
    int row(int n){
        int start=heading(n/4)+line();
        int end=n<4?heading(1)-gap():rule()-3;
        return start+(end-start)*(n%4)/4;
    }
    int size(int n){
        int end=n==3?heading(1)-gap():n==7?rule()-3:row(n+1);
        return end-row(n);
    }
    static String giftName(boolean flesh,int rank){
        if(rank==0)return (flesh?"逐猎":"众守")+" · 未解锁";
        return flesh?"逐猎 · 转攻伤害 +"+rank:"众守 · 危时最多减伤 "+(rank+1)+" 点";
    }
}

/** 在行卷内摊开两种解法。左页的朱砂选猎，右页的铜绿选守，点具体路线回到原页。 */
final class ChapterFolio extends Screen {
    private static final ResourceLocation PAPER=new ResourceLocation("fanshen_mine","textures/gui/letter.png");
    private static final ResourceLocation ART=new ResourceLocation("fanshen_mine","textures/gui/journey_folio.png");
    private static final int INK=0xff362719, RED=0xff873522, TEAL=0xff155451;
    private static final int QUIET=0xff745c41, REWARD=0xff853913, SAND=0xffffedbf;
    private final JourneyScreen parent;
    private final JourneyData.View view;
    private final int chapter;
    private final IntConsumer jump;
    private FolioLayout page;
    private final FolioEntry[] entries=new FolioEntry[16];
    private final FolioLayout.Heading[] headings=new FolioLayout.Heading[4];
    private final String[][] goals=new String[2][];
    private final String supportHint;
    private boolean hasLegacy;
    private Strip reading;
    private String head,note;
    ChapterFolio(JourneyScreen parent,JourneyData.View view,int c,IntConsumer jump){
        super(Component.m_237113_("两途"));this.parent=parent;this.view=view;chapter=c;this.jump=jump;
        supportHint=FolioLayout.supportHint(c,view.roads());
        var routes=ChapterRoad.BOOK[c].routes();
        for(int i=0;i<routes.length;i++){
            entries[i]=FolioEntry.read(view,routes[i]);
            hasLegacy|=entries[i].row().legacy();
        }
    }
    private void print(GuiGraphics g,String msg,int x,int y,int max,int color){
        print(g,msg,x,y,max,color,1f);
    }
    private void print(GuiGraphics g,String msg,int x,int y,int max,int color,float cap){
        if(max<=0)return;
        float scale=Math.min(cap,max/(float)Math.max(1,f_96547_.m_92895_(msg)));
        var pose=g.m_280168_();pose.m_85836_();pose.m_252880_(x,y,0);pose.m_85841_(scale,scale,1);
        g.m_280056_(f_96547_,msg,0,0,color,false);pose.m_85849_();
    }
    // 只拉伸上下两段素纸。按页宽等比绘制蜡印、书钉和下方山水，窄页也不会挤扁圆印。
    private void paper(GuiGraphics g,int x){
        int w=page.paper(),t=page.y(),h=page.height(),cap=w/8,pin=w/12,foot=w/4,mid=(h-pin)/2;
        g.m_280411_(PAPER,x,t,w,cap,0f,0f,1536,192,1536,1024);
        g.m_280411_(PAPER,x,t+cap,w,mid-cap,0f,192f,1536,256,1536,1024);
        g.m_280411_(PAPER,x,t+mid,w,pin,0f,448f,1536,128,1536,1024);
        g.m_280411_(PAPER,x,t+mid+pin,w,h-foot-mid-pin,0f,576f,1536,64,1536,1024);
        g.m_280411_(PAPER,x,t+h-foot,w,foot,0f,640f,1536,384,1536,1024);
    }
    private static void tex(GuiGraphics g,int x,int y,int w,int h,int u,int v,int du,int dv){
        RenderSystem.enableBlend();RenderSystem.defaultBlendFunc();
        g.m_280411_(ART,x,y,w,h,(float)u,(float)v,du,dv,2048,2048);
    }
    private static void badge(GuiGraphics g,int index,int cx,int cy,int size){
        JourneySeals.stamp(g,index,cx,cy,size);
    }
    private static void mark(GuiGraphics g,int x,int y,int ink,boolean full){
        for(int j=-3;j<=3;j++){
            int r=3-Math.abs(j);
            g.m_280509_(x-r,y+j,x+r+1,y+j+1,ink);
            if(!full&&r>0)g.m_280509_(x-r+1,y+j,x+r,y+j+1,0xffffedba);
        }
    }
    private final class Strip extends Button {
        final int route,ink,slot;
        final FolioLine line;
        final String title,hint;
        final ItemStack prize;
        final int tag;
        Strip(int r,int x,int y,int width,int height,int ink,int slot){
            super(x,y,width,height,Component.m_237113_(r<0?"合卷":Trails.ROUTES.get(r).name()),
                b->{if(r<0)ChapterFolio.this.m_7379_();else jump.accept(r);},f_252438_);
            this.route=r;this.ink=ink;this.slot=slot;
            if(r<0){
                line=null;title="合卷";hint="";prize=ItemStack.f_41583_;tag=0;
                return;
            }
            line=FolioLine.read(entries[slot],view.nodes(),Trails.first(r));
            String name=m_6035_().getString();
            title=FolioLayout.shortName(name,page.nameWidth(),f_96547_::m_92895_);
            tag=Math.min(page.tagWidth(),f_96547_.m_92895_(line.label()));
            var gift=Trails.supply(r);
            var type=ForgeRegistries.ITEMS.getValue(new ResourceLocation(gift.id()));
            prize=type==null?ItemStack.f_41583_:new ItemStack(type);
            String info=line.detail()+" "+Trails.prize(r);
            String full=name+"   ·   "+info;
            hint=f_96547_.m_92895_(full)<=page.width()-30?full:info;
        }
        @Override protected void m_87963_(GuiGraphics g,int mx,int my,float dt){
            int x=m_252754_(),y=m_252907_(),w=m_5711_(),h=m_93694_();
            if(route<0){
                tex(g,x,y+1,w,h-2,m_198029_()?0:384,1024,384,96);
                print(g,title,x+8,y+4,w-12,SAND);return;
            }
            var row=entries[slot].row();
            int mid=y+(h-9)/2,cy=mid+4;
            boolean met=row.met();
            if(met)g.m_280509_(x-1,y,x+w+1,y+h,ink==RED?0x0e873522:0x10155451);
            if(m_198029_()){
                reading=this;
                g.m_280509_(x-2,y,x+w+2,y+h,ink==RED?0x20873522:0x20155451);
                g.m_280509_(x-2,y,x+3,y+1,ink);
                g.m_280509_(x+w-3,y+h-1,x+w+2,y+h,ink);
            }
            boolean shut=row.missing()<0||row.later();
            int size=Math.min(page.nameStart()-1,h-1);
            if(met||shut)badge(g,met?2:0,x+size/2,cy,size);
            else if(Trails.route(view.tracked())==route)badge(g,1,x+size/2,cy,size);
            if(row.legacy())g.m_280509_(x-2,mid+1,x,mid+7,0xffaa6d19);
            print(g,title,x+page.nameStart(),mid,page.nameWidth(),met?ink:shut?QUIET:INK);
            int ticks=x+page.ticksStart(),pitch=page.pitch();
            for(int i=0;i<5;i++)
                g.m_280509_(ticks+pitch*i,cy-2,ticks+pitch*i+pitch-1,cy+3,line.done(i)?ink:0x52725e3f);
            mark(g,ticks+pitch*5+3,cy,line.done(5)?ink:0xffa58d62,line.done(5));
            if(row.gift()&&size+tag+2<=page.tagWidth())badge(g,3,x+w-tag-2-(size+1)/2,cy,size);
            print(g,line.label(),x+w-tag,mid,tag,row.gift()?REWARD:line.paid()?QUIET:met?ink:QUIET);
        }
        void describe(GuiGraphics g,int y){
            int limit=page.width()-30,tw=Math.min(limit,f_96547_.m_92895_(hint));
            int a=page.x()+(page.width()-tw-18)/2;
            if(!prize.m_41619_()){
                var pose=g.m_280168_();pose.m_85836_();pose.m_252880_(a,y-3,0);
                pose.m_85841_(.875f,.875f,1);g.m_280203_(prize,0,0);pose.m_85849_();
                RenderSystem.enableBlend();RenderSystem.defaultBlendFunc();
            }
            print(g,hint,a+18,y,tw,entries[slot].row().gift()?0xffffd582:0xffefdcba);
        }
    }
    @Override protected void m_7856_(){
        page=FolioLayout.fit(f_96543_,f_96544_);
        var fork=ChapterRoad.BOOK[chapter];
        String goal=chapter==8?"夺取裂界或星海结盟":JourneyData.GRAPH.get(ChapterRoad.GATES[chapter]).name();
        head=view.chapters()[chapter]+"  ·  "+goal;
        note=FolioLayout.summary(view.roads(),chapter,hasLegacy,page.width()-75-f_96547_.m_92895_(head),f_96547_::m_92895_);
        goals[0]=page.objective(fork.hunt(),f_96547_::m_92895_);
        goals[1]=page.objective(fork.guard(),f_96547_::m_92895_);
        for(int b=0;b<4;b++){
            String status=FolioEntry.group(entries,b*4,view.roads().band(chapter,b));
            headings[b]=FolioLayout.headingText(ChapterRoad.BOOK[chapter].title(b),status,page.inside(),f_96547_::m_92895_);
        }
        m_142416_(new Strip(-1,page.x()+page.width()-36,page.y()-19,34,17,INK,-1));
        int[] order=ChapterRoad.BOOK[chapter].routes();
        for(int i=0;i<16;i++){
            int r=order[i],x=page.left(i/8)+page.edge();
            m_142416_(new Strip(r,x,page.row(i%8),page.inside(),page.size(i%8),i<8?RED:TEAL,i));
        }
    }
    @Override public void m_7379_(){Minecraft.m_91087_().m_91152_(parent);}
    private void ribbon(GuiGraphics g,int x,int y,boolean flesh,int ink){
        int seal=x+page.sealX(),space=page.sealWidth();
        var state=view.roads();
        boolean ready=state.ready(chapter,flesh);
        String value=FolioLayout.seal(state,chapter,flesh);
        int textWidth=Math.min(space-8,f_96547_.m_92895_(value));
        // 标题是常驻的笔触，只有得印才加双边实色印框。未得印时数字始终指向三项条件。
        tex(g,x-3,y-3,page.sealX()-1,15,flesh?0:768,1120,384,72);
        if(flesh)tex(g,x,y-1,11,11,1832,672,96,96);
        else tex(g,x,y-1,11,11,672,464,112,112);
        print(g,flesh?"肢体掠夺":"肉身成圣",x+14,y,page.sealX()-20,SAND,1.18f);
        if(ready){
            g.m_280509_(seal,y-3,seal+space,y+12,ink);
            g.m_280509_(seal+1,y-2,seal+space-1,y+11,SAND);
            g.m_280509_(seal+2,y-1,seal+space-2,y+10,ink);
        }
        print(g,value,seal+(space-textWidth)/2,y,textWidth,ready?SAND:0xff67452b);
    }
    @Override public void m_88315_(GuiGraphics g,int x,int y,float dt){
        JourneySeals.landscape(g,chapter,f_96543_,f_96544_,true);
        var state=view.roads();
        boolean showSupport=!supportHint.isEmpty()&&page.overGuard(x,y);
        int top=page.y()-15,right=page.x()+page.width()-44;
        int noteWidth=f_96547_.m_92895_(note);
        tex(g,page.x()+3,top-4,17,17,128*chapter,336,128,128);
        print(g,head,page.x()+25,top,page.width()-noteWidth-75,0xffffda91);
        print(g,note,right-noteWidth,top,noteWidth,hasLegacy?0xffffcf72:0xffebd7b4);
        for(int side=0;side<2;side++){
            boolean flesh=side==0;
            int left=page.left(side),ink=flesh?RED:TEAL;
            int a=left+page.edge(),end=a+page.inside(),title=page.title();
            paper(g,left);
            ribbon(g,a,title,flesh,ink);
            if(!flesh&&showSupport)g.m_280509_(a-2,page.proof()-1,end+2,page.heading(0)-1,0x20155451);
            if(state.proof(chapter,flesh))badge(g,2,a+4,page.proof()+4,10);
            else mark(g,a+4,page.proof()+4,ink,false);
            for(int i=0;i<goals[side].length;i++)
                print(g,goals[side][i],a+12,page.proof()+10*i,end-a-12,INK);
            for(int j=0;j<2;j++){
                int b=side*2+j,yy=page.heading(j);
                var label=headings[b];
                int rightEdge=end-label.statusWidth(),lineStart=a+label.titleWidth()+4;
                if(state.band(chapter,b))g.m_280509_(a-2,yy-1,end+2,yy+10,flesh?0x1b873522:0x1c155451);
                print(g,label.title(),a,yy,label.titleWidth(),ink);
                print(g,label.status(),rightEdge,yy,label.statusWidth(),state.band(chapter,b)?ink:0xff624527);
                if(lineStart<rightEdge-4)g.m_280509_(lineStart,yy+4,rightEdge-4,yy+5,0x5d6c4f2b);
            }
            int marks=flesh?state.trophies():state.pledges();
            int rank=RoadGifts.strength(marks);
            String count=rank==0?"":"累计 "+Integer.bitCount(marks&2047)+" 印";
            String gift=FolioLayout.giftName(flesh,rank);
            if(rank>0&&f_96547_.m_92895_(gift)+7+f_96547_.m_92895_(count)>page.inside()){
                count=Integer.bitCount(marks&2047)+"印";
                gift=gift.replace(" · ","·").replace(" 点","点");
            }
            int reserve=count.isEmpty()?0:f_96547_.m_92895_(count)+7;
            g.m_280509_(a,page.rule(),end,page.rule()+1,0x85704b26);
            print(g,gift,a,page.gift(),end-a-reserve,rank==0?0xff785c3f:ink);
            if(!count.isEmpty())print(g,count,end-reserve+7,page.gift(),reserve-7,ink);
        }
        reading=null;
        super.m_88315_(g,x,y,dt);
        int bottom=page.y()+page.height()+6;
        if(!showSupport&&reading!=null)reading.describe(g,bottom);
        else{
            String tip=showSupport?supportHint:"完成页首目标，两组各选一条。做满四项，或做末项和另两项。";
            int limit=page.width()-12,tw=Math.min(limit,f_96547_.m_92895_(tip));
            print(g,tip,page.x()+(page.width()-tw)/2,bottom,tw,0xffefdcba);
        }
    }
}
