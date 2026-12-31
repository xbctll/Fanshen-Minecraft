package fanshen.mine;

import net.minecraft.nbt.CompoundTag;

/** 王印归属独立于胜场数。反转取本轮预警开始前已发招的次数。 */
public final class RealmRepeatCheck {
    public static void main(String[] args){
        for(int d=0;d<5;d++){
            var t=new CompoundTag();
            t.m_128405_(Realms.key((d+1)%5,"loot"),1);
            assert !Realms.hasSeal(t,d);
            t.m_128405_(Realms.key(d,"lord"),3);
            assert !Realms.hasSeal(t,d);
            String fresh=Realms.sealNotice(d,Realms.hasSeal(t,d));
            assert fresh.contains("王印")&&!fresh.contains("再胜");
            assert (d==1)==fresh.contains("旱魃索命");
            t.m_128405_(Realms.key(d,"loot"),1);
            for(int wins:new int[]{0,1,4}){
                t.m_128405_(Realms.key(d,"lord"),wins);
                var saved=t.m_6426_();
                String repeat=Realms.sealNotice(d,Realms.hasSeal(t,d));
                assert repeat.contains("再胜"+Realms.BOSS[d])&&repeat.contains("王印已在手");
                assert !repeat.contains("取得")&&!repeat.contains("回复")&&saved.equals(t);
            }
        }
        // 沉钟司祭若在第二轮预警后才跌到半血，第三轮仍正常，第四轮才反转。
        float half=Realms.HP[0]/2f;
        assert half==52&&!Realms.Battle.reverseRound(53<=half,1);
        assert Realms.Battle.reverseRound(52<=half,1);
        assert !Realms.Battle.reverseRound(true,2)&&Realms.Battle.reverseRound(true,3);
        for(int prior=0;prior<8;prior++){
            boolean reverse=Realms.Battle.reverseRound(true,prior);
            assert Realms.Battle.field(0,3,0,0,reverse)==reverse;
            assert Realms.Battle.field(0,8,0,0,reverse)!=reverse;
            assert !Realms.Battle.field(0,6,0,0,reverse);
        }
        System.out.println("RealmRepeatCheck OK 五界王印、旧档胜场、沉钟潮汐反转");
    }
    private RealmRepeatCheck(){}
}
