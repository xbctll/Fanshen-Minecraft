package fanshen.mine;

import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.RenderType;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RenderLevelStageEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import org.joml.Matrix4f;
import java.util.Random;

/** 虚空星幕和两条终途的远景层。军阵与破碎位面共用一个透明批次，不创建成群 AI。 */
@Mod.EventBusSubscriber(modid="fanshen_mine",value=Dist.CLIENT)
public final class Firmament {
    private static final float[][] STARS=new float[380][4];
    static{
        Random rand=new Random(911798);
        for(float[] s:STARS){
            double a=rand.nextDouble()*Math.PI*2;
            s[0]=(float)(55*Math.sin(a));s[1]=rand.nextFloat()*43-4;
            s[2]=(float)(55*Math.cos(a));s[3]=.03f+rand.nextFloat()*.067f;
        }
    }
    @SubscribeEvent public static void sky(RenderLevelStageEvent e){
        if(e.getStage()!=RenderLevelStageEvent.Stage.AFTER_PARTICLES)return;
        var mc=Minecraft.m_91087_();var p=mc.f_91074_;
        if(p==null||!VoidArena.here(p.m_9236_()))return;
        var state=VoidArena.skies.get(p.m_20148_());
        if(state==null)return;
        var view=e.getCamera().m_90583_();var pose=e.getPoseStack();
        var batch=mc.m_91269_().m_110104_();var type=RenderType.m_269166_();
        pose.m_85836_();
        try{
            pose.m_85837_(.5-view.f_82479_,96-view.f_82480_,.5-view.f_82481_);
            var draw=new SkyDraw(batch.m_6299_(type),pose.m_85850_().m_252922_());
            double t=p.m_9236_().m_46467_()-state.start()+e.getPartialTick();
            int i=0;
            for(float[] s:STARS){
                int pulse=(int)(140+92*Math.sin(t*.042+i++*13));
                draw.gem(s[0],s[1],s[2],s[3],s[3]*1.6,0xf2d9aa,pulse);
            }
            for(i=0;i<4;i++){
                double x=i%2==0?-9:9,z=i<2?-9:9;
                boolean taken=(state.mask()&(1<<i))!=0;
                if(!taken)draw.seal(x,1.45+.18*Math.sin(t*.08+i),z,state.flesh(),t);
                else if(!state.flesh())draw.ranks(x*1.98,z*1.98,t,i);
                else{
                    double a=t*.05+i*1.57;
                    draw.gem(x+.55*Math.cos(a),.48,z+.55*Math.sin(a),.095,.29,0xf64863,210);
                }
            }
        }finally{
            pose.m_85849_();batch.m_109912_(type);
        }
    }
    record SkyDraw(VertexConsumer out,Matrix4f matrix){
        void v(double x,double y,double z,int rgb,int a){
            out.m_252986_(matrix,(float)x,(float)y,(float)z).m_6122_(rgb>>16,(rgb>>8)&255,rgb&255,a).m_5752_();
        }
        void gem(double x,double y,double z,double w,double h,int c,int a){
            v(x-w,y,z,c,a);v(x,y+h,z,c,a);v(x+w,y,z,c,a);v(x,y-h,z,c,a);
            v(x,y,z-w,c,a);v(x,y+h,z,c,a);v(x,y,z+w,c,a);v(x,y-h,z,c,a);
        }
        void seal(double x,double y,double z,boolean flesh,double time){
            int c=flesh?0xe9477b:0x6cfff7;
            gem(x,y,z,.28,.55,c,190);
            for(int j=0;j<22;j++){
                double a=j*Math.PI/11+time*.043;
                gem(x+Math.cos(a)*.8,y+Math.sin(a)*.45,z+Math.sin(a)*.64,.044,.063,c,190);
            }
        }
        void ranks(double x,double z,double time,int index){
            int c=index%2==0?0xffda7a:0x75e5ff;
            // 远方兵阵的头盔、袍甲、长枪与逐排点亮的射线。
            for(int i=0;i<24;i++){
                double a=x+(i%8-3.5)*1.38,b=2.4+(i/8)*1.9+.12*Math.cos(time*.05+i);
                double k=z+(i/8)*(z<0?-1:1);
                gem(a,b,k,.41,.94,c,112);gem(a,b+1,k,.27,.32,0xfff7de,205);
                gem(a+.48,b+.68,k,.055,1.45,c,211);
                double f=(time%60-i%8*.55-41)/15;
                if(f>0&&f<1)gem(a*(1-f),b+1+4*Math.sin(f*3.14),k+(14.5-k)*f,.1,.21,c,220);
            }
            for(int j=0;j<56;j++){
                double a=time*.009+j*Math.PI/28;
                gem(x+7*Math.cos(a),5+5*Math.sin(a),z,.10,.24,c,165);
            }
        }
    }
}
