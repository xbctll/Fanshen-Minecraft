package fanshen.mine;

import java.util.UUID;
import net.minecraft.nbt.CompoundTag;

/** 同一枚王印可以走两条路，不补写旧存档，也不替玩家选择终途。 */
final class RealmLegacy {
    private static final String[] ARTS={"投潮刺","旱魃索命","寒矢","枯骨毒斩","移形避目"};
    static String inscription(int d){
        return "星庭回响 · 借过"+ARTS[d]+"，噬界力量 +4%。收复本界五处据点，万灵合击 +1。";
    }
    static boolean owned(CompoundTag mark,int d,UUID player){
        return d>=0&&d<Realms.DONOR.length&&mark.m_128451_(Realms.CROWN)==d+1
                &&player.toString().equals(mark.m_128461_(Realms.ENEMY));
    }
    static int count(CompoundTag t,boolean flesh){
        int n=0;
        for(int i=0;i<Realms.DONOR.length;i++){
            if(t.m_128451_(Realms.key(i,"loot"))<=0)continue;
            if(flesh?t.m_128451_(Realms.PREFIX+"borrow.minecraft:"+Realms.DONOR[i])>0:Realms.won(t,i)==5)n++;
        }
        return n;
    }
    static int power(int mask,int seals){
        int lit=Integer.bitCount(mask&15);
        return lit==0?0:32*lit+4*seals;
    }
    static int volley(int allies,int seals){return allies==0?0:5*allies+seals;}
    private RealmLegacy(){}
}
