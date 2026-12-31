package fanshen.mine;

import java.util.*;
import static fanshen.mine.RealmChronicle.*;

/** 检查交互状态、旧遗迹的替代点、时机宽限和回信；实际逐格通路另用建筑模型核对。 */
public final class RealmChronicleCheck {
    static int n,runs;
    static void ok(boolean value,String what){if(!value)throw new AssertionError(what);n++;}
    static void journey(int record,int left,boolean sew){
        if(left!=0){
            for(int i=0;i<5;i++){
                int bit=1<<i;if((left&bit)==0)continue;
                int before=record;
                if(i==0)before|=BOATS;
                if(i==2)before|=GLOVE;
                if(i==4)before|=TIME;
                int next=finish(before,i,sew);
                ok(pays(before,next,i),"首份答谢 "+i);
                int repeated=finish(next,i,!sew);
                ok(repeated==next&&!pays(next,repeated,i),"不可重领或改写旧选择 "+i);
                journey(next,left&~bit,sew);
            }
            return;
        }
        ok((record&ALL)==ALL,"五界见闻");
        ok(has(record,SEWN)==sew,"补缝选择保存");
        int sent=0;
        for(int i=0;i<5;i++){
            int who=unpaidLetter(record,sent);
            ok(who==i&&!homeLine(who,record).isBlank(),"回信一次 "+i);
            sent|=1<<who;
        }
        ok(unpaidLetter(record,sent)==-1,"回信完结");
        runs++;
    }
    public static void main(String[] args){
        ok(finish(0,0,false)==0&&finish(PAPER_BOAT,0,false)==PAPER_BOAT&&finish(LIVE_BOAT,0,false)==LIVE_BOAT,"两船缺一不可");
        ok(finish(0,2,true)==0&&finish(0,4,false)==0,"没有手套或星钟记录");
        ok(!homeLine(2,SEWN).equals(homeLine(2,0)),"手套选择影响到家");
        ok(unpaidLetter(PAPER_BOAT|TIME,0)==-1,"线索不是结局");
        ok(unpaidLetter((1<<4)|(1<<1),1<<4)==1,"通关后再探索也有回信");
        ok(beat(-1)==-1&&beat(0)==0&&beat(15)==0&&beat(16)==1&&beat(31)==1&&beat(32)==2&&beat(8000)==2,"两锤过后不限时");
        int wins=0;
        for(int a=0;a<3;a++)for(int b=0;b<3;b++)for(int c=0;c<3;c++){
            int pos=salt(salt(salt(0,a),b),c);
            if(pos==3){wins++;ok(a==0&&b==2&&c==1,"矮、高、中");}
        }
        ok(wins==1&&salt(1,0)==1&&salt(2,2)==2&&salt(2,0)==1,"防长按、可重试");
        var v=new Visit(2,2,null,0);
        ok(!v.hold(true,1,12)&&!v.hold(true,1,43),"站稳前不结算");
        ok(!v.hold(true,2,44)&&!v.hold(true,2,75)&&v.hold(true,2,76),"换手重计");
        ok(!v.hold(false,2,77)&&!v.hold(true,2,78),"离开重计");
        ok(inside(0,0)&&inside(2,0)&&!inside(2,2),"灯与神龛范围");
        int scenes=0;
        for(int d=0;d<5;d++){
            ok(COUNT[d]>0&&COUNT[d]<=8&&!TACTIC[d].isBlank()&&!memory(d,ALL).isBlank(),"每地一次答谢与提示");
            for(int s=0;s<6;s++){
                if(scene(d,s))scenes++;
                if(s==5)ok(!scene(d,s),"王庭不拦主战");
            }
        }
        ok(scenes==10,"见闻覆盖十处地标");
        for(int side:new int[]{-1,1}){
            Target mast=pier(side);
            ok(mast(mast.point(),mast.point())&&mast(mast.old(),mast.old())&&!mast(mast.old(),mast.point()),"新旧缆桩");
            ok(pillar(side,0).point().x()==side*9&&pillar(side,2).point().x()==side*5,"两排盐柱");
        }
        ok(shelf(new Point(7,3,17),true)&&shelf(new Point(7,5,17),true)&&!shelf(new Point(-7,3,17),true),"书墙方向");
        ok(shelf(PAGE.old(),false)&&!shelf(PAGE.old(),true),"书墙遗址");
        journey(0,ALL,false);journey(0,ALL,true);
        ok(runs==240,"五地全排列与两种选择");
        System.out.println("RealmChronicleCheck OK "+n+" checks / "+runs+" routes / "+scenes+" sites");
    }
    private RealmChronicleCheck(){}
}
