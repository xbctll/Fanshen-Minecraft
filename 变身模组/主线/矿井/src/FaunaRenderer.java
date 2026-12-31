package fanshen.mine;

import com.mojang.blaze3d.vertex.*;
import net.minecraft.client.renderer.*;
import net.minecraft.client.renderer.entity.*;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.EntityRenderersEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import org.joml.*;
import static fanshen.mine.DragonGeometry.V;

/** 五种轮廓使用同一种浅色材质。翅纹和发光器官按部位着色，不创建额外贴图。 */
@Mod.EventBusSubscriber(modid="fanshen_mine",bus=Mod.EventBusSubscriber.Bus.MOD,value=Dist.CLIENT)
public final class FaunaRenderer extends EntityRenderer<RealmFauna> {
    private static final ResourceLocation SKIN=new ResourceLocation("minecraft","textures/block/white_concrete.png");
    public FaunaRenderer(EntityRendererProvider.Context c){super(c);f_114477_=.36f;}
    @SubscribeEvent public static void register(EntityRenderersEvent.RegisterRenderers e){
        for(int d=0;d<FaunaRules.KINDS.length;d++)e.registerEntityRenderer(RealmFauna.type(d),FaunaRenderer::new);
    }
    @Override public ResourceLocation m_5478_(RealmFauna a){return SKIN;}
    @Override public void m_7392_(RealmFauna a,float yaw,float part,PoseStack stack,MultiBufferSource buffers,int light){
        stack.m_85836_();
        try{
            stack.m_252781_(new Quaternionf().rotateY((float)java.lang.Math.toRadians(-yaw)));
            if(a.young())stack.m_85841_(.67f,.67f,.67f);
            var sink=new Palette(buffers.m_6299_(RenderType.m_110458_(SKIN)),stack.m_85850_(),light,a.f_20916_>0);
            int bits=a.state();
            new FaunaShape(sink,a.kind,a.f_19797_+part,java.lang.Math.min(1,a.f_267362_.m_267731_()*2),
                (bits&RealmFauna.SIGNAL)!=0,(bits&RealmFauna.ATTACK)!=0,a.young());
        }finally{stack.m_85849_();}
        super.m_7392_(a,yaw,part,stack,buffers,light);
    }
    private static final class Palette implements FaunaShape.Surface {
        final VertexConsumer out;
        final Matrix4f pos;
        final Matrix3f normal;
        final int ambient;
        final boolean hit;
        Palette(VertexConsumer out,PoseStack.Pose pose,int ambient,boolean hit){
            this.out=out;this.ambient=ambient;this.hit=hit;pos=pose.m_252922_();normal=pose.m_252943_();
        }
        public void face(V a,V b,V c,V d,int color,boolean glow){
            V n=c.sub(a).cross(d.sub(b)).unit();
            int light=glow?0xf000f0:ambient;
            vertex(a,n,.05f,.05f,color,light);vertex(b,n,.95f,.05f,color,light);
            vertex(c,n,.95f,.95f,color,light);vertex(d,n,.05f,.95f,color,light);
        }
        void vertex(V v,V n,float u,float w,int color,int light){
            float x=(float)v.x(),y=(float)v.y(),z=(float)v.z();
            float i=(float)n.x(),j=(float)n.y(),k=(float)n.z();
            float tint=hit?.48f:1;
            out.m_5954_(pos.m00()*x+pos.m10()*y+pos.m20()*z+pos.m30(),
                pos.m01()*x+pos.m11()*y+pos.m21()*z+pos.m31(),pos.m02()*x+pos.m12()*y+pos.m22()*z+pos.m32(),
                (color>>16)/255f,((color>>8)&255)*tint/255f,(color&255)*tint/255f,1,u,w,OverlayTexture.f_118083_,light,
                normal.m00()*i+normal.m10()*j+normal.m20()*k,normal.m01()*i+normal.m11()*j+normal.m21()*k,normal.m02()*i+normal.m12()*j+normal.m22()*k);
        }
    }
}
