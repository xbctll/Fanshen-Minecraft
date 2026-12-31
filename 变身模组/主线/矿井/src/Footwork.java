package fanshen.mine;

import java.lang.ref.WeakReference;
import java.util.Arrays;
import com.mojang.blaze3d.platform.InputConstants;
import dev.kosmx.playerAnim.api.TransformType;
import dev.kosmx.playerAnim.api.layered.IAnimation;
import dev.kosmx.playerAnim.core.util.Vec3f;
import dev.kosmx.playerAnim.minecraftApi.PlayerAnimationAccess;
import net.minecraft.client.*;
import net.minecraft.client.player.LocalPlayer;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RegisterKeyMappingsEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/** 单人客户端只发送方向。移动与回避窗口由集成服务端确认。 */
@Mod.EventBusSubscriber(modid="fanshen_mine",value=Dist.CLIENT)
public final class Footwork {
    private static KeyMapping dash;
    @Mod.EventBusSubscriber(modid="fanshen_mine",value=Dist.CLIENT,bus=Mod.EventBusSubscriber.Bus.MOD)
    public static final class Bindings {
        @SubscribeEvent public static void registerFootwork(RegisterKeyMappingsEvent event){
            dash=new KeyMapping("凡躯登神 · 闪身",InputConstants.Type.MOUSE,3,"key.categories.gameplay");
            event.register(dash);
        }
    }
    private static final int[] last={-20,-20,-20};
    private static int clock,held;
    private static WeakReference<LocalPlayer> owner=new WeakReference<>(null);
    private static Lean pose;
    private static long stamp=-1;

    private static boolean tap(int i,boolean down){
        int bit=1<<i;
        if(!down){held&=~bit;return false;}
        if((held&bit)!=0)return false;
        held|=bit;
        boolean fire=clock-last[i]>=2&&clock-last[i]<=6;
        last[i]=fire?clock-20:clock;
        return fire;
    }

    @SubscribeEvent public static void tick(TickEvent.ClientTickEvent e){
        if(e.phase!=TickEvent.Phase.END||dash==null)return;
        Minecraft mc=Minecraft.m_91087_();
        LocalPlayer p=mc.f_91074_;
        boolean click=dash.m_90859_();
        if(owner.get()!=p){
            owner=new WeakReference<>(p);pose=null;stamp=-1;Arrays.fill(last,-20);held=0;clock=0;
        }
        clock++;
        if(p==null||mc.m_91092_()==null||mc.f_91080_!=null||!p.m_6084_()||p.m_5833_()){
            Arrays.fill(last,clock-20);held=0;
            return;
        }
        var keys=mc.f_91066_;
        boolean l=keys.f_92086_.m_90857_(),r=keys.f_92088_.m_90857_(),b=keys.f_92087_.m_90857_(),f=keys.f_92085_.m_90857_();
        boolean twice=tap(0,l)|tap(1,r)|tap(2,b);
        if(click||twice){
            int dx=(l?1:0)-(r?1:0),dz=(f?1:0)-(b?1:0);
            // 无方向时后撤。双击前进仍用于原版疾跑。
            if(dx==0&&dz==0)dz=-1;
            BattleFlow.steps.putIfAbsent(p.m_20148_(),Tempo.stepInput(dx,dz));
        }
        var view=BattleFlow.visible.get(p.m_20148_());
        if(view!=null&&view.dodge()>=0&&view.dodge()!=stamp&&view.step()>Tempo.STEP_CD-6){
            stamp=view.dodge();
            if(pose==null){
                pose=new Lean();
                PlayerAnimationAccess.getPlayerAnimLayer(p).addAnimLayer(3250,pose);
            }
            pose.start(view.direction());
        }
    }

    // 额外动作层按速度曲线压低重心、扭转腰部，保留手臂原有的挥击轨迹。
    static final class Lean implements IAnimation {
        int frame=10;
        float side,forward;
        void start(int code){
            side=code/3-1;forward=code%3-1;frame=0;
        }
        public boolean isActive(){return frame<9;}
        public void tick(){if(frame<9)frame++;}
        public void setupAnim(float partial){}
        public Vec3f get3DTransform(String part,TransformType type,float delta,Vec3f base){
            if(!isActive())return base;
            float t=Math.min(1,(frame+delta)/9F);
            float weight=(float)Math.sin(Math.PI*Math.sqrt(t));
            if(type==TransformType.POSITION && part.equals("body"))
                return base.add(new Vec3f(0,-.075f*weight,0));
            if(type!=TransformType.ROTATION)return base;
            float a=0,b=0,c=0;
            switch(part){
                case "body" -> {a=.13F*forward;b=.21F*side;c=-.23F*side;}
                case "torso" -> {a=.19F;b=-.10F*side;}
                case "head" -> {a=-.11F*forward;c=.12F*side;}
                case "rightLeg" -> {a=-.38F*forward-.19F;c=.32F*side;}
                case "leftLeg" -> {a=.37F*forward+.13F;c=-.27F*side;}
                default -> {return base;}
            }
            return base.add(new Vec3f(a*weight,b*weight,c*weight));
        }
    }
}
