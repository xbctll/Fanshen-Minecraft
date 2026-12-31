package fanshen.mine;

import java.util.UUID;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.registries.ForgeRegistries;

@Mod.EventBusSubscriber(modid="fanshen_mine", value=Dist.CLIENT)
public final class BattleScreen extends Screen {
    private static final int HEIGHT=228;
    private static final int GOLD=0xffefc283, LIGHT=0xfff7ead3, MUTED=0xffbba995, AQUA=0xff8addc9;
    private static final int RIM=0xff83613e, INK=0xff141b20, PLATE=0xff223036, TRACK=0xff3d4849;
    private static final String[] TABS={"战斗","饰品","锻造"};
    private static final String[] HINTS={
        "长按左键连斩 · 双击 A / S / D 闪身 · 满势疾跑攻击",
        "K 栏装备护符 · 矿井集齐八件后共鸣冷却缩短 2 秒",
        "选择装备查看材料和效果 · 确认后才会扣料"
    };
    private static final String[] RELIC_IDS={"bell","reed","salt","wick","shield","mark","pendulum","twins"};
    private static final String[] RELIC_NAMES={"残铃","苇结","白盐","灯芯","余烬","猎印","钟摆","锁链"};
    private final BattleBridge.Session session;
    private final ItemStack[] gear=new ItemStack[6], charms=new ItemStack[8];
    private final ItemStack shield=icon("minecraft:shield"), flesh=icon("minecraft:fermented_spider_eye");
    private BattleBridge.View view;
    private int x,y,w,tab,selection;
    private boolean confirm,pending;
    private int messageTicks,layout;

    private BattleScreen(BattleBridge.Session session){
        super(Component.m_237113_("战备簿"));
        this.session=session;
        this.view=session.read();
        for(int i=0;i<gear.length;i++)gear[i]=icon(Arsenal.base(i));
        for(int i=0;i<charms.length;i++)
            charms[i]=icon((i<4?"fanshen_worn:":"fanshen_chain:")+RELIC_IDS[i]);
    }

    private static ItemStack icon(String id){
        var item=ForgeRegistries.ITEMS.getValue(new ResourceLocation(id));
        return item==null?ItemStack.f_41583_:new ItemStack(item);
    }

    @SubscribeEvent public static void tick(TickEvent.ClientTickEvent e){
        if(e.phase!=TickEvent.Phase.END)return;
        Minecraft mc=Minecraft.m_91087_();
        if(mc.f_91074_==null||mc.f_91080_!=null||mc.m_91092_()==null)return;
        UUID player=mc.f_91074_.m_20148_();
        var current=BattleBridge.claim(player);
        if(current!=null)mc.m_91152_(new BattleScreen(current));
    }

    // 集成服务器需要继续推进，才能校验位置与结算材料。
    @Override public boolean m_7043_(){return false;}

    @Override public void m_86600_(){
        if(!session.current()){
            super.m_7379_();
            return;
        }
        if(messageTicks>0)messageTicks--;
        var next=session.read();
        if(view.revision()!=next.revision()){
            pending=false;
            confirm=false;
            messageTicks=100;
            view=next;
            m_232761_();
        }else view=next;
    }

    @Override public void m_7379_(){
        if(confirm){
            confirm=false;
            m_232761_();
        }else super.m_7379_();
    }

    @Override public void m_7861_(){
        session.close();
        super.m_7861_();
    }

    private void submit(int action){
        if(pending)return;
        if(!session.submit(view.revision(),action)){
            if(!session.current())super.m_7379_();
            return;
        }
        pending=true;confirm=false;
        m_232761_();
    }

    private enum Kind { TAB, STYLE, SWITCH, GEAR, MAIN, PLAIN, CLOSE }

    /** 保留原版按钮的键盘焦点、点击与旁白，只替换绘制。 */
    private final class Plate extends Button {
        final Kind kind;
        final int index;

        Plate(String label,int left,int top,int width,int height,Kind kind,int index,Runnable action){
            super(left,top,width,height,Component.m_237113_(label),b->{
                if(!pending||kind==Kind.CLOSE)action.run();
            },f_252438_);
            this.kind=kind;this.index=index;
            f_93623_=!pending||kind==Kind.CLOSE;
        }

        @Override protected void m_87963_(GuiGraphics g,int mx,int my,float dt){
            int left=m_252754_(),top=m_252907_(),width=m_5711_(),height=m_93694_();
            boolean hover=m_198029_() && f_93623_;
            var data=view.data();
            boolean selected=switch(kind){
                case TAB -> tab==index;
                case STYLE -> data.path()==index;
                case SWITCH -> index==20?data.hud():data.notice();
                case GEAR -> selection==index;
                default -> false;
            };
            int edge=hover?LIGHT:selected||kind==Kind.MAIN?GOLD:TRACK;
            int fill=hover?0xff425153:selected?0xff473b2e:kind==Kind.MAIN?0xff71432a:PLATE;
            if(kind==Kind.SWITCH && selected){fill=0xff1c403d;edge=hover?LIGHT:0xff407465;}
            g.m_280509_(left,top,left+width,top+height,edge);
            g.m_280509_(left+1,top+1,left+width-1,top+height-1,fill);
            if(kind==Kind.TAB&&selected)g.m_280509_(left,top+height-2,left+width,top+height,GOLD);
            int base=top+(height-9)/2;
            int color=!f_93623_?MUTED:selected?GOLD:LIGHT;
            String label=m_6035_().getString();
            if(kind==Kind.STYLE||kind==Kind.GEAR){
                ItemStack item=kind==Kind.GEAR?gear[index]:index==7?shield:flesh;
                g.m_280203_(item,left+4,top+(height-16)/2);
                if(kind==Kind.STYLE){
                    line(g,label,left+25,base,width-64,color);
                    if(selected)right(g,"已选",left+width-7,base,AQUA);
                }else line(g,label,left+23,base,width-27,color);
            }else if(kind==Kind.SWITCH){
                line(g,label,left+8,base,width-47,LIGHT);
                right(g,selected?"开":"关",left+width-9,base,selected?AQUA:MUTED);
            }else center(g,label,left+width/2,base,color);
        }
    }

    private void button(String title,int left,int top,int width,int height,Kind kind,int n,Runnable cb){
        int generation=layout;
        m_142416_(new Plate(title,x+left,y+top,width,height,kind,n,()->{
            if(generation==layout && session.current())cb.run();
        }));
    }

    @Override protected void m_7856_(){
        layout++;
        w=Math.min(364,f_96543_-12);x=(f_96543_-w)/2;y=(f_96544_-HEIGHT)/2;
        int third=(w-28)/3,half=(w-24)/2;
        for(int i=0;i<3;i++){
            int n=i;
            button(TABS[n],10+i*(third+4),25,third,19,Kind.TAB,n,()->{
                tab=n;confirm=false;messageTicks=0;m_232761_();
            });
        }
        if(tab==0){
            button("肉身",10,49,half,22,Kind.STYLE,7,()->submit(7));
            button("血肉",14+half,49,half,22,Kind.STYLE,8,()->submit(8));
            button("战斗状态条",10,177,half,19,Kind.SWITCH,20,()->submit(20));
            button("追猎提示",14+half,177,half,19,Kind.SWITCH,21,()->submit(21));
        }
        if(tab==2){
            for(int i=0;i<gear.length;i++){
                int n=i;
                button(view.data().names()[n],10+i%3*(third+4),49+i/3*25,third,22,Kind.GEAR,n,()->{
                    selection=n;confirm=false;messageTicks=0;m_232761_();
                });
            }
            if(confirm){
                button("取消",10,174,half,22,Kind.PLAIN,0,()->{confirm=false;m_232761_();});
                button("确认锻造",14+half,174,half,22,Kind.MAIN,0,()->submit(10+selection));
            }else {
                // 两步按钮不重叠，双击准备按钮也不会直接提交。
                button("准备锻造",10,174,half,22,Kind.MAIN,0,()->{confirm=true;messageTicks=0;m_232761_();});
            }
        }
        var close=new Plate("×",x+w-25,y+5,16,15,Kind.CLOSE,0,this::m_7379_);
        close.m_257544_(Tooltip.m_257550_(Component.m_237113_("返回  Esc")));
        m_142416_(close);
    }

    private void line(GuiGraphics g,String text,int left,int top,int limit,int color){
        int width=f_96547_.m_92895_(text);
        if(width<=limit){
            g.m_280056_(f_96547_,text,left,top,color,false);
            return;
        }
        // 不同字体包的汉字宽度不同，材料行始终完整显示。
        float scale=(float)limit/width;
        var pose=g.m_280168_();
        pose.m_85836_();
        pose.m_252880_(left,top+(1-scale)*4,0);
        pose.m_85841_(scale,scale,1);
        g.m_280056_(f_96547_,text,0,0,color,false);
        pose.m_85849_();
    }

    private void right(GuiGraphics g,String text,int end,int top,int color){
        int pixels=f_96547_.m_92895_(text);
        line(g,text,end-pixels,top,pixels,color);
    }

    private void center(GuiGraphics g,String text,int cx,int top,int color){
        int pixels=f_96547_.m_92895_(text);
        line(g,text,cx-pixels/2,top,pixels,color);
    }

    private void strip(GuiGraphics g,int top,int height){
        g.m_280509_(x+10,y+top,x+w-10,y+top+height,0xff1b262d);
        g.m_280509_(x+10,y+top,x+12,y+top+height,RIM);
    }

    private void combat(GuiGraphics g,BattleData.Snapshot d){
        strip(g,76,46);
        for(int i=0;i<4;i++)line(g,d.styles()[i],x+17,y+79+11*i,w-33,i%2==0?LIGHT:MUTED);
        line(g,"当前追猎",x+12,y+127,66,GOLD);
        g.m_280509_(x+60,y+131,x+w-10,y+132,TRACK);
        for(int i=0;i<3;i++)line(g,d.hunt()[i],x+17,y+140+11*i,w-33,i==0?AQUA:LIGHT);
    }

    private void relics(GuiGraphics g,BattleData.Snapshot d){
        line(g,"功能栏    "+Integer.bitCount(d.mask()&255)+" / 8",x+11,y+50,100,GOLD);
        right(g,"上下两件可组成一对",x+w-11,y+50,MUTED);
        int col=(w-32)/4;
        for(int i=0;i<charms.length;i++){
            boolean worn=(d.mask()&(1<<i))!=0;
            int left=x+10+i%4*(col+4), top=y+63+i/4*24;
            g.m_280509_(left,top,left+col,top+21,worn?0xff21433e:PLATE);
            g.m_280509_(left,top,left+2,top+21,worn?AQUA:TRACK);
            g.m_280203_(charms[i],left+4,top+2);
            line(g,RELIC_NAMES[i],left+23,top+6,col-39,worn?LIGHT:MUTED);
            if(worn){
                g.m_280509_(left+col-13,top+10,left+col-10,top+12,AQUA);
                g.m_280509_(left+col-11,top+12,left+col-9,top+14,AQUA);
                g.m_280509_(left+col-9,top+9,left+col-7,top+12,AQUA);
                g.m_280509_(left+col-7,top+7,left+col-5,top+9,AQUA);
            }else g.m_280509_(left+col-12,top+10,left+col-6,top+11,MUTED);
        }
        line(g,"饰品共鸣",x+11,y+116,65,GOLD);
        right(g,"优先激活前两组",x+w-11,y+116,MUTED);
        for(int i=0;i<4;i++){
            int top=132+17*i;
            if(i%2==0)strip(g,top-4,16);
            line(g,d.relics()[i],x+17,y+top,w-33,LIGHT);
        }
    }

    private void forge(GuiGraphics g,BattleData.Snapshot d){
        strip(g,101,68);
        line(g,d.names()[selection],x+18,y+107,w-120,GOLD);
        if(confirm)right(g,"核对消耗",x+w-18,y+107,GOLD);
        for(int i=0;i<3;i++)line(g,d.details()[selection][i],x+18,y+124+i*14,w-35,LIGHT);
        if(!confirm)right(g,"成品放入背包",x+w-14,y+181,MUTED);
    }

    @Override public void m_88315_(GuiGraphics g,int mx,int my,float dt){
        m_280273_(g);
        g.m_280509_(x+3,y+3,x+w+3,y+HEIGHT+3,0x66000000);
        g.m_280509_(x,y,x+w,y+HEIGHT,RIM);
        g.m_280509_(x+1,y+1,x+w-1,y+HEIGHT-1,INK);
        g.m_280509_(x+2,y+2,x+w-2,y+23,PLATE);
        g.m_280509_(x+11,y+8,x+13,y+17,GOLD);
        g.m_280509_(x+15,y+10,x+17,y+17,RIM);
        line(g,"战备簿",x+22,y+8,52,LIGHT);
        var d=view.data();
        String costs="矿心  "+d.ore()+"     战印  "+d.seals();
        int costWidth=Math.min(w-114,f_96547_.m_92895_(costs));
        line(g,costs,x+w-33-costWidth,y+8,costWidth,GOLD);
        switch(tab){
            case 0 -> combat(g,d);
            case 1 -> relics(g,d);
            case 2 -> forge(g,d);
        }
        g.m_280509_(x+10,y+201,x+w-10,y+202,TRACK);
        String footer=pending?"正在结算…":messageTicks>0?view.message()
            :confirm?"确认后扣除材料，按 Esc 取消":HINTS[tab];
        line(g,footer,x+12,y+210,w-24,pending||messageTicks>0?AQUA:confirm?GOLD:MUTED);
        super.m_88315_(g,mx,my,dt);
    }
}
