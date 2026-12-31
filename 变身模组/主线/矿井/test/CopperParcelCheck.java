package fanshen.mine;

/** 独立模拟把铜匣里的六件物品逐件放入主背包。无需玩家、物品注册表或世界。 */
public final class CopperParcelCheck {
    private static final int BERRY=0,SHARD=1,SCOPE=2;
    private static final int[] PARCEL={BERRY,SHARD,SHARD,SHARD,SHARD,SCOPE};
    private static int checks;

    // 先合并同种物品。新开一格后，只有这种物品能继续填入该格。
    private static boolean pack(int empty,int berries,int shards){
        int[] room={Math.max(0,berries),Math.max(0,shards),0};
        for(int item:PARCEL){
            if(room[item]==0){
                if(empty<=0)return false;
                empty--;
                room[item]=item==SCOPE?1:64;
            }
            room[item]--;
        }
        return true;
    }

    private static void check(int empty,int berries,int shards,boolean expected){
        boolean actual=CopperParcel.fits(empty,berries,shards);
        if(actual!=expected)throw new AssertionError("铜匣容量不符，空格 "+empty+"，浆果余量 "+berries+
            "，碎片余量 "+shards+"，期望 "+expected+"，实际 "+actual);
        checks++;
    }

    private static void boundaries(){
        check(0,1,4,false); // 望远镜必须独占一格。
        check(1,1,4,true);
        check(1,0,5,false);
        check(1,2,3,false); // 总余量够，物品种类却不匹配。
        check(2,0,3,false);
        check(2,0,4,true);
        check(2,1,3,true);
        check(3,0,0,true);
        check(2,-1,4,true);
        check(2,1,-1,true);
        check(3,Integer.MIN_VALUE,Integer.MIN_VALUE,true);
        int[] values={Integer.MIN_VALUE,-1,0,1,2,3,4,5,63,64,126,Integer.MAX_VALUE};
        for(int empty:values)for(int berries:values)for(int shards:values)
            check(empty,berries,shards,pack(empty,berries,shards));
    }

    private static void inventories(){
        for(int empty=0;empty<=36;empty++){
            // 超过本批需求的余量不影响逐件模拟，缓存预期，实际接口仍接收完整输入。
            boolean[][] expected=new boolean[2][5];
            for(int b=0;b<=1;b++)for(int s=0;s<=4;s++)expected[b][s]=pack(empty,b,s);
            // 每个已有堆至少占一件，至多尚能合并 63 件。余下的格子允许被无关物品占用。
            int occupied=36-empty;
            for(int berries=0;berries<=occupied*63;berries++){
                int berrySlots=(berries+62)/63;
                int limit=(occupied-berrySlots)*63;
                for(int shards=0;shards<=limit;shards++)
                    check(empty,berries,shards,expected[Math.min(berries,1)][Math.min(shards,4)]);
            }
        }
    }

    public static void main(String[] args){
        boundaries();
        int extra=checks;
        inventories();
        System.out.println("CopperParcelCheck OK "+(checks-extra)+" 组主背包容量，另验 "+extra+" 组边界");
    }
    private CopperParcelCheck(){}
}
