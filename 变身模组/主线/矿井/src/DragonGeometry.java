package fanshen.mine;

import static java.lang.Math.*;

/** 龙皇的中心线、分节蒙皮和骨饰。坐标以头部命中区底面为原点，吻部朝 -Z。 */
final class DragonGeometry {
    private static final int SCALE=0, BELLY=1, GOLD=2, HORN=3, PLATE=4, MANE=5, RUBY=6, BONE=7,
        SHADE=8, EMBER=9, SUN=10, CORE=11, GUM=12, DARK=13, RIM=14, HAIR=15;
    private static final V UP=new V(0,1,0), RIGHT=new V(1,0,0);
    private static final double TAU=2*PI;
    record V(double x,double y,double z){
        V add(V v){return new V(x+v.x,y+v.y,z+v.z);}
        V plus(double a,double b,double c){return new V(x+a,y+b,z+c);}
        V sub(V v){return new V(x-v.x,y-v.y,z-v.z);}
        V mul(double k){return new V(x*k,y*k,z*k);}
        V cross(V v){return new V(y*v.z-z*v.y,z*v.x-x*v.z,x*v.y-y*v.x);}
        double dot(V v){return x*v.x+y*v.y+z*v.z;}
        V unit(){return mul(1/sqrt(max(1e-15,dot(this))));}
    }
    interface Sink {
        void quad(V a,V b,V c,V d,int tile,float shade,int light);
    }
    private static V v(double x,double y,double z){return new V(x,y,z);}
    private static V mid(V a,V b,double f){return a.mul(1-f).add(b.mul(f));}
    private static double ease(double u){double f=min(1,max(0,u));return f*f*(3-2*f);}
    private final Sink sink;
    private final int stage,move;
    private final double t,wind,low,breath,sway,jaw,progress,charge,pitchHand,fling,recover;
    private final V aim;
    private static final V THROW=v(6.8,8.1,-8.7);
    private final double ca,sa,cb,sb;
    private final V head;

    DragonGeometry(Sink sink,double tick,int stage,int move,double progress,double exposed,V aim){
        this.aim=aim;this.progress=progress;
        charge=move==1?ease(progress/.6):0;
        pitchHand=move==1?ease((progress-.60)/.12):0;
        fling=move==1?ease((progress-.72)/.09):0;
        recover=move==1?ease((progress-.81)/.19):0;
        this.sink=sink;
        this.t=tick;
        this.stage=stage;
        this.move=move;
        wind=ease(progress);
        low=ease(exposed);
        breath=move==4?wind:0;
        sway=(move==2?sin((wind-.45)*3.1)*wind:0);
        double yaw=.155*sin(t*.030)-.095+.41*sway;
        double pitch=-.08-.032*cos(t*.043)-.095*low+.135*breath;
        ca=cos(yaw);sa=sin(yaw);cb=cos(pitch);sb=sin(pitch);
        head=v(.83*sin(t*.033)+.77*sway,5.18+.31*sin(t*.053)-1.94*low+.77*breath,
            .46*cos(t*.038)-1.14*low+.92*wind);
        jaw=.12+.085*(1+sin(t*.087))+(move==4?1.34:move==3?.94:.48)*wind+.32*low;
    }
    void draw(){
        coil();
        breast();
        for(int s:new int[]{-1,1}){hind(s);front(s);}
        crown();
        if((move==3||move==4)&&wind>.06)gather();
        if(move==1&&progress>=.72)launch();
    }
    private V h(double x,double y,double z){
        x*=1.26;y*=1.19;z*=1.035;
        double d=sb*y+cb*z;
        double level=head.y+cb*y-sb*z;
        if(level<1.15)level=.42+.73*exp((level-1.15)/.73);
        return v(head.x+ca*x+sa*d,level,head.z+ca*d-sa*x);
    }
    private V j(double x,double y,double z){
        double f=max(0,(-z-1)/5);
        return h(x,y-jaw*f,z+.12*jaw*f);
    }
    private void face(V a,V b,V c,V d,int tile,double value){
        int light=switch(tile){
            case CORE,SUN,EMBER -> 15;
            case RUBY -> 11+stage;
            case GOLD,HORN,BONE -> 11;
            case MANE -> 8+stage;
            default -> 9;
        };
        sink.quad(a,b,c,d,tile,(float)value,light);
    }
    // 在控制点间插值，切向稳定使相邻的截面不会突然翻转。
    private static V point(V[] path,double u){
        int i=min(path.length-2,max(0,(int)floor(u)));
        double f=min(1,max(0,u-i)),g=f*f,z=f*g;
        V a=path[max(0,i-1)],b=path[i],c=path[i+1],d=path[min(path.length-1,i+2)];
        return a.mul(-.5*f+g-.5*z).add(b.mul(1-2.5*g+1.5*z)).add(c.mul(.5*f+2*g-1.5*z)).add(d.mul((z-g)*.5));
    }
    private static double[][] circle(int n){
        var cs=new double[n][2];
        for(int i=0;i<n;i++){cs[i][0]=cos(i*TAU/n);cs[i][1]=sin(i*TAU/n);}
        return cs;
    }
    private static final double[][] FOUR=circle(4),FIVE=circle(5),SIX=circle(6),EIGHT=circle(8),TWELVE=circle(12);
    private static V[] ring(V p,V side,V up,double[][] cs){
        V[] out=new V[cs.length];
        for(int k=0;k<cs.length;k++)out[k]=p.add(side.mul(cs[k][1])).add(up.mul(cs[k][0]));
        return out;
    }
    private void join(V[] a,V[] b,int tile,double value){
        for(int k=0;k<a.length;k++){
            int n=(k+1)%a.length;
            face(a[k],b[k],b[n],a[n],tile,value*(k>=a.length/3&&k<2*a.length/3?.79:1));
        }
    }
    private void tube(int tile,double[][] cross,double[] radii,V... path){
        V old=null;V[] prev=null;
        for(int i=0;i<path.length;i++){
            V forward=path[min(path.length-1,i+1)].sub(path[max(0,i-1)]).unit();
            V side=old==null?(abs(forward.y)<.92?UP:RIGHT).cross(forward).unit():old.sub(forward.mul(old.dot(forward))).unit();
            if(side.dot(side)<.5)side=(abs(forward.y)<.92?UP:RIGHT).cross(forward).unit();
            old=side;
            V[] next=ring(path[i],side.mul(radii[i]),forward.cross(side).mul(radii[i]),cross);
            if(i>0)join(prev,next,tile,1);
            prev=next;
        }
    }
    private void spike(int tile,V root,V bend,V tip,double radius){
        tube(tile,FOUR,new double[]{radius,radius*.64,.019},root,bend,tip);
    }
    private void bar(int tile,V a,V b,double r,double end){
        tube(tile,FOUR,new double[]{r,end},a,b);
    }
    private void cuff(V a,V b,double f,double radius,int tile){
        double pad=min(.19,.15/sqrt(max(.012,b.sub(a).dot(b.sub(a)))));
        bar(tile,mid(a,b,f-pad),mid(a,b,f+pad),radius,radius);
    }
    // 近景肩背与远景大回环之间留出透空，四肢有独立的轮廓。
    private V hipL,hipR;
    private void coil(){
        V[] p={
            head,h(0,.03,4),v(-1.76,7.9,7.35),v(-7.4,9.54,14.2),v(-13.6,8.58,19.6),
            v(-21.94,7.9,26.72),v(-29.6,10.22,22.14),v(-32.6,14.85,12.51),
            v(-31.3,18.54,4.22),v(-23.12,19.8,.66),v(-14.24,17.32,4.97),
            v(-7.8,20.5,10.46),v(-.62,23.74,11.54),v(7.78,22.08,7.36),
            v(14.17,17.55,4.22),v(21.84,15.92,3.16),v(27.46,17.23,6.64),
            v(32.14,23.21,9.49),v(29.65,26.5,6.95),v(23.12,27.68,3.62),
            v(11.23,28.08,1.12),v(-1.26,27.4,-1.28),v(-7.88,24.3,-4.12),
            v(-13.29,19.41,-8.15),v(-18.14,17.1,-12.46),v(-18.6,14.47,-14.8),v(-15.25,13.16,-17.36)
        };
        for(int i=2;i<p.length;i++){
            double wave=t*.036-i*.71,k=.79+.047*i+stage*.12;
            p[i]=p[i].plus(k*sin(wave)-sway*(i>14?4.1:1.67),
                  k*.87*cos(wave*1.25)+(move==3?wind*1.45:0),k*1.74*cos(wave*.83));
        }
        hipL=p[10];hipR=p[14];
        V[] prev=null;
        int length=(p.length-1)*3;
        for(int i=0;i<=length;i++){
            double u=i/3.0,f=i/(double)length;
            V center=point(p,u),T=point(p,u+.05).sub(point(p,u-.05)).unit();
            V R=UP.cross(T).unit(),U=T.cross(R);
            double radius=(3.13-.29*sin(f*TAU*1.56))*(1-.956*pow(f,3.7));
            radius*=1+.035*cos(i*2.09-t*.073);
            V[] next=ring(center,R.mul(radius),U.mul(radius*.96),TWELVE);
            if(i>0){
                boolean crest=(i&1)==0;
                for(int j=0;j<12;j++){
                    int n=(j+1)%12;
                    int tile=j>=4&&j<=7?BELLY:j==10||j==1?DARK:SCALE;
                    face(prev[j],next[j],next[n],prev[n],tile,crest?1.18:.91);
                }
                for(int s:new int[]{-1,1}){
                    // 层叠如戟的侧鳞，鳞片间隙闪过脉冲。
                    int hi=s<0?10:2,lo=s<0?8:4;
                    V a=prev[hi],b=prev[lo],c=center.add(R.mul(s*radius*1.12)).add(T.mul(radius*.29));
                    double phase=.5+.5*cos(i*.52-t*.15);
                    V crestTip=mid(a,b,.47).add(R.mul(.23*s*radius));
                    face(a,crestTip,c,next[hi],PLATE,.85);
                    face(crestTip,b,next[lo],c,crest?DARK:SCALE,1.11);
                    V rim=mid(c,next[lo],.19);
                    face(c,rim,mid(b,next[lo],.59),mid(crestTip,b,.23),
                        move==3&&phase<wind?EMBER:crest?GOLD:RIM,.68+.32*phase);
                    if(crest){
                        V hook=next[hi].add(R.mul(s*.58*radius)).add(U.mul(.52*radius)).add(T.mul(.67*radius));
                        spike(stage==3?RUBY:MANE,next[hi].sub(U.mul(.2*radius)),
                            mid(next[hi],hook,.52).sub(T.mul(.28*radius)),hook,.21*radius);
                    }
                }
                V start=mid(prev[0],next[0],.13).sub(U.mul(radius*.09));
                V tip=center.add(U.mul(radius*(crest?1.92:1.57))).add(T.mul(radius*(crest?.76:.42)));
                V middle=mid(start,tip,.57).sub(T.mul(.41*radius));
                spike(crest?MANE:RIM,start,middle,tip,radius*(crest?.38:.24));
                if(crest){
                    V ridge=middle.sub(T.mul(radius*.19));
                    bar(i%4==0?GOLD:EMBER,ridge,tip.add(U.mul(.12)),.12*radius,.02);
                    bar(PLATE,next[0].sub(U.mul(.45*radius)),mid(middle,tip,.54),.33*radius,.04);
                }
            }
            prev=next;
        }
        V tail=p[p.length-1],slope=tail.sub(p[p.length-2]).unit();
        for(int k=-3;k<=3;k++)spike(k%2==0?MANE:HORN,tail,tail.add(slope.mul(2)).plus(k*.56,.8,0),
            tail.add(slope.mul(6-abs(k))).plus(k*1.12,1+.74*sin(t*.14+k),0),.47);
    }
    private void breast(){
        V breast=head.plus(0,-1.24,4.62);
        tube(SCALE,TWELVE,new double[]{1.61,3.22,3.45,2.8},
            breast.plus(0,-2.17,-.24),breast.plus(0,-.44,.01),breast.plus(0,2.28,.68),breast.plus(-1.22,4.4,2.18));
        for(int i=0;i<5;i++){
            double h=2.25-i*.43;
            for(int s:new int[]{-1,1}){
                V a=breast.plus(0,-h,-2.46),b=breast.plus(s*1.94,-h+.19,-2.18),c=breast.plus(s*2.72,-h+.95,-1.65);
                face(a,b,c,breast.plus(0,-h+.91,-2.16),BELLY,1);
                bar(i%2==0?GOLD:RIM,a,b,.063,.13);
            }
        }
    }
    // 头骨八角截面。吻部上抬，颊骨向两边伸展，以近正面视角露出两只眼睛。
    private V[] skull(double z,double y,double w,double r,boolean lower){
        V[] row=new V[8];
        double[] xx={-.68,.68,1,1,.75,-.75,-1,-1},yy={1,1,.52,-.51,-1,-1,-.51,.52};
        for(int i=0;i<8;i++)row[i]=lower?j(xx[i]*w,y+yy[i]*r,z):h(xx[i]*w,y+yy[i]*r,z);
        return row;
    }
    private void bone(boolean lower,double[][] points){
        V[] previous=null;
        for(double[] a:points){
            V[] ring=skull(a[0],a[1],a[2],a[3],lower);
            if(previous==null){
                face(ring[0],ring[1],ring[2],ring[7],PLATE,1);
                face(ring[7],ring[2],ring[3],ring[6],SHADE,1);
                face(ring[6],ring[3],ring[4],ring[5],RIM,.85);
            }else for(int k=0;k<8;k++){
                int n=(k+1)%8;
                int tile=k==4&&!lower||k==0&&lower?GUM:k==4?BELLY:PLATE;
                face(previous[k],ring[k],ring[n],previous[n],tile,k==4?.8:1.22);
            }
            previous=ring;
        }
    }
    private void crown(){
        bone(false,new double[][]{
            {-6.15,-.62,1.54,.58},{-5.63,-.51,1.86,.71},{-4.89,-.55,1.61,.63},
            {-3.16,-.20,1.56,.96},{-2.17,.38,2.72,1.65},{-.84,.34,3.26,2.30},
            {.85,.18,3.31,2.52},{2.75,.06,2.6,2.32},{4.45,0,2.12,1.9}});
        bone(true,new double[][]{{-5.90,-1.91,1.46,.39},{-4.58,-1.90,1.68,.44},
            {-2.54,-1.72,1.86,.56},{-.94,-1.25,2,.68},{.81,-.92,1.85,.65}});
        for(int s:new int[]{-1,1}){
            // 嘴缝里的暗面和活动舌面。
            face(h(0,-1.1,-5.75),h(.92*s,-1.12,-5.65),h(1.51*s,-1.1,-2.1),h(0,-1.04,-2),GUM,1);
            face(h(s*1.55,-1,-2.3),h(s*1.34,-1.17,-5.18),j(s*1.37,-1.59,-5.16),j(s*1.58,-1.43,-2.36),GUM,.76);
            face(h(0,-1.10,-2.65),h(1.56*s,-1.09,-2.65),j(1.47*s,-1.45,-2.71),j(0,-1.35,-2.71),RUBY,1);
            face(j(0,-1.40,-5.46),j(.79*s,-1.47,-5.31),j(1.03*s,-1.19,-2.91),j(0,-1.16,-2.6),MANE,.92);
            // 唇缘、角质鼻翼和鼻孔。
            tube(GOLD,FOUR,new double[]{.07,.13,.17,.11},
                h(0,-1.08,-6.21),h(1.32*s,-1.09,-6.16),h(1.77*s,-.99,-5.60),h(1.48*s,-.85,-3.05));
            tube(RIM,FOUR,new double[]{.08,.15,.16,.25},j(0,-1.89,-6.01),j(1.31*s,-1.85,-5.93),
                j(1.64*s,-1.87,-4.79),j(2.02*s,-1.49,-1.69));
            face(h(.48*s,-.55,-6.22),h(1.12*s,-.32,-6.23),h(1.34*s,-.54,-6.24),h(.76*s,-.82,-6.24),GUM,.65);
            spike(GOLD,h(.38*s,-.47,-6.22),h(1.11*s,-.13,-6.22),h(1.55*s,-.39,-6.17),.135);
            for(int k=0;k<3;k++){
                double u=.29+k*.40;
                spike(BONE,h(s*u,-1.04,-6.1),h(s*u,-1.23,-6.11),h(s*u,-1.5,-6.02),.21);
            }
            for(int k=0;k<4;k++){
                double z=-5.44+k*.72;
                double f=k==0?1.36:k==3?1.06:.73;
                spike(BONE,h(s*1.60,-.88,z),h(s*1.69,-.99-f*.5,z-.04),h(s*1.53,-1-f,z+.23),k==0?.35:.24);
                if(k<3)spike(BONE,j(s*1.44,-1.65,z+.36),j(s*1.55,-1.29,z+.36),j(s*1.63,-1.03,z+.25),.23);
            }
            spike(BONE,j(s*1.3,-1.66,-5.95),j(s*1.48,-1.20,-6.07),j(s*1.40,-.89,-6.21),.27);
            eyes(s);antler(s);mane(s);whisker(s);
            // 侧颊的层叠龙甲、鼻端朝前的短角与触须根部的金环。
            spike(HORN,h(s*.97,-.12,-5.62),h(s*1.08,.28,-5.78),h(s*1.26,.78,-5.68),.26);
            for(int n=0;n<4;n++){
                double z=-4.97+n*.53;
                V a=h(s*1.49,-.24,z),b=h(s*1.59,-.36,z+.37);
                V tip=h(s*(1.98+.14*n),.16+n*.12,z+.74);
                spike(n%2==0?RIM:DARK,a,b,tip,.31);
            }
            for(int n=0;n<5;n++){
                double u=n*.54-.92;
                V src=h(s*2.61,u,-.92),tip=h(s*(3.74+.38*cos(u)),u+.43,-.65);
                spike(n%2==0?RIM:PLATE,src,h(s*3.32,u-.3,-1.81),tip,.38);
            }
            bar(GOLD,h(s*.48,.54,-3.12),h(s*.31,.08,-5.26),.103,.044);
            spike(EMBER,h(s*2.93,1.97,-1.9),h(s*3.55,2.28,-1.34),h(s*4.65,3.27,-.13),.22);
        }
        // 额头的鎏金竖菱和眉心的猩红印。
        face(h(0,2.56,-1.47),h(.75,1.40,-2.67),h(0,.40,-3.53),h(-.75,1.40,-2.67),GOLD,1.1);
        face(h(0,2.35,-1.86),h(.53,1.41,-2.81),h(0,.61,-3.49),h(-.53,1.41,-2.81),RUBY,1.2);
        face(h(0,1.99,-2.33),h(.18,1.4,-2.96),h(0,.87,-3.36),h(-.18,1.4,-2.96),CORE,1);
        spike(HORN,h(0,1.93,-1.1),h(0,3.07,-.48),h(0,4.18,1.23),.69);
        spike(RIM,h(0,-.14,-5.35),h(0,.18,-5.12),h(0,1,-3.28),.32);
        // 下颌与长髯同步摆动。
        for(int i=-2;i<=2;i++){
            double k=i*.4;
            tube(i%2==0?MANE:GOLD,FOUR,new double[]{.34,.31,.19,.015},
                j(k,-2.12,-5.3),j(k*1.32,-2.72,-5.05),j(k*1.61,-3.25,-4.13),
                j(k*2+.31*sin(t*.08+i),-3.69+.14*abs(i),-2.33+.23*cos(t*.09+i)));
        }
    }
    private void eyes(int s){
        face(h(.69*s,.34,-2.99),h(2.90*s,1.33,-2.05),h(2.64*s,.04,-2.32),h(1.12*s,-.14,-2.85),SHADE,.5);
        face(h(.72*s,.36,-3.15),h(2.85*s,1.22,-2.48),h(2.55*s,.13,-2.66),h(1.33*s,-.12,-3.06),EMBER,1.2);
        face(h(.91*s,.34,-3.20),h(2.66*s,1.06,-2.59),h(2.36*s,.21,-2.78),h(1.32*s,.01,-3.10),SUN,1.1);
        face(h(1.8*s,.77,-3.05),h(1.94*s,.51,-3.08),h(1.8*s,.12,-3.10),h(1.64*s,.26,-3.14),GUM,.40);
        // 斜眉、眉翎与颊骨。
        tube(GOLD,FOUR,new double[]{.14,.25,.16,.01},h(.62*s,.31,-3.13),h(2.01*s,1.01,-2.77),
            h(3.4*s,1.48,-1.91),h(4.67*s,2.6,-.69));
        tube(PLATE,FIVE,new double[]{.33,.57,.39,.015},h(.51*s,.81,-2.88),
            h(1.83*s,1.52,-2.44),h(3.22*s,1.98,-1.56),h(4.77*s,3.06,.1));
        spike(HORN,h(1.52*s,-.15,-2.93),h(2.86*s,.01,-2.29),h(4.27*s,.83,-1.07),.20);
        spike(PLATE,h(1.78*s,-.67,-2.46),h(3.07*s,-.57,-1.84),h(4.01*s,-.16,-1.19),.46);
    }
    private void antler(int s){
        V a=h(s*1.98,1.58,.07),b=h(s*2.71,2.95,.76),c=h(s*4.43,3.83,1.25),
            d=h(s*5.21,5.4,2.7),e=h(s*7.23,6.54,3.71),f=h(s*8.12,8.04,4.95);
        tube(HORN,SIX,new double[]{.83,.66,.5,.39,.21,.015},a,b,c,d,e,f);
        spike(HORN,mid(b,c,.42),h(3.19*s,5,1.25),h(3.46*s,6.44,1.33),.37);
        spike(HORN,mid(c,d,.31),h(6.18*s,4.5,1.91),h(7.08*s,5.14,1.15),.34);
        spike(HORN,d,h(5.14*s,6.84,2.41),h(5.69*s,8.17,2.55),.29);
        spike(HORN,e,h(8.13*s,6.75,3.24),h(8.88*s,7.53,2.9),.19);
        cuff(a,b,.46,.92,RIM);cuff(a,b,.67,.85,GOLD);
        bar(SUN,h(2.13*s,2.33,-.31),h(2.49*s,2.95,.09),.086,.054);
        spike(PLATE,h(s*2.13,1.14,.5),h(s*3.85,2.33,1.18),h(s*5.1,3.8,2.32),.88);
    }
    private void mane(int s){
        for(int i=0;i<7;i++){
            double a=i*.61-1.76;
            V base=h(s*(2.21+.35*cos(a)),a,-.7+.09*i);
            V middle=h(s*(3.73+.51*cos(a)),a*1.24,.21);
            V tip=h(s*(5.04+.48*cos(a)+.29*sin(t*.1+i)),a*1.97+.36*sin(t*.075+i*.45),2.2+.43*i);
            spike(i%2==0?MANE:PLATE,base,middle,tip,.74);
            bar(i%3==0?HORN:EMBER,middle.plus(0,.04,-.34),tip,.12,.011);
        }
        spike(MANE,h(1.4*s,-1.46,.2),h(s*2.43,-2.58,.6),h(s*3.9,-3.91,3.2),.64);
        spike(GOLD,h(1.76*s,-1.20,-1.55),h(s*2.85,-1.73,-.61),h(s*3.92,-2.96,1.4),.27);
    }
    private void whisker(int s){
        double wave=sin(t*.083+s*1.3);
        V[] keys={h(s*1.52,-.65,-5.82),h(s*2.6,-.71,-6.29),h(s*4.38,-1.26,-6.04),
            h(s*5.7,-.83+wave*.45,-5.1),h(s*6.69,.31+wave*.5,-3.55),
            h(s*(7.24+wave*.32),2.13+.66*wave,-2.65),h(s*(6.81+wave*.39),3.43+.65*wave,-2.43),
            h(s*5.73,3.16+.7*wave,-2.11)};
        V[] p=new V[22];double[] r=new double[p.length];
        for(int i=0;i<p.length;i++){p[i]=point(keys,i/3.0);r[i]=.158-.145*pow(i/21.0,1.7);}
        tube(GOLD,FOUR,r,p);
        tube(HAIR,FOUR,new double[]{.145,.11,.07,.014},h(s*1.37,-.73,-5.88),h(s*3.41,-1.1,-5.27),
             h(s*5.43,-1.85+wave*.32,-4.11),h(s*6.35,-2.4+.53*wave,-2.85));
    }

    // 龙息与吞天的星火分别由内向外、由外向内流动，终点固定在上下颌之间。
    private void gather(){
        V core=h(0,-1.36-jaw*.42,-5.32);
        double radius=min(core.y*.60,(.14+.58*wind)*(1+.07*sin(t*.50)));
        V[] last=null;
        for(int i=0;i<=5;i++){
            double a=(i/5.0-.5)*PI*.98, width=radius*cos(a);
            V[] next=ring(core.plus(0,radius*sin(a),0),RIGHT.mul(width),v(0,0,-width),EIGHT);
            if(i>0)join(last,next,move==4?SUN:EMBER,1);
            last=next;
        }
        spark(core.plus(0,0,-radius-.03),radius*1.52);
        for(int i=0;i<14;i++){
            double f=(t*.056+i*.381966)%1;
            if(move==3)f=1-f;
            double a=t*.091+i*2.4+f*1.8;
            double spread=(radius+.19+f*(move==4?.75:2.55))*wind;
            V star=core.plus(cos(a)*spread,sin(a)*spread,-.58-f*(move==4?4.4:2.72));
            if(star.y>.29)spark(star,(.105+.16*sin(f*PI))*wind);
        }
    }
    // 粗肩、肘刺和腕箍相互搭接，前臂与后掌各自屈伸。
    private void arm(V shoulder,V elbow,V wrist,V hand,int s,double r){
        V fore=wrist.sub(elbow).unit();
        V side=v(s,0,0),face=v(0,0,-1);
        V collar=mid(shoulder,elbow,.27);
        tube(SCALE,EIGHT,new double[]{1.36*r,1.76*r,1.18*r,1.27*r},
            shoulder,collar,mid(shoulder,elbow,.8),elbow);
        tube(DARK,EIGHT,new double[]{1.26*r,1.41*r,.88*r,.81*r,.98*r},
            elbow,mid(elbow,wrist,.27),mid(elbow,wrist,.73),wrist,hand);
        // 护肩和肘部的反向骨刺。
        for(int i=0;i<3;i++){
            V base=mid(shoulder,elbow,.12+.27*i);
            V tip=base.plus(s*r*(1.92-.28*i),r*(2.1-.21*i),.26*r);
            V ridge=mid(base,tip,.61).plus(.45*s*r,.52*r,-.81*r);
            spike(i==1?GOLD:PLATE,base,ridge,tip,.67*r);
            bar(i==1?SUN:EMBER,mid(base,ridge,.82).plus(0,0,-.26*r),tip,.13*r,.038);
            V dark=base.plus(0,-.14*r,-r*(1.60-.21*i));
            face(dark.plus(-.49*r,0,.15),dark.plus(0,-.88*r,-.12),dark.plus(.74*r,0,.19),
                dark.plus(.08,.62*r,.21),i==1?GOLD:DARK,1);
        }
        V spur=elbow.plus(s*2.47*r,1.51*r,.23*r);
        spike(HORN,elbow.plus(s*.55*r,0,0),elbow.plus(s*1.93*r,.36*r,0),spur,.52*r);
        for(int i=0;i<4;i++){
            V src=elbow.add(wrist.sub(elbow).mul(.18+.14*i));
            V tip=src.add(side.mul(r*(2.35-.26*i))).sub(fore.mul(r*(1.43-.12*i))).plus(0,.47*r,.08*r);
            spike(i%2==0?MANE:PLATE,src,mid(src,tip,.55).add(face.mul(.46*r)),tip,.39*r);
        }
        for(double j:new double[]{.42,.68,.92}){
            V p=mid(elbow,wrist,j);
            tube(j==.68?RIM:GOLD,EIGHT,new double[]{(1.5-.35*j)*r,(1.58-.4*j)*r},
                p.sub(fore.mul(.16*r)),p.add(fore.mul(.16*r)));
        }
        V seal=mid(elbow,wrist,.66).plus(0,0,-1.17*r);
        diamond(seal,.56*r,.83*r,GOLD);diamond(seal.plus(0,0,-.06),.33*r,.53*r,EMBER);
    }
    private void diamond(V center,double x,double y,int tile){
        face(center.plus(-x,0,0),center.plus(0,y,0),center.plus(x,0,0),center.plus(0,-y,0),tile,1);
    }
    private void hind(int s){
        V hip=(s<0?hipL:hipR);
        double y=sin(t*.043+s)*.71,k=cos(t*.041-1.4*s);
        V knee=v((22.1+.74*k)*s,13.12+y,4.81+k);
        V wrist=v((20.1-.42*k)*s,10.79+y,2.72+k);
        V hand=v((20.65-.54*k)*s,8.31+y,.78+k);
        arm(hip,knee,wrist,hand,s,1.26);
        talons(hand,s,1.22,.24+.14*k,0);
    }
    private void front(int s){
        double beat=sin(t*.059+s)*.47;
        V shoulder=head.plus(1.88*s,-.21,3.91);
        V elbow=v((7.09+beat*.49)*s,6.37+beat,1.05);
        V wrist=v(s*(8.75-beat*.13),5.28+beat,-1.63);
        V hand=v(9.75*s,4.85+beat,-3.84);
        double open=.15+.115*sin(t*.068+s);
        if(s>0&&move==1){
            V lift=v(10.52,8.39,-3.65),cast=THROW.plus(0,-1.54,1.34);
            hand=mid(hand,lift,charge);
            hand=mid(hand,cast,pitchHand);
            hand=mid(hand,v(5.93,4.94,-8.28),fling);
            hand=mid(hand,v(9.75,4.85+beat,-3.84),recover);
            wrist=mid(wrist,v(10.47,7.32,-1.01),charge);
            wrist=mid(wrist,v(8.19,5.31,-5.48),pitchHand);
            wrist=mid(wrist,v(7.4,4.71,-6.41),fling);
            wrist=mid(wrist,v(8.75-beat*.13,5.28+beat,-1.63),recover);
            elbow=mid(elbow,v(8.29,5.68,1.36),charge);
            elbow=mid(elbow,v(8.01,6.63,-1.22),pitchHand);
            elbow=mid(elbow,v(7.34,5.46,-2.2),fling);
            elbow=mid(elbow,v(7.09+beat*.49,6.37+beat,1.05),recover);
            open=charge*(1-recover);
        }else if(s<0){
            hand=hand.plus(sway*3.85,1.46*wind-.47,-3.06*wind);
            wrist=wrist.plus(sway*1.74,1.14*wind-.24,-1.78*wind);
        }
        arm(shoulder,elbow,wrist,hand,s,1.03);
        double grip=s==1&&move==1?ease(progress/.28)*(1-ease((progress-.69)/.18)):0;
        talons(hand,s,1.12+.14*grip,open,grip);
        if(s==1){
            if(move==1&&progress<.72){
                V center=hand.plus(0,1.54,-1.34);
                double catchBeat=clench();
                galaxy(center,.10+2.74*charge-.55*catchBeat);
                if(catchBeat>.01){
                    // 乳白的核光从每根爪的缝隙间透出，随后随松爪一起逸散。
                    for(int i=-2;i<=2;i++){
                        double x=i*.86+.41;
                        V root=hand.plus(x*.82,1.52,-2.88);
                        V tip=root.plus(x*.42,-.21+.19*abs(i),-1.72*catchBeat);
                        bar(CORE,root,tip,.082*catchBeat,.014);
                        spark(tip,.21*catchBeat);
                    }
                }
            }else if(move!=1)spark(hand.plus(0,.21,-1.67),.23+.09*sin(t*.21));
        }
    }
    private double clench(){
        return move==1?ease((progress-.48)/.12)*(1-ease((progress-.65)/.07)):0;
    }
    // 掌心朝向镜头。掌骨、第二指节、角鞘和向内回扣的金爪随握星动作张开。
    private void talons(V palm,int s,double r,double open,double grip){
        tube(PLATE,EIGHT,new double[]{.79*r,1.22*r,1.32*r,.87*r},
            palm.plus(0,.64*r,.82*r),palm.plus(0,.21*r,.51*r),palm,palm.plus(0,-.45*r,-.63*r));
        diamond(palm.plus(0,0,-.97*r),.65*r,.91*r,RIM);
        diamond(palm.plus(0,0,-1.01*r),.4*r,.62*r,GOLD);
        diamond(palm.plus(0,0,-1.07*r),.2*r,.36*r,RUBY);
        for(int i=-2;i<=2;i++){
            int k=abs(i);
            double bend=.9+.10*sin(t*.095+i*.86+s),spread=.98+.16*open;
            V base=palm.plus(s*i*.46*r,.13*r,-.17*r);
            V a=palm.plus(s*i*.84*r*spread,(-.96+.49*k)*r,(-1.31+.30*k)*r);
            V b=palm.plus(s*i*1.19*r*spread,(-1.72+.53*k)*r,(-2.02+.35*k)*r);
            V c=palm.plus(s*i*1.28*r*spread,(-2.53+.68*k)*r,(-2.59+.45*k)*r);
            V tip=palm.plus(s*i*(1.02-.21*open)*r,(-3.15+.66*k)*r*bend,(-2.24+.36*k)*r);
            if(grip>0){
                double curl=clench(),angle=i*.82;
                double x=sin(angle),y=cos(angle);
                a=mid(a,palm.plus(x*r*1.80,r*(1.12-1.74*y),-1.15*r),grip);
                b=mid(b,palm.plus(x*r*(2.28-.25*curl),r*(1.64-2.16*y+.25*curl),(-1.12-1.03*curl)*r),grip);
                c=mid(c,palm.plus(x*r*(2.54-.74*curl),r*(2.15-2.99*y+.68*curl),(-1.21-1.43*curl)*r),grip);
                V openTip=palm.plus(x*r*2.33,r*(3.06-3.47*y),-1.74*r);
                V clawTip=palm.plus(i*r*.56,r*(.64+.71*k),(-2.66+.03*k)*r);
                tip=mid(tip,mid(openTip,clawTip,curl),grip);
            }
            tube(i%2==0?DARK:PLATE,FIVE,new double[]{.56*r,.48*r,.36*r},base,a,b);
            V dir=b.sub(a).unit();
            tube(RIM,FIVE,new double[]{.52*r,.46*r},a.add(dir.mul(.24*r)),a.add(dir.mul(.42*r)));
            tube(HORN,FIVE,new double[]{.42*r,.28*r,.015},b,c,tip);
            bar(SUN,b.plus(0,0,-.32*r),c.plus(0,0,-.26*r),.106*r,.055*r);
        }
    }
    private static final V NORTH=v(0,.89,.46),EYE=v(0,.46,-.89);
    private V orbit(V c,double angle,double radius,double depth){
        return c.plus(cos(angle)*radius,0,0).add(NORTH.mul(sin(angle)*radius)).add(EYE.mul(depth));
    }
    private void galaxy(V c,double r){
        double spin=t*.137+.56*clench();
        // 四条旋臂在星核处汇合，暗边与发光尘带各自有厚度。
        for(int arm=0;arm<4;arm++){
            double a=spin+arm*TAU/4;
            V left=null,right=null,hot=null;
            for(int i=0;i<=18;i++){
                double f=i/18.0,ang=a+f*4.66,rad=r*(.17+.87*f);
                double fade=(1-f*f)*(.55+.06*sin(i+arm));
                V edge=orbit(c,ang+fade,rad+.028*r,-.05*r*arm);
                V edge2=orbit(c,ang-fade*.93,rad,-.05*r*arm);
                V vein=orbit(c,ang+fade*.33,rad,.008*r-.05*r*arm);
                if(i>0){
                    face(left,edge,edge2,right,arm%2==0?RUBY:MANE,1);
                    face(left,edge,vein,hot,i<9?SUN:i>15?RUBY:EMBER,1);
                }
                left=edge;right=edge2;hot=vein;
            }
            for(int i=0;i<33;i++){
                double seed=i*37.179+arm*73.89,f=(i+.23)/33,angle=a+f*4.66+.34*sin(seed);
                V star=orbit(c,angle,r*(.17+f+.11*cos(seed*1.7)),r*(.09+.1*sin(seed*6+t*.07)));
                double size=r*(.02+.021*(1+cos(t*.12+seed)));
                if(i%8==0)spark(star,size*3.48);else diamond(star,size,size,i%3==0?CORE:SUN);
            }
        }
        for(int i=0;i<2;i++){
            V[] ring=new V[25];double[] widths=new double[25];
            for(int k=0;k<=24;k++){
                double a=k*TAU/24+spin*.41+i*PI*.5;
                double offset=sin(a+i*1.7+t*.024);
                ring[k]=orbit(c,a,r*(1.06-.41*abs(offset)),r*offset*.77);
                widths[k]=r*.012;
            }
            tube(i==0?SUN:EMBER,FOUR,widths,ring);
        }
        // 中心留有暗盘，外围是灼热的双环和立体星核。
        for(int k=0;k<22;k++){
            double a=k*TAU/22,b=(k+1)*TAU/22;
            for(int i=0;i<3;i++){
                double inner=r*(i==0?.08:i==1?.27:.37),outer=r*(i==0?.27:i==1?.37:.44);
                face(orbit(c,a,inner,.18*r),orbit(c,b,inner,.18*r),orbit(c,b,outer,.18*r),
                    orbit(c,a,outer,.18*r),i==0?(clench()>.5?SUN:SHADE):i==1?CORE:(clench()>.25?SUN:EMBER),1);
            }
        }
        V core=c.add(EYE.mul(.2*r));
        V[] prev=null;
        for(int i=0;i<=5;i++){
            double a=(i/5.0-.5)*PI*.98,rad=r*(.205+.132*clench())*cos(a);
            V[] next=ring(core.plus(0,r*(.205+.132*clench())*sin(a),0),RIGHT.mul(rad),v(0,0,-rad),EIGHT);
            if(i>0)join(prev,next,i==3?CORE:SUN,1);
            prev=next;
        }
        spark(core.plus(0,0,-(.24+.13*clench())*r),(.64+.21*clench())*r);
    }
    private V flight(double q){
        return mid(THROW,aim,q).plus(0,18*q*(1-q),0);
    }
    private void launch(){
        double q=min(1,max(0,(progress-.72)/.28)),r=2.84*(1-.87*ease((q-.81)/.19));
        V core=flight(q);
        galaxy(core,r);
        // 每一道尾迹采样同一条抛物线，长度受释放时间限制。
        for(int k=0;k<5;k++){
            V[] line=new V[13];double[] radii=new double[13];
            for(int i=0;i<=12;i++){
                double f=i/12.0,lag=min(q,.46)*f,depth=k*TAU/5+t*.15-f*4.7;
                line[i]=orbit(flight(q-lag),depth,r*(.52+.61*f),.6*cos(depth));
                radii[i]=max(.012,(1-f)*(.086+.11*(k%2)));
                if((i+k)%3==0)spark(line[i].plus(.37*sin(i*4),.6*cos(k+i*8),0),.11+.11*(1-f));
            }
            if(q>.005)tube(k%2==0?SUN:EMBER,FOUR,radii,line);
        }
    }
    private void spark(V center,double r){
        V a=center.plus(0,-r,0),b=center.plus(r*.1,0,0),c=center.plus(0,r,0),d=center.plus(-r*.1,0,0);
        face(a,b,c,d,CORE,1);
        face(center.plus(0,-.09*r,0),center.plus(.80*r,0,0),center.plus(0,.09*r,0),center.plus(-.80*r,0,0),CORE,1);
    }
}
