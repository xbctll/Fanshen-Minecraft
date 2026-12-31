package fanshen.mine;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.culling.Frustum;
import net.minecraft.client.renderer.entity.*;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.EntityRenderersEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import org.joml.Matrix3f;
import org.joml.Matrix4f;
import static fanshen.mine.DragonGeometry.V;

/** 龙皇独立渲染器。鳞片、星光、须角共用一张图集与一个实体渲染批次。 */
@Mod.EventBusSubscriber(modid="fanshen_mine",bus=Mod.EventBusSubscriber.Bus.MOD,value=Dist.CLIENT)
public final class VoidDragonRenderer extends EntityRenderer<EndWyrm> {
    private static final ResourceLocation SKIN=new ResourceLocation("fanshen_mine","textures/entity/imperial_wyrm.png");

    private int dragonId=Integer.MIN_VALUE;
    private double previousTick,exposure,charge;
    private int action,sampleTick=-1;
    private double sample,step;

    public VoidDragonRenderer(EntityRendererProvider.Context context){
        super(context);
        f_114477_=0;
    }
    @SubscribeEvent public static void registerDragonEmperor(EntityRenderersEvent.RegisterRenderers event){
        event.registerEntityRenderer(EndWyrm.type(),VoidDragonRenderer::new);
    }
    @Override public ResourceLocation m_5478_(EndWyrm entity){return SKIN;}

    // 只用头部碰撞箱会在转身时错误裁掉整条龙。以覆盖龙身轨迹的大包围盒裁剪。
    @Override public boolean m_5523_(EndWyrm dragon,Frustum frustum,double x,double y,double z){
        return frustum.m_113029_(dragon.m_20191_().m_82400_(58));
    }
    @Override public void m_7392_(EndWyrm dragon,float yaw,float partial,PoseStack pose,MultiBufferSource buffers,int light){
        var vertices=buffers.m_6299_(RenderType.m_110458_(SKIN));
        var model=pose.m_85850_();
        var sink=new Skin(vertices,model.m_252922_(),model.m_252943_(),light,dragon.f_20916_>0);
        double time=dragon.f_19797_+partial;
        double dt=time-previousTick;
        int id=dragon.m_19879_();
        if(id!=dragonId||dt<0||dt>12){
            dragonId=id;exposure=dragon.exposed()?1:0;charge=dragon.wind();action=dragon.move();
        }else{
            exposure+=((dragon.exposed()?1:0)-exposure)*(1-Math.exp(-dt*.35));
            // 前摇结束后的几帧逐渐合颌，镜头帧率不影响回弹时长。
            if(action==1&&dragon.move()!=1)action=0;
            if(dragon.move()!=0)action=dragon.move();
            charge=Math.max(dragon.wind(),charge*Math.exp(-dt*.35));
            if(charge<.02&&dragon.move()==0)action=0;
        }
        // 连续握星时 wind 会在同一动作内归零，绝不沿用上一颗星的前摇。
        if(dragon.move()==1){
            double raw=dragon.wind();
            if(sampleTick!=dragon.f_19797_){
                step=sampleTick+1==dragon.f_19797_?Math.min(.034,Math.max(0,raw-sample)):0;
                sample=raw;sampleTick=dragon.f_19797_;
            }
            charge=Math.min(raw<.72?.719999:1,raw+step*partial);
        }else {sampleTick=-1;step=0;}
        previousTick=time;
        var aim=new V(dragon.aimX()-dragon.m_20185_(),.5,dragon.aimZ()-dragon.m_20189_());
        // 仅把无世界引用的数学计算移出渲染线程；一帧最多一份待处理网格。
        int stage=dragon.stage(),move=action;
        double amount=charge,low=exposure;
        if(pending!=null&&pending.isDone()){
            Mesh ready=pending.getNow(null);
            pending=null;
            if(ready!=null&&ready.owner==id&&ready.time>=front.time&&ready.time<=time){
                Mesh old=front;front=ready;back=old;
            }
        }
        if(front.owner!=id||time<front.time||time-front.time>3){
            front.build(id,time,stage,move,amount,low,aim);
        }else if(pending==null&&time-front.time>=.19){
            Mesh next=back;
            pending=java.util.concurrent.CompletableFuture.supplyAsync(()->next.build(id,time,stage,move,amount,low,aim));
        }
        front.draw(sink);
    }

    private Mesh front=new Mesh(),back=new Mesh();
    private java.util.concurrent.CompletableFuture<Mesh> pending;
    private static final class Mesh implements DragonGeometry.Sink {
        private float[] data=new float[8192*18];
        private int end,owner=Integer.MIN_VALUE;
        double time;
        Mesh build(int id,double t,int stage,int move,double charge,double low,V aim){
            end=0;time=t;owner=id;
            new DragonGeometry(this,t,stage,move,charge,low,aim).draw();
            return this;
        }
        void add(V v){
            data[end++]=(float)v.x();data[end++]=(float)v.y();data[end++]=(float)v.z();
        }
        @Override public void quad(V a,V b,V c,V d,int tile,float shade,int light){
            if(end+18>data.length)data=java.util.Arrays.copyOf(data,data.length*2);
            add(a);add(b);add(c);add(d);add(c.sub(a).cross(d.sub(b)).unit());
            data[end++]=tile;data[end++]=shade;data[end++]=light;
        }
        void draw(Skin skin){for(int i=0;i<end;i+=18)skin.quad(data,i);}
    }
    private static final class Skin {
        private final VertexConsumer out;
        private final Matrix4f transform;
        private final Matrix3f normals;
        private final int ambient;
        private final boolean hit;
        Skin(VertexConsumer out,Matrix4f transform,Matrix3f normals,int ambient,boolean hit){
            this.out=out;this.transform=transform;this.normals=normals;this.ambient=ambient;this.hit=hit;
        }
        void quad(float[] q,int i){
            float x=q[i+12],y=q[i+13],z=q[i+14];
            int tile=(int)q[i+15],minLight=(int)q[i+17];
            float shade=q[i+16];
            float nx=normals.m00()*x+normals.m10()*y+normals.m20()*z;
            float ny=normals.m01()*x+normals.m11()*y+normals.m21()*z;
            float nz=normals.m02()*x+normals.m12()*y+normals.m22()*z;
            float u=((tile&3)*64+2.5f)/256f,v=((tile>>2)*64+2.5f)/256f,span=59f/256f;
            int lum=minLight<<4;
            int light=Math.max(ambient&0xffff,lum)|(Math.max(ambient>>>16,lum)<<16);
            float m=Math.min(1,shade);
            vertex(q,i,u,v,nx,ny,nz,light,m);
            vertex(q,i+3,u,v+span,nx,ny,nz,light,m);
            vertex(q,i+6,u+span,v+span,nx,ny,nz,light,m);
            vertex(q,i+9,u+span,v,nx,ny,nz,light,m);
        }
        private void vertex(float[] q,int i,float u,float v,float nx,float ny,float nz,int light,float mul){
            float x=q[i],y=q[i+1],z=q[i+2];
            float px=transform.m00()*x+transform.m10()*y+transform.m20()*z+transform.m30();
            float py=transform.m01()*x+transform.m11()*y+transform.m21()*z+transform.m31();
            float pz=transform.m02()*x+transform.m12()*y+transform.m22()*z+transform.m32();
            out.m_5954_(px,py,pz,mul,hit?mul*.57f:mul,hit?mul*.53f:mul,1,u,v,
                OverlayTexture.f_118083_,light,nx,ny,nz);
        }
    }
}
