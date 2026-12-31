package fanshen.mine;

/** 图鉴次序即奖励索引，持久标签从 1 开始。 */
enum WildRule {
    FORK("星芒·猎叉","trident",60,
        "狼、蜘蛛 · 探刺 / 反挑 / 穿刺",
        "近战距离至少 2 格时追加 2 点伤害",
        "距离上限3.3格，投掷无追加"),
    REAP("割影·战镰","diamond_hoe",100,
        "兔、鸡 · 横斩 / 回旋 / 横斩",
        "近战击杀后，4 格内至多 4 名追兵",
        "缓慢II持续3秒，双手武器"),
    MAUL("震砧·岩锤","diamond_pickaxe",80,
        "铁傀儡 · 挑劈 / 横斩 / 砸地",
        "下落近战命中追加3点伤害",
        "双手重击，落地前出手"),
    SHELL("棘壳·重盾","shield",100,
        "牛 · 盾面反震",
        "用此盾挡住近战，击退该怪物",
        "并施加虚弱 I 三秒"),
    PLATE("暮甲·胸铠","diamond_chestplate",160,
        "僵尸 · 卸劲",
        "受怪物近战重击时减伤 2 点",
        "护甲结算后至少3点触发"),
    BOOTS("逐迹·猎靴","iron_boots",120,
        "狼 · 追猎补给",
        "近战击杀后若未吃饱，补充 2 点饥饿",
        "吃饱不耗冷却，摔落保护III");

    static final WildRule[] ORDER=values();
    final String name,base;
    final int cooldown;
    final String[] description;

    WildRule(String name,String item,int cooldown,String first,String second,String last){
        this.name=name;this.base="minecraft:"+item;this.cooldown=cooldown;
        this.description=new String[]{first,second,last+" · 冷却"+cooldown/20+"秒"};
    }
    static WildRule at(int i){return i>=0 && i<ORDER.length ? ORDER[i] : null;}
    static WildRule read(int code,String base){
        WildRule r=at(code-1);
        return r!=null && r.base.equals(base)?r:null;
    }
    static boolean range(double distance2){return distance2>=4 && distance2<=3.3*3.3;}
    static boolean falling(float dy,boolean grounded,boolean water,boolean mounted,boolean flying,boolean climbing){
        return dy<-.05F && !grounded && !water && !mounted && !flying && !climbing;
    }
    static float absorb(float amount){return amount>=3F?amount-2F:amount;}
    static boolean ready(long tick,long next){return tick>=next;}
}
