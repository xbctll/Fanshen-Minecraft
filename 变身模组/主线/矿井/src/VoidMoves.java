package fanshen.mine;

import java.util.Map;
import java.util.WeakHashMap;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.Difficulty;
import org.joml.Vector3f;

import static fanshen.mine.VoidPattern.*;

/** 仅由服务端战斗时钟驱动。实例状态不持有世界、龙或玩家的强引用。 */
final class VoidMoves {
    private VoidMoves(){}
    private static final Map<EndWyrm,Fight> fights=new WeakHashMap<>();
    private static final class Fight {
        int tick=-1,cycle=-1,phase;
        float spent;
        Zone zone,firstStar;
    }
    private static final DustParticleOptions GOLD=dust(1,.64F,.08F);
    private static final DustParticleOptions RED=dust(1,.16F,.08F);
    private static final DustParticleOptions EMBER=dust(.53F,.021F,.043F);
    private static final DustParticleOptions TEAL=dust(.06F,1,.76F);
    private static final DustParticleOptions VIOLET=dust(.75F,.15F,1);
    private static DustParticleOptions dust(float r,float g,float b){
        return new DustParticleOptions(new Vector3f(r,g,b),1.65F);
    }

    static void tick(EndWyrm wyrm,ServerPlayer p,int combatTick){
        if(wyrm==null||p==null||combatTick<0||!wyrm.m_6084_()||!p.m_6084_()||
            wyrm.m_9236_()!=p.m_9236_()||p.m_5833_()||wyrm.m_7307_(p)||p.m_7307_(wyrm))return;
        Fight f=fights.computeIfAbsent(wyrm,k->new Fight());
        if(f.tick==combatTick)return;
        if(f.tick>combatTick){f.cycle=-1;f.zone=null;}
        f.tick=combatTick;
        if(combatTick<OPEN){
            wyrm.pose(0,0,true);
            if(combatTick%40==0)hint(p,"§b龙皇俯首 · 沿场心靠近龙头，趁机近战");
            return;
        }
        int cycle=cycle(combatTick),frame=frame(combatTick),move=move(cycle);
        if(cycle!=f.cycle){
            f.cycle=cycle;f.phase=stage(wyrm.stage());f.spent=0;f.zone=null;f.firstStar=null;
        }
        // 余波只沿首颗星的旧落点扩散，无伤害。追击另锁新点，两者共用粒子预算。
        int echo=frame-impact(0);
        Markers fx=null;
        if(f.firstStar!=null&&(echo==3||echo==5||echo==9)){
            fx=new Markers(p);
            fx.circle(EMBER,f.firstStar.x(),f.firstStar.z(),f.firstStar.width()*echo/9.0,24,echo*.18);
        }
        if(frame>last(f.phase)){
            boolean open=exposed(frame,f.phase);
            wyrm.pose(0,0,open);
            if(frame==last(f.phase)+10){
                hint(p,"§b破绽 · 靠近龙头全力攻击");
                sound(p,SoundEvents.f_144243_,.7F,1.22F);
            }
            return;
        }
        double px=p.m_20185_()-CX,pz=p.m_20189_()-CZ;
        int beat=beat(frame),left=impact(beat)-frame;
        if(f.zone==null||beat!=f.zone.beat()){
            f.zone=Zone.aim(move,beat,px,pz);
            if(move==1)wyrm.aim(f.zone.worldX(),f.zone.worldZ());
            if(cycle==0&&beat==0)p.m_5661_(Component.m_237113_("§6西伯尼亚泰坦巨龙单手捏爆小行星"),false);
            sound(p,switch(move){
                case 1 -> SoundEvents.f_12376_;
                case 2 -> SoundEvents.f_11893_;
                case 3 -> SoundEvents.f_215772_;
                default -> SoundEvents.f_11894_;
            },.72F,.84F+.14F*beat);
        }
        Zone zone=f.zone;
        wyrm.pose(move,wind(frame),false);
        if(left>0){
            if(frame==start(beat)||left%10==0||left==5){
                String status=zone.danger(px,pz)?"§c警戒":"§b安全";
                hint(p,status+" §f"+zone.cue(px,pz)+" §e"+(beat+1)+"/"+f.phase+"  "+left/20+"."+(left%20+1)/2+"秒");
            }
            if(left==20||left==10||left==5)sound(p,SoundEvents.f_144245_,.55F,1.65F-left*.03F);
            if(frame==start(beat)||left%4==0||left==1){
                if(fx==null)fx=new Markers(p);
                fx.preview(zone,frame,left);
            }
            return;
        }
        if(move==1&&beat==0)f.firstStar=zone;
        if(fx==null)fx=new Markers(p);
        fx.burst(zone);
        sound(p,switch(move){
            case 1 -> SoundEvents.f_11913_;
            case 2 -> SoundEvents.f_12317_;
            case 3 -> SoundEvents.f_215771_;
            default -> SoundEvents.f_11896_;
        },.85F,.87F+.08F*beat);
        if(p.m_7500_()||Math.hypot(px,pz)>RADIUS+1||!zone.danger(px,pz))return;
        float force=strike(move,f.phase,beat,f.spent);
        if(force<=0)return;
        // 使用原版伤害路径，保留盾挡、护甲、减伤和 T29 对近战攻击的闪身判定。
        float raw=raw(force,p.m_9236_().m_46791_()==Difficulty.HARD);
        if(p.m_6469_(p.m_269291_().m_269333_(wyrm),raw))f.spent+=force;
    }

    private static void sound(ServerPlayer p,SoundEvent s,float volume,float pitch){
        p.m_6330_(s,SoundSource.HOSTILE,volume,pitch);
    }
    private static void hint(ServerPlayer p,String s){p.m_5661_(Component.m_237113_(s),true);}

    // 单人只向本场参与者发包。全部坐标来自判定区，单刻最多 48 颗。
    private static final class Markers {
        final ServerPlayer p;
        int budget=PARTICLES;
        Markers(ServerPlayer p){this.p=p;}
        void dot(ParticleOptions fx,double x,double y,double z){
            if(budget==0||x*x+z*z>RADIUS*RADIUS)return;
            budget--;
            p.m_284548_().m_8624_(p,fx,true,x+CX,GROUND+y,z+CZ,1,0,0,0,0);
        }
        void circle(ParticleOptions fx,double x,double z,double radius,int n,double offset){
            for(int i=0;i<n;i++){
                double a=(i+offset)*Math.PI*2/n;
                dot(fx,x+radius*Math.cos(a),.2,z+radius*Math.sin(a));
            }
        }
        void stripe(ParticleOptions fx,double x,double z,double dx,double dz,double width,int n,boolean forward,double shift){
            for(int side:new int[]{-1,1}){
                double ax=x-dz*width*side,az=z+dx*width*side;
                double center=-ax*dx-az*dz;
                double span2=RADIUS*RADIUS-ax*ax-az*az+center*center;
                if(span2<=0)continue;
                double span=Math.sqrt(span2),from=center-span,to=center+span;
                if(forward)from=Math.max(0,from);
                if(to<=from)continue;
                for(int i=0;i<n;i++){
                    double t=from+(to-from)*(i+shift)/n;
                    dot(fx,ax+dx*t,.2,az+dz*t);
                }
            }
        }
        void preview(Zone v,int frame,int left){
            double step=(frame/4%4)*.25;
            switch(v.move()){
                case 1 -> {
                    circle(GOLD,v.x(),v.z(),v.width(),28,step);
                    circle(ParticleTypes.f_123744_,v.x(),v.z(),v.width()*left/(v.beat()==0?60.0:30.0),10,step);
                    for(int i=0;i<8;i++)dot(ParticleTypes.f_123810_,v.x(),left*.16+.25+i*.25,v.z());
                }
                case 2 -> {
                    int n=v.beat()==2?11:20;
                    if(v.beat()!=1)stripe(RED,0,v.z(),1,0,v.width(),n,false,step);
                    if(v.beat()!=0)stripe(RED,v.x(),0,0,1,v.width(),n,false,step);
                    for(int i=0;i<4;i++)dot(ParticleTypes.f_175830_,v.x(),.1+i*.38,v.z());
                }
                case 3 -> {
                    circle(TEAL,0,0,v.inner(),12,step);
                    circle(TEAL,0,0,v.outer(),22,-step);
                    for(int k=-1;k<=1;k+=2)for(int j=0;j<5;j++)dot(TEAL,6*k,.25,MOUTH+5+j*1.5);
                    for(int x=-1;x<=1;x+=2)for(int z=-1;z<=1;z+=2)
                        dot(ParticleTypes.f_123810_,x*ANCHOR,.6,z*ANCHOR);
                }
                case 4 -> {
                    stripe(VIOLET,0,MOUTH,v.ux(),v.uz(),v.width(),18,true,step);
                    double dist=Math.hypot(v.x(),v.z()-MOUTH);
                    for(int i=0;i<12;i++){
                        double t=(i+step)/12;
                        dot(ParticleTypes.f_123799_,t*v.ux()*dist,4.3-3.7*t,MOUTH+t*v.uz()*dist);
                    }
                }
            }
        }
        void burst(Zone v){
            switch(v.move()){
                case 1 -> {
                    dot(ParticleTypes.f_123813_,v.x(),.9,v.z());
                    if(v.beat()==0){
                        // 只产生金白色星芒，无爆炸实体、额外伤害或破坏判定。
                        for(int arm=0;arm<8;arm++){
                            double a=arm*Math.PI/4;
                            for(int step=1;step<=4;step++){
                                double r=.41*step,h=.32+step*(arm%2==0?.6:.22);
                                dot(step%2==0?ParticleTypes.f_123810_:GOLD,
                                    v.x()+Math.cos(a)*r,h,v.z()+Math.sin(a)*r);
                            }
                        }
                        circle(EMBER,v.x(),v.z(),.8,12,0);
                    }else{
                        for(int i=0;i<8;i++)dot(ParticleTypes.f_123744_,v.x(),.25+i*.55,v.z());
                        circle(GOLD,v.x(),v.z(),v.width(),20,0);
                    }
                }
                case 2 -> {
                    int n=v.beat()==2?11:22;
                    if(v.beat()!=1)stripe(ParticleTypes.f_123766_,0,v.z(),1,0,.5,n,false,.5);
                    if(v.beat()!=0)stripe(ParticleTypes.f_123766_,v.x(),0,0,1,.5,n,false,.5);
                }
                case 3 -> {
                    circle(ParticleTypes.f_175830_,0,0,v.inner()-.7,18,0);
                    circle(ParticleTypes.f_175830_,0,0,v.outer()+.7,30,0);
                }
                case 4 -> {
                    for(int i=0;i<24;i++)for(int j=-1;j<=1;j+=2){
                        double t=1.7*i,c=j*v.width()*.5;
                        dot(ParticleTypes.f_123799_,t*v.ux()-c*v.uz(),.75,MOUTH+t*v.uz()+c*v.ux());
                    }
                }
            }
        }
    }
}
