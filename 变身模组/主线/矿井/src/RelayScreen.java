package fanshen.mine;

import java.util.UUID;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;

/** 每页保留两个段落的位置。前置只限制未读信，已读旧信即使暂缺任务快照也能重读。 */
final class RelayBody {
    static String[] lines(int page,int gates,int mask){
        boolean read=(mask&(1<<page))!=0;
        if(!read&&!JourneyUi.open(gates,page))return new String[]{gates<0?"正在核对来信。":"信还在路上。",""};
        var story=Dispatch.PAGES.get(page);
        return new String[]{story.first(),read?story.second():"信纸只剩半张。另一半还在拦路人手里。"};
    }
    static String actionName(int page,int gates,Relay.News state){
        if(gates<0)return "核对中";
        if(state.active()>=0)return "战斗中";
        if(!JourneyUi.open(gates,page))return (state.mask()&(1<<page))!=0?"重战缺前置":"尚未送达";
        if(!state.owns())return "缺折枝哨";
        return state.waiting()>0?"稍候 "+state.waiting()+" 秒":"吹哨迎战";
    }
    private RelayBody(){}
}

/** 旧信可重读。选择从驿路发起战斗时，先离开界面再由服务端校验。 */
final class RelayScreen extends Screen {
    private static final ResourceLocation SKY=new ResourceLocation("fanshen_mine","textures/gui/sky_road.png");
    private static final ResourceLocation PAPER=new ResourceLocation("fanshen_mine","textures/gui/letter.png");
    private final JourneyScreen parent;
    private final UUID owner;
    private int page,left,top,width,height;
    private Relay.News state;
    private int gates;
    private boolean locate=true;
    RelayScreen(JourneyScreen parent,UUID owner){
        super(Component.m_237113_("断驿书"));
        this.parent=parent;this.owner=owner;state=Relay.news(owner);
        refreshGates(JourneyUi.gates(JourneyData.view(owner)));
    }
    private void refreshGates(int mask){
        gates=mask;
        if(locate&&mask>=0){page=JourneyUi.firstLetter(mask,state.mask());locate=false;}
    }
    boolean gate(int i){return JourneyUi.open(gates,i);}
    void label(GuiGraphics g,String s,int x,int y,int max,int c){
        float scale=Math.min(1f,max/(float)Math.max(1,f_96547_.m_92895_(s)));
        var p=g.m_280168_();p.m_85836_();p.m_252880_(x,y,0);p.m_85841_(scale,scale,1);g.m_280056_(f_96547_,s,0,0,c,false);p.m_85849_();
    }
    private final class Tab extends Button {
        int id;
        Tab(String text,int x,int y,int w,int h,int id,Runnable action){
            super(x,y,w,h,Component.m_237113_(text),b->action.run(),f_252438_);this.id=id;}
        @Override protected void m_87963_(GuiGraphics g,int x,int y,float dt){
            int l=m_252754_(),t=m_252907_(),w=m_5711_(),h=m_93694_();
            boolean chosen=id==page;
            int fg=!f_93623_?0xff98a6a1:chosen||m_198029_()?0xffffe5ac:0xffeadbb9;
            int bg=chosen?0xff813a25:id==-1&&f_93623_?0xff773521:m_198029_()?0xff31505a:0xff152b30;
            g.m_280509_(l,t,l+w,t+h,bg);
            if(chosen||id<0)g.m_280509_(l,t,l+2,t+h,0xffcd994f);
            String text=m_6035_().getString();
            label(g,text,l+Math.max(4,(w-f_96547_.m_92895_(text))/2),t+h/2-4,w-7,fg);
        }
    }
    @Override protected void m_7856_(){
        width=Math.min(433,f_96543_-16);height=Math.min(253,f_96544_-8);
        left=(f_96543_-width)/2;top=(f_96544_-height)/2;
        int row=(height-32)/8;
        for(int i=0;i<8;i++){
            int k=i;boolean read=(state.mask()&1<<k)!=0;
            String tag=read?"✓ ":gate(k)?"◆ ":"· ";
            m_142416_(new Tab(tag+Dispatch.PAGES.get(k).title(),left+6,top+26+i*row,81,row-2,k,()->{locate=false;page=k;m_232761_();}));
        }
        int selected=page;
        boolean available=gate(selected);
        boolean can=available&&state.owns()&&state.active()<0&&state.waiting()==0;
        String name=RelayBody.actionName(selected,gates,state);
        var action=new Tab(name,left+width-108,top+height-34,84,18,-1,()->{
            var mc=Minecraft.m_91087_();
            if(!can||mc.f_91080_!=this||page!=selected||!JourneyUi.open(JourneyUi.gates(JourneyData.view(owner)),selected))return;
            Relay.request(owner,selected);mc.m_91152_(null);
        });
        action.f_93623_=can;m_142416_(action);
        m_142416_(new Tab("返回",left+110,top+height-34,52,18,-2,this::m_7379_));
    }
    @Override public void m_7379_(){Minecraft.m_91087_().m_91152_(parent);}
    @Override public boolean m_7043_(){return false;}
    @Override public void m_86600_(){
        var mc=Minecraft.m_91087_();
        if(mc.f_91074_==null||!owner.equals(mc.f_91074_.m_20148_())){mc.m_91152_(null);return;}
        int mask=JourneyUi.gates(JourneyData.view(owner));
        var next=Relay.news(owner);
        if(gates!=mask||!state.equals(next)){state=next;refreshGates(mask);m_232761_();}
    }
    @Override public void m_88315_(GuiGraphics g,int x,int y,float dt){
        g.m_280163_(SKY,0,0,0f,0f,f_96543_,f_96544_,f_96543_,f_96544_);
        int l=left,t=top,r=l+width,b=t+height,a=l+108,w=width-129;
        g.m_280509_(l-1,t-1,r+1,b+1,0xff88623b);g.m_280509_(l,t,r,b,0xf3091921);
        g.m_280163_(PAPER,l+90,t,0f,0f,width-90,height,width-90,height);
        label(g,"断 驿 书",l+22,t+10,60,0xffffc574);
        var story=Dispatch.PAGES.get(page);
        boolean read=(state.mask()&(1<<page))!=0;
        label(g,"第 "+(page+1)+" 封    "+story.title(),a,t+18,w-35,0xff622819);
        g.m_280509_(a,t+32,r-40,t+33,0xffa77846);
        int dy=height<230?10:11;
        int z=t+39;
        for(String line:RelayBody.lines(page,gates,state.mask())){
            String part=f_96547_.m_92834_(line,w);label(g,part,a,z,w,0xff362317);
            label(g,line.substring(part.length()),a,z+dy,w,0xff362317);z+=dy*2+1;
        }
        label(g,"需完成   "+JourneyUi.title(story.gate())+"     追兵 "+story.enemies().length+" 名",a,z+3,w,0xff774129);
        int stride=Math.min(36,(w-45)/4);
        int ix=a;
        for(String id:story.gifts()){
            String[] parts=id.split(":");
            var stack=Delve.item("minecraft:"+parts[0],Integer.parseInt(parts[1]));
            if(!read){g.m_280203_(stack,ix,z+15);label(g,parts[1],ix+17,z+20,16,0xff54361f);ix+=stride;}
        }
        g.m_280203_(Delve.item("fanshen_mine:letter_ember",1),ix,z+15);
        label(g,read?"重访得一枚信火":"首胜",ix+18,z+19,w-(ix-a)-16,0xff75371f);
        label(g,"折枝哨   两块圆石、一根木棍、一块木板，无序合成。",a,b-79,w,0xff422713);
        label(g,"主世界找空地吹哨。离开二十四格可撤退。",a,b-65,w,0xff422713);
        label(g,"信火与铁剑合成归雁刀，或与面包换熟牛排。",a,b-51,w,0xff422713);
        super.m_88315_(g,x,y,dt);
    }
}
