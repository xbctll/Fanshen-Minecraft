package fanshen.mine;

/** 仅供路线记账。七种永久移植来自旧成长串，试接、组织、临时部位与空位预算不在此列。 */
final class LegacySlots {
    private static final int ZOMBIE=1,WOLF=2,SPIDER=4,COW=8,RABBIT=16,CHICKEN=32,IRON=64;
    private static final int ALL=ZOMBIE|WOLF|SPIDER|COW|RABBIT|CHICKEN|IRON;
    private final int grafts;
    private LegacySlots(int grafts){this.grafts=grafts;}

    static LegacySlots read(String growth){
        int mask=0;
        if(growth!=null)for(String token:growth.split(",")){
            mask|=switch(token){
                case "gzombie"->ZOMBIE;
                case "gwolf"->WOLF;
                case "gspider"->SPIDER;
                case "gcow"->COW;
                case "grabbit"->RABBIT;
                case "gchicken"->CHICKEN;
                case "giron_golem"->IRON;
                default->0;
            };
        }
        return new LegacySlots(mask);
    }

    /** 与 FleshRules.site 和 OrganRules.Part.mask 对照。只要还有另一侧可用，就仍须真的装上。 */
    boolean hard(String part){
        if(part==null)return false;
        return switch(part){
            case "ARM","UPPER"->(grafts&(ZOMBIE|CHICKEN))==(ZOMBIE|CHICKEN);
            case "SHIN"->(grafts&(WOLF|RABBIT))==(WOLF|RABBIT);
            case "SPINE"->(grafts&IRON)!=0;
            case "SKIN","SHELL"->(grafts&COW)!=0;
            case "TORSO"->(grafts&(COW|IRON))!=0;
            default->false;
        };
    }
    static boolean hard(String growth,String part){return read(growth).hard(part);}

    /** 每对最省也要手指 2 + 另一部位 4。七件永久扣掉 70 后须留 20，只够戴一对。 */
    boolean onePairOnly(){return grafts==ALL;}
}
