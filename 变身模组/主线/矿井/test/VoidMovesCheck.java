package fanshen.mine;

import static fanshen.mine.VoidPattern.*;

/** 无需启动游戏。用圆形场地与龙头占位校验每次实际警戒区都留有步行退路。 */
public final class VoidMovesCheck {
    private static int total;
    private static void check(boolean ok,String name){
        if(!ok)throw new AssertionError(name);
        total++;
    }
    static boolean inArena(double x,double z){
        // 用十一格宽碰撞箱并留出半格裕量。
        return x*x+z*z<=25.5*25.5 && (Math.abs(x)>6.0||Math.abs(z-MOUTH)>6.0);
    }
    static boolean canWalk(Zone target,double x,double z,int beat){
        if(!target.danger(x,z))return true;
        // 最远 11 / 5.5 格，按每秒约 4.3 格步速给 60 / 29 刻前摇保留余量。
        for(int j=1;j<=(beat==0?22:11);j++){
            for(int k=0;k<32;k++){
                double a=k*Math.PI/16,dx=Math.cos(a)*.5,dz=Math.sin(a)*.5;
                double endX=x+j*dx,endZ=z+j*dz;
                if(!inArena(endX,endZ)||target.danger(endX,endZ))continue;
                boolean blocked=false;
                for(int i=1;i<j;i++)if(!inArena(x+i*dx,z+i*dz)){blocked=true;break;}
                if(!blocked)return true;
            }
        }
        return false;
    }
    static void boundaries(){
        Zone circle=Zone.aim(1,0,1,-2);
        check(circle.danger(1,-2)&&circle.danger(4.99,-2)&&!circle.danger(5,-2),"坠落圆边沿");
        Zone horizontal=Zone.aim(2,0,4,5),vertical=Zone.aim(2,1,4,5),cross=Zone.aim(2,2,4,5);
        check(horizontal.danger(20,5)&&!horizontal.danger(4,9),"横扫");
        check(vertical.danger(4,20)&&!vertical.danger(0,5),"纵扫");
        check(cross.danger(4,20)&&cross.danger(-20,5)&&!cross.danger(0,0),"十字");
        for(int i=0;i<3;i++){
            Zone ring=Zone.aim(3,i,0,0);
            check(ring.danger(0,0)&&ring.danger(25,0),"青环外侧");
            check(!ring.danger(ring.inner(),0)&&!ring.danger(ring.outer(),0),"安全带端点");
            for(int x:new int[]{-ANCHOR,ANCHOR})for(int z:new int[]{-ANCHOR,ANCHOR})
                check(inArena(x,z)&&!ring.danger(x,z),"位面锚避开龙头且位于安全带");
            Zone star=Zone.aim(1,i,-10.238436649+i,22.931232321-i);
            check(star.worldX()==star.x()+CX&&star.worldZ()==star.z()+CZ,"落点绝对坐标");
            check(star.danger(star.worldX()-CX,star.worldZ()-CZ),"锁定点与实际判定一致");
        }
        Zone shadow=Zone.aim(3,0,0,24);
        check(!shadow.danger(0,24)&&shadow.danger(8,23),"碰撞箱后方避震区");
        Zone beam=Zone.aim(4,0,0,-20);
        check(beam.danger(0,-20)&&!beam.danger(4,-20)&&!beam.danger(0,MOUTH+.1),"龙息朝向");
        Zone diagonal=Zone.aim(4,0,10,MOUTH-10);
        check(diagonal.danger(9,MOUTH-9)&&!diagonal.danger(-1,MOUTH-9),"龙息斜线");
        Zone zero=Zone.aim(4,1,0,MOUTH);
        check(zero.danger(0,0)&&Double.isFinite(zero.ux()),"龙口重叠");
    }
    static void movement(){
        int checked=0;
        for(double ix=-25.5;ix<=25.5;ix+=.25)for(double iz=-25.5;iz<=25.5;iz+=.25){
            if(!inArena(ix,iz))continue;
            for(int move=1;move<=4;move++)for(int beat=0;beat<3;beat++){
                // 脉冲续段从前一道安全圈出发。其他三招重新锁定，不要求前一帧站位。
                if(move==3&&beat>0&&Zone.aim(3,beat-1,ix,iz).danger(ix,iz))continue;
                Zone zone=Zone.aim(move,beat,ix,iz);
                if(!canWalk(zone,ix,iz,beat))
                    throw new AssertionError("无可行退路 "+ix+","+iz+" move="+move+" beat="+beat);
                checked++;
            }
        }
        check(checked>320000,"覆盖数");
        System.out.println("Evade tests: "+checked);
    }
    static void schedule(){
        check(OPEN>=30*20/4,"入场足够步行");
        for(int tick=0;tick<OPEN;tick++)check(cycle(tick)<0,"开场");
        check(move(0)==1&&move(1)==2&&move(2)==3&&move(3)==4&&move(4)==1,"顺序");
        for(int phase=1;phase<=3;phase++){
            int windows=0,hits=0;
            for(int f=0;f<PERIOD;f++){
                check(frame(OPEN+7*PERIOD+f)==f&&cycle(OPEN+7*PERIOD+f)==7,"轮次定位");
                if(f<=last(phase)){
                    check(!exposed(f,phase),"攻击与破绽互斥");
                    int b=beat(f);
                    check(start(b)<=f&&impact(b)>=f&&b<phase,"锁定目标");
                    check(wind(f)>=0&&wind(f)<=1,"前摇范围");
                    if(f==start(b))check(wind(f)==0,"起手");
                    else check(wind(f)>=wind(f-1)&&wind(f)-wind(f-1)<=.04,"连续升高");
                    if(f==impact(b)-1)check(wind(f)==1,"预留命中前一刻");
                    if(f==impact(b)-6)check(wind(f)>.72,"放手后飞行");
                    if(f==impact(b)){hits++;check(wind(f)==1,"落击");}
                }
                if(exposed(f,phase))windows++;
            }
            check(windows==160-30*phase&&hits==phase,"破绽与出手次数");
            for(int move=1;move<=4;move++)for(int mask=0;mask<(1<<phase);mask++){
                float spent=0;
                for(int beat=0;beat<phase;beat++){
                    float damage=strike(move,phase,beat,spent);
                    check(damage>=0&&damage<=16,"单击上限");
                    check(Math.abs(raw(damage,true)*1.5F-damage)<1e-4&&raw(damage,false)==damage,"困难倍率");
                    if((mask&(1<<beat))!=0)spent+=damage;
                    check(spent<=18,"单招上限");
                }
            }
        }
        check(PARTICLES<=48,"单刻粒子预算");
    }
    public static void main(String[] args){
        boundaries();schedule();movement();System.out.println("VoidMovesCheck OK: "+total);
    }
}
