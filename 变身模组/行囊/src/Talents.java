package fanshen.kit;

import net.minecraft.client.*;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.*;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(modid="fanshen_kit",value=Dist.CLIENT)
public final class Talents extends Screen {
    static KeyMapping OPEN;
    @Mod.EventBusSubscriber(modid="fanshen_kit",value=Dist.CLIENT,bus=Mod.EventBusSubscriber.Bus.MOD)
    public static class Keys{
        @SubscribeEvent public static void register(RegisterKeyMappingsEvent e){
            OPEN=new KeyMapping("凡躯登神 · 天赋加点",74,"key.categories.gameplay");
            e.register(OPEN);
        }
    }
    @SubscribeEvent public static void hints(ClientChatReceivedEvent.System e){
        String s=e.getMessage().getString();
        if(s.contains("按 J 看序章")||s.contains("按 J 查看手记"))e.setMessage(Component.m_237113_(s.replace("按 J","按 O")));
    }
    @SubscribeEvent public static void tick(TickEvent.ClientTickEvent e){
        if(e.phase!=TickEvent.Phase.END)return;
        var mc=Minecraft.m_91087_();
        while(OPEN!=null && OPEN.m_90859_())if(mc.f_91074_!=null && mc.f_91080_==null)mc.m_91152_(new Talents());
    }
    Talents(){super(Component.m_237113_("天赋加点"));}
    @Override public boolean m_7043_(){return false;}
    void send(int i){
        var p=Minecraft.m_91087_().f_91074_;
        if(p!=null)Kit.requests.putIfAbsent(p.m_20148_(),i);
    }
    @Override protected void m_7856_(){
        send(-1);
        int x=f_96543_/2,y=f_96544_/2;
        for(int i=0;i<3;i++){
            int n=i;
            m_142416_(Button.m_253074_(Component.m_237113_("+"),b->send(n)).m_252987_(x+72,y-43+26*i,32,20).m_253136_());
        }
        m_142416_(Button.m_253074_(Component.m_237113_("重置并返还点数"),b->send(3)).m_252987_(x-64,y+40,128,20).m_253136_());
    }
    @Override public void m_88315_(GuiGraphics g,int mx,int my,float dt){
        var p=Minecraft.m_91087_().f_91074_;
        if(p==null)return;
        int[] v=Kit.views.getOrDefault(p.m_20148_(),new int[4]);
        int x=f_96543_/2,y=f_96544_/2;
        m_280273_(g);
        g.m_280509_(x-140,y-94,x+140,y+94,0xffbc915a);
        g.m_280509_(x-138,y-92,x+138,y+92,0xff163b3c);
        g.m_280137_(f_96547_,"肉身天赋    剩余 "+(v[3]-v[0]-v[1]-v[2])+" / "+v[3],x,y-78,0xffdda5);
        String[] titles={"劲力    攻击 +0.25","坚韧    护甲 +0.25","轻身    移速 +1%"};
        for(int i=0;i<3;i++)g.m_280137_(f_96547_,titles[i]+"    已投 "+v[i],x-28,y-37+i*26,0xecdbb4);
        g.m_280137_(f_96547_,"人形锻炼每 10 级得 1 点，最多 10 点",x,y+70,0x9dc5b4);
        super.m_88315_(g,mx,my,dt);
    }
}
