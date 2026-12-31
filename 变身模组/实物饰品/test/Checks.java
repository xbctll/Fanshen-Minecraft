package fanshen.worn;
import java.util.*;
public class Checks {
    private static final double[] TARGET={1.21,1.24,1.27,1.30,1.31};
    private static void checkFactor(String raw,boolean ring,boolean real,boolean virtual,int marks){
        double attribute=virtual?1+.03*marks:1;
        double result=Oath.factor(ring,real,raw)*attribute;
        double expected=ring&&(real||virtual)?TARGET[marks]:attribute;
        assert Math.abs(result-expected)<1e-8 : "七咒预期 "+expected+"，实际 "+result+"，戒指 "+ring+"，实物卷 "+real+"，收藏 "+raw;
    }
    private static int checkSlots(){
        int cases=0;
        // 按玩家看到的格号独立判断。第一个选项只有在卷轴栏才是千咒，第二个始终是普通饰品。
        for(int slot=1;slot<=50;slot++)for(int choice=1;choice<=2;choice++){
            boolean virtual=slot>=35&&slot<=40&&choice==1;
            for(int mask=0;mask<16;mask++){
                // 对应 Anatomy.encode 的击杀数、八项库存、八十格装备。咒印放在另一类栏位，避开待测格。
                String[] a=new String[89];Arrays.fill(a,"0");
                a[0]=mask==0?Integer.toString(2*choice-1):"31";
                a[9+slot-1]=Integer.toString(choice);
                int first=slot<=10?10:0;
                for(int i=0;i<4;i++)if((mask&(1<<i))!=0)a[9+first+i]=Integer.toString(13+i);
                String raw=String.join(",",a);
                for(int worn=0;worn<4;worn++){
                    checkFactor(raw,(worn&1)!=0,(worn&2)!=0,virtual,Integer.bitCount(mask));
                    cases++;
                }
            }
        }
        return cases;
    }
    public static void main(String[] args)throws Exception {
        Class.forName("fanshen.worn.Worn",false,Checks.class.getClassLoader()).getDeclaredMethods();
        for(var r:Resonance.values()){
            var pair=Set.of(r.first,r.second);
            assert !r.ready(Set.of(r.first),300,-1);
            assert !r.ready(Set.of(r.second),300,-1);
            assert r.ready(pair,0,-1);
            assert !r.ready(pair,100,100);
            assert !r.ready(pair,100+r.delay-1,100);
            assert r.ready(pair,100+r.delay,100);
        }
        assert Resonance.threshold(8,20,1);
        assert !Resonance.threshold(7,20,1);
        assert !Resonance.threshold(8,20,8);
        assert !Resonance.threshold(10,20,2);
        int cases=0;
        for(int mask=0;mask<8;mask++)for(int marks=0;marks<=4;marks++){
            String[] a=new String[89];java.util.Arrays.fill(a,"0");a[0]="31";
            boolean ring=(mask&1)!=0,real=(mask&2)!=0,virtual=(mask&4)!=0;
            if(virtual)a[47]="1";
            for(int i=0;i<marks;i++)a[9+i]=""+(13+i);
            a[19]=a[9];
            checkFactor(String.join(",",a),ring,real,virtual,marks);
            cases++;
        }
        int slots=checkSlots();
        assert Oath.factor(true,false,"bad")==1;
        assert Oath.factor(true,true,"")==1.21;
        for(String c:new String[]{"Signals","Charms"})Class.forName("fanshen.worn."+c,false,Checks.class.getClassLoader()).getDeclaredMethods();
        System.out.println("28 resonance checks, "+cases+" combinations, "+slots+" slot cases and 2 fallback cases OK");
    }
}
