package fanshen;

import java.util.*;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import static fanshen.OrganRules.*;

final class OrganScreen extends Screen {
    static final int INK=0xff101e29,GOLD=0xffffdb89,TEXT=0xfff6e8c6,JADE=0xff83eabf,
        EDGE=0xff927248,MUTED=0xffa7bfc2,RED=0xffff9a79;
    static final ResourceLocation SKY=new ResourceLocation("fanshen_mine","textures/gui/sky_road.png");
    final Screen previous;
    final UUID owner;
    final Species focus;
    Harvest.View view;
    List<Mount> choices=new ArrayList<>();
    int tab,index,side=-1,left,top,w,h,sidebar,rows;
    Preview preview;
    private OrganSelection.SwitchPlan swap;
    private String installReason="",switchWarning="";
    private boolean installed;
    boolean submitted,picked=true;
    static void open(Screen parent,Species focus){
        var mc=Minecraft.m_91087_();if(mc.f_91074_==null||mc.m_91092_()==null)return;
        var id=mc.f_91074_.m_20148_();
        if(Harvest.view(id)!=null)mc.m_91152_(new OrganScreen(parent,id,focus));
    }
    private OrganScreen(Screen parent,UUID owner,Species focus){
        super(Component.m_237113_("异种移植"));previous=parent;this.owner=owner;this.focus=focus;
        view=Harvest.view(owner);tab=focus==null?0:2;
        fill();
    }
    void fill(){
        choices.clear();
        if(tab==1)choices.addAll(view.rack().fitted());
        else if(tab==2){
            for(Part part:POOLS.get(focus.id()).pool())choices.add(new Mount(new Piece(focus.id(),part),0));
        }else for(Piece p:view.rack().stock().keySet())if(view.rack().spare(p)>0)choices.add(new Mount(p,0));
        index=Math.min(index,Math.max(0,choices.size()-1));
    }
    Mount selected(){
        if(!picked||choices.isEmpty())return null;
        Mount el=choices.get(index);
        return tab==1?el:new Mount(el.piece(),Math.max(0,side));
    }
    String reason(Mount m){
        if(!view.human())return "恢复人形后可操作";
        return tab==1?"":installReason;
    }
    void change(int mode,int i){
        if(submitted)return;
        tab=mode;index=i;side=-1;picked=true;fill();m_232761_();
    }
    void turn(int dir){int i=index/rows*rows+dir*rows;if(i>=0&&i<choices.size())change(tab,i);}
    private OrganLayout layout;
    private long tipUntil;
    static final ResourceLocation FIGURE=new ResourceLocation("fanshen","textures/gui/organ_figure.png");
    static final int SEPIA=0xff4a3023,VERMILION=0xff8c291b,PINE=0xff075852;
    private static net.minecraft.client.renderer.texture.AbstractTexture figureTexture;
    void text(GuiGraphics g,String s,int x,int y,int width,int color){
        type(g,s,x,y,width,color,1,false);
    }
    void type(GuiGraphics g,String s,int x,int y,int width,int color,float size,boolean centered){
        if(s.isEmpty()||width<=0)return;
        int pixels=Math.max(1,f_96547_.m_92895_(s));
        float k=Math.min(size,(float)width/pixels);
        int x0=x+(centered?Math.round((width-k*pixels)*.5f):0);
        var mat=g.m_280168_();mat.m_85836_();mat.m_252880_(left+x0,top+y,0);mat.m_85841_(k,k,1);
        g.m_280056_(f_96547_,s,0,0,color,false);mat.m_85849_();
    }
    void glyph(GuiGraphics g,Part part,int x,int y,int color,int shadow,int light){
        String[] lines=OrganSigils.icon(part);
        for(int j=0;j<13;j++)for(int i=0;i<13;){
            char c=lines[j].charAt(i);int a=i++;
            while(i<13&&lines[j].charAt(i)==c)i++;
            if(c!='.')box(g,x+a,y+j,i-a,1,c=='+'?shadow:c=='*'?light:color);
        }
    }
    class Tag extends Button {
        final boolean active;
        Mount row;
        Tag(String s,int x,int y,int width,int height,boolean active,Runnable click){
            super(left+x,top+y,width,height,Component.m_237113_(s),b->click.run(),f_252438_);
            this.active=active;
        }
        @Override protected void m_87963_(GuiGraphics g,int mx,int my,float dt){
            int x=m_252754_()-left,y=m_252907_()-top,c=m_5711_(),d=m_93694_(),mid=y+d/2;
            boolean over=m_198029_()&&f_93623_;
            int state=!f_93623_?3:over?2:active?1:0;
            if(row==null){
                OrganFrame.button(g,left+x,top+y,c,d,state);
                type(g,m_6035_().getString(),x+5,mid-4,c-10,state==3?MUTED:active?0xffffe6ae:TEXT,1,true);
                return;
            }
            if(active||over)OrganFrame.button(g,left+x,top+y,c,d,state);
            else{
                box(g,x+1,y,c-2,d,0x55030e18);
                box(g,x+3,y+d-1,c-6,1,0x54567b78);
            }
            Piece p=row.piece();
            boolean off=tab==1&&view.plan().suspended().containsKey(row);
            int ink=off?RED:active?0xffffdda0:tab==1&&view.human()?JADE:TEXT;
            glyph(g,p.part(),x+9,mid-6,active?0xffffce78:0xff95d4c2,active?0xffbc6426:0xff45726e,0xfffff6c2);
            String count=tab==1?"":"×"+view.rack().spare(p);
            int cw=count.isEmpty()?0:f_96547_.m_92895_(count)+3;
            String title=tab==0?Harvest.label(p):tab==1?p.part().where(row.side()):p.part().title;
            int room=c-32-cw;
            // 窄屏拆两行，优先保留部位、物种和件数，避免名称被压成一条细线。
            if(tab==0&&f_96547_.m_92895_(title)>room){
                text(g,Species.ALL.get(p.donor()).name(),x+25,mid-9,c-31,ink);
                text(g,p.part().title,x+25,mid+1,room,active?GOLD:MUTED);
                text(g,count,x+c-cw-6,mid+1,cw,active?GOLD:MUTED);
            }else{
                text(g,title,x+25,mid-4,room,ink);
                text(g,count,x+c-cw-6,mid-4,cw,active?GOLD:MUTED);
            }
        }
    }
    Tag button(String s,int x,int y,int width,int height,boolean active,Runnable r){
        var b=new Tag(s,x,y,width,height,active,r);m_142416_(b);return b;
    }
    @Override protected void m_7856_(){
        layout=OrganLayout.fit(f_96543_,f_96544_);w=layout.w();h=layout.h();
        left=(f_96543_-w)/2;top=(f_96544_-h)/2;sidebar=layout.list();
        rows=layout.rows();
        button("返回",w-55,9,45,18,false,this::m_7379_);
        int tabs=focus==null?2:3,span=(sidebar+1)/tabs;
        button("库存",10,38,span-1,19,tab==0,()->change(0,0));
        button("在身",10+span,38,span-1,19,tab==1,()->change(1,0));
        if(focus!=null)button("本种掉落",10+span*2,38,sidebar-span*2,19,tab==2,()->change(2,0));
        for(int j=0;j<rows;j++){
            int i=index/rows*rows+j;if(i>=choices.size())break;
            Mount m=choices.get(i);
            int total=view.rack().spare(m.piece());
            String name=tab==1?m.piece().part().where(m.side()):tab==2?m.piece().part().title+"  ×"+total:Harvest.label(m.piece())+"  ×"+total;
            button(name,10,layout.rowY(j),sidebar,layout.row()-1,picked&&i==index,()->change(tab,i)).row=m;
        }
        button("‹",10,layout.foot(),21,20,false,()->turn(-1)).f_93623_=index>=rows;
        button("›",sidebar-11,layout.foot(),21,20,false,()->turn(1)).f_93623_=index/rows+1<(choices.size()+rows-1)/rows;
        // 只在选项、视图或窗口变化时预检。绘制人物与说明时复用同一结果。
        preview=null;swap=null;installReason="";switchWarning="";installed=false;
        var m=selected();if(m==null)return;
        if(tab==1){
            if(view.human()){
                swap=OrganSelection.switchTo(view.context(),view.rack().fitted(),m);
                if(!swap.allowed()&&OrganSelection.paired(view.plan(),m)&&view.art()!=Species.ALL.get(m.piece().donor()))
                    switchWarning=swap.reason();
            }
        }else{
            var rack=view.rack();var piece=m.piece();
            int spare=rack.spare(piece);
            if(view.human())preview=previewSlot(piece,side,view.context(),view.plan(),p->rack.spare(p)>0);
            if(side<0&&spare==0)for(Mount worn:rack.fitted())if(worn.piece().equals(piece)){
                side=worn.side();break;
            }
            if(side<0)side=preview==null?0:preview.slot().side();
            installed=spare==0&&view.plan().active().contains(selected());
            installReason=OrganSelection.fitReason(view.context(),view.plan(),selected(),rack.owned(piece),spare);
        }
        addActions(selected());
    }
    boolean canSwitch(Mount m){
        return swap!=null&&swap.allowed()&&m.equals(selected());
    }
    private void submit(Mount m,int mode,boolean select){
        if(submitted||tab!=mode||Minecraft.m_91087_().f_91080_!=this)return;
        if(view!=Harvest.view(owner)){m_86600_();return;}
        if(!m.equals(selected())||!reason(m).isEmpty()||select&&!canSwitch(m))return;
        submitted=Harvest.requests.putIfAbsent(owner,new Harvest.Intent(m,mode==1&&!select,select))==null;
    }
    private void addActions(Mount m){
        int mode=tab;
        var part=m.piece().part();int fx=layout.figureX(),fw=layout.figure(),foot=layout.foot();
        if(tab!=1&&part.bits.length>1){
            button("‹",fx,foot,20,20,false,()->{if(submitted)return;side=Math.floorMod(side-1,part.bits.length);m_232761_();});
            button("›",fx+fw-20,foot,20,20,false,()->{if(submitted)return;side=(side+1)%part.bits.length;m_232761_();});
        }
        if(canSwitch(m)){
            button("改用此战技",fx,foot,fw,20,false,()->submit(m,mode,true)).f_93623_=!submitted;
        }
        boolean valid=reason(m).isEmpty();
        button(tab==1?"卸下并归还":"确认移植",layout.paperX(),foot,layout.paperW(),20,true,
            ()->submit(m,mode,false)).f_93623_=valid&&!submitted;
    }
    @Override public void m_86600_(){
        if(submitted&&Harvest.requests.containsKey(owner))return;
        var next=Harvest.view(owner);
        if(next==null){Minecraft.m_91087_().m_91152_(null);return;}
        if(view!=next||submitted){
            tipUntil=submitted&&next!=view&&!next.tip().isEmpty()?System.nanoTime()+2600000000L:0;
            Mount old=selected();
            view=next;submitted=false;fill();
            var cursor=OrganSelection.restore(choices,old,index,tab==1);
            index=cursor.index();side=cursor.side();picked=cursor.picked();
            m_232761_();
        }
    }
    @Override public boolean m_7043_(){return !submitted;}
    @Override public void m_7379_(){Minecraft.m_91087_().m_91152_(previous);}
    @Override public boolean m_6050_(double x,double y,double d){if(d==0)return false;turn(d>0?-1:1);return true;}
    private void box(GuiGraphics g,int x,int y,int width,int height,int color){
        g.m_280509_(left+x,top+y,left+x+width,top+y+height,color);
    }
    private void pin(GuiGraphics g,int bit,boolean mirror,int tone,boolean chosen){
        int width=layout.figure();
        int x=OrganMap.x(bit,width);
        if(mirror)x=width-1-x;
        x+=layout.figureX();
        int y=layout.figureY()+OrganMap.y(bit,layout.figureH());
        if(!chosen){
            box(g,x-1,y-1,3,3,0xee0a131b);
            box(g,x,y,1,1,tone);
            if(width>111){box(g,x-1,y,3,1,tone);box(g,x,y-1,1,3,tone);}
            return;
        }
        int r=width<110?4:6;
        for(int j=-r;j<=r;j++){
            int dx=r-Math.abs(j);
            box(g,x-dx,y+j,2*dx+1,1,0x72090913);
            box(g,x-dx,y+j,1,1,tone);box(g,x+dx,y+j,1,1,tone);
        }
        box(g,x-1,y-1,3,3,tone);box(g,x,y,1,1,0xffffffff);
    }
    void figure(GuiGraphics g,Mount selected){
        int x=layout.figureX(),y=layout.figureY(),fw=layout.figure(),fh=layout.figureH();
        var current=Minecraft.m_91087_().m_91097_().m_118506_(FIGURE);
        if(current!=figureTexture){current.m_117960_(true,false);figureTexture=current;}
        box(g,x-1,35,fw+2,h-70,0xff896f48);
        box(g,x,36,fw,h-72,0xff0b1020);
        g.m_280411_(FIGURE,left+x,top+y,fw,fh,0f,0f,1024,1536,1024,1536);
        long active=view.plan().used(),previewMask=selected==null?0:selected.mask();
        int primary=selected==null?-1:OrganMap.primary(selected);
        int color=!view.human()?MUTED:installed?JADE:!reasonForDisplay(selected).isEmpty()?RED:GOLD;
        for(int bit=0;bit<OrganMap.COUNT;bit++){
            if(bit==primary||((active|previewMask)&(1L<<bit))==0)continue;
            int ink=(previewMask&(1L<<bit))!=0?color:view.human()?JADE:MUTED;
            pin(g,bit,false,ink,false);
            if(OrganMap.bilateral(bit))pin(g,bit,true,ink,false);
        }
        if(primary>=0){
            pin(g,primary,false,color,true);
            if(OrganMap.bilateral(primary))pin(g,primary,true,color,true);
        }
        for(int i=x;i<=x+fw-1;i+=fw-1)for(int j=36;j<=h-37;j+=h-73){
            box(g,i==x?i:i-7,j,8,1,GOLD);
            box(g,i,j==36?j:j-7,1,8,GOLD);
        }
        if(selected!=null&&!canSwitch(selected)){
            int pad=tab!=1&&selected.piece().part().bits.length>1?21:1;
            type(g,selected.piece().part().where(selected.side()),x+pad,layout.foot()+6,fw-2*pad,color,1,true);
        }
    }
    String reasonForDisplay(Mount m){
        if(m==null)return "";
        String why=reason(m);
        return why.isEmpty()&&tab==1?view.plan().suspended().getOrDefault(m,""):why;
    }
    void header(GuiGraphics g){
        OrganFrame.seal(g,left+11,top+7,23);
        type(g,"异",12,14,21,0xffffedbb,1.15f,true);
        type(g,"异种移植",39,11,sidebar-33,GOLD,w<380?1.24f:1.5f,false);
        int a=96,end=a+Math.min(146,(w-156)*55/100),mid=a+(end-a)*62/100;
        int free=view.plan().free();
        text(g,"意识 "+free+" / 100",a,8,mid-a-3,TEXT);
        type(g,"保留 20",mid,8,end-mid,MUTED,1,true);
        box(g,a,21,end-a,5,0xff081923);
        int bar=end-a-2;
        box(g,a+1,22,bar,3,0xff405358);
        box(g,a+1,22,bar*Math.min(100,Math.max(0,free))/100,3,0xff51b7a2);
        box(g,a+1,22,bar/5,3,0xffbc6439);
        box(g,a+1+bar/5,20,1,7,GOLD);
        box(g,10,32,w-20,1,0xa38c784d);
    }
    void wrap(GuiGraphics g,String value,int x,int y,int space,int ink){
        if(f_96547_.m_92895_(value)<=space*1.08f){text(g,value,x,y,space,ink);return;}
        int cut=f_96547_.m_92834_(value,space).length();
        int comma=value.lastIndexOf('，',cut-1);
        if(comma>1&&f_96547_.m_92895_(value.substring(comma+1))<=space*1.16f)cut=comma+1;
        if(cut<value.length()&&cut>0&&Character.isHighSurrogate(value.charAt(cut-1)))cut--;
        text(g,value.substring(0,cut),x,y,space,ink);
        if(cut<value.length())text(g,value.substring(cut),x,y+11,space,ink);
    }
    void paper(GuiGraphics g,Mount m){
        int px=layout.paperX(),pw=layout.paperW(),x=px+10,space=pw-20;
        OrganFrame.paper(g,left+px,top+36,pw,layout.paperH());
        if(m==null){
            if(!choices.isEmpty()){
                type(g,"请选择部位",x,layout.section(15),space,SEPIA,1.2f,true);
                wrap(g,view.tip(),x,layout.section(35),space,PINE);
                return;
            }
            type(g,tab==0?"暂无闲置部位":"尚未装配",x,layout.section(15),space,VERMILION,1.2f,true);
            wrap(g,"击杀生物后，拾取金色遗蜕。",x,layout.section(33),space,SEPIA);
            wrap(g,"万灵谱里可查本种掉落。",x,layout.section(51),space,PINE);
            wrap(g,view.tip(),x,layout.section(69),space,SEPIA);return;
        }
        Piece p=m.piece();Part part=p.part();
        var species=Species.ALL.get(p.donor());
        int y=layout.section(7);
        glyph(g,part,x,y,VERMILION,0xffc2804b,0xff773c25);
        type(g,part.title,x+18,y,space-18,VERMILION,1.4f,false);
        text(g,species.name()+" · "+POOLS.get(p.donor()).shape(),x,layout.section(18),space,SEPIA);
        box(g,x,layout.section(26),space,1,0x6e976136);
        text(g,"占用 "+part.price+" 意识",x,layout.section(29),space,SEPIA);
        wrap(g,part.benefit,x,layout.section(38),space,PINE);
        String link="成对借技";
        if(!view.human())link="化形中 · 移植暂停";
        else if(swap!=null)link=swap.label();
        else if(preview!=null&&preview.partner()!=null){
            Mount other=preview.partner();
            link=preview.completes()?"装上即可借用":"再配"+other.piece().part().where(other.side())+"可借";
        }
        box(g,x,layout.section(54),space,1,0x6e976136);
        text(g,link,x,layout.section(57),space,SEPIA);
        type(g,species.art(),x,layout.section(66),space,VERMILION,1.13f,false);
        String why=reasonForDisplay(m);
        String note=why.isEmpty()?switchWarning:why;
        if(note.isEmpty()){
            note=switch(part){
                case ARM->"整臂占同侧手掌与五指";
                case HEAD->"头颅占双眼与嘴巴";
                case TORSO->"躯干占内脏、脊柱与外皮";
                default->MirrorGuard.isLich(species)?"2 秒内反击，最多挡 8 点":"";
            };
            if(note.isEmpty()&&tab!=1)note="移植后余 "+(view.plan().free()-part.price)+" 点";
            if(note.isEmpty())note="卸下返还 "+part.price+" 意识";
        }
        int ink=!view.human()||!switchWarning.isEmpty()?VERMILION:installed?PINE:why.isEmpty()?SEPIA:VERMILION;
        wrap(g,note,x,layout.section(77),space,ink);
    }
    @Override public void m_88315_(GuiGraphics g,int mx,int my,float dt){
        if(net.minecraftforge.fml.ModList.get().isLoaded("fanshen_mine"))g.m_280163_(SKY,0,0,0f,0f,f_96543_,f_96544_,f_96543_,f_96544_);
        else m_280273_(g);
        box(g,-left,-top,f_96543_,f_96544_,0x75030914);
        try(var paint=new OrganFrame.Paint()){
            drawPage(g,mx,my,dt);
        }
    }
    private void drawPage(GuiGraphics g,int mx,int my,float dt){
        OrganFrame.board(g,left,top,w,h);
        header(g);
        Mount m=selected();
        figure(g,m);paper(g,m);
        int pages=Math.max(1,(choices.size()+rows-1)/rows);
        type(g,(index/rows+1)+" / "+pages,32,layout.foot()+6,sidebar-44,MUTED,1,true);
        if(choices.isEmpty())type(g,tab==1?"暂未装配":"暂无遗蜕",10,75,sidebar,MUTED,1,true);
        String skill=!view.human()?"化形中 · 移植暂停":view.art()!=null?
            "借技 · "+view.art().art()+"  "+(view.art().cooldown()*3/40.0)+" 秒":"尚未配对";
        int x=103+Math.min(146,(w-156)*55/100), span=w-x-62;
        if(System.nanoTime()<tipUntil&&!view.tip().isEmpty()&&view.human())skill=view.tip();
        type(g,skill,x,13,span,view.human()&&view.art()!=null?JADE:MUTED,1,true);
        super.m_88315_(g,mx,my,dt);
    }
}
