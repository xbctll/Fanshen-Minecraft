package fanshen.mine;

/** 龙皇试炼的场地坐标与时序。边界绘制和受击判定共用这些参数。 */
final class VoidPattern {
    static final int OPEN = 180, PERIOD = 200, PARTICLES = 48;
    static final double CX = .5, CZ = .5, GROUND = 96, RADIUS = 26, MOUTH = 14;
    static final float BUDGET = 18;
    static final int ANCHOR = 9;
    private VoidPattern(){}

    static int cycle(int tick){return Math.floorDiv(tick-OPEN,PERIOD);}
    static int frame(int tick){return Math.floorMod(tick-OPEN,PERIOD);}
    static int move(int cycle){return 1+Math.floorMod(cycle,4);}
    static int stage(int value){return Math.max(1,Math.min(3,value));}
    static int impact(int beat){return 60+beat*30;}
    static int last(int phase){return impact(stage(phase)-1);}
    static boolean exposed(int frame,int phase){return frame>=last(phase)+10;}
    static int beat(int frame){return frame<=60?0:frame<=90?1:2;}
    static int start(int beat){return beat==0?0:impact(beat-1)+1;}
    static float wind(int frame){
        int beat=beat(frame),start=start(beat);
        // 在受击前一刻到达落点，命中刻再保留 1。追击从零重新蓄力，不叠加前一颗。
        return Math.min(1,Math.max(0,(float)(frame-start)/(impact(beat)-start-1)));
    }

    // 先以普通难度计预算；困难下抵销原版怪物伤害的 1.5 倍加成。
    static float strike(int move,int phase,int beat,float spent){
        int first=switch(move){case 1 -> 13;case 2 -> 11;case 3 -> 12;default -> 14;};
        return Math.max(0,Math.min(BUDGET-spent,beat==0?first+stage(phase)-1:beat==1?9:7));
    }
    static float raw(float strength,boolean hard){return hard?strength/1.5F:strength;}

    /** 采用相对坐标，x 和 z 都减去圆心。每个蓄力段只锁定一次目标。 */
    record Zone(int move,int beat,double x,double z,double ux,double uz) {
        static Zone aim(int move,int beat,double x,double z){
            // 先按实体同步精度锁点，再用同一个圆心画预警、同步飞行和结算命中。
            if(move==1){x=(float)(x+CX)-CX;z=(float)(z+CZ)-CZ;}
            double dx=x,dz=z-MOUTH,len=Math.hypot(dx,dz);
            return len<1e-6?new Zone(move,beat,x,z,0,-1):new Zone(move,beat,x,z,dx/len,dz/len);
        }
        float worldX(){return (float)(x+CX);}
        float worldZ(){return (float)(z+CZ);}
        double width(){
            return switch(move){
                case 1 -> beat==0?4:3;
                case 2 -> {
                    // 龙身后侧与场地边缘之间最窄不足六格，缩窄红带以保留步行解。
                    if(z>=MOUTH+5&&Math.abs(x)<=9)yield beat==2?1.9:2.25;
                    yield beat==0?3.75:beat==1?3.25:2.6;
                }
                case 4 -> beat==0?3.8:3;
                default -> 0;
            };
        }
        double inner(){return beat==0?6.5:beat==1?8:7;}
        double outer(){return beat==0?17:beat==1?19:15;}
        // 龙头碰撞箱挡住了从场地后缘直返青环的路线，龙身背后另留一块避震区。
        boolean shelter(double px,double pz){return pz>=MOUTH+5&&Math.abs(px)<=6;}
        boolean danger(double px,double pz){
            return switch(move){
                case 1 -> Math.hypot(px-x,pz-z)<width();
                case 2 -> (beat!=1&&Math.abs(pz-z)<width())||(beat!=0&&Math.abs(px-x)<width());
                case 3 -> !shelter(px,pz)&&(Math.hypot(px,pz)<inner()||Math.hypot(px,pz)>outer());
                case 4 -> {
                    double forward=px*ux+(pz-MOUTH)*uz;
                    double side=px*uz-(pz-MOUTH)*ux;
                    yield forward>=0&&Math.abs(side)<width();
                }
                default -> false;
            };
        }
        String cue(double px,double pz){
            return switch(move){
                case 1 -> "握星坠落 · 跑出金圈";
                case 2 -> switch(beat){
                    case 0 -> "裂界横扫 · 越过红线";
                    case 1 -> "裂界纵扫 · 移出红带";
                    default -> "裂界十字 · 斜跑出交叉带";
                };
                case 3 -> {
                    double r=Math.hypot(px,pz);
                    if(shelter(px,pz))yield "吞天脉冲 · 留在龙身背后";
                    if(pz>=MOUTH+5&&Math.abs(px)<=9)yield "吞天脉冲 · 躲到龙身背后";
                    yield "吞天脉冲 · "+(r<inner()?"向外走进青环":r>outer()?"向场心靠近青环":"留在两道青环之间");
                }
                default -> "虚空龙息 · 横移出紫带";
            };
        }
    }
}
