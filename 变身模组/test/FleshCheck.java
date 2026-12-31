package fanshen;

import java.util.*;

/** 枚举全部永久部位组合。只读计算，不借用真实角色或改写背包。 */
public final class FleshCheck {
    static int count;
    static void check(boolean b){if(!b)throw new AssertionError("case "+count);count++;}
    public static void main(String[] args){
        for(int mask=0;mask<128;mask++){
            Growth g=new Growth();Anatomy a=new Anatomy();Arrays.fill(a.stock,30);
            Set<Integer> occupied=new HashSet<>();
            for(int j=0;j<7;j++)if((mask&(1<<j))!=0){
                Form f=Form.values()[j+1];g.grafts.add(f);check(occupied.add(FleshRules.site(f)));
            }
            int mind=100-Integer.bitCount(mask)*10;
            String old=g.encode();
            for(char c:"刃甲稳捷血眼鳃采毒翎跳火".toCharArray()){
                var empty=FleshRules.plan(g,a,Form.HUMAN,c);
                check(empty.preview()&&empty.free()==mind-FleshRules.trial(c));
            }
            var plain=FleshRules.plan(g,a,Form.HUMAN,' ');
            check(plain.free()==mind);check(g.encode().equals(old));
            for(int i=50;i<80;i++)check(a.equip(i,1+(i%7)));
            String original=a.encode();
            for(Form f:Form.values()){
                var state=FleshRules.plan(g,a,f,'刃');check(state.free()>=20);
                if(g.grafts.contains(f))check(!state.preview());
                int active=0;
                for(int i=50;i<80;i++){
                    if(occupied.contains(i)||g.grafts.contains(Form.values()[a.slots[i]]))check(!state.active()[i]);
                    if(state.active()[i])active+=FleshRules.burden(i);
                    else check(!state.reason()[i].isEmpty());
                    check(FleshRules.equip(g,a,null,i,0).isEmpty());
                }
                check(state.free()+active+(state.preview()?6:0)==mind);
                for(double v:state.stats())check(Double.isFinite(v));
            }
            check(original.equals(a.encode())&&old.equals(g.encode()));
        }
        Growth g=new Growth();Anatomy a=new Anatomy();a.stock[1]=30;
        for(int i:new int[]{50,51,52,70,71,72})check(a.equip(i,1));
        var p=FleshRules.plan(g,a,Form.ZOMBIE,'血');
        check(!p.preview()&&!p.active()[52]&&!p.active()[72]);
        check(!FleshRules.graft(g,a,null,Form.ZOMBIE).isEmpty());
        check(!FleshRules.equip(g,a,null,54,1).isEmpty());
        check(a.equip(50,0)&&a.owned(1)==25);
        check(FleshRules.plan(g,a,Form.ZOMBIE,'血').active()[52]);
        check(FleshRules.graft(new Growth(),new Anatomy(),null,Form.ZOMBIE).isEmpty());
        System.out.println("FleshCheck OK "+count);
    }
}
