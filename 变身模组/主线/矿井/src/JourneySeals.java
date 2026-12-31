package fanshen.mine;

import com.mojang.blaze3d.systems.RenderSystem;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.renderer.texture.AbstractTexture;
import net.minecraft.resources.ResourceLocation;

/** 行卷插图不含任务文字。只取本章画幅，分界处留出过滤余量。 */
final class JourneySeals {
    private static final ResourceLocation[] LANDS={
        art("journey_land0"),art("journey_land1"),art("journey_land2")
    };
    private static final ResourceLocation SEALS=art("quest_seals");
    private static final AbstractTexture[] known=new AbstractTexture[4];
    private static final int[] VEIL={0x5506121a,0x61071219,0x48091620,0x3e0e1325,
        0x51180e16,0x560f171e,0x63071720,0x47131a28,0x50150f18,0x37091725,0x42071119,0x6609161f};
    private static ResourceLocation art(String name){
        return new ResourceLocation("fanshen_mine","textures/gui/"+name+".png");
    }
    private static void smooth(ResourceLocation path,int index){
        var tex=Minecraft.m_91087_().m_91097_().m_118506_(path);
        if(known[index]!=tex&&tex!=null){
            tex.m_117960_(true,false);known[index]=tex;
        }
    }
    static void landscape(GuiGraphics g,int plate,int w,int h,boolean quiet){
        var path=LANDS[plate/4];
        smooth(path,plate/4);
        // 按窗口宽高比裁切。横屏保留右上方地标，不拉伸月亮和屋檐。
        int sw=Math.min(760,504*w/h),sh=Math.min(504,760*h/w);
        int u=4+plate%2*768+(760-sw)*2/3;
        int v=4+plate/2%2*512+(504-sh)/3;
        g.m_280411_(path,0,0,w,h,u,v,sw,sh,1536,1024);
        g.m_280509_(0,0,w,h,quiet?0x9d07161d:VEIL[plate]);
    }
    private static void ink(GuiGraphics g,int x,int y,int w,int h,int u,int v,int sw,int sh){
        smooth(SEALS,3);
        RenderSystem.enableBlend();RenderSystem.defaultBlendFunc();
        g.m_280411_(SEALS,x,y,w,h,(float)u,(float)v,sw,sh,1024,512);
    }
    static void stamp(GuiGraphics g,int kind,int x,int y,int diameter){
        ink(g,x-diameter/2,y-diameter/2,diameter,diameter,kind*128,0,128,128);
    }
    static void ring(GuiGraphics g,int kind,int cx,int cy,int radius){
        ink(g,cx-radius,cy-radius,2*radius,2*radius,192*kind,128,192,192);
    }
    static void card(GuiGraphics g,int x,int y,int w,int h,boolean major){
        ink(g,x,y,w,h,major?512:0,320,512,112);
    }
    private JourneySeals(){}
}
