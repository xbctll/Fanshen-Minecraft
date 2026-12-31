package fanshen;
import java.util.*;

final class Anatomy {
    static final String[] BODY={"左眼","右眼","心脏","双肺","脊柱","皮肤","左上臂","左前臂","左手","右上臂","右前臂","右手","左大腿","左小腿","左足","右大腿","右小腿","右足","耳部","颌骨"};
    static final String[] DIGITS={"拇指","食指","中指","无名指","小指"};
    static final String[] JEWEL={"戒指","项链","耳饰","腕轮","护符","卷轴","胸针","腰饰"};
    static final int[] LIMIT={10,4,4,4,12,6,6,4};
    static int type(int slot){
        if(slot<0)throw new IllegalArgumentException();
        for(int i=0;i<LIMIT.length;i++){
            if(slot<LIMIT[i])return i;
            slot-=LIMIT[i];
        }
        throw new IllegalArgumentException();
    }
    static String body(int n){
        if(n<20)return BODY[n];
        return (n<25?"左":"右")+DIGITS[(n-20)%5];
    }

    static final String[] PREFIX={"归途","霜枝","赤牙","夜鸦","沉钟","流火","逐风","棘冠","旧王","裂岩","雾港","长昼","残月","烬骨","断誓","无眠"};
    static final String[] STAT={"攻击","护甲","移速%","攻速","韧性"};
    final int[] slots=new int[80], stock=new int[8];
    int kills;
    static int kind(int slot){return slot<50?type(slot):-1;}
    static String label(int slot){return slot<50?JEWEL[type(slot)]+" "+(slot+1):body(slot-50);}
    static String name(int slot,int val){
        if(val==0)return "空";
        if(slot>=50)return Form.values()[val].title;
        return type(slot)==5 && val==1?"千咒卷轴":PREFIX[val-1]+JEWEL[type(slot)];
    }
    static int stat(int slot,int val){
        if(slot<50)return (type(slot)+val)%5;
        int b=slot-50;
        int base=b>=20?(b-20)%5:b>=6 && b<18?(b-6)%3:b%5;
        return (base+val-1)%5;
    }
    static boolean cursed(int slot,int val){return slot<50 && val>=13;}
    static double points(int slot,int val){
        double factor=slot>=70?.5:slot>=50?1.5:cursed(slot,val)?2:1;
        return factor*switch(stat(slot,val)){case 0 -> .20;case 1 -> .30;case 2 -> .7;case 3 -> .05;default -> .12;};
    }
    static String effect(int slot,int val){
        if(val==0)return "卸下";
        if(slot<50 && type(slot)==5 && val==1)return "每种咒印增伤3%";
        return STAT[stat(slot,val)]+String.format(Locale.ROOT,"+%.2f",points(slot,val))+(cursed(slot,val)?" 咒":"");
    }
    int owned(int form){
        int n=stock[form];
        for(int i=50;i<80;i++)if(slots[i]==form)n--;
        return n;
    }
    boolean available(int slot,int v){
        if(slot<0 || slot>=80 || v<0 || slots[slot]==v)return false;
        if(v==0)return true;
        if(slot>=50)return v<8 && owned(v)>0;
        if(v>16 || kills<(v-1)*2+1)return false;
        for(int i=0;i<50;i++)if(type(i)==type(slot)&&slots[i]==v)return false;
        return true;
    }
    boolean equip(int slot,int v){
        if(!available(slot,v))return false;
        slots[slot]=v;
        return true;
    }
    double[] totals(boolean human){
        double[] stats=new double[6];
        boolean scroll=false;
        Set<Integer> curses=new HashSet<>();
        for(int i=0;i<(human?80:50);i++){
            int v=slots[i];if(v==0)continue;
            if(i<50 && type(i)==5 && v==1){scroll=true;continue;}
            stats[stat(i,v)]+=points(i,v);
            if(cursed(i,v))curses.add(v);
        }
        stats[1]-=.5*curses.size();
        if(scroll)stats[5]=curseBonus(curses.size());
        return stats;
    }
    static double curseBonus(int count){return .03*Math.min(count,10)+.01*Math.min(Math.max(0,count-10),30);}
    String encode(){
        StringJoiner s=new StringJoiner(",");
        s.add(""+kills);
        for(int v:stock)s.add(""+v);
        for(int v:slots)s.add(""+v);
        return s.toString();
    }
    static Anatomy read(String data){
        Anatomy a=new Anatomy();
        String[] p=data.split(",");
        if(p.length!=89)return a;
        try{
            a.kills=Math.max(0,Math.min(31,Integer.parseInt(p[0])));
            for(int i=1;i<8;i++)a.stock[i]=Math.max(0,Math.min(30,Integer.parseInt(p[i+1])));
            for(int i=0;i<80;i++)a.equip(i,Integer.parseInt(p[i+9]));
        }catch(NumberFormatException bad){return new Anatomy();}
        return a;
    }
}
