package fanshen.mine;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.phys.Vec3;
import java.util.UUID;
import java.util.function.BiPredicate;
import java.util.function.Predicate;

/** 五界行迹都保存在角色身上。战利品和赠礼判定互不覆盖，也不写据点与王印。 */
final class FaunaRules {
    record Kind(String id,String name,float width,float height,int hp,String yieldId,String material,
                String sound,int color,int period,int strength){}
    static final Kind[] KINDS={
        new Kind("tide_ray","引潮鳐",1.35f,.65f,22,"prismarine_crystals","海晶砂粒","entity.dolphin.play",0x48efda,64,4),
        new Kind("dune_rattle","砂铃蜥",1.0f,.62f,26,"gold_nugget","金粒","block.amethyst_block.chime",0xffaa36,48,5),
        new Kind("snow_hart","雪灯鹿",.98f,1.65f,30,"snowball","雪球","entity.goat.ambient",0x98e5ff,72,6),
        new Kind("kiln_back","炉甲兽",1.46f,1.2f,40,"glowstone_dust","荧石粉","block.lava.extinguish",0xff641e,84,7),
        new Kind("star_moth","食星蛾",1.08f,1f,32,"chorus_fruit","紫颂果","block.note_block.chime",0xd6a2ff,56,6)
    };
    static final String[] HINT={
        "潮痕散开之前，跟上它。","尾铃响了。离近些，停住脚步。","空手轻抚幼鹿，领它回到母鹿身边。",
        "背甲发红时，从背后空手泄压，或用雪球降温。","翅斑亮时举起火把，暗时收成空手。"
    };
    static final String[] TALE={
        "它把一把碎晶推到岸上。晶面还印着织网的线。","蜥蜴吐出砂里的金粒，衔走你脚边的一只小虫。",
        "两副鹿角碰在一起。树梢的雪簌簌落下。","一阵白汽散去。甲缝里结的光粉，正好接了一捧。",
        "最后一点星光落在地上，长出一颗紫颂果。"
    };
    static int previous(int d){return (d+4)%5;}
    static final int LOCATE=41, LEAVE=42;
    static boolean clearsWalk(int d,BiPredicate<Integer,Integer> open){
        // 鳐转身、鳍宽和末段滑行都要留在五格宽的水道内。
        int radius=d==0?2:KINDS[d].width()>1?1:0;
        for(int x=-radius;x<=radius;x++)for(int z=-radius;z<=radius;z++)if(!open.test(x,z))return false;
        return true;
    }
    static boolean nearVault(int dx,int dz){return Math.abs(dx)<=34&&Math.abs(dz)<=34;}
    static String bearing(double dx,double dz){
        String east=Math.abs(dx)<2?"":dx>0?"东":"西";
        String north=Math.abs(dz)<2?"":dz>0?"南":"北";
        return east.isEmpty()&&north.isEmpty()?"附近":east+north;
    }
    static Vec3 tidePoint(Vec3 home,int step,int side){
        return home.m_82520_(step==3?0:side*(step==1?1.42:-1.42),.15,step==3?-1.43:1.26);
    }
    static boolean crossed(Vec3 target,Vec3 swimmer,Vec3 visitor,boolean arrived,boolean visible){
        return arrived&&visible&&swimmer.m_82554_(target)<2.65&&Math.abs(visitor.f_82480_-target.f_82480_)<1.35
            &&Math.hypot(target.f_82479_-visitor.f_82479_,target.f_82481_-visitor.f_82481_)<1.40;
    }
    static String key(int d,String name){return "fanshen.trails.wild"+d+name;}
    static boolean knows(CompoundTag t,int d,String name){return t.m_128451_(key(d,name))>0;}
    static boolean mark(CompoundTag t,int d,String name){
        if(knows(t,d,name))return false;
        t.m_128405_(key(d,name),1);
        return true;
    }
    static boolean resolve(CompoundTag t,int d,boolean hunted,long now){
        mark(t,d,"meet");
        boolean first=mark(t,d,hunted?"hunt":"peace");
        mark(t,d,"bond");
        t.m_128356_(key(d,"next"),now+1200);
        return first;
    }
    static boolean accepts(CompoundTag t,int d,String held){
        return knows(t,previous(d),"bond")&&!knows(t,d,"gift")&&KINDS[previous(d)].yieldId.equals(held);
    }
    record Offer(String item,String name,int count,int cost){
        String price(int d){return KINDS[previous(d)].material()+" ×"+cost+" 换 "+name+" ×"+count;}
    }
    static final Offer[] FIRST={
        new Offer("nautilus_shell","鹦鹉螺壳",1,1),new Offer("golden_carrot","金胡萝卜",1,1),
        new Offer("powder_snow_bucket","细雪桶",1,1),new Offer("fire_charge","火焰弹",1,1),
        new Offer("ender_pearl","末影珍珠",1,1)
    };
    static final Offer[] SUPPLY={
        new Offer("sea_lantern","海晶灯",1,2),new Offer("golden_carrot","金胡萝卜",2,2),
        new Offer("packed_ice","浮冰",2,2),new Offer("fire_charge","火焰弹",1,2),
        new Offer("ender_pearl","末影珍珠",1,2)
    };
    // 客户端没有相遇归属记录。只按当前命中的成兽和它能给出的物品拦住连按。
    static boolean guardReturn(int d,boolean young,boolean mainHand,boolean sneaking,String held){
        return mainHand&&!sneaking&&!young&&d>=0&&d<KINDS.length&&
            (FIRST[d].item().equals(held)||SUPPLY[d].item().equals(held));
    }
    // 旧角色只需原来的五份首礼。没有新时间戳时可直接询价，不补发首礼或经验。
    static final String LAST_TRADE="fanshen.trails.wild.lastTrade";
    static final int TRADE_INTERVAL=24000;
    static boolean complete(CompoundTag t){
        for(int d=0;d<KINDS.length;d++)if(!knows(t,d,"gift"))return false;
        return true;
    }
    // 旧档已领第五份，没有机会再看到收齐时的消息。首次重逢时只补这句提示。
    static boolean legacyHint(CompoundTag t){
        String hint="fanshen.trails.wild.tradeHint";
        if(t.m_128441_(LAST_TRADE)||t.m_128471_(hint)||!complete(t))return false;
        t.m_128379_(hint,true);
        return true;
    }
    static long remaining(CompoundTag t,long now){
        if(!t.m_128441_(LAST_TRADE))return 0;
        long last=t.m_128454_(LAST_TRADE);
        // 与心灯一样，时钟回拨的差额也要等。极端旧值不能让倒计时溢出成负数。
        if(now<last){
            long gap=last-now;
            return gap<0||gap>Long.MAX_VALUE-TRADE_INTERVAL?Long.MAX_VALUE:gap+TRADE_INTERVAL;
        }
        long elapsed=now-last;
        return elapsed<0?0:Math.max(0,TRADE_INTERVAL-elapsed);
    }
    static long waitSeconds(CompoundTag t,long now){
        long ticks=remaining(t,now);
        return ticks==0?0:1+(ticks-1)/20;
    }
    static boolean owns(UUID visitor,UUID host,int realm,int kind){
        return visitor!=null&&visitor.equals(host)&&realm==kind&&realm>=0&&realm<KINDS.length;
    }
    record Hand(String item,int count,int slot,boolean tagged){}
    enum Result {
        SILENT, COOL, STEAM, HOT, CANCELLED, LEAVING, TAGGED, UNMET, GIVEN, SHORT, REST, QUOTE, FULL, FIRST_GIFT, FIFTH_GIFT, TRADE;
        int giftXp(){return this==FIRST_GIFT||this==FIFTH_GIFT?10:0;}
    }

    static final int VISIT_LIMIT=2400,STAY_AFTER_HELP=180;
    /** 报价只跟随本次相遇。每次连点都重新计松手间隔，按住右键不能代替确认。 */
    static final class GiftSession {
        final int d;
        private long lastPress=-1,quotedAt=-1;
        private int slot,window;
        private boolean cancelledSnow;
        GiftSession(int d){this.d=d;}
        boolean pending(){return quotedAt>=0;}
        void cancel(){
            // 换格、超时、离开也可能在两次点击之间被相遇轮询发现。
            if(d==3&&pending())cancelledSnow=true;
            quotedAt=-1;
        }
        int quoteSeconds(){return pending()?window/20:0;}
        private int duration(int age,int finishedAt){
            int left=VISIT_LIMIT-age;
            if(finishedAt>0)left=Math.min(left,STAY_AFTER_HELP-(age-finishedAt));
            // 最后一轮发红后不会再退热。相遇年龄每四刻更新，留出一次更新的余量。
            else if(d==3&&left<=120)left=Math.min(left,48-age%120-4);
            return left<40?0:Math.min(120,left/20*20);
        }
        boolean rapid(long now){
            boolean fast=lastPress>=0&&now>=lastPress&&now-lastPress<10;
            lastPress=now;
            return fast;
        }
        void check(long now,Hand hand,boolean nearby){
            if(!nearby||now<quotedAt||now-quotedAt>=window||hand.slot()!=slot||hand.tagged()||
                hand.count()<2||!KINDS[previous(d)].yieldId().equals(hand.item()))cancel();
        }
        Result press(CompoundTag t,long now,Hand hand,int age,int finishedAt,Predicate<Offer> deliver){
            if(pending())check(now,hand,true);
            if(rapid(now))return Result.SILENT;
            if(!KINDS[previous(d)].yieldId().equals(hand.item())||hand.count()<1)return Result.SILENT;
            if(hand.tagged())return Result.TAGGED;
            boolean first=accepts(t,d,hand.item()),again=complete(t);
            if(d==3){
                boolean stale=cancelledSnow;
                cancelledSnow=false;
                switch(snow(age,finishedAt,false,first||again)){
                    // 报价后背甲转红，确认动作不能变成消耗一枚雪球的降温。
                    case COOL->{return pending()?Result.HOT:stale?Result.CANCELLED:Result.COOL;}
                    case WAIT->{return Result.STEAM;}
                    case KEEP,GIFT->{}
                }
            }
            if(!first&&!again)return knows(t,d,"gift")?Result.GIVEN:Result.UNMET;
            Offer offer=first?FIRST[d]:SUPPLY[d];
            if(again){
                if(remaining(t,now)>0){cancel();return Result.REST;}
                if(hand.count()<offer.cost())return Result.SHORT;
                if(!pending()){
                    window=duration(age,finishedAt);
                    if(window==0)return Result.LEAVING;
                    quotedAt=now;slot=hand.slot();return Result.QUOTE;
                }
            }
            // 本次报价已被主动使用。交付失败也要求重新询价，区别于被动失效。
            quotedAt=-1;
            if(!deliver.test(offer))return Result.FULL;
            if(first){
                mark(t,d,"gift");
                if(!complete(t))return Result.FIRST_GIFT;
            }
            t.m_128356_(LAST_TRADE,now);
            return first?Result.FIFTH_GIFT:Result.TRADE;
        }
    }
    static boolean rests(CompoundTag t,int d,long now){
        long left=t.m_128454_(key(d,"next"))-now;
        return left>0&&left<=1200;
    }
    static boolean hot(int age){return Math.floorMod(age,120)>=48;}
    enum Snow {COOL, WAIT, GIFT, KEEP}
    static Snow snow(int age,int finishedAt,boolean hunted,boolean eligible){
        if(hunted)return Snow.KEEP;
        // 降温和回礼只走一条分支。跨越冷热边界的同一次连点也不能连扣两枚。
        if(finishedAt>0&&age-finishedAt<16)return Snow.WAIT;
        if(hot(age)&&finishedAt==0)return Snow.COOL;
        if(finishedAt>0&&age/120==finishedAt/120)return Snow.WAIT;
        return eligible?Snow.GIFT:Snow.KEEP;
    }
    static boolean light(int age){return Math.floorMod(age,96)<48;}
    static int answer(int stage,boolean bright,boolean torch,boolean empty){
        return ((stage%2==0)==bright&&(bright?torch:empty))?stage+1:stage;
    }
    static int still(int elapsed,double dx,double dz,boolean near){
        return near&&dx*dx+dz*dz<.012?elapsed+4:0;
    }
    static boolean behind(double x,double z,float yaw){
        double a=Math.toRadians(yaw);
        return z*Math.cos(a)-x*Math.sin(a)<-.35*Math.hypot(x,z);
    }
    static Vec3 warningPoint(Vec3 from,Vec3 target,int i){
        // 十二点包含两端，尾点始终压在锁定时玩家所站的位置。
        return from.m_82549_(target.m_82546_(from).m_82490_(i/11.));
    }
    static double multiplier(int d,boolean winding,boolean hot){
        if(d==3)return hot?1.25:.5;
        if(d==1||d==4)return winding?.6:1.15;
        return 1;
    }
    static boolean acceptsHit(boolean young,boolean settled,boolean fighting,boolean melee,boolean shot){
        return !young&&!settled&&(fighting||melee||shot);
    }
    private FaunaRules(){}
}
