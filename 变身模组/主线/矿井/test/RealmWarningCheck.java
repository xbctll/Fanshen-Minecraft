package fanshen.mine;

import static fanshen.mine.Realms.Battle.*;

/** 同时校验服务器伤区、地面边线、角色当前站位和追击资格。 */
public final class RealmWarningCheck {
    private static int checks;
    private static void check(boolean ok){if(!ok)throw new AssertionError("战斗提示 #"+checks);checks++;}
    public static void main(String[] args){
        check(FIRE_SAMPLES<=32&&COURT==24&&FIRE_HALF==1.65);
        for(boolean reverse:new boolean[]{false,true}){
            double turn=reverse?Math.PI/4:0;
            for(int pulse=0;pulse<8;pulse++)for(int i=0;i<FIRE_SAMPLES;i++){
                var point=edge(i,pulse,turn);
                double a=u(point.x(),point.z(),turn),b=v(point.x(),point.z(),turn);
                double across=Math.min(Math.abs(a),Math.abs(b));
                check(Math.abs(across-FIRE_HALF)<1e-6);
                check(Math.hypot(a,b)<COURT+1e-6);
                check(field(3,point.x()*.996,point.z()*.996,turn,reverse));
                check(!field(3,point.x()*1.004,point.z()*1.004,turn,reverse));
            }
            for(int i=-52;i<=52;i++)for(int j=-52;j<=52;j++){
                double x=i*.5,z=j*.5;
                double across=reverse?Math.min(Math.abs(x+z),Math.abs(x-z))/Math.sqrt(2):Math.min(Math.abs(x),Math.abs(z));
                boolean expected=x*x+z*z<576&&across<1.65;
                check(field(3,x,z,turn,reverse)==expected);
            }
        }
        check(inCourt(23.99,0,0)&&!inCourt(24,0,0));
        check(inCourt(0,3.99,0)&&!inCourt(0,-4,0)&&!inCourt(0,4,0));
        check(!inCourt(23.99,2,0)&&!inCourt(25,0,0));
        for(int mode=0;mode<5;mode++){
            var risk=new Realms.Cue(mode,5,0,mode,10,2,"躲开",4,64,true,false);
            var safe=new Realms.Cue(mode,5,0,mode,10,2,"躲开",4,64,false,true);
            var outside=new Realms.Cue(mode,5,0,mode,10,2,"躲开",4,64,false,false);
            var open=new Realms.Cue(mode,5,0,Realms.COUNTER,33,2,"立即还击",4,64,false,false);
            check(risk.warningText().equals("躲开"));
            check(safe.warningText().equals("脚下安全"));
            check(outside.warningText().equals("阵外 · 无破绽"));
            check(open.warningText().equals("立即还击"));
        }
        System.out.println("RealmWarningCheck OK "+checks+" checks");
    }
    private RealmWarningCheck(){}
}
