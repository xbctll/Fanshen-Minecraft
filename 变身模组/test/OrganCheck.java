package fanshen;

import java.util.*;
import java.io.*;
import java.nio.charset.StandardCharsets;
import static fanshen.OrganRules.*;

public final class OrganCheck {
    static int n;
    static void yes(boolean b){if(!b)throw new AssertionError("断言 "+n);n++;}
    static Mount item(String donor,Part kind,int side){return new Mount(new Piece(donor,kind),side);}
    public static void main(String[] args)throws Exception{
        var all=new HashSet<String>();var slots=EnumSet.noneOf(Part.class);
        var rng=new Random(601);
        try(var file=new BufferedReader(new InputStreamReader(OrganRules.class.getResourceAsStream("/bestiary.tsv"),StandardCharsets.UTF_8))){
            for(String line;(line=file.readLine())!=null;){
                String[] a=line.split("\\t");if(a[2].equals("占位"))continue;
                yes(all.add(a[0]));boolean boss=a[2].equals("首领");
                var list=POOLS.get(a[0]).pool();slots.addAll(list);
                for(int i=0;i<64;i++){
                    var batch=roll(a[0],boss,(i&1)!=0,rng);
                    yes(batch.size()==new HashSet<>(batch).size());
                    yes(batch.size()>=(boss?2:1)&&batch.size()<=(boss?3:2));
                    for(Piece p:batch)yes(p.valid()&&list.contains(p.part())&&p.equals(Piece.read(p.key())));
                }
                for(Part k:list)for(int side=0;side<k.bits.length;side++){
                    Mount m=item(a[0],k,side);
                    yes(m.mask()!=0&&Mount.read(m.key()).equals(m));
                    yes(Mount.read(m.piece().key()+"@"+k.bits.length)==null);
                }
            }
        }
        yes(POOLS.keySet().equals(all));yes(slots.equals(EnumSet.allOf(Part.class)));
        for(String id:List.of("alexsmobs:bone_serpent","twilightforest:naga","alexsmobs:void_worm","minecraft:shulker","minecraft:phantom")){
            var pool=POOLS.get(id).pool();
            yes(Collections.disjoint(pool,List.of(Part.THIGH,Part.SHIN,Part.FOOT)));
        }
        yes(!POOLS.get("minecraft:warden").pool().contains(Part.EYE));
        var ctx=new Context(100,0,Set.of());
        var eye=item("twilightforest:lich",Part.EYE,0);
        var head=item("twilightforest:lich",Part.HEAD,0);
        var palm=item("twilightforest:lich",Part.PALM,1);
        var duel=resolve(ctx,List.of(eye,head,palm));
        yes("先卸下左眼球".equals(duel.suspended().get(head)));
        yes(duel.free()==91&&duel.active().size()==2);
        yes(learned(List.of(eye,palm),duel.active()).equals("twilightforest:lich"));
        var arm=item("minecraft:zombie",Part.ARM,0);var hand=item("minecraft:evoker",Part.PALM,0);
        var finger=item("minecraft:husk",Part.DIGIT,4);var right=item("minecraft:husk",Part.DIGIT,5);
        yes(arm.mask()==((7L<<6)|(31L<<20)));
        yes(resolve(ctx,List.of(arm,hand,finger,right)).active().equals(Set.of(arm,right)));
        yes(resolve(ctx,List.of(finger,arm)).active().equals(Set.of(finger)));
        yes(resolve(ctx,List.of(hand,finger)).active().size()==2);
        for(int i=0;i<10;i++)yes((arm.mask()&Part.DIGIT.mask(i))!=0==(i<5));
        yes((Part.HEAD.mask(0)&Part.EYE.mask(1))!=0);
        yes((Part.TORSO.mask(0)&Part.HEART.mask(0))!=0);
        yes((Part.TORSO.mask(0)&Part.HIP.mask(0))==0);
        yes(Part.GILL.mask(0)==Part.LUNG.mask(0));
        yes(resolve(new Context(30,0,Set.of()),List.of(arm)).free()==20);
        yes(resolve(new Context(29,0,Set.of()),List.of(arm)).active().isEmpty());
        yes(resolve(new Context(100,1L<<6,Set.of()),List.of(arm)).active().isEmpty());
        yes(resolve(new Context(100,0,Set.of(arm.piece().donor())),List.of(arm)).active().isEmpty());
        var z=item("minecraft:zombie",Part.ARM,1);var leg=item("minecraft:zombie",Part.SHIN,1);
        var duo=resolve(ctx,List.of(arm,z,leg));
        yes(duo.active().size()==2&&duo.free()==80&&duo.gains()[0]==3&&duo.gains()[3]==-.2);
        yes(Piece.read("minecraft:cod/ARM")==null&&Mount.read("minecraft:zombie/ARM@-1")==null);
        yes(roll("twilightforest:plateau_boss",true,true,rng).isEmpty());
        var paired=List.of(arm,leg);
        yes(learned(paired,Set.copyOf(paired)).equals("minecraft:zombie"));
        yes(learned(paired,Set.of(arm)).isEmpty());
        yes(learned(List.of(arm,z),Set.of(arm,z)).isEmpty());
        yes(learned(List.of(arm,finger),Set.of(arm,finger)).isEmpty());
        System.out.printf("OrganCheck OK %d cases, %d species, %d types, %d attachment sites%n",n,all.size(),slots.size(),slots.stream().mapToInt(k->k.bits.length).sum());
    }
}
