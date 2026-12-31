package fanshen.mine;

import com.mojang.blaze3d.systems.RenderSystem;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(modid="fanshen_mine",value=Dist.CLIENT)
public final class Ledger extends Screen {
    final Delve.Menu menu;
    Ledger(Delve.Menu menu){super(Component.m_237113_(menu.title()));this.menu=menu;}
    @SubscribeEvent public static void tick(TickEvent.ClientTickEvent e){
        if(e.phase!=TickEvent.Phase.END)return;
        Minecraft mc=Minecraft.m_91087_();
        if(mc.f_91074_==null||mc.f_91080_!=null||!Shaft.inside(mc.f_91074_.m_9236_()))return;
        var id=mc.f_91074_.m_20148_();
        if(Delve.requests.containsKey(id))return;
        var m=Delve.view.remove(id);
        if(m!=null)mc.m_91152_(new Ledger(m));
    }
    @Override public boolean m_7043_(){return true;}
    private static final ResourceLocation SKY=new ResourceLocation("fanshen_mine","textures/gui/sky_road.png");
    private static final ResourceLocation ART=new ResourceLocation("fanshen_mine","textures/gui/journey_folio.png");
    private static final ResourceLocation PAPER=new ResourceLocation("fanshen_mine","textures/gui/letter.png");
    private static final int GOLD=0xffffdc95,INK=0xff3c2b1c,RED=0xff882f22,TEAL=0xff114f4d;
    private LedgerLayout page;
    private boolean full;
    private String footer;

    private boolean bagFull(){
        if(!LedgerLayout.givesItem(menu.kind()))return false;
        var player=Minecraft.m_91087_().f_91074_;
        return player==null||player.m_150109_().m_36062_()<0;
    }
    @Override public void m_86600_(){
        if(full!=bagFull())m_232761_();
    }

    @Override protected void m_7856_(){
        page=LedgerLayout.fit(f_96543_,f_96544_,menu.labels().size());
        full=bagFull();
        footer=LedgerLayout.footer(menu.kind(),full);
        for(int i=0;i<page.count();i++)m_142416_(new Choice(i,page,menu.labels().get(i)));
        var manager=Minecraft.m_91087_().m_91097_();
        manager.m_118506_(ART).m_117960_(true,false);
        manager.m_118506_(PAPER).m_117960_(true,false);
    }
    private void choose(int index){
        Minecraft mc=Minecraft.m_91087_();
        if(mc.f_91080_!=this||mc.f_91074_==null)return;
        // 开页后最后一格可能刚被拾取物占用。此时重绘，不发请求、不关页。
        if(full!=bagFull()){m_232761_();return;}
        if(!LedgerLayout.access(menu.kind(),full,menu.sub(),menu.labels().get(index)).enabled())return;
        if(Delve.requests.putIfAbsent(mc.f_91074_.m_20148_(),new Delve.Pick(menu.serial(),index))==null)
            mc.m_91152_(null);
    }

    private static void tex(GuiGraphics g,int x,int y,int w,int h,int u,int v,int du,int dv){
        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
        g.m_280411_(ART,x,y,w,h,(float)u,(float)v,du,dv,2048,2048);
    }
    private static void leaf(GuiGraphics g,int x,int y,int w,int h){
        // 书钉、蜡印和山水按纸宽缩放。只拉伸两段素纸。
        int top=w/8,pin=w/12,foot=w/4,mid=(h-pin)/2;
        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
        g.m_280411_(PAPER,x,y,w,top,0f,0f,1536,192,1536,1024);
        g.m_280411_(PAPER,x,y+top,w,mid-top,0f,192f,1536,256,1536,1024);
        g.m_280411_(PAPER,x,y+mid,w,pin,0f,448f,1536,128,1536,1024);
        g.m_280411_(PAPER,x,y+mid+pin,w,h-foot-mid-pin,0f,576f,1536,64,1536,1024);
        g.m_280411_(PAPER,x,y+h-foot,w,foot,0f,640f,1536,384,1536,1024);
    }
    private int len(String s){return f_96547_.m_92895_(s);}
    private void center(GuiGraphics g,String s,int cx,int y,int width,int color,float cap){
        if(s.isEmpty())return;
        int span=Math.max(1,len(s));
        float scale=Math.min(cap,width/(float)span);
        var pose=g.m_280168_();pose.m_85836_();
        pose.m_252880_(cx-Math.round(span*scale/2),y,0);pose.m_85841_(scale,scale,1);
        g.m_280056_(f_96547_,s,0,0,color,false);pose.m_85849_();
    }
    // 先试自然停顿，再找宽度接近的两行，避免价格、百分数与单位拆开。
    private String[] split(String s,int width){
        if(len(s)<=width)return new String[]{s};
        for(String pause:new String[]{"，","伤害","命中怪物","半血以下"," III "," II ","缺齿","绞盘"}){
            int at=s.indexOf(pause);
            if(at<0)continue;
            String a=s.substring(0,at+pause.length()).strip(),b=s.substring(at+pause.length()).strip();
            if(!b.isEmpty()&&len(a)<=width&&len(b)<=width)return new String[]{a,b};
        }
        int cut=0,best=Integer.MAX_VALUE;
        for(int i=1;i<s.length();i++){
            if("，。、%0123456789+".indexOf(s.charAt(i))>=0||"0123456789+ ".indexOf(s.charAt(i-1))>=0)continue;
            int a=len(s.substring(0,i)),b=len(s.substring(i));
            int score=4*Math.max(0,Math.max(a,b)-width)+Math.abs(a-b)-(s.charAt(i-1)=='，'?16:0);
            if(score<best){best=score;cut=i;}
        }
        return cut==0?new String[]{s}:new String[]{s.substring(0,cut).strip(),s.substring(cut).strip()};
    }

    private final class Choice extends Button {
        final int index;
        final String name,action;
        final String[] lines;
        final boolean jade;
        private long changed;
        private float from;
        private boolean lit;

        Choice(int i,LedgerLayout layout,String raw){
            super(layout.cardX(i),layout.cardY(),layout.cardW(),layout.cardH(),
                Component.m_237113_(raw),b->Ledger.this.choose(i),f_252438_);
            index=i;
            // 只拆分显示。朗读、回放和服务端选项序号保留原始菜单内容。
            String[] fields=raw.split(" · ",3);
            String label=fields[0],note=fields.length>1?fields[1]:"回到入井处";
            String verb="选定";
            boolean green=false;
            switch(menu.kind()){
                case TROPHY -> {
                    if(fields.length==3){
                        label=fields[1];note=fields[2];green=fields[0].equals("新");
                        verb=green?"新 · 领取":"重复 · 领取";
                    }
                }
                case SMITH -> {
                    int space=label.indexOf(' ');
                    if(space>0){verb="锻造 "+label.substring(0,space)+" 矿心";label=label.substring(space).strip();}
                }
                case BOON -> {verb="取回响";green=label.equals("回春");}
                case RESCUE -> {verb="取用";green=i==1;}
                case START,CONTINUE -> {
                    green=i==0;
                    verb=label.equals("返回地面")?"离井":menu.kind()==Delve.Page.START?"开闸":"继续深掘";
                }
            }
            var access=LedgerLayout.access(menu.kind(),full,menu.sub(),raw);
            f_93623_=access.enabled();
            // 灰签留给差额，原价移到品名旁。原始按钮消息不变。
            name=!f_93623_&&access.cost()>0?label+" "+access.cost()+"矿心":label;
            jade=green;action=access.action(verb);lines=split(note,layout.textW());
        }

        private float shine(boolean hover){
            long now=System.nanoTime();
            float t=Math.min(1,(now-changed)/125_000_000f);
            float value=from+((lit?1:0)-from)*t*t*(3-2*t);
            if(hover!=lit){from=value;changed=now;lit=hover;}
            return value;
        }
        @Override protected void m_87963_(GuiGraphics g,int mx,int my,float dt){
            int x=m_252754_(),y=m_252907_(),w=m_5711_(),h=m_93694_(),cx=x+w/2;
            boolean hover=f_93623_&&m_198029_();
            float light=shine(hover);
            int accent=!f_93623_?0xff61584d:jade?TEAL:RED;
            leaf(g,x,y,w,h);
            int radius=Math.min(34,h/6),cy=y+radius+10;
            int disk=!f_93623_?0:(hover?3:0)+(jade?2:1);
            tex(g,cx-radius,cy-radius,2*radius,2*radius,disk*192,576,192,192);
            LedgerArt.icon(g,menu,index,cx,cy,Math.min(29,radius));
            int heading=cy+radius+3;
            center(g,name,cx,heading,page.textW(),accent,1.25f);
            int rule=heading+15;
            int arm=Math.round((w/2-12)*(.6f+.4f*light));
            g.m_280509_(cx-arm,rule,cx+arm,rule+1,hover?accent:0x8c96653a);
            g.m_280509_(cx-1,rule-1,cx+2,rule+2,accent);
            int by=y+h-32;
            int textY=(rule+by-9-12*(lines.length-1))/2;
            for(int i=0;i<lines.length;i++)center(g,lines[i],cx,textY+12*i,page.textW(),INK,1);
            int bw=Math.min(w-12,Math.max(70,len(action)+19)),bx=cx-bw/2;
            int theme=!f_93623_?3:hover?(jade?2:0):1;
            tex(g,bx,by,bw,21,384*theme,1024,384,96);
            center(g,action,cx,by+6,bw-14,!f_93623_?0xffc6cdca:hover?0xffffefc4:GOLD,1);
        }
    }

    @Override public void m_88315_(GuiGraphics g,int mx,int my,float dt){
        float[] old=RenderSystem.getShaderColor();
        float r=old[0],green=old[1],b=old[2],alpha=old[3];
        try{
            RenderSystem.setShaderColor(1,1,1,1);
            g.m_280163_(SKY,0,0,0f,0f,f_96543_,f_96544_,f_96543_,f_96544_);
            g.m_280509_(0,0,f_96543_,f_96544_,0xa3060f16);
            int x=page.x(),y=page.y(),w=page.w(),h=page.h(),cx=x+w/2;
            tex(g,x,y,w,h,840,1512,1208,536);
            // 原卷三题字与菜单标题分栏，保留本趟进度、费用和支线原话。
            tex(g,x+11,y+6,78,21,1024,0,409,112);
            g.m_280509_(x+96,y+9,x+97,y+25,0xff97734c);
            center(g,menu.title(),x+100+(w-110)/2,y+11,w-110,GOLD,1.18f);
            center(g,menu.sub(),cx,y+34,w-22,0xffecdec4,1);
            int span=page.sceneryW();
            tex(g,x+5,y+h-24,span,20,1024,768,512,96);
            tex(g,x+w-5-span,y+h-24,span,20,1536,768,512,96);
            center(g,footer,cx,page.footY(),page.footW(),full?0xffffbf87:0xffc1d6cf,1);
            super.m_88315_(g,mx,my,dt);
        }finally{
            RenderSystem.setShaderColor(r,green,b,alpha);
            RenderSystem.disableBlend();
        }
    }
}
