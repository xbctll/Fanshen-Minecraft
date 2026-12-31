package fanshen;

import java.util.*;
import static fanshen.OrganRules.*;

public final class FirstPairCheck {
    static int checks;
    static void ok(boolean b){if(!b)throw new AssertionError("初次配对 "+checks);checks++;}
    public static void main(String[] args){
        var rng=new Random(314159);
        var c=new Context(100,0,Set.of());
        var empty=resolve(c,List.of());
        int pools=0;
        for(var entry:POOLS.entrySet()){
            String id=entry.getKey();var pool=entry.getValue().pool();
            ok(pairIn(pool));
            pools++;
            for(Part a:pool){
                var p=new Piece(id,a);
                // 穷举左右侧，以实际可装配的两件为准，不用掉落函数自身充当预期值。
                boolean any=false;
                for(Part b:pool){
                    boolean compatible=false;
                    for(int i=0;i<a.bits.length&&!compatible;i++)for(int j=0;j<b.bits.length;j++){
                        if(a!=b&&(a.mask(i)&b.mask(j))==0)compatible=true;
                    }
                    ok(together(a,b)==compatible);
                    any|=compatible;
                }
                ok(any);
                for(Part b:pool){
                    var q=new Piece(id,b);
                    var given=List.of(q);
                    var award=firstPair(given,List.of(a),rng);
                    ok(award.size()==1&&award.get(0).valid()&&award.get(0).donor().equals(id));
                    var mate=award.get(0);
                    var suggestion=previewSlot(p,-1,c,empty,t->t.equals(mate)||t.equals(p));
                    ok(suggestion!=null&&suggestion.partner()!=null&&suggestion.partner().piece().equals(mate));
                    var both=List.of(suggestion.slot(),suggestion.partner());
                    var state=resolve(c,both);
                    ok(state.active().size()==2&&learned(both,state.active()).equals(id));
                    ok(firstPair(given,List.of(a,mate.part()),rng)==given);
                    if(b==a)continue;
                    var two=firstPair(List.of(p,q),Set.of(),rng);
                    ok(two.size()==2&&two.get(0).equals(p)&&together(a,two.get(1).part()));
                }
            }
        }
        String z="minecraft:zombie";var palm=new Piece(z,Part.PALM);
        var arm=new Mount(new Piece(z,Part.ARM),0);
        var worn=resolve(c,List.of(arm));
        var r=previewSlot(palm,-1,c,worn,p->true);
        ok(r.completes()&&r.slot().side()==1&&r.partner().equals(arm));
        ok(previewSlot(palm,0,c,worn,p->true)==null);
        ok(previewSlot(palm,-1,c,worn,p->false)==null);
        var blocked=new Context(100,0,Set.of(z));
        ok(previewSlot(palm,-1,blocked,resolve(blocked,List.of()),p->true)==null);
        var low=new Context(24,0,Set.of());
        ok(previewSlot(palm,-1,low,resolve(low,List.of()),p->true).partner()==null);
        ok(previewSlot(palm,-1,c,empty,palm::equals).partner()==null);
        ok(!pairIn(List.of(Part.HEAD,Part.EYE))&&!pairIn(List.of(Part.TORSO,Part.SPINE)));
        ok(!pairIn(List.of(Part.DIGIT,Part.DIGIT)));
        ok(firstPair(List.of(palm),List.of(),rng).equals(List.of(palm)));
        ok(!firstPair(List.of(palm),List.of(Part.PALM),rng).contains(palm));
        System.out.println("FirstPairCheck OK "+checks+" checks, pools="+pools);
    }
}
