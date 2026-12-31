package fanshen.mine;

import java.util.UUID;

// 顺序与矿井战利品账本一致，低四位为基础护符，高四位为连携护符。
enum Resonance {
    GUARD("guard","震阵",8,"bell","shield","守门人残铃","誓盾余烬","盾挡震退旁敌",
          "挡住近战攻击，震退身旁 4 格内的其他追兵"),
    RUSH("rush","踏风",8,"reed","mark","归风苇结","三连猎印","连击解缓并疾行",
         "2 秒内近战命中同一怪物两次，解除缓慢，获得速度 II 3 秒"),
    SALVE("salve","净血",20,"salt","pendulum","渡鸦白盐","血偿钟摆","半血受击净化护身",
          "被怪物打到半血以下，解除中毒和虚弱，获得伤害吸收 I 6 秒"),
    LANTERN("lantern","引魂",10,"wick","twins","沉船灯芯","双魂锁链","击杀照出并削弱追兵",
            "击杀怪物，使其周围 6 格内的追兵虚弱、发光 4 秒");

    static final Resonance[] ORDER=values();
    final String key, name, left, right, base, seal, description, summary;
    final int seconds;

    Resonance(String id,String name,int seconds,String left,String right,String base,String seal,
              String summary,String description){
        this.key="fanshen.mine.resonance.v1."+id;
        this.name=name;
        this.seconds=seconds;
        this.left="fanshen_worn:"+left;
        this.right="fanshen_chain:"+right;
        this.base=base;
        this.seal=seal;
        this.summary=summary;
        this.description=description;
    }

    static int bit(String item){
        for(Resonance r:ORDER){
            if(r.left.equals(item))return 1<<r.ordinal();
            if(r.right.equals(item))return 16<<r.ordinal();
        }
        return 0;
    }

    boolean paired(int worn){return (worn&(17<<ordinal()))==(17<<ordinal());}

    // 同时穿三到四套时按面板顺序取前两组；重复穿戴同一件不会占用第二组。
    boolean active(int worn){
        int pairs=worn&(worn>>>4)&15;
        return paired(worn)&&Integer.bitCount(pairs&((1<<ordinal())-1))<2;
    }

    int duration(int collected){return (seconds-((collected&255)==255?2:0))*20;}

    long remaining(long now,long deadline){
        long left=deadline-now;
        return left>0 && left<=seconds*20L ? left:0;
    }

    String line(int worn,long left){
        String status;
        if(!paired(worn))status="未齐";
        else if(!active(worn))status="候补";
        else if(left>0)status=(left+19)/20+"秒";
        else status="可用";
        return status+" "+base+"＋"+seal+" "+summary;
    }

    static boolean wounded(float health,float max,float damage){
        float after=health-damage;
        return damage>0 && after>0 && after<=max/2;
    }

    record Hit(UUID target,long tick) {
        boolean matches(UUID next,long now){return target.equals(next)&&now>tick&&now-tick<=40;}
    }
}
