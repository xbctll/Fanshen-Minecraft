package fanshen.mine;

import java.util.UUID;

// 枚举顺序是图鉴序号，code 单独存进装备，旧装备的 hexi.forged 不参与识别。
enum GearRules {
    WIND(1,"逐风·铁剑","iron_sword",5,0,"iron_ingot","铁锭",3,2,
        "锋利 II","近战命中满血怪，加速 II 2秒",120),
    ANCHOR(2,"留锚·铁斧","iron_axe",7,0,"copper_ingot","铜锭",4,2,
        "锋利 II","近战命中让目标缓慢 III 2秒",100),
    RIFT(3,"鸣隙·钻石剑","diamond_sword",16,2,"diamond","钻石",3,3,
        "锋利 III","同怪三击加3实伤，间隔不超2秒",80),
    LAMP(4,"巡灯·铁盔","iron_helmet",4,0,"amethyst_shard","紫水晶碎片",1,2,
        "弹射物保护 II","受弹射物伤害，射手发光5秒",160),
    LEVEE(5,"固堤·铁护腿","iron_leggings",8,0,"iron_ingot","铁锭",5,2,
        "保护 II","半血及以下，怪物伤害减20%，最多减2点",0),
    TIDE(6,"归潮·钻石靴","diamond_boots",12,1,"diamond","钻石",2,3,
        "摔落保护 III","近战击杀，加速 II 和跳跃 I 4秒",160);

    private static final GearRules[] ALL=values();
    static final int SLOTS=36;
    final int code,ore,seals,units,level,cooldown;
    final String title,base,part,material,enchantment,effect;

    GearRules(int code,String title,String base,int ore,int seals,String part,String material,
              int units,int level,String enchantment,String effect,int cooldown){
        this.code=code;
        this.title=title;
        this.base="minecraft:"+base;
        this.ore=ore;
        this.seals=seals;
        this.part="minecraft:"+part;
        this.material=material;
        this.units=units;
        this.level=level;
        this.enchantment=enchantment;
        this.effect=effect;
        this.cooldown=cooldown;
    }

    static GearRules at(int index){return index>=0 && index<ALL.length?ALL[index]:null;}
    static GearRules byCode(int code){
        for(GearRules rule:ALL)if(rule.code==code)return rule;
        return null;
    }
    String coolText(){return cooldown==0?"":" · 冷却"+cooldown/20+"秒";}
    String[] detail(){
        return new String[]{"矿心 "+ore+" · "+material+" "+units+(seals==0?"":" · 战印 "+seals),
            enchantment+" · 耐久 II"+coolText(),effect};
    }

    // 预检与扣料共用同一份计划，遇到任何缺口都不改角色数据。
    record Plan(int output,int[] consume,String error){
        boolean valid(){return error.isEmpty();}
    }

    Plan plan(int balance,int marks,int free,int[] stacks){
        if(balance<ore)return reject("矿心不足，需要 "+ore+" 枚");
        if(marks<seals)return reject("战印不足，需要 "+seals+" 枚");
        if(free<0 || free>=SLOTS)return reject("背包请先留一格放成品");
        int[] consume=new int[SLOTS];
        int left=units;
        for(int slot=0;slot<SLOTS && left>0;slot++){
            if(slot==free || stacks[slot]<=0)continue;
            consume[slot]=Math.min(stacks[slot],left);
            left-=consume[slot];
        }
        if(left>0)return reject("还缺普通"+material+" "+left+" 个");
        return new Plan(free,consume,"");
    }
    private static Plan reject(String why){return new Plan(-1,new int[SLOTS],why);}

    static float guarded(float hp,float max,float damage){
        if(!(hp>0 && max>0 && hp<=max/2 && damage>0))return damage;
        return damage-Math.min(2.0F,damage*0.20F);
    }

    // 暂存一个目标。横扫同刻命中多个敌人时，只有第一个计数，不把一刀算成三刀。
    record Streak(UUID target,long tick,int count){
        static final Streak EMPTY=new Streak(null,-1,0);
        Streak hit(UUID next,long now){
            if(next==null || now<=tick)return this;
            return new Streak(next,now,next.equals(target) && now-tick<=40?count+1:1);
        }
    }
}
