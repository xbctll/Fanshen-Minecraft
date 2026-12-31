package fanshen.mine;

import static fanshen.mine.DragonGeometry.V;
import static java.lang.Math.*;

/** 非对称的头、尾与足都围绕各自的骨节运动。局部 +Z 朝前，单位为方块。 */
final class FaunaShape {
    interface Surface {void face(V a,V b,V c,V d,int rgb,boolean lit);}
    private final Surface mesh;
    private final double t,walk;
    private final boolean ready,attack,small;
    private final int lamp;
    private static final V UP=new V(0,1,0),X=new V(1,0,0);
    FaunaShape(Surface mesh,int d,double time,double stride,boolean ready,boolean attack,boolean small){
        this.mesh=mesh;t=time;walk=stride;this.ready=ready;this.attack=attack;this.small=small;
        lamp=attack?0xff5035:FaunaRules.KINDS[d].color();
        switch(d){case 0->ray();case 1->rattle();case 2->hart();case 3->kiln();case 4->moth();}
    }
    private static V v(double x,double y,double z){return new V(x,y,z);}
    private void face(V a,V b,V c,V d,int rgb){mesh.face(a,b,c,d,rgb,rgb==lamp);}
    private void rod(V a,V b,double w,double end,int color){
        V axis=b.sub(a).unit(),u=axis.cross(abs(axis.y())>.91?X:UP).unit(),r=axis.cross(u);
        tube(a,b,u.mul(w),r.mul(w),u.mul(end),r.mul(end),color);
    }
    private void tube(V p,V q,V u,V v,V a,V b,int rgb){
        V c=p.sub(u).sub(v),d=p.add(u).sub(v),e=p.add(u).add(v),f=p.sub(u).add(v);
        V g=q.sub(a).sub(b),h=q.add(a).sub(b),i=q.add(a).add(b),j=q.sub(a).add(b);
        face(c,d,h,g,rgb);face(d,e,i,h,rgb);face(e,f,j,i,rgb);face(f,c,g,j,rgb);
        face(c,f,e,d,rgb);face(g,h,i,j,rgb);
    }
    private void shell(V p,double w,double h,double len,int top,int side){
        V mid=p.plus(0,-h*.12,0),u=X.mul(w),z=v(0,0,-len);
        tube(p.plus(0,-h,0),mid,u.mul(.70),z.mul(.78),u,z,side);
        tube(mid,p.plus(0,h,0),u,z,u.mul(.65),z.mul(.68),top);
    }
    private void ray(){
        V body=v(0,.3+.055*sin(t*.17),0);
        shell(body,.32,.13,.52,0x166479,0x83d9cf);
        for(int s:new int[]{-1,1}){
            V bow=body.plus(.18*s,.02,.43),heel=body.plus(.18*s,0,-.45);
            V tip=body.plus(s*1.12,.32*sin(t*.19)+(attack?.24:0),-.18);
            V mid=body.plus(s*.67,.19*sin(t*.19+.6),.16);
            V rear=body.plus(s*.58,mid.y()-body.y()-.06,-.39);
            face(bow,heel,rear,mid,0x177d88);face(mid,rear,tip,tip.plus(0,.02,.04),0x225373);
            rod(bow,mid,.038,.027,0x3eaaaf);rod(mid,tip,.028,.008,lamp);
            rod(heel,rear,.02,.015,0x74bcdc);
            for(int j=0;j<3;j++)shell(body.plus(.23*s,.097,.18-j*.14),.034,.017,.022,lamp,lamp);
            rod(bow,bow.plus(s*.1,.08,.28),.051,.02,0x95efe4);
            shell(bow.plus(s*.025,.1,0),.04,.035,.05,lamp,0x173039);
        }
        V last=body.plus(0,0,-.42);
        for(int i=1;i<=6;i++){
            V b=body.plus(.14*sin(t*.21-i*.5)*i/6,.13*sin(i*.6-t*.1),-.42-i*.17);
            rod(last,b,.051-i*.005,.045-i*.005,i==6?lamp:0x1c5668);last=b;
        }
    }
    private void legs(V body,double x,double z,double spread,int limb,int foot){
        for(int s:new int[]{-1,1})for(int end:new int[]{-1,1}){
            V hip=body.plus(x*s,0,z*end);
            double beat=s*end*sin(t*.56)*walk;
            V paw=v((x+spread)*s,.065,z*end+.06+beat*.26);
            V knee=v((x+spread)*s,body.y()*.55,paw.z()-.11*end);
            paw=paw.plus(0,max(0,beat)*.16,0);
            double w=spread>.18?.048:.067;
            rod(hip,knee,w*1.5,w,limb);rod(knee,paw,w,w*.8,limb);
            shell(paw,w,.06,w*1.4,foot,foot);
        }
    }
    private void rattle(){
        V body=v(0,(ready?.16:.26)+.018*sin(t*.3),0);
        shell(body,.20,.15,.42,0xb55b32,0xe8a855);
        legs(body,.13,.26,.23,0xa2462b,0x542732);
        V head=body.plus(0,.062,.43);
        shell(head,.18,.14,.18,0xd8863c,0xffcd75);
        for(int s:new int[]{-1,1}){
            shell(head.plus(.17*s,.04,.05),.03,.045,.052,0x35162b,lamp);
            rod(head.plus(.11*s,.10,-.08),head.plus(.22*s,.22,-.18),.045,.009,0xffdb85);
        }
        V last=body.plus(0,0,-.34);
        for(int i=0;i<8;i++){
            double x=.075*sin(i*.62-t*.125)+(ready?.10*sin(t*1.55)*i/7:0);
            V tip=body.plus(x,.025*i+.012*i*i,-.43-i*.076+.012*max(0,i-3)*max(0,i-3));
            double w=.092-.006*i;
            rod(last,tip,w,w*.88,i>=5&&ready?lamp:i%2==0?0x883226:0xefbd59);
            last=tip;
        }
        shell(last,.082,.075,.072,ready?lamp:0xc98d52,0x773927);
    }
    private void hart(){
        V body=v(0,.80+.022*sin(t*.18),0);
        shell(body,.25,.25,.48,0x466581,0xbed9df);
        legs(body,.16,.31,.028,0x56748b,0x273a57);
        V head=body.plus(0,attack?.20:.50+.04*sin(t*.12),.53);
        rod(body.plus(0,.03,.30),head,.17,.12,0xc1e5eb);
        shell(head,.16,.15,.18,0x55758c,0xd4ebe7);
        shell(head.plus(0,-.06,.18),.11,.08,.11,0xaad8e5,0x263547);
        for(int s:new int[]{-1,1}){
            V brow=head.plus(.10*s,.08,0);
            shell(head.plus(.16*s,.025,.08),.022,.04,.045,lamp,0x1f354c);
            rod(brow,brow.plus(.24*s,.12,-.11),.075,.016,0x8eabb8);
            for(int i=0;i<4;i++)shell(body.plus(.245*s,.03+.036*(i%2),-.27+i*.17),.018,.028,.026,0xd6f3ff,0xb9dbee);
            if(small)continue;
            V branch=brow.plus(.18*s,.29,-.06),tip=branch.plus(.13*s,.23,-.21);
            rod(brow,branch,.048,.032,0xdec18c);rod(branch,tip,.035,.012,0xefd3a5);
            rod(branch,branch.plus(-.065*s,.21,.02),.026,.006,lamp);
            rod(branch,branch.plus(.17*s,.09,.15),.023,.009,0xead6ac);
            shell(tip,.042,.068,.043,lamp,lamp);
        }
        rod(body.plus(0,.02,-.4),body.plus(.04*sin(t*.18),.17,-.68),.085,.044,0xd2eeeb);
    }
    private void kiln(){
        V core=v(0,.47,0);int fire=ready?lamp:0x994435;
        shell(core,.52,.29,.62,0x442632,0x59373a);
        legs(core,.39,.38,.11,0x453c41,0x261f30);
        for(int i=-1;i<=1;i++){
            V plate=core.plus(0,.21-.08*abs(i),i*.37);
            shell(plate,.57,.20,.185,0x4e4246,0x251f31);
            for(int s:new int[]{-1,1}){
                V side=plate.plus(.48*s,.04,0);
                rod(side,side.plus(.15*s,-.12,.02),.11,.09,0x87624c);
                rod(side.plus(.02*s,.06,-.14),side.plus(.13*s,-.03,-.14),.022,.021,fire);
                V vent=plate.plus(.25*s,.14,0);
                V lid=vent.plus(.058*s,.105+(ready?.105+.022*sin(t*.45+i):0),-.045);
                rod(vent,lid,.094,.070,0x292531);shell(lid,.085,.025,.08,fire,0xad7345);
            }
        }
        V head=core.plus(0,attack?-.12:-.035,.65);
        shell(head,.29,.2,.22,0x60413b,0x2c2636);
        for(int s:new int[]{-1,1}){
            rod(head.plus(.08*s,.05,.22),head.plus(.23*s,.10,.18),.023,.028,fire);
            rod(head.plus(.22*s,-.10,.06),head.plus(.32*s,.04,.36),.064,.013,0xe1b784);
        }
        rod(core.plus(0,.12,-.56),core.plus(0,.12,-.72),.10,.105,fire);
    }
    private void moth(){
        V body=v(0,.43+.058*sin(t*.19),0);
        int gold=ready?lamp:0xb8916d;
        shell(body,.13,.12,.32,0x644871,0x292644);
        shell(body.plus(0,.025,.27),.14,.12,.12,0xae85b0,0x33294d);
        double angle=.88*sin(t*.46)+(ready?.15:-.24);
        for(int s:new int[]{-1,1}){
            V brow=body.plus(.084*s,.08,.28);
            rod(brow,brow.plus(.22*s,.26,.14),.018,.008,gold);
            shell(brow.plus(.02*s,-.04,.11),.037,.038,.025,gold,0x473554);
            V side=v(s*cos(angle),sin(angle),0);
            for(int i:new int[]{-1,1}){
                V root=body.plus(.06*s,.015,.12*i);
                V edge=root.add(side.mul(i==1?.98:.77)).plus(0,0,.43*i);
                V rim=root.add(side.mul(i==1?.89:.64)).plus(0,.035,-.10*i);
                V heel=root.plus(0,0,.21*i);
                face(root,rim,edge,heel,i==1?0x563578:0x333064);
                rod(heel,edge,.027,.009,gold);rod(edge,rim,.019,.009,gold);
                V spot=root.add(side.mul(i==1?.68:.47)).plus(0,.02,.145*i);
                shell(spot,.105,.045,.098,0x281641,0xbb8a92);
                shell(spot.plus(0,.05,0),.061,.023,.065,ready?lamp:0x594580,0xd99c7d);
                if(i==-1)rod(edge,edge.plus(-.13*s,-.22,-.41),.05,.01,0xb084ba);
            }
        }
    }
}
