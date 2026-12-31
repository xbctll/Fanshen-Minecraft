package fanshen.mine;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.EntityModel;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.item.SwordItem;
import net.minecraftforge.client.event.RenderNameTagEvent;
import net.minecraftforge.eventbus.api.Event;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.EntityRenderersEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import org.joml.Matrix3f;
import org.joml.Matrix4f;
import org.joml.Quaternionf;

/** 以原生实体的当前姿势为基准，额冠随视线，肩铠随攻击，胸前与背后的佩饰独立摆动。 */
@Mod.EventBusSubscriber(modid="fanshen_mine",bus=Mod.EventBusSubscriber.Bus.MOD,value=Dist.CLIENT)
public final class Regalia {
    private static final ResourceLocation METAL=new ResourceLocation("fanshen_mine","textures/entity/regalia.png");
    @SubscribeEvent public static void regalia(EntityRenderersEvent.AddLayers e){
        bind(e,EntityType.f_20562_,0);
        bind(e,EntityType.f_20458_,1);
        bind(e,EntityType.f_20481_,2);
        bind(e,EntityType.f_20497_,3);
        bind(e,EntityType.f_20566_,4);
    }
    private static <T extends LivingEntity> void bind(EntityRenderersEvent.AddLayers e,EntityType<T> kind,int realm){
        LivingEntityRenderer<T,EntityModel<T>> owner=e.getRenderer(kind);
        if(owner!=null&&owner.m_7200_() instanceof HumanoidModel<?>)owner.m_115326_(new Robe<>(owner,realm));
    }
    @Mod.EventBusSubscriber(modid="fanshen_mine",value=Dist.CLIENT)
    public static final class Flags {
        @SubscribeEvent public static void hideName(RenderNameTagEvent e){
            // 独立首领血条已经给出姓名和生命。双层浮字会压住额冠。
            if(!Realms.regalia.isEmpty()&&Realms.regalia.containsKey(e.getEntity().m_20148_()))e.setResult(Event.Result.DENY);
        }
        private Flags(){}
    }
    private static final class Robe<T extends LivingEntity> extends RenderLayer<T,EntityModel<T>>{
        private final int d;
        private final RegaliaMesh.Set set;
        Robe(LivingEntityRenderer<T,EntityModel<T>> owner,int realm){
            super(owner);d=realm;set=RegaliaMesh.make(realm);
        }
        @Override public void m_6494_(PoseStack stack,MultiBufferSource source,int light,T mob,float stride,
                float step,float partial,float age,float yaw,float pitch){
            Integer active=Realms.regalia.get(mob.m_20148_());
            if(active==null||active!=d||!mob.m_6084_()||mob.m_20147_()||!(m_117386_() instanceof HumanoidModel<?> actor))return;
            // 一张不透明实体材质进同一批次。保留真实深度、面法线、光照与光影包的遮挡。
            var client=Minecraft.m_91087_().f_91074_;
            var cue=client==null?null:Realms.cues.get(client.m_20148_());
            boolean combat=cue!=null&&cue.realm()==d&&cue.site()==5;
            float charge=combat&&cue.hazard()>=0?Math.max(0,Math.min(1,(32-cue.ticks())/32f)):0;
            var sink=new Surface(source.m_6299_(RenderType.m_110458_(METAL)),d,light,mob.f_20916_>0,charge);
            double a=age*.096,rock=Math.cos(a)*.08+Math.sin(stride)*step*.14;
            wear(stack,actor.f_102808_,set.face(),sink);
            wear(stack,actor.f_102810_,set.coat(),sink);
            wear(stack,actor.f_102811_,set.right(),sink);
            wear(stack,actor.f_102812_,set.left(),sink);
            wear(stack,actor.f_102813_,set.rightBoot(),sink);
            wear(stack,actor.f_102814_,set.leftBoot(),sink);
            if(set.edge().length!=0&&mob.m_21205_().m_41720_() instanceof SwordItem){
                var hand=mob.m_5737_();
                stack.m_85836_();
                try{
                    // 交给当前模型换算持械手。骷髅和僵尸的握点并不相同。
                    actor.m_6002_(hand,stack);
                    stack.m_85837_(hand==HumanoidArm.RIGHT?-1./16:1./16,9.5/16,-6./16);
                    stack.m_252781_(new Quaternionf().rotationX((float)Math.toRadians(10)));
                    sink.draw(stack,set.edge());
                }finally{stack.m_85849_();}
            }
            move(stack,actor.f_102810_,set.guard(),sink,0,1.52,-4.36,-.07+rock*.38,0,rock*1.51);
            move(stack,actor.f_102810_,set.robe(),sink,0,1.21,3.29,.07+step*.33+Math.cos(a)*.035,rock*.65,0);
            move(stack,actor.f_102810_,set.wheel(),sink,0,-3.8+Math.sin(a)*.45,6.26,0,0,
                Math.sin(age*.025)*.125+charge*charge*.76);
            move(stack,actor.f_102810_,set.charms(),sink,0,-2.64+Math.sin(a)*.57,5.91,.08,rock*.44,rock*.43);
        }
        void wear(PoseStack stack,ModelPart part,float[] data,Surface sink){
            stack.m_85836_();
            try{part.m_104299_(stack);sink.draw(stack,data);}
            finally{stack.m_85849_();}
        }
        void move(PoseStack stack,ModelPart part,float[] data,Surface sink,double x,double y,double z,double rx,double ry,double rz){
            stack.m_85836_();
            try{
                part.m_104299_(stack);
                stack.m_85837_(x/16,y/16,z/16);
                stack.m_252781_(new Quaternionf().rotationXYZ((float)rx,(float)ry,(float)rz));
                sink.draw(stack,data);
            }finally{stack.m_85849_();}
        }
    }
    private static final class Surface {
        final VertexConsumer out;
        final int realm,packed;
        final boolean hurt;
        final float charge;
        Surface(VertexConsumer out,int realm,int packed,boolean hurt,float charge){
            this.out=out;this.realm=realm;this.packed=packed;this.hurt=hurt;this.charge=charge;
        }
        void draw(PoseStack pose,float[] q){
            var top=pose.m_85850_();
            Matrix4f tx=top.m_252922_();
            Matrix3f nm=top.m_252943_();
            for(int i=0;i<q.length;i+=RegaliaMesh.STRIDE){
                float a=q[i+12],b=q[i+13],c=q[i+14];
                float nx=nm.m00()*a+nm.m10()*b+nm.m20()*c;
                float ny=nm.m01()*a+nm.m11()*b+nm.m21()*c;
                float nz=nm.m02()*a+nm.m12()*b+nm.m22()*c;
                int tile=(int)q[i+15];
                int min=(int)q[i+17];
                if(tile==RegaliaMesh.GEM||tile==RegaliaMesh.RIM)min=Math.min(15,min+(int)(charge*9));
                int lum=min<<4;
                int light=Math.max(lum,packed&0xffff)|(Math.max(lum,packed>>>16)<<16);
                float u=(tile*32+1.5f)/512,v=(realm*32+1.5f)/160;
                float m=q[i+16];
                boolean activated=tile==RegaliaMesh.GEM&&charge>.78;
                if(activated)u=(RegaliaMesh.LIT*32+1.5f)/512;
                vertex(tx,q,i,  u,v,nx,ny,nz,m,light);
                vertex(tx,q,i+3,u,v+29f/160,nx,ny,nz,m,light);
                vertex(tx,q,i+6,u+29f/512,v+29f/160,nx,ny,nz,m,light);
                vertex(tx,q,i+9,u+29f/512,v,nx,ny,nz,m,light);
            }
        }
        void vertex(Matrix4f t,float[] q,int i,float u,float v,float nx,float ny,float nz,float m,int light){
            float x=q[i],y=q[i+1],z=q[i+2];
            float px=t.m00()*x+t.m10()*y+t.m20()*z+t.m30();
            float py=t.m01()*x+t.m11()*y+t.m21()*z+t.m31();
            float pz=t.m02()*x+t.m12()*y+t.m22()*z+t.m32();
            out.m_5954_(px,py,pz,m,hurt?m*.56f:m,hurt?m*.46f:m,1,u,v,OverlayTexture.f_118083_,light,nx,ny,nz);
        }
    }
    private Regalia(){}
}
