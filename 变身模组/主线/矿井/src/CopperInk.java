package fanshen.mine;

import com.mojang.blaze3d.systems.RenderSystem;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.renderer.texture.AbstractTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RenderGuiOverlayEvent;
import net.minecraftforge.client.gui.overlay.VanillaGuiOverlay;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/** 面向南侧铜壁时，最东边的铜块在左。应答时四格一律留空心，不泄露下一拍。 */
final class CopperBand {
    static final int X=8,Y=82,WIDTH=144,HEIGHT=24;
    static final String STORED="物品已留在铜匣",RETRY="腾好背包再右击粗铜块";
    record Position(int x,int y){}

    // 实机小地图含坐标的下沿在三倍时约 78、两倍时约 103。高窗还要给放大的地图留位。
    static Position place(int width,int height,double scale){
        int top=Math.max(scale<3?108:Y,2*height/5-20);
        // 聊天栏最多十行，预留 130 像素和 4 像素间隔。
        if(top+HEIGHT+4<=height-130)return new Position(X,top);
        // 低窗改放在小地图右边、远征追踪框上方。两者纵向有交集时不能只往下挪。
        int track=Math.max(42,Math.min(height/2-34,height-152));
        return new Position(Math.max(108,(width-WIDTH)/2),Math.min(68,track-HEIGHT-4));
    }
    private static final String[] THREE={"0/3","1/3","2/3","3/3"};
    private static final String[] FOUR={"0/4","1/4","2/4","3/4","4/4"};

    static int key(int column){return 3-column;}
    static int center(int column){return X+63+column*12;}
    static boolean diamond(int column){return column==0||column==3;}
    static int metal(int column){return column<2?0xffe09b63:0xff6fc6b3;}
    static String count(int lit,int beat,int total,int progress){
        int n=lit<0?progress:beat;
        var labels=total==4?FOUR:THREE;
        return labels[Math.max(0,Math.min(labels.length-1,n))];
    }
    private CopperBand(){}
}

/** 只读本地单人角色的回声快照，与矿井战斗提示分开绘制。 */
@Mod.EventBusSubscriber(modid="fanshen_mine",value=Dist.CLIENT)
public final class CopperInk {
    private static final ResourceLocation INK=new ResourceLocation("fanshen_mine","textures/gui/realm_ink.png");
    private static AbstractTexture linear;

    @SubscribeEvent public static void draw(RenderGuiOverlayEvent.Post e){
        if(!e.getOverlay().id().equals(VanillaGuiOverlay.HOTBAR.id()))return;
        var mc=Minecraft.m_91087_();
        var p=mc.f_91074_;
        if(p==null||mc.f_91073_==null||mc.m_91092_()==null||mc.f_91080_!=null||
            mc.f_91066_.f_92062_||!p.m_6084_()||p.m_5833_()||!Shaft.inside(mc.f_91073_))return;
        var q=CopperGallery.cue(p.m_20148_());
        if(q==null)return;
        var g=e.getGuiGraphics();
        var pos=CopperBand.place(g.m_280182_(),g.m_280206_(),mc.m_91268_().m_85449_());
        int x=CopperBand.X,y=CopperBand.Y,w=CopperBand.WIDTH,h=CopperBand.HEIGHT;
        var atlas=mc.m_91097_().m_118506_(INK);
        if(linear!=atlas){atlas.m_117960_(true,false);linear=atlas;}
        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
        var pose=g.m_280168_();
        pose.m_85836_();
        try{
            pose.m_252880_(pos.x()-x,pos.y()-y,0);
            g.m_280411_(INK,x,y,w,h,0f,1944f,1024,104,2048,2048);
            if(q.full()){
                // 这是待领取快照，腾出空间后仍然成立，不能据此推断当前背包已满。
                label(mc,g,CopperBand.STORED,x+w/2,y+4,w-40,0xffffdea1);
                label(mc,g,CopperBand.RETRY,x+w/2,y+13,w-40,0xffd2eee8);
                return;
            }
            boolean watch=q.lit()>=0;
            label(mc,g,watch?"看铜壁":"照顺序敲",x+38,y+8,36,watch?0xffffd79a:0xffa6f4db);
            for(int i=0;i<4;i++)lamp(g,i,CopperBand.key(i)==q.lit());
            label(mc,g,CopperBand.count(q.lit(),q.beat(),q.total(),q.progress()),x+116,y+8,20,0xffffedd0);
        }finally{
            pose.m_85849_();
            RenderSystem.disableBlend();
        }
    }

    private static void label(Minecraft mc,GuiGraphics g,String text,int cx,int baseline,int room,int color){
        int width=mc.f_91062_.m_92895_(text);
        if(width<=room){
            g.m_280056_(mc.f_91062_,text,cx-width/2,baseline,color,false);
            return;
        }
        float scale=room/(float)width;
        var pose=g.m_280168_();
        pose.m_85836_();
        try{
            pose.m_252880_(cx-room/2,baseline+4*(1-scale),0);
            pose.m_85841_(scale,scale,1);
            g.m_280056_(mc.f_91062_,text,0,0,color,false);
        }finally{pose.m_85849_();}
    }

    private static void seal(GuiGraphics g,int x,int y,int r,int color,boolean diamond){
        if(!diamond){
            g.m_280509_(x-r,y-r,x+r+1,y+r+1,color);
            return;
        }
        for(int dy=-r;dy<=r;dy++){
            int dx=r-Math.abs(dy);
            g.m_280509_(x-dx,y+dy,x+dx+1,y+dy+1,color);
        }
    }
    private static void lamp(GuiGraphics g,int column,boolean lit){
        int x=CopperBand.center(column),y=CopperBand.Y+12;
        int metal=CopperBand.metal(column);
        boolean diamond=CopperBand.diamond(column);
        int radius=(diamond?4:3)+(lit?1:0);
        seal(g,x,y,radius,lit?0xffffefb8:metal,diamond);
        seal(g,x,y,radius-(diamond?2:1),lit?metal:0xff152026,diamond);
        if(lit){
            g.m_280509_(x-1,y-1,x+2,y+2,0xfffffbdb);
            g.m_280509_(x-2,y+6,x+3,y+7,0xffffdf8d);
        }
    }
    private CopperInk(){}
}
