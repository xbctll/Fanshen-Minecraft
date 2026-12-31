package fanshen.mine;

import java.util.UUID;

public final class CombatTest {
    public static void main(String[] args) {
        UUID mob=UUID.randomUUID(),other=UUID.randomUUID();
        assert Combat.region("twilightforest:hydra")==1;
        assert Combat.region("twilightforest:ur_ghast")==2;
        assert Combat.region("twilightforest:snow_queen")==4;
        assert Combat.region("twilightforest:hydra_head")==0;
        assert Combat.region("other:hydra")==0;
        for(int mask=0; mask<8; mask++){
            for(int path=7; path<=8; path++){
                boolean h=path==7;
                Combat first=Combat.IDLE.act(path,mask,100,mob,h,!h);
                assert first.target().equals(mob);
                assert first.until()==((mask&2)==0?136:160);
                assert first.act(path,mask,100,mob,false,false).bonus()==0;
                assert first.act(path,mask,101,other,false,false)==first;
                assert first.act(path,mask,102,mob,h,!h)==first;
                assert first.act(path,mask,first.until()+1,mob,false,false).bonus()==0;
                Combat hit=first.act(path,mask,first.until(),mob,false,false);
                assert hit.bonus()==2+(mask&1)+(mask==7?1:0);
                assert hit.cooldown()==first.until()+((mask&4)==0?65:45);
                assert hit.act(path,mask,first.until(),mob,false,false).bonus()==0;
                assert hit.act(path,mask,hit.cooldown()-1,mob,h,!h).target()==null;
                assert hit.act(path,mask,hit.cooldown(),mob,h,!h).target()!=null;
                assert Combat.IDLE.act(path,mask,100,mob,false,false).bonus()==0;
                assert Combat.IDLE.act(path,mask,100,mob,!h,h).target()==null;
            }
        }
        for(int i=0;i<7;i++)assert Combat.IDLE.act(i,7,100,mob,true,false).target()==null;
        System.out.println("CombatTest OK: 2 paths x 8 masks");
    }
}
