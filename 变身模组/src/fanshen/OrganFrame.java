package fanshen;

import com.mojang.blaze3d.platform.GlStateManager;
import com.mojang.blaze3d.systems.RenderSystem;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.renderer.texture.AbstractTexture;
import net.minecraft.client.renderer.texture.MissingTextureAtlasSprite;
import net.minecraft.resources.ResourceLocation;
import net.minecraftforge.fml.ModList;

/** 异种移植的装帧层。所有坐标均为屏幕绝对坐标，文字和交互由上层绘制。 */
final class OrganFrame {
    private static final ResourceLocation FOLIO=new ResourceLocation("fanshen_mine","textures/gui/journey_folio.png");
    private static final int[] STYLE={1,0,2,3};
    private static final int[] BASE={0xff173338,0xff803422,0xff15504a,0xff1c2a2d};
    private static final int[] TRIM={0xffa08459,0xffefb462,0xff88d9bd,0xff586461};
    private static AbstractTexture linear;

    private OrganFrame(){}

    // 先查已加载对象。独立核心、资源缺失和解码失败均不去采样共享缺图。
    private static boolean ready(){
        if(!ModList.get().isLoaded("fanshen_mine"))return false;
        var mc=Minecraft.m_91087_();
        var textures=mc.m_91097_();
        var atlas=textures.m_174786_(FOLIO,null);
        if(atlas==null){
            if(mc.m_91098_().m_213713_(FOLIO).isEmpty())return false;
            atlas=textures.m_118506_(FOLIO);
        }
        if(atlas==null||atlas==MissingTextureAtlasSprite.m_118080_())return false;
        if(linear!=atlas){atlas.m_117960_(true,false);linear=atlas;}
        return true;
    }

    // 一帧只查询一次混合状态，所有材质共用。原本未开启混合时按原版界面默认值收尾。
    static final class Paint implements AutoCloseable {
        final boolean blend=GlStateManager._getInteger(0x0be2)!=0;
        final int src,dst,srcA,dstA;
        final float r,g,b,a;
        Paint(){
            float[] c=RenderSystem.getShaderColor();
            r=c[0];g=c[1];b=c[2];a=c[3];
            src=blend?GlStateManager._getInteger(0x80c9):0;
            dst=blend?GlStateManager._getInteger(0x80c8):0;
            srcA=blend?GlStateManager._getInteger(0x80cb):0;
            dstA=blend?GlStateManager._getInteger(0x80ca):0;
            RenderSystem.setShaderColor(1,1,1,1);
        }
        static void texture(){
            RenderSystem.enableBlend();
            RenderSystem.defaultBlendFunc();
        }
        public void close(){
            RenderSystem.setShaderColor(r,g,b,a);
            if(blend){
                RenderSystem.enableBlend();
                RenderSystem.blendFuncSeparate(src,dst,srcA,dstA);
            }else RenderSystem.disableBlend();
        }
    }

    private static void tex(GuiGraphics g,int x,int y,int w,int h,int u,int v,int du,int dv){
        if(w>0&&h>0)g.m_280411_(FOLIO,x,y,w,h,(float)u,(float)v,du,dv,2048,2048);
    }
    private static void strip(GuiGraphics g,int x,int y,int w,int h,int u,int v,int du,int dv,int cut,int edge){
        tex(g,x,y,edge,h,u,v,cut,dv);
        tex(g,x+edge,y,w-2*edge,h,u+cut,v,du-2*cut,dv);
        tex(g,x+w-edge,y,edge,h,u+du-cut,v,cut,dv);
    }
    private static void nine(GuiGraphics g,int x,int y,int w,int h,int u,int du,int cut,int edge,int foot,int bottom){
        strip(g,x,y,w,edge,u,1512,du,cut,cut,edge);
        strip(g,x,y+edge,w,h-edge-bottom,u,1512+cut,du,536-cut-foot,cut,edge);
        strip(g,x,y+h-bottom,w,bottom,u,2048-foot,du,foot,cut,edge);
    }
    private static void rim(GuiGraphics g,int x,int y,int w,int h,int color){
        g.m_280509_(x,y,x+w,y+1,color);
        g.m_280509_(x,y+h-1,x+w,y+h,color);
        g.m_280509_(x,y+1,x+1,y+h-1,color);
        g.m_280509_(x+w-1,y+1,x+w,y+h-1,color);
    }
    private static void corners(GuiGraphics g,int x,int y,int w,int h,int n,int color){
        for(int i=0;i<4;i++){
            int l=(i&1)==0?x:x+w-n,t=i<2?y:y+h-n;
            int a=(i&1)==0?l:l+n-1,b=i<2?t:t+n-1;
            g.m_280509_(l,b,l+n,b+1,color);
            g.m_280509_(a,t,a+1,t+n,color);
        }
    }

    static void board(GuiGraphics g,int x,int y,int w,int h){
        if(w<2||h<2)return;
        if(w>=12&&h>=12&&ready()){
            Paint.texture();
            nine(g,x,y,w,h,840,1208,32,6,32,6);
        }else g.m_280024_(x,y,x+w,y+h,0xff203a3d,0xff0d1e24);
        rim(g,x,y,w,h,0xff09191e);
        if(w>=16&&h>=16){
            rim(g,x+2,y+2,w-4,h-4,0xff987949);
            corners(g,x+2,y+2,w-4,h-4,10,0xffe6c285);
            corners(g,x+4,y+4,w-8,h-8,4,0xffb38c51);
        }
    }

    static void paper(GuiGraphics g,int x,int y,int w,int h){
        if(w<2||h<2)return;
        if(w>=32&&h>=48&&ready()){
            // 下沿从云山上方完整截取，外角回纹收在 8 像素内。
            int bottom=Math.min(h-12,(w*192+420)/840);
            Paint.texture();
            nine(g,x,y,w,h,0,840,104,12,192,bottom);
            // 薄罩淡化山水，保留两侧装订线与最下方原色，低处也能排深墨字。
            g.m_280024_(x+6,y+h-bottom,x+w-6,y+h-7,0x00e2c698,0xbbe2c698);
        }else{
            g.m_280024_(x,y,x+w,y+h,0xfff2dab0,0xffd9b988);
            rim(g,x,y,w,h,0xff714927);
            if(w>=16&&h>=16){
                rim(g,x+3,y+3,w-6,h-6,0xffab814b);
                corners(g,x+3,y+3,w-6,h-6,5,0xff734320);
            }
        }
    }

    static void button(GuiGraphics g,int x,int y,int w,int h,int state){
        if(w<2||h<2)return;
        int k=state>=0&&state<4?state:0;
        if(w>=16&&h>=10&&ready()){
            // 极窄翻页键改用同色墨签，避开描金端头的星纹。
            boolean small=w<2*h;
            int cut=small?24:40,dv=small?72:96;
            int end=Math.min((w-8)/2,(cut*h+dv/2)/dv);
            Paint.texture();
            strip(g,x,y,w,h,STYLE[k]*384,small?1120:1024,384,dv,cut,end);
        }else{
            g.m_280509_(x,y,x+w,y+h,BASE[k]);
            rim(g,x,y,w,h,TRIM[k]);
        }
    }

    // 切角朱印，内圈留给标题字，金箔只落在边沿。
    private static void stamp(GuiGraphics g,int x,int y,int s,int color){
        int c=Math.max(1,s/8);
        g.m_280509_(x+c,y,x+s-c,y+s,color);
        g.m_280509_(x,y+c,x+c,y+s-c,color);
        g.m_280509_(x+s-c,y+c,x+s,y+s-c,color);
    }
    static void seal(GuiGraphics g,int x,int y,int size){
        if(size<=0)return;
        if(size<7){g.m_280509_(x,y,x+size,y+size,0xffab3223);return;}
        stamp(g,x,y,size,0xff702316);
        stamp(g,x+1,y+1,size-2,0xffffce79);
        stamp(g,x+2,y+2,size-4,0xffae3021);
        if(size>=17){
            corners(g,x+3,y+3,size-6,size-6,size/5,0xffe99052);
            g.m_280509_(x+size/3,y+1,x+size/2,y+2,0xffffebae);
        }
    }
}
