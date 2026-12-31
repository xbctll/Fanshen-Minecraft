package fanshen.mine;

import java.util.UUID;
import net.minecraft.nbt.CompoundTag;

public final class RealmLegacyCheck {
    public static void main(String[] args){
        var t=new CompoundTag();
        var me=new UUID(1,2);
        var other=new UUID(2,1);
        assert RealmLegacy.power(0,5)==0&&RealmLegacy.volley(0,5)==0;
        assert RealmLegacy.power(15,0)==128&&RealmLegacy.volley(4,0)==20;
        for(int i=0;i<5;i++){
            var entity=new CompoundTag();
            entity.m_128359_(Realms.ENEMY,me.toString());
            assert !RealmLegacy.owned(entity,i,me);
            entity.m_128405_(Realms.CROWN,i+1);
            assert RealmLegacy.owned(entity,i,me)&&!RealmLegacy.owned(entity,i,other);
            assert !RealmLegacy.owned(entity,(i+1)%5,me);
            for(boolean melee:new boolean[]{false,true})assert HuntBoard.gain(true,true,melee,false)==6;
            assert !HuntBoard.claim(entity,0)&&HuntBoard.claim(entity,6)&&!HuntBoard.claim(entity,6);
            assert !RealmLegacy.inscription(i).isBlank();
            String borrow=Realms.PREFIX+"borrow.minecraft:"+Realms.DONOR[i];
            t.m_128405_(borrow,3);
            for(char s='a';s<='d';s++)t.m_128405_(Realms.key(i,"k"+s),8);
            assert RealmLegacy.count(t,true)==i&&RealmLegacy.count(t,false)==i;
            t.m_128405_(Realms.key(i,"loot"),1);
            assert RealmLegacy.count(t,true)==i+1&&RealmLegacy.count(t,false)==i;
            t.m_128405_(Realms.key(i,"ke"),2);
            assert RealmLegacy.count(t,false)==i+1;
            t.m_128405_(borrow,0);
            assert RealmLegacy.count(t,true)==i;
            t.m_128405_(borrow,4);
        }
        assert RealmLegacy.power(1,5)==52&&RealmLegacy.power(15,5)==148;
        assert RealmLegacy.volley(4,5)==25;
        assert HuntBoard.gain(false,true,true,true)==2&&HuntBoard.gain(false,true,false,true)==0;
        System.out.println("RealmLegacyCheck OK 五界归属、重复结算、王印与双终途");
    }
}
