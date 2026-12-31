package fanshen;

import net.minecraft.client.*;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RegisterKeyMappingsEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(modid="fanshen",value=Dist.CLIENT)
public final class Journal extends Screen {
    private static KeyMapping OPEN;
    @Mod.EventBusSubscriber(modid="fanshen",value=Dist.CLIENT,bus=Mod.EventBusSubscriber.Bus.MOD)
    public static final class Keys {
        @SubscribeEvent public static void registerJournal(RegisterKeyMappingsEvent e){
            OPEN=new KeyMapping("万物化身 · 冒险手记",74,"key.categories.gameplay");
            e.register(OPEN);
        }
    }
    @SubscribeEvent public static void tick(TickEvent.ClientTickEvent e){
        if(e.phase!=TickEvent.Phase.END) return;
        var mc=Minecraft.m_91087_();
        while(OPEN!=null && OPEN.m_90859_()) if(mc.f_91074_!=null && mc.f_91080_==null) mc.m_91152_(new Journal());
    }
    private Journal(){super(Component.m_237113_("冒险手记"));}
    @Override public void m_88315_(GuiGraphics g,int mx,int my,float dt){
        var p=Minecraft.m_91087_().f_91074_;
        if(p==null) return;
        Trail t=FirstHunt.view(p.m_20148_());
        int x=f_96543_/2,y=f_96544_/2;
        m_280273_(g);
        g.m_280509_(x-146,y-86,x+146,y+86,0xf2111e27);
        g.m_280137_(f_96547_,"序章    栅栏外的脚印",x,y-69,0xe2c28c);
        for(int i=0;i<4;i++) g.m_280509_(x-117+i*60,y-48,x-63+i*60,y-45,i<t.ordinal()?0xffe2c28c:0xff46575d);
        g.m_280137_(f_96547_,t.title,x,y-28,0xffffff);
        g.m_280137_(f_96547_,t.goal,x,y-5,0xb4e1cc);
        g.m_280137_(f_96547_,t.hint,x,y+15,0xc6cfda);
        g.m_280137_(f_96547_,t==Trail.DONE?"已完成    ·    Esc 返回":"奖励    归途罗盘    ·    Esc 返回",x,y+56,0xe2c28c);
    }
}
