package fanshen.mine;

import java.util.Arrays;

/** 单位是模型像素，下为正 Y，面向负 Z。仅在建模时计算棱柱法线和面朝向。 */
final class RegaliaMesh {
    static final int STRIDE=18;
    static final int INK=0, DEEP=1, SCALE=2, RIM=3, BRASS=4, GOLD=5, LIT=6, SILK=7, GEM=8, HORN=9, BAND=10,
        MARK=11, BLOOD=12, CUT=13, HEM=14, DARK=15;
    record Set(float[] face,float[] guard,float[] coat,float[] right,float[] left,
               float[] rightBoot,float[] leftBoot,float[] robe,float[] wheel,float[] charms,float[] edge){}
    record V(double x,double y,double z){
        V minus(V q){return new V(x-q.x,y-q.y,z-q.z);}
        V cross(V q){return new V(y*q.z-z*q.y,z*q.x-x*q.z,x*q.y-y*q.x);}
        double dot(V q){return x*q.x+y*q.y+z*q.z;}
        V unit(){
            double r=Math.sqrt(dot(this));
            if(!(r>.000001))throw new IllegalArgumentException("退化面");
            return new V(x/r,y/r,z/r);
        }
    }
    static final class Tool {
        private float[] raw=new float[STRIDE*64];
        private int pos;
        private void vertex(V v){raw[pos++]=(float)(v.x/16);raw[pos++]=(float)(v.y/16);raw[pos++]=(float)(v.z/16);}
        void face(int tile,V center,V a,V b,V c,V d){
            V n=b.minus(a).cross(c.minus(a)).unit();
            if(n.dot(a.minus(center))<0){V v=b;b=d;d=v;n=b.minus(a).cross(c.minus(a)).unit();}
            if(pos+STRIDE>raw.length)raw=Arrays.copyOf(raw,raw.length*2);
            vertex(a);vertex(b);vertex(c);vertex(d);
            raw[pos++]=(float)n.x;raw[pos++]=(float)n.y;raw[pos++]=(float)n.z;
            raw[pos++]=tile;
            raw[pos++]=(float)Math.min(1,.86-.13*n.z-.16*n.y-.03*n.x);
            raw[pos++]=tile==LIT?14:tile==GEM?10:tile==GOLD?6:tile==RIM?5:1;
        }
        void solid(int tile,V a,V b,V c,V d,V e,V f,V g,V h){
            V center=new V((a.x+b.x+c.x+d.x+e.x+f.x+g.x+h.x)/8,(a.y+b.y+c.y+d.y+e.y+f.y+g.y+h.y)/8,(a.z+b.z+c.z+d.z+e.z+f.z+g.z+h.z)/8);
            face(tile,center,a,b,c,d);face(tile,center,e,f,g,h);
            face(tile,center,a,b,f,e);face(tile,center,b,c,g,f);
            face(tile,center,c,d,h,g);face(tile,center,d,a,e,h);
        }
        /** 上下截面可以移动和收窄，保留厚度，避免镜头绕到侧面时只剩一张片。 */
        void taper(int mat,double y,double x,double z,double w,double d,double yy,double xx,double zz,double ww,double dd){
            if(yy==y||Math.min(Math.min(w,d),Math.min(ww,dd))<=0)throw new IllegalArgumentException("截面尺寸错误");
            w/=2;d/=2;ww/=2;dd/=2;
            solid(mat,new V(x-w,y,z-d),new V(x+w,y,z-d),new V(x+w,y,z+d),new V(x-w,y,z+d),
                new V(xx-ww,yy,zz-dd),new V(xx+ww,yy,zz-dd),new V(xx+ww,yy,zz+dd),new V(xx-ww,yy,zz+dd));
        }
        void box(int mat,double x,double y,double z,double width,double height,double depth){
            taper(mat,y-height/2,x,z,width,depth,y+height/2,x,z,width,depth);
        }
        // 正视图轮廓拉成有截面的嵌片。四点沿周缘排序。
        void bevel(int m,double z,double thick,double x1,double y1,double x2,double y2,double x3,double y3,double x4,double y4){
            double b=z+thick;
            solid(m,new V(x1,y1,z),new V(x2,y2,z),new V(x3,y3,z),new V(x4,y4,z),
                new V(x1,y1,b),new V(x2,y2,b),new V(x3,y3,b),new V(x4,y4,b));
        }
        void jewel(int mat,double x,double y,double z,double w,double h,double depth){
            bevel(mat,z,depth,x,y-h,x+w,y,x,y+h,x-w,y);
        }
        void beam(int mat,double x1,double y1,double x2,double y2,double z,double width,double d){
            double len=Math.hypot(x2-x1,y2-y1),nx=width*.5*(y2-y1)/len,ny=width*.5*(x1-x2)/len;
            bevel(mat,z,d,x1+nx,y1+ny,x2+nx,y2+ny,x2-nx,y2-ny,x1-nx,y1-ny);
        }
        void orbit(int m,int count,double r,double width,double z,double thick,int n0,int n1){
            for(int i=n0;i<n1;i++){
                double f=Math.PI*2*i/count,g=Math.PI*2*(i+1)/count;
                double s=r-width;
                bevel(m,z,thick,Math.sin(f)*r,Math.cos(f)*r,Math.sin(g)*r,Math.cos(g)*r,
                    Math.sin(g)*s,Math.cos(g)*s,Math.sin(f)*s,Math.cos(f)*s);
            }
        }
        float[] bake(){float[] out=Arrays.copyOf(raw,pos);pos=0;return out;}
    }
    static Set make(int d){
        if(d<0||d>4)throw new IllegalArgumentException("未知界主");
        Tool t=new Tool();
        crown(t,d);float[] face=t.bake();
        pendant(t,d);float[] guard=t.bake();
        vest(t,d);float[] coat=t.bake();
        arm(t,d,-1);float[] right=t.bake();
        arm(t,d,1);float[] left=t.bake();
        boot(t,d,-1);float[] rightBoot=t.bake();
        boot(t,d,1);float[] leftBoot=t.bake();
        robe(t,d);float[] robe=t.bake();
        wheel(t,d);float[] wheel=t.bake();
        charms(t,d);float[] charms=t.bake();
        blade(t,d);float[] edge=t.bake();
        return new Set(face,guard,coat,right,left,rightBoot,leftBoot,robe,wheel,charms,edge);
    }
    // 帽沿下方保留原来的脸和眼睛。冠侧轮廓和佩饰按各界图记塑形。
    static void crown(Tool t,int d){
        double w=d==4?8.85:10.4,z=d==4?-4.4:-5.25;
        t.box(DEEP,0,-7.13,0,w,3.18,w);
        t.box(BAND,0,-8.67,0,w+.38,.62,w+.35);
        t.box(BRASS,0,-5.61,0,w+.16,.34,w+.17);
        t.box(SCALE,0,-9.09,0,w-1.4,.55,w-1.5);
        // 压住原盔背后的亮铁面，耳侧和正面仍露出原生物的眼睛与皮肤。
        if(d!=4){
            t.box(DEEP,0,-3.12,4.81,10.18,5.08,1.13);
            t.box(BAND,0,-1.08,5.28,10.37,.88,.58);
            t.jewel(BRASS,0,-3.12,5.32,2.84,2.55,.51);
            t.jewel(MARK,0,-3.12,5.8,2.01,1.93,.25);
            for(int side:new int[]{-1,1}){
                t.box(DEEP,side*4.91,-3.16,.58,.72,5,7.86);
                t.box(GOLD,side*5.31,-2.04,2.63,.36,.35,4.48);
                t.box(BRASS,side*5,-6.29,-4.9,.81,2.03,.84);
                t.bevel(BAND,-5.22,.68,side*5.08,-5.67,side*5.12,-1.63,side*4.23,-.55,side*3.8,-5.76);
            }
        }
        // 额心印。最亮的面很小，保留光影下的暗部和体积。
        t.jewel(GOLD,0,-8.59,z-.57,2.9,3.3,1.1);
        t.jewel(INK,0,-8.55,z-.86,2.18,2.53,.34);
        t.jewel(d==1?BLOOD:GEM,0,-8.5,z-1.14,1.46,2.02,.33);
        t.jewel(LIT,0,-8.5,z-1.28,.42,1.42,.21);
        for(int sign:new int[]{-1,1}){
            t.bevel(SCALE,z-.36,1,sign*5.35,-8.64,sign*1.2,-7.8,sign*.34,-5.05,sign*4.7,-5.95);
            t.beam(GOLD,sign*.5,-5.14,sign*4.7,-6.02,z-.61,.35,.41);
            t.box(BRASS,sign*(w-.26)/2,-4.3,.4,1.13,4.4,5.6);
            t.box(DEEP,sign*(w+.42)/2,-4.25,.4,.52,3.66,5.13);
            t.jewel(GOLD,sign*(w+.14)/2,-3.1,z+.55,1.01,2.7,1.64);
            t.jewel(SCALE,sign*(w+.24)/2,-3.12,z+.41,.65,1.92,.42);
            switch(d){
                case 0->{
                    // 三叉海冠，外侧向后上方撇出，金色鳍尖与双重铜绿帽檐。
                    t.taper(DEEP,-7,4.1*sign,-.7,3.8,6,-12,7.42*sign,1.9,1.72,2.45);
                    t.taper(RIM,-11.98,7.42*sign,1.9,1.75,2.48,-15.05,8.95*sign,3.83,.35,.51);
                    t.taper(GOLD,-7.8,5.11*sign,-3.05,.9,.9,-12.26,7.74*sign,.75,.61,.91);
                    t.taper(SCALE,-7.3,4.51*sign,-3.45,1.45,1.15,-12.72,4.93*sign,-1.4,.39,.55);
                    t.bevel(SCALE,-2.67,2.25,sign*4.38,-2.46,sign*5.65,-6.12,sign*8.7,-8.8,sign*7.29,-4.42);
                    t.beam(GOLD,sign*5.8,-5.88,sign*8.59,-8.75,-2.88,.43,.68);
                    t.box(MARK,sign*5.61,-5.25,1.9,.65,2.05,2.78);
                }
                case 1->{
                    t.taper(CUT,-6,4.45*sign,.56,3.7,5.34,-10,7.8*sign,-.4,3.02,4.1);
                    t.taper(BRASS,-10.02,7.81*sign,-.4,3.12,4.1,-12,8.36*sign,-1.78,2.9,2.8);
                    t.taper(HORN,-12,8.36*sign,-1.78,2.9,2.8,-16,7.24*sign,-3.8,.64,.73);
                    t.box(BLOOD,sign*5.18,-6.41,-2.21,1.82,4.23,4);
                    t.bevel(BRASS,-5.5,1.2,sign*4.1,-5.1,sign*6.8,-6.2,sign*5.2,-1.04,sign*4.2,-.8);
                }
                case 2->{
                    // 冰角向外分三叉，和狩猎弓相互区分。
                    t.taper(RIM,-6.2,4*sign,1.15,3.22,3.15,-10.6,7.6*sign,1.87,1.43,1.8);
                    t.taper(GEM,-10.6,7.6*sign,1.87,1.43,1.8,-16.4,8.1*sign,3.48,.28,.46);
                    t.taper(RIM,-9.27,6.31*sign,1.74,1.38,1.54,-13.5,11.68*sign,2.34,.37,.55);
                    t.taper(SCALE,-8.41,4.71*sign,-2.17,2.55,2.36,-14,3.21*sign,-2.82,.31,.34);
                    t.bevel(HORN,-4.83,1.32,sign*4.36,-3.5,sign*7.4,-6.31,sign*6.8,-2.87,sign*4.35,-.63);
                }
                case 3->{
                    t.box(CUT,sign*4.1,-8.3,.66,3.7,4.12,7.23);
                    t.box(DARK,sign*5,-10.63,1.33,2.46,3.2,3.55);
                    t.box(BLOOD,sign*5,-11.39,1.33,2.82,.75,3.85);
                    t.box(RIM,sign*5,-12.22,1.31,1.72,.41,2.49);
                    t.bevel(DEEP,-5.92,2.5,sign*4.57,-3.04,sign*7.41,-6.33,sign*7.42,-1.4,sign*4.57,.71);
                    t.beam(GEM,sign*4.8,-2.53,sign*7.2,-5.54,-6.04,.62,.28);
                }
                case 4->{
                    t.taper(DEEP,-6.43,4.4*sign,1.2,2.11,3.11,-11,6.65*sign,2.31,2.43,2.74);
                    t.taper(HORN,-11,6.65*sign,2.31,2.45,2.75,-14.22,4.43*sign,3.14,.47,.45);
                    t.bevel(GOLD,-1,1.56,sign*4.09,-6.52,sign*5.28,-7,sign*9.32,-12,sign*6.12,-6.35);
                    t.bevel(SCALE,-2,1.38,sign*5.06,-3.9,sign*7.14,-5.84,sign*7,-.55,sign*5.94,1.72);
                    t.jewel(LIT,sign*6.33,-2.96,-2.24,.51,1.13,.38);
                }
            }
        }
        switch(d){
            case 0->{
                t.taper(BRASS,-9.08,0,-2.8,3.9,2.95,-15.65,0,-.76,.48,.69);
                t.jewel(GOLD,0,-13.18,-2.64,1.61,3.14,1.18);
                t.jewel(GEM,0,-13.18,-2.89,1,2,.4);
                t.jewel(LIT,0,-13.18,-3.13,.38,1.3,.41);
                t.box(SCALE,0,-.71,-4.32,4.27,1.54,1.64);
                t.box(BRASS,0,-.18,-4.52,4.83,.54,1.72);
            }
            case 1->{t.taper(HORN,-8.14,0,-1.4,3.73,4.4,-15.3,0,6.78,.6,1.7);
                t.box(BLOOD,0,-1.02,-4.9,6.13,2,1.2);}
            case 2->{t.jewel(GEM,0,-12.84,-3.73,1.75,4,2.11);t.jewel(LIT,0,-13.1,-3.9,.45,2.42,.34);}
            case 3->{t.jewel(BLOOD,0,-11,0,3.8,4.87,3.3);t.jewel(LIT,0,-11.44,-.38,1.21,3.53,.91);
                t.box(DARK,0,-1.13,-4.6,7.9,2.53,2.1);for(int x=-2;x<=2;x++)t.box(GEM,1.25*x,-1.21,-5.72,.59,1.58,.44);}
            case 4->{t.jewel(GOLD,0,-11,1.2,2.28,3.88,1.2);t.jewel(LIT,0,-11.2,.83,1.36,2.7,.61);}
        }
    }
    static void pendant(Tool t,int d){
        // 佩饰以胸前锁扣为原点单独摆动。
        t.box(BRASS,0,.35,0,.58,1.44,.58);
        switch(d){
            case 0->{
                t.taper(GOLD,.77,0,0,1.84,1.66,1.38,0,0,3.47,2.46);
                t.taper(BRASS,1.37,0,0,3.48,2.5,3.91,0,0,4.47,3.36);
                t.box(BAND,0,4,0,5.02,.65,3.8);
                t.box(GOLD,0,4.35,0,5.32,.31,4.1);
                t.box(DARK,0,4.51,0,4.18,.12,3.13);
                t.box(LIT,0,4.84,0,.81,.95,.78);
                t.jewel(DEEP,0,2.76,-1.75,1.16,1.21,.53);
                t.jewel(LIT,0,2.78,-1.89,.41,.68,.26);
            }
            case 1->{t.jewel(GOLD,0,2.72,-1,1.87,2.51,1.69);t.jewel(BLOOD,0,2.72,-1.32,1.32,1.99,.51);}
            case 2->{t.jewel(GEM,0,2.07,-.83,1.39,2.66,1.49);t.jewel(LIT,0,2.47,-1.03,.27,1.85,.29);}
            case 3->{t.box(BAND,0,2,0,4,3.48,1.24);t.box(INK,0,2,-.64,3.08,2.75,.46);
                for(int i=-1;i<=1;i++)t.box(GEM,i*.85,2,-1,.36,2.28,.34);}
            case 4->{t.jewel(GOLD,0,2.8,-1.03,2.49,2.55,1.61);t.jewel(DARK,0,2.8,-1.26,2,2,.38);
                t.jewel(LIT,0,2.8,-1.53,.56,1.8,.34);}
        }
    }
    static void vest(Tool t,int d){
        t.taper(DEEP,.12,0,0,8.66,5.98,6.11,0,.18,8.49,5.36);
        t.box(BAND,0,.66,0,8.85,1.01,6.19);
        t.box(CUT,0,7.58,0,8.71,3.18,5.12);
        for(int s:new int[]{-1,1}){
            t.bevel(SCALE,-3.26,1.25,.05*s,3.48,4.24*s,.69,4.37*s,3.07,.06*s,5.42);
            t.beam(GOLD,.07*s,3.44,4.24*s,.58,-3.41,.38,.49);
            t.bevel(DEEP,-3.12,1.02,.22*s,6.0,4.23*s,3.39,4.13*s,5.64,.27*s,8.21);
            t.beam(RIM,.19*s,8.07,4.15*s,5.54,-3.38,.28,.51);
            t.beam(GOLD,3.8*s,4.42,.87*s,2.12,-3.59,.37,.31);
            t.box(BRASS,3.16*s,9.74,-2.64,.68,1.48,.49);
        }
        t.box(INK,0,9.96,.1,9.05,2.27,5.68);
        t.box(BAND,0,10.84,.1,9.27,.66,5.88);
        t.box(GOLD,0,9.21,-2.89,8.67,.3,.36);
        t.jewel(BRASS,0,10.16,-3.33,1.73,1.31,.68);
        t.jewel(GEM,0,10.16,-3.53,1,1,.31);
        t.box(BRASS,0,1.54,-3.55,1.32,1.09,1.81);
        t.box(LIT,0,1.44,-4.56,.63,.62,.25);
        if(d==4)for(int s:new int[]{-1,1}){
            t.bevel(SILK,-3.05,1,2.64*s,10.58,4.31*s,10.58,4.53*s,18.32,3.2*s,16.84);
            t.beam(GOLD,2.98*s,10.74,4.38*s,17.8,-3.24,.22,.27);
            t.jewel(GEM,3.9*s,18.92,-3.1,.49,1.21,.71);
        }
        if(d==2){
            // 箭袋和露出的尾羽固定在背骨，右肩摆弓时也不会漂到弦的前面。
            t.taper(HEM,6,-1,3.87,2.71,2.28,-2.41,-5.3,4.16,3.18,2.29);
            for(int i=0;i<3;i++){
                double x=-4.7-i*1.12,y=-7-i*.82;
                t.beam(HORN,x+1.22,-2.23,x,y,3.22,.28,.4);
                t.taper(i==1?GEM:RIM,y+.4,x,3.48,.58,.88,y-1.89,x-.65,3.51,1.31,1.08);
            }
        }
        if(d==3)for(int s:new int[]{-1,1}){
            // 斜背排烟管从肩外侧抬起。把高亮留给炉膛和通风口。
            double x=s*6.65;
            t.taper(DARK,8,s*3.25,3.55,2.68,3.22,-5.48,x,4.02,2.15,2.51);
            t.box(BAND,x,-5.73,4.02,2.79,.83,2.95);
            t.box(INK,x,-6.54,4.02,2.36,1.24,2.63);
            t.box(BLOOD,x,-7.22,4.02,2.59,.41,2.66);
            t.box(GEM,x,-7.45,4.02,1.72,.16,1.64);
            for(int i=0;i<3;i++)t.box(BLOOD,s*3.18,6.1+i*.94,-3.42,1.27,.43,.28);
        }
    }
    static void arm(Tool t,int d,int s){
        double a=d<=1?1:0,z=d<=1?2.36:1.4,w=d<=1?4.52:2.66;
        double x=s*a;
        // 立体叠甲固定在上臂骨，挥刀和拉弓时不会横跨躯干。
        t.taper(INK,-2.43,x,0,w+.4,2*z+.31,1.85,x,0,w+.46,2*z+.27);
        t.taper(BAND,-2.88,x,0,w+.61,2*z+.54,-1.96,x,0,w+1.67,2*z+1.03);
        t.taper(SCALE,-2.14,x,0,w+1.52,2*z+.93,.89,x+s*.89,0,w+2,2*z+1.62);
        t.box(GOLD,x+s*.89,.94,0,w+2.03,.42,2*z+1.77);
        t.taper(DEEP,1.03,x+s*.89,.06,w+1.88,2*z+1.69,2.88,x+s*1.12,.06,w+1.32,2*z+1.22);
        t.box(RIM,x+s*1.13,2.84,.05,w+1.48,.39,2*z+1.34);
        t.jewel(BRASS,x+s*.9,.22,-z-1.04,1.21,1.77,.62);
        t.jewel(GEM,x+s*.9,.23,-z-1.25,.74,1.18,.4);
        t.taper(d==3?CUT:d==2?HORN:SCALE,-1.1,x+s*(w*.4),.41,2.22,3.48,-4.87,x+s*(w*.69+1.87),1.93,.44,.72);
        t.taper(GOLD,-1.15,x+s*(w*.4+.53),-1.14,.63,.54,-4.9,x+s*(w*.69+2.03),1.37,.32,.32);
        if(d==1&&s==1){
            for(int i=0;i<3;i++){
                t.taper(i==0?BRASS:CUT,-.69-i,x+s*.61,.9,4.32-i*.35,4,
                    -3.43-i,x+s*(2.2+i*.6),1.2,3.11-i*.33,3.04);
                t.box(i==0?GOLD:RIM,x+s*(3.27+i*.55),-2.97-i,.01,.62,.54,2.8);
            }
        }
        if(d==2){
            for(int i=0;i<2;i++)t.taper(i==0?SCALE:HORN,-1.34,x+s*1.56,i+.24,2.1,1.37,-4.09-i*2,x+s*(3.7-i),2.72+i,.21,.25);
        }
        if(d==3){
            t.box(CUT,x+s*1.28,.14,.29,6.3,4.82,6.45);
            t.box(BAND,x+s*1.28,-2.23,.29,6.61,.61,6.72);
            t.box(DARK,x+s*1.28,.33,-3.01,5.76,3.12,.66);
            for(int i=-2;i<=2;i++)t.box(i%2==0?GEM:BLOOD,x+s*1.28+i*.93,.25,-3.47,.43,2.17,.22);
        }
        double y=d==4?17:6.85;
        t.box(DEEP,x,y,0,w+.2,3.25,2*z+.24);
        for(int sign:new int[]{-1,1})t.box(sign==1?GOLD:BAND,x,y+sign*1.68,0,w+.52,.47,2*z+.55);
        t.box(MARK,x,y,-z-.21,w-.43,2.45,.45);
    }
    static void boot(Tool t,int d,int s){
        double w=d==4?2.31:d<=1?4.1:2.46;
        double z=d<=1?2.38:1.31;
        // 靴筒之外的斜护片留出腿中心的距离，避免迈步时互穿。
        double y=d==4?24:8.43;
        double outer=s*(d<=1?.48:.14);
        t.box(DEEP,outer,y,0,w+.43,3.18,z*2+.37);
        t.box(BAND,outer,y-1.55,0,w+.58,.54,z*2+.58);
        t.box(RIM,outer,y+1.69,0,w+.51,.41,z*2+.52);
        t.jewel(GOLD,outer,y-.69,-z-.46,w*.25,1.64,.57);
        if(d!=4){
            t.taper(SILK,-.85,s*.27,0,4.18,5.31,3.46,s*.95,.03,4.81,5.82);
            t.box(HEM,s*.95,3.54,.03,4.87,.55,5.91);
            t.bevel(SCALE,-3.38,.92,s*.9,-.43,s*2.66,-.43,s*3.14,4.37,s*1.29,3.45);
        }
    }
    static void robe(Tool t,int d){
        double h=d==4?22:d==2?16:18;
        for(int i:new int[]{-1,1}){
            t.taper(SILK,0,i*2.2,.16,4.59,.74,h,i*3.28,2.47,5.19,.88);
            t.taper(HEM,0,i*4.17,.49,.76,.78,h,i*5.67,2.84,.77,1);
            t.taper(BAND,h-1.74,i*3.16,2.98,5.18,.41,h-.95,i*3.27,3.15,5.09,.36);
            t.taper(GOLD,h-.83,i*3.17,3.07,5.34,.39,h-.44,i*3.35,3.23,5.12,.34);
            t.jewel(BRASS,i*2.98,h-.12,2.75,.93,1.75,.71);
        }
        t.jewel(GOLD,0,5.23,1.05,3.54,3.43,1.19);
        t.jewel(MARK,0,5.23,2.18,2.91,2.88,.24);
    }
    static void wheel(Tool t,int d){
        // 只占据头颅外缘的断环，左右故意留缺口以读出持械手的姿势。
        int n=32;
        if(d==1){
            // 赤砂刑官用两片断日，留出中央空隙。日芒不跨过持械的手。
            for(int i:new int[]{0,16}){
                t.orbit(BRASS,n,10.65,1.35,.05,.9,i+3,i+13);
                t.orbit(GOLD,n,11.07,.35,-.28,.93,i+3,i+13);
            }
            for(int s:new int[]{-1,1})for(int j=-2;j<=2;j++){
                double f=j*Math.PI/7;
                double x=Math.cos(f)*10*s,y=Math.sin(f)*10;
                t.beam(CUT,x*.99,y*.99,x*1.28,y*1.28,-.09,1.51,1.45);
                t.jewel(j==0?GEM:GOLD,x*1.23,y*1.23,-.43,.81,1.19,.63);
            }
            return;
        }
        if(d==2){
            // 六片冰翼从背后向外散开。
            for(int s:new int[]{-1,1})for(int i=-1;i<=1;i++){
                double x=s*(i==0?13.37:10),y=-i*9.5;
                t.bevel(SCALE,.55,.94,s*4,-1-y*.12,s*8,y*.4-1.64,x,y,s*8,y*.4+1.64);
                t.beam(RIM,s*6,0,x,y,-.16,.42,.75);
                t.jewel(LIT,x,y,-.31,.46,.81,.39);
                t.jewel(GEM,x*.77,y*.77,-.29,.58,.95,.63);
            }
            return;
        }
        if(d==3){
            t.orbit(DARK,12,11.71,1.86,.14,.83,0,12);
            t.orbit(BLOOD,12,10.65,.55,-.27,.69,0,12);
            for(int i=0;i<12;i++){
                double a=i*Math.PI/6,x=11*Math.sin(a),y=11*Math.cos(a);
                t.box(CUT,x,y,.58,2.44,2.49,1.81);
                t.jewel(i%2==0?GEM:BRASS,x,y,-.74,.69,.72,.49);
            }
            return;
        }
        for(int i=0;i<n;i+=8){
            t.orbit(BRASS,n,11.12,.54,0,.63,i+1,i+7);
            t.orbit(d==2?RIM:GOLD,n,10.55,.24,-.13,.46,i+2,i+6);
        }
        for(int i=0;i<8;i++){
            double f=i*Math.PI/4,x=Math.cos(f)*10.85,y=Math.sin(f)*10.85;
            if((i&1)==0){t.jewel(BRASS,x,y,-.33,1.55,2.37,1);
                t.jewel(GEM,x,y,-.58,.91,1.47,.44);}
            else t.jewel(LIT,x,y,-.28,.51,.84,.65);
        }
        if(d==4){
            t.orbit(RIM,24,12.53,.23,.7,.4,0,24);
            for(int i=0;i<4;i++){
                double a=i*Math.PI*.5+.44,x=12.4*Math.sin(a),y=12.4*Math.cos(a);
                t.jewel(GOLD,x,y,-.45,1.75,3.24,.92);
                t.jewel(DARK,x,y,-.64,1.26,2.12,.46);
                t.jewel(LIT,x,y,-.79,.52,1.09,.38);
            }
        }
    }
    static void charms(Tool t,int d){
        for(int i:new int[]{-1,1}){
            double x=i*(d==3?11.46:d==2?9.4:10.7);
            t.box(BRASS,x,-.32,0,.45,3.64,.48);
            if(d==0){
                t.taper(GOLD,1.2,x,0,1.23,1.22,3.67,x,0,2.34,2.05);
                t.box(BRASS,x,3.77,0,2.42,.51,2.21);
                t.box(LIT,x,4.25,0,.71,.75,.55);
            }else{
                t.jewel(d==2?GEM:BAND,x,3.48,-.77,1.52,2.55,1.39);
                t.jewel(LIT,x,3.48,-1.01,.55,1.37,.34);
            }
        }
    }
    static void blade(Tool t,int d){
        if(d==2||d==4)return;
        // 只沿剑格与钝脊包边，握柄与两侧刃口仍是实际持有的武器。
        t.box(BRASS,0,0,1.67,1.82,6.34,1.36);
        t.box(BAND,0,0,1.75,2.01,4.41,.76);
        t.box(SCALE,0,0,-3.65,1.08,.88,9.68);
        t.box(GEM,0,0,-4.42,1.27,.41,6.87);
        t.box(BRASS,0,0,6.96,1.33,1.4,1.06);
        for(int side:new int[]{1,-1}){
            t.box(GOLD,0,side*3.14,1.66,1.54,.51,1.49);
            t.box(GEM,side*1.06,0,1.54,.19,1.38,1.04);
            switch(d){
                case 0->{
                    t.taper(SCALE,side*2.41,0,.65,1.18,2.7,side*3.56,0,-.86,.75,2.57);
                    t.taper(GOLD,side*3.56,0,-.87,.79,2.58,side*3.8,0,-3.04,.26,.43);
                }
                case 1->{
                    t.taper(CUT,side*2,0,.28,1.73,4.08,side*3.65,0,-1.75,1.27,4.67);
                    t.box(GOLD,0,side*3.68,-1.79,1.38,.37,4.89);
                }
                case 3->{
                    t.box(DARK,0,side*1.7,-1.28,1.61,1.25,5.72);
                    for(int k=0;k<3;k++)t.box(BLOOD,0,side*1.71,.1-k*1.44,1.81,1.24,.63);
                }
            }
        }
    }
    private RegaliaMesh(){}
}
