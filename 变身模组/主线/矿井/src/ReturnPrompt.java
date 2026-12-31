package fanshen.mine;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;

final class ReturnPrompt extends Screen {
    ReturnPrompt(){super(Component.m_237113_("空手返程"));}
    @Override protected void m_7856_(){
        int x=f_96543_/2,y=f_96544_/2;
        m_142416_(Button.m_253074_(Component.m_237113_("取消"),b->m_7379_()).m_252987_(x-117,y+22,105,20).m_253136_());
        m_142416_(Button.m_253074_(Component.m_237113_("确认返程"),b->{
            var mc=Minecraft.m_91087_();
            if(mc.f_91080_!=this||mc.f_91074_==null||mc.f_91073_==null)return;
            Waymarks.requests.putIfAbsent(mc.f_91074_.m_20148_(),new Waymarks.Intent("recover","","",mc.f_91073_.m_46472_().m_135782_().toString()));
            m_7379_();
        }).m_252987_(x+12,y+22,105,20).m_253136_());
    }
    @Override public void m_88315_(GuiGraphics g,int mx,int my,float dt){
        m_280273_(g);int x=f_96543_/2,y=f_96544_/2;
        g.m_280163_(new ResourceLocation("fanshen_mine","textures/gui/letter.png"),x-146,y-67,0f,0f,292,134,292,134);
        String[] lines={"空手返程","要回到上次倒下的地点附近吗？","空手只能返回一次，那里可能还有敌人。","找不到安全落点，不会用掉这次机会。"};
        for(int i=0;i<lines.length;i++)g.m_280056_(f_96547_,lines[i],x-f_96547_.m_92895_(lines[i])/2,y-47+i*16,i==0?0xff802717:0xff342417,false);
        super.m_88315_(g,mx,my,dt);
    }
}
