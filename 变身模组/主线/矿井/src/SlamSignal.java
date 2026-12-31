package fanshen.mine;

/** 只判断这一锤的范围，圈外仍可能受到其他攻击。 */
enum SlamSignal {
    IDLE("沉锤"),
    LIGHT_IN("落锤 · §c圈内"),
    LIGHT_OUT("落锤 · §b圈外"),
    HEAVY_IN("重锤 · §c圈内"),
    HEAVY_OUT("重锤 · §b圈外");

    private final String title;
    SlamSignal(String text){title="铸钟矿监 · "+text;}
    String title(){return title;}

    static SlamSignal detect(QuarryRound.Slam hit,double x,double z){
        if(hit==null)return IDLE;
        boolean inside=hit.hits(x,z);
        if(hit.radius()==4)return inside?HEAVY_IN:HEAVY_OUT;
        return inside?LIGHT_IN:LIGHT_OUT;
    }
}
