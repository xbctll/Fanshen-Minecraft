package fanshen.mine;

import java.util.UUID;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RegisterKeyMappingsEvent;
import net.minecraftforge.client.event.RenderLevelStageEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import org.joml.Matrix4f;

@Mod.EventBusSubscriber(modid="fanshen_mine",value=Dist.CLIENT)
public final class ShadowMirage {
    private ShadowMirage(){}
    private static KeyMapping cast;

    @Mod.EventBusSubscriber(modid="fanshen_mine",value=Dist.CLIENT,bus=Mod.EventBusSubscriber.Bus.MOD)
    public static final class MirageKeys {
        @SubscribeEvent public static void registerShadowMirage(RegisterKeyMappingsEvent e){
            e.register(cast=new KeyMapping("凡躯登神 · 万影归刃",269,"key.categories.gameplay"));
        }
    }

    @SubscribeEvent public static void input(TickEvent.ClientTickEvent event){
        if(event.phase!=TickEvent.Phase.END||cast==null)return;
        boolean pressed=false;
        while(cast.m_90859_())pressed=true;
        if(!pressed)return;
        Minecraft mc=Minecraft.m_91087_();
        var p=mc.f_91074_;
        if(p==null||mc.m_91092_()==null||mc.f_91080_!=null||p.m_5833_()||!p.m_6084_())return;
        ShadowArt.request(p.m_20148_());
    }

    @SubscribeEvent public static void shadows(RenderLevelStageEvent event){
        if(event.getStage()!=RenderLevelStageEvent.Stage.AFTER_PARTICLES)return;
        Minecraft mc=Minecraft.m_91087_();
        var p=mc.f_91074_;var level=mc.f_91073_;
        if(p==null||level==null||mc.m_91092_()==null||!p.m_6084_()||p.m_5833_())return;
        UUID caster=p.m_20148_();
        ShadowArt.Scene scene=ShadowArt.scene(caster);
        if(scene==null)return;
        float partial=event.getPartialTick();
        double t=level.m_46467_()-scene.start()+partial;
        if(t<0||t>=45||!(level.m_6815_(scene.targetId()) instanceof LivingEntity target))return;
        Vec3 pos=target.m_20318_(partial),camera=event.getCamera().m_90583_();
        V eye=new V(camera.f_82479_-pos.f_82479_,camera.f_82480_-pos.f_82480_,camera.f_82481_-pos.f_82481_);
        if(eye.len2()>64*64)return;
        V origin=new V(scene.x()-pos.f_82479_ ,scene.y()-pos.f_82480_,scene.z()-pos.f_82481_);
        var pose=event.getPoseStack();
        var batch=mc.m_91269_().m_110104_();
        RenderType type=RenderType.m_269166_();
        pose.m_85836_();
        try{
            pose.m_85837_(-eye.x,-eye.y,-eye.z);
            var draw=new Geometry(batch.m_6299_(type),pose.m_85850_().m_252922_(),eye);
            draw.render(t,origin,Math.max(.65,Math.min(2.75,target.m_20205_())),
                Math.max(.45,Math.min(2.6,target.m_20206_()*.56)));
        }finally{
            pose.m_85849_();
            batch.m_109912_(type);
        }
    }

    // 以目标脚下为局部原点。所有顶点按游戏刻求值，低帧率不会延后合击。
    private record V(double x,double y,double z){
        V add(V b){return new V(x+b.x,y+b.y,z+b.z);}
        V sub(V b){return new V(x-b.x,y-b.y,z-b.z);}
        V mul(double s){return new V(x*s,y*s,z*s);}
        V up(double a){return new V(x,y+a,z);}
        double len2(){return x*x+y*y+z*z;}
        V cross(V v){return new V(y*v.z-z*v.y,z*v.x-x*v.z,x*v.y-y*v.x);}
        V unit(){double q=len2();return q<1e-10?new V(1,0,0):mul(1/Math.sqrt(q));}
    }
    private static final V Y=new V(0,1,0);
    private static final int INK=0x160e27, VIOLET=0x8036d1, EDGE=0xc290ff, WHITE=0xf6eaff;
    private static double ramp(double t){
        double x=Math.max(0,Math.min(1,t));
        return x*x*(3-2*x);
    }

    private record Geometry(VertexConsumer out,Matrix4f matrix,V eye){
        void vertex(V p,int rgb,int alpha){
            out.m_252986_(matrix,(float)p.x,(float)p.y,(float)p.z)
               .m_6122_(rgb>>16,(rgb>>8)&255,rgb&255,alpha).m_5752_();
        }
        void quad(V a,V b,V c,V d,int rgb,double opacity){
            int alpha=(int)Math.min(255,opacity*255);
            if(alpha<3)return;
            vertex(a,rgb,alpha);vertex(b,rgb,alpha);vertex(c,rgb,alpha);vertex(d,rgb,alpha);
        }
        // 带状光迹始终朝向观察者，仅在影响范围内绘制；不修改相机或全局深度状态。
        void ribbon(V a,V b,double wa,double wb,int rgb,double alpha){
            V w=b.sub(a).cross(eye.sub(a)).unit();
            V u=w.mul(wa),v=w.mul(wb);
            quad(a.add(u),a.sub(u),b.sub(v),b.add(v),rgb,alpha);
        }
        void limb(V a,V b,V right,double halfWidth,double depth,double alpha){
            V axis=b.sub(a).unit(),normal=axis.cross(right).unit();
            V w=normal.cross(axis).mul(halfWidth),d=normal.mul(depth);
            V k=w.add(d),j=w.sub(d);
            V a0=a.add(k),a1=a.add(j),a2=a.sub(k),a3=a.sub(j);
            V b0=b.add(k),b1=b.add(j),b2=b.sub(k),b3=b.sub(j);
            quad(a0,a1,b1,b0,0x371b59,alpha);
            quad(a1,a2,b2,b1,INK,alpha);
            quad(a2,a3,b3,b2,0x291545,alpha);
            quad(a3,a0,b0,b3,INK,alpha);
            quad(a0,a1,a2,a3,0x462369,alpha);
            quad(b0,b1,b2,b3,0x201035,alpha);
        }
        void swordsman(V feet,V forward,V right,double t,double strike,double alpha){
            // 下沉弓步、前倾、伸肘、反手收剑，肩和两腿均随出刀错位。
            V hip=feet.up(.78-.16*strike);
            V shoulder=hip.up(.50-.06*strike).add(forward.mul(.14+.13*strike));
            V skull=shoulder.up(.05).add(forward.mul(.055));
            V rear=feet.sub(forward.mul(.24+.36*strike)).sub(right.mul(.14));
            V lead=feet.add(forward.mul(.26+.23*strike)).add(right.mul(.13));
            V knee=lead.up(.37).add(forward.mul(.07));
            limb(rear,hip.sub(right.mul(.10)),right,.10,.102,alpha);
            limb(lead,knee,right,.10,.10,alpha);
            limb(knee,hip.add(right.mul(.10)),right,.11,.12,alpha);
            limb(hip,shoulder,right,.235,.13,alpha);
            limb(skull,skull.up(.43),right,.209,.208,alpha);
            V brow=skull.up(.224).add(forward.mul(.219));
            ribbon(brow.sub(right.mul(.14)),brow.add(right.mul(.14)),.022,.03,EDGE,alpha);
            V guard=shoulder.add(right.mul(.26));
            V elbow=guard.up(-.24).add(forward.mul(.16+.15*strike));
            V fist=elbow.up(.21*strike-.03).add(forward.mul(.32)).sub(right.mul(.18*strike));
            limb(guard,elbow,right,.094,.1,alpha);
            limb(elbow,fist,right,.092,.09,alpha);
            limb(shoulder.sub(right.mul(.27)),hip.sub(forward.mul(.24)).sub(right.mul(.3)),right,.095,.095,alpha);
            V tip=fist.add(forward.mul(.44+.55*strike)).up(.95-1.18*strike).sub(right.mul(.14));
            ribbon(fist,tip,.092,.006,VIOLET,alpha);
            ribbon(fist,tip,.032,0,WHITE,alpha);
            V tail=shoulder.sub(forward.mul(.94+.55*strike)).up(.11*Math.sin(t*.56));
            ribbon(shoulder,tail,.115,0,VIOLET,alpha*.85);
            ribbon(hip,tail.up(-.55),.178,0,INK,alpha*.74);
        }
        void render(double t,V origin,double size,double h){
            V focus=new V(0,h,0);
            double viewAngle=Math.atan2(eye.z,eye.x);
            V tangent=new V(-Math.sin(viewAngle),0,Math.cos(viewAngle));
            if(t<10 && origin.len2()<24*24){
                double fade=1-ramp(t/10);
                ribbon(origin.up(.9),focus,.17,.05,VIOLET,fade*.48);
                ribbon(origin.up(.9),focus,.032,0,EDGE,fade*.8);
            }
            if(t<40)for(int i=0;i<4;i++){
                double t0=t-i*.75;
                if(t0<=0)continue;
                double hit=ramp((t-11-4.5*i)/5);
                double peak=Math.sin(Math.PI*hit);
                double form=ramp(t0/8),collapse=ramp((t-32)/8);
                double angle=i*Math.PI/2+Math.PI/4+.50*form+.32*hit+.64*collapse;
                V radial=new V(Math.cos(angle),0,Math.sin(angle));
                V right=new V(-radial.z,0,radial.x);
                double radius=(size*.5+1.1+1.9*form-1.52*hit)*(1-collapse);
                V feet=radial.mul(radius).up(Math.max(0,h-.9)+.20*peak+.4*collapse);
                double alpha=ramp(t0/3.5)*(1-ramp((t-35)/5))*ramp((eye.sub(feet.up(1)).len2()-.4)/3.0);
                if(alpha<.04)continue;
                swordsman(feet,radial.mul(-1),right,t0,Math.max(peak,collapse),alpha*.80);
                ribbon(feet.up(.21),feet.add(radial.mul(.6+form)).up(.26),.08,.001,VIOLET,alpha*.63);
                if(peak>.01||collapse>.01){
                    V base=feet.up(1.04), end=focus.sub(radial.mul(.55)).add(right.mul(.5)).up(-.19);
                    double flash=alpha*Math.max(peak,collapse);
                    ribbon(base,end,.145,.01,VIOLET,flash);
                    ribbon(base,end,.05,0,WHITE,flash);
                }
            }
            if(t>=12&&t<40){
                double r=(.55+size*.38)*(1-.72*ramp((t-33)/7));
                for(int i=0;i<4;i++){
                    double a=t*.12+i*Math.PI/2;
                    V spoke=tangent.mul(Math.cos(a)).up(Math.sin(a));
                    ribbon(focus.add(spoke.mul(r)),focus.add(spoke.mul(r+.28)),.044,0,EDGE,.90);
                }
            }
            if(t>=39&&t<45){
                double wave=ramp((t-39)/2.2),alpha=1-ramp((t-41)/4);
                double length=(.26+wave*1.44)*Math.min(1.5,.9+size*.26);
                for(int i=-1;i<=1;i+=2){
                    V axis=tangent.mul(.87).up(.57*i);
                    for(int j=-1;j<=1;j+=2){
                        V tip=focus.add(axis.mul(j*length));
                        ribbon(focus,tip,.27*alpha,0,VIOLET,.72*alpha);
                        ribbon(focus,tip,.10*alpha,0,EDGE,.89*alpha);
                        ribbon(focus,tip,.038*alpha,0,WHITE,alpha);
                    }
                }
                for(int i=0;i<12;i++){
                    double a=i*Math.PI/6+.14;
                    V step=tangent.mul(Math.cos(a)).up(Math.sin(a));
                    V base=focus.add(step.mul(.7+(t-39)*.26));
                    ribbon(base,base.add(step.mul(.28+(i%3)*.126)),.036,0,EDGE,alpha);
                }
            }
        }
    }
}
