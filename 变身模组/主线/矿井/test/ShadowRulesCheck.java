package fanshen.mine;

import java.util.UUID;
import static fanshen.mine.ShadowRules.*;

/** 纯规则复核。方块形状、射线、护甲、传送、音效与粒子仍需游戏内验证。 */
public final class ShadowRulesCheck {
    private static final UUID A=new UUID(2,3),B=new UUID(9,1);
    private static int tests;
    private static void ok(boolean condition,String label){
        if(!condition)throw new AssertionError(label);
        tests++;
    }
    private static void eq(float value,float expected,String label){
        ok(Math.abs(value-expected)<.0001,label+" "+value+" / "+expected);
    }

    static void path(){
        ok(dash(-.01)<0&&dash(Double.NaN)<0&&dash(Double.POSITIVE_INFINITY)<0,"拒绝非法距离");
        ok(dash(0)==0&&dash(.75)==0&&dash(1.35)==0,"贴身不倒退");
        ok(Math.abs(dash(12)-10.65)<1e-6&&dash(12.0001)<0,"十二格极限");
        ok(steps(0,0)==1&&steps(12,0)==48&&steps(9,9)==0&&steps(Double.NaN,0)==0,"采样范围");
        ok(inBounds(-1,1,-2,2,-1,1,-2,2),"边界上");
        ok(!inBounds(-1.01,1,-2,2,-1,1,-2,2),"越西边");
        ok(!inBounds(-1,1.01,-2,2,-1,1,-2,2),"越东边");
        ok(!inBounds(-1,1,-2.01,2,-1,1,-2,2),"越北边");
        ok(!inBounds(-1,1,-2,2.01,-1,1,-2,2),"越南边");
        ok(!inBounds(Double.NaN,1,-2,2,-1,1,-2,2),"边界非数");
        for(int n=0;n<=120;n++){
            double distance=n*.1;
            double length=dash(distance);
            ok(length>=0&&length<=distance,"不穿过目标");
            for(int a=0;a<360;a+=15){
                double x=length*Math.cos(Math.toRadians(a)),z=length*Math.sin(Math.toRadians(a));
                int k=steps(x,z);
                ok(k>0&&k<=48&&Math.hypot(x/k,z/k)<=.250001,"每段不超过四分之一格");
                // 逐段盒向两端各扩展半步，确保相邻段的边界相接。
                for(int j=0;j<k;j++){
                    double t=(j+.5)/k,rx=Math.abs(x)/(2*k),rz=Math.abs(z)/(2*k);
                    ok(Math.abs(x*t-x*j/k)<=rx+1e-6&&Math.abs(z*t-z*j/k)<=rz+1e-6,"段首无缝");
                    ok(Math.abs(x*t-x*(j+1)/k)<=rx+1e-6&&Math.abs(z*t-z*(j+1)/k)<=rz+1e-6,"段尾无缝");
                }
            }
        }
    }
    static void ledger(){
        Mark m=new Mark(A,100);
        m.credit(A,99,8,20);m.credit(B,101,8,20);m.credit(A,140,8,20);
        m.credit(A,111,Float.NaN,20);m.credit(A,112,-5,20);
        m.credit(A,113,8,0);m.credit(A,114,Float.POSITIVE_INFINITY,20);
        m.credit(A,115,5,Float.NaN);
        m.credit(A,100,6,20);m.credit(A,139,20,4);
        eq(m.take(139,0),0,"提前结算无效");
        eq(m.take(140,10),3.5F,"首尾边界及过量裁剪");
        ok(!m.accepts(A,140),"伤害回流拒绝");
        m.credit(A,102,80,90);
        eq(m.take(141,0),0,"重复事件不二次结算");
        ok(!m.finished(144)&&m.finished(145),"余影保留到第44刻");
        Mark empty=new Mark(A,0);
        eq(empty.take(40,0),0,"空窗无额外伤害");
        ok(empty.finished(45),"空窗及时回收");
        Mark removed=new Mark(A,100);
        ok(removed.finished(90)&&removed.finished(151),"时钟回退或延迟过久即取消");
        for(int delay=0;delay<=GRACE;delay++){
            Mark capped=new Mark(A,0);
            for(int i=0;i<WINDOW;i++)capped.credit(A,i,25,200);
            for(int f=0;f<delay;f++)eq(capped.take(WINDOW+f,20-f),0,"受伤保护先等待");
            eq(capped.take(WINDOW+delay,10),24,"上限与宽限期");
            eq(capped.take(WINDOW+delay,10),0,"同刻重入拒绝");
            ok(capped.finished(WINDOW+GRACE),"至迟回收");
        }
        Mark atLimit=new Mark(A,0);atLimit.credit(A,0,10,15);
        eq(atLimit.take(WINDOW+GRACE,20),3.5F,"不无限续期");
        eq(atLimit.take(WINDOW+GRACE+1,0),0,"不二次尝试");
    }
    public static void main(String[] args){
        path();ledger();
        for(int i=0;i<=COOLDOWN+2;i++)
            ok(remaining(100+COOLDOWN,100+i)==Math.max(0,COOLDOWN-i),"冷却跨会话");
        ok(remaining(10000,0)==COOLDOWN,"时钟异常时的显示上界");
        System.out.println("ShadowRulesCheck OK: "+tests);
    }
}
