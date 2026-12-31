package fanshen.mine;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RenderGuiOverlayEvent;
import net.minecraftforge.client.gui.overlay.VanillaGuiOverlay;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/** 战斗期间短暂出现。独立于聊天栏、物品栏和准星。 */
@Mod.EventBusSubscriber(modid="fanshen_mine",value=Dist.CLIENT)
public final class BattleHud {
    @SubscribeEvent public static void render(RenderGuiOverlayEvent.Post e){
        if(!e.getOverlay().id().equals(VanillaGuiOverlay.HOTBAR.id()))return;
        Minecraft mc=Minecraft.m_91087_();
        if(mc.f_91074_==null||mc.f_91066_.f_92062_||mc.f_91080_!=null)return;
        var s=BattleFlow.visible.get(mc.f_91074_.m_20148_());
        if(s==null||!s.show())return;
        GuiGraphics g=e.getGuiGraphics();
        int x=g.m_280182_()-148, y=g.m_280206_()-89;
        int accent=s.meter()==3?0xffffc669:s.path()==8?0xfffc8a78:0xff82e2ca;
        g.m_280509_(x-3,y-3,x+141,y+19,0xd410171c);
        String label=s.path()==7?"肉身":s.path()==8?"血肉":"未择流派";
        String action=s.meter()==3?"疾跑终结":s.window()>0?(s.path()==7?"反击":"松手追击"):
            s.recovery()>0?"回气 "+((s.recovery()+19)/20):s.path()>=7?"就绪":"锻造台";
        g.m_280488_(mc.f_91062_,label,x,y,accent);
        g.m_280488_(mc.f_91062_,action,x+44,y,0xfff6ebd4);
        g.m_280488_(mc.f_91062_,s.step()>0?"闪 "+String.format(java.util.Locale.ROOT,"%.1f",s.step()/20.0):s.chain()>0?s.chain()+" 连击":"闪身",x+96,y,0xffffdb99);
        for(int i=0;i<3;i++){
            int a=x+14*i;
            g.m_280509_(a,y+12,a+12,y+15,i<s.meter()?accent:0xff56595c);
        }
        g.m_280509_(x+44,y+12,x+90,y+15,0xff56595c);
        int width=s.window()>0?Math.min(46,s.window()*46/36):Math.max(0,46-s.recovery()*46/65);
        g.m_280509_(x+44,y+12,x+44+width,y+15,s.window()>0?0xffffe69c:accent);
        g.m_280509_(x+96,y+12,x+137,y+15,0xff56595c);
        g.m_280509_(x+96,y+12,x+137-41*s.step()/Tempo.STEP_CD,y+15,0xffc0d8fc);
    }
}
