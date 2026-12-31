package fanshen.mine;

import java.util.*;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.*;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import static fanshen.mine.Waymarks.*;

/** 复用探险家指南针的原建筑搜索页。地图和传送石只读，只有本簿自建记录允许改名或删除。 */
final class WaymarkScreen extends Screen {
    static final ResourceLocation ART=new ResourceLocation("fanshen_mine","textures/gui/sky_road.png");
    final Screen parent;
    final UUID owner;
    final String world;
    Page page;
    EditBox field;
    int left,top,w,h,offset,shown,split;
    String selected="",query="",mode="",message="";
    final List<Entry> visible=new ArrayList<>();
    final List<Choice> rows=new ArrayList<>();
    Choice jump,rename,remove,prev,next,save;
    WaymarkScreen(Screen parent){
        super(Component.m_237113_("探险家指南针 · 地点传送"));this.parent=parent;
        var mc=Minecraft.m_91087_();owner=mc.f_91074_.m_20148_();world=mc.f_91073_.m_46472_().m_135782_().toString();
        pages.remove(owner);readMap();send("open","");
    }
    private static Object call(Object o,String name)throws ReflectiveOperationException{
        return o.getClass().getMethod(name).invoke(o);
    }
    private void readMap(){
        List<Entry> marks=new ArrayList<>();
        if(net.minecraftforge.fml.ModList.get().isLoaded("xaerominimap")){
            try{
                var cl=Class.forName("xaero.common.XaeroMinimapSession");
                var live=cl.getMethod("getCurrentSession").invoke(null);
                if(live!=null){
                    var manager=call(live,"getWaypointsManager");var current=call(manager,"getCurrentWorld");
                    if(current!=null){
                        var set=call(current,"getCurrentSet");
                        if(set!=null)for(Object marker:(List<?>)call(set,"getList")){
                            if((boolean)call(marker,"isDisabled"))continue;
                            String name=clean((String)call(marker,"getName"));if(name.isEmpty())continue;
                            var pos=new BlockPos((int)call(marker,"getX"),(int)call(marker,"getY"),(int)call(marker,"getZ"));
                            marks.add(new Entry("xaero_"+pos.m_121878_()+"_"+name,name,"地图标点",world,pos,""));
                        }
                    }
                }
            }catch(ReflectiveOperationException|RuntimeException|LinkageError ex){message="小地图暂未同步，可使用本簿记录";}
        }
        minimap.put(owner,List.copyOf(marks));
    }
    void send(String action,String name){requests.putIfAbsent(owner,new Intent(action,selected,name,world));}
    Entry selected(){for(Entry e:visible)if(e.id().equals(selected))return e;return null;}
    void edit(String act){
        if(!act.isBlank()&&!act.equals("add")&&(selected()==null||!selected().own()))return;
        mode=act;message="";m_232761_();
    }
    void submit(){
        String name=mode.equals("remove")?selected().name():clean(field.m_94155_());
        if(name.isBlank()){message="名称需要 1 到 24 个字";return;}
        send(mode,name);
    }
    void filter(){
        visible.clear();String term=query.strip().toLowerCase(Locale.ROOT);
        if(page!=null)for(Entry e:page.entries()){
            String hay=e.name()+" "+e.type()+" "+e.where()+" "+e.world();
            if(hay.toLowerCase(Locale.ROOT).contains(term))visible.add(e);
        }
        if(selected()==null)selected=visible.isEmpty()?"":visible.get(0).id();
        offset=Math.max(0,Math.min(offset,Math.max(0,visible.size()-shown)));
        update();
    }
    void update(){
        if(!mode.isEmpty()||jump==null)return;
        for(int i=0;i<rows.size();i++){
            Choice c=rows.get(i);int j=i+offset;
            c.f_93624_=c.f_93623_=j<visible.size();
            if(c.f_93624_)c.m_93666_(Component.m_237113_(visible.get(j).name()));
        }
        var e=selected();jump.f_93623_=e!=null&&e.locked().isEmpty();
        rename.f_93623_=remove.f_93623_=e!=null&&e.own();
        prev.f_93623_=offset>0;next.f_93623_=offset+shown<visible.size();
    }
    void more(int delta){
        offset=Math.max(0,Math.min(offset+delta,Math.max(0,visible.size()-shown)));
        if(!visible.isEmpty())selected=visible.get(offset).id();update();
    }
    void text(GuiGraphics g,String s,int x,int y,int w,int color){
        float k=Math.min(1f,w/(float)Math.max(1,f_96547_.m_92895_(s)));
        var pose=g.m_280168_();pose.m_85836_();pose.m_252880_(x,y,0);pose.m_85841_(k,k,1);
        g.m_280056_(f_96547_,s,0,0,color,false);pose.m_85849_();
    }
    final class Choice extends Button{
        final int index;
        Choice(int index,String label,int x,int y,int width,Runnable r){
            super(left+x,top+y,width,19,Component.m_237113_(label),b->r.run(),f_252438_);this.index=index;
        }
        @Override protected void m_87963_(GuiGraphics g,int mx,int my,float dt){
            int a=m_252754_(),b=m_252907_(),w=m_5711_();
            boolean focus=index>=0&&offset+index<visible.size()&&visible.get(offset+index).id().equals(selected);
            boolean hot=f_93623_&&m_198029_(),hero=index==-2&&f_93623_;
            g.m_280509_(a,b,a+w,b+19,hot?0xff385660:hero||focus?0xff803b22:0xf218303a);
            if(focus||hero)g.m_280509_(a,b,a+2,b+19,0xffffc26a);
            String label=m_6035_().getString();
            text(g,label,a+(index<0?Math.max(3,(w-f_96547_.m_92895_(label))/2):6),b+5,w-10,
                !f_93623_?0xff82949f:hero||focus?0xffffe1a0:0xffe5ece9);
        }
    }
    Choice add(String s,int x,int y,int width,Runnable r){return add(-1,s,x,y,width,r);}
    Choice add(int index,String s,int x,int y,int width,Runnable r){
        Choice c=new Choice(index,s,x,y,width,r);m_142416_(c);return c;
    }
    @Override protected void m_7856_(){
        w=Math.min(f_96543_-12,429);h=Math.min(f_96544_-12,255);
        left=(f_96543_-w)/2;top=(f_96544_-h)/2;split=w*44/100;shown=Math.max(2,(h-87)/21);
        rows.clear();
        if(!mode.isEmpty()){
            if(!mode.equals("remove")){
                field=new EditBox(f_96547_,left+24,top+74,w-48,20,Component.m_237113_("地点名称"));
                field.m_94199_(24);field.m_257771_(Component.m_237113_("例如   林边小屋"));
                if(mode.equals("rename"))field.m_94144_(selected().name());
                m_142416_(field);m_7522_(field);
            }
            add("取消",24,h-42,80,()->edit(""));
            save=add(-2,mode.equals("remove")?"确认删除":"保存",w-104,h-42,80,this::submit);
            return;
        }
        field=new EditBox(f_96547_,left+11,top+28,split-19,19,Component.m_237113_("搜索地点"));
        field.m_257771_(Component.m_237113_("名称 / 维度 / 坐标"));field.m_94144_(query);
        field.m_94151_(s->{query=s;offset=0;filter();});m_142416_(field);
        for(int i=0;i<shown;i++){
            int n=i;rows.add(add(i,"",9,52+21*i,split-16,()->{selected=visible.get(n+offset).id();message="";update();}));
        }
        prev=add("‹",9,h-27,23,()->more(-shown));next=add("›",split-30,h-27,23,()->more(shown));
        int l=split+6,a=w-l-10;
        add("返回建筑搜索",l,8,a,()->m_7379_());
        jump=add(-2,"传送到这里",l,h-98,a,()->{
            if(selected()==null||!selected().locked().isEmpty())return;
            readMap();send("travel","");Minecraft.m_91087_().m_91152_(null);
        });
        add("记录脚下位置",l,h-75,a,()->edit("add"));
        rename=add("改名",l,h-52,(a-4)/2,()->edit("rename"));
        remove=add("删除",(l+(a-4)/2+4),h-52,(a-4)/2,()->edit("remove"));
        filter();
    }
    @Override public void m_86600_(){
        var mc=Minecraft.m_91087_();if(!CompassButton.holding(mc)||!world.equals(mc.f_91073_.m_46472_().m_135782_().toString())){mc.m_91152_(null);return;}
        if(!mode.equals("remove"))field.m_94120_();
        var fresh=pages.get(owner);if(fresh==null||fresh==page)return;
        page=fresh;if(!fresh.note().isEmpty())message=fresh.note();
        if(!mode.isEmpty()&&(message.startsWith("已记下")||message.startsWith("已改名")||message.startsWith("已删除"))){
            query=message.startsWith("已删除")?"":fresh.focus();mode="";offset=0;selected="";m_232761_();
        }
        if(mode.isEmpty())filter();
    }
    @Override public void m_7379_(){if(!mode.isEmpty()){edit("");return;}Minecraft.m_91087_().m_91152_(parent);}
    @Override public boolean m_6050_(double x,double y,double delta){if(!mode.isEmpty()||delta==0)return false;more(delta>0?-1:1);return true;}
    @Override public boolean m_7933_(int key,int scan,int mods){
        if(key==257&&!mode.isEmpty()&&!mode.equals("remove")){submit();return true;}
        return super.m_7933_(key,scan,mods);
    }
    @Override public boolean m_7043_(){return page!=null&&!requests.containsKey(owner);}
    @Override public void m_88315_(GuiGraphics g,int x,int y,float dt){
        g.m_280163_(ART,0,0,0f,0f,f_96543_,f_96544_,f_96543_,f_96544_);
        int a=left,t=top,r=left+w,b=top+h,splitX=a+split;
        g.m_280509_(a-1,t-1,r+1,b+1,0xffaa8255);g.m_280509_(a,t,r,b,0xed0c1b23);
        text(g,"探险家指南针 · 地点簿",a+11,t+10,split-16,0xffffd381);
        if(!mode.isEmpty()){
            String info=switch(mode){case "add"->"把当前站立的位置记在这本地图里";case "rename"->"为 "+selected().name()+" 改名";default->"确认删除「"+selected().name()+"」的标记？原建筑会保留。";};
            text(g,info,a+24,t+51,w-48,0xffffe3b1);text(g,message,a+24,t+111,w-48,0xffffc88c);
        }else{
            int px=splitX+9,area=r-px-13;Entry chosen=selected();
            text(g,visible.size()+" 处",a+split/2-15,b-22,45,0xffbadccc);
            if(chosen!=null){
                text(g,chosen.type(),px,t+39,area,0xff9ec9b9);
                text(g,chosen.name(),px,t+59,area,0xffffdc90);
                text(g,chosen.where(),px,t+78,area,0xfff8edd3);
                text(g,chosen.locked().isEmpty()?"到达前检查地面和退路":chosen.locked(),px,t+100,area,0xffffc496);
            }else text(g,page==null?"读取中":"没有匹配的地点",px,t+62,area,0xffe7d0a4);
            text(g,message.isBlank()?"地图标点、石碑只读":message,px,b-22,area,0xffc7dbc8);
        }
        super.m_88315_(g,x,y,dt);
    }
}
