package fanshen.mine;

import java.util.*;
import java.util.function.IntPredicate;
import net.minecraft.nbt.CompoundTag;

/** 一个路口有两种解法。每种解法含两组，各选其中一条；路线编号与旧存档一一对应。 */
final class ChapterRoad {
    record Fork(String hunt,String guard,String labels,int[] routes){
        Fork {
            if(routes.length!=16||labels.split(" ").length!=4)throw new IllegalArgumentException(labels);
        }
        String title(int band){return labels.split(" ")[band];}
    }
    static final Fork[] BOOK={
        new Fork("捡起一件异种遗蜕","面包、营火或蜂箱，亲手做过就算","对付怪物 野外见闻 营地生活 打铁和远行",
            new int[]{1,7,11,14, 2,8,10,13, 0,3,6,12, 4,5,9,15}),
        new Fork("装上同种生物的两种部位，以人形借技","完成一项流派训练","移植与借技 兵器和法术 手艺与化形 灶台和药锅",
            new int[]{20,21,22,23, 16,18,28,31, 17,19,27,30, 24,25,26,29}),
        new Fork("以人形击败矿监，异种移植须生效","完成「盔甲架旁」末项，或救出老六并听他应声。","采场里的敌人 探洞采矿 矿道设施 矿上的差事",
            new int[]{32,37,38,46, 36,39,41,43, 33,34,35,44, 40,42,45,47}),
        new Fork("在苔潮列岛猎杀成年引潮鳐，击败沉钟司祭","在苔潮列岛跟完三道潮痕，空手右击船坞亮起的心灯","拦路的守卫 暮色首领 林间与船坞 行装和来信",
            new int[]{48,50,52,63, 49,51,53,57, 54,55,56,62, 58,59,60,61}),
        new Fork("在赤砂断层猎杀成年砂铃蜥，击败赤砂刑官","在赤砂断层听铃静立两秒，空手右击风井亮起的心灯","火海与赤砂 下界的猎物 门、灯和买卖 下界手艺",
            new int[]{67,69,72,79, 71,73,77,78, 64,65,66,68, 70,74,75,76}),
        new Fork("在悬霜天脊猎杀成年雪灯鹿，击败霜冠猎手","在悬霜天脊送幼鹿找母鹿，空手右击雪桥亮起的心灯","挑战首领 战利品 探访遗迹 搜集材料",
            new int[]{80,83,89,95, 81,86,88,91, 84,87,92,94, 82,85,90,93}),
        new Fork("在烬海深炉猎杀成年炉甲兽，击败赤炉掌火人","在烬海深炉给炉甲兽降温，空手右击车间亮起的心灯","各地战利品 山海里的动物 远行的准备 寻宝与交易",
            new int[]{97,101,105,111, 99,100,102,107, 96,103,104,106, 98,108,109,110}),
        new Fork("在无昼群星猎杀成年食星蛾，击败吞星守夜人","在无昼群星回应食星蛾三次，空手右击天仪亮起的心灯","末地与群星 异乡的强敌 从要塞到外岛 龙息与外岛",
            new int[]{114,118,120,127, 122,124,125,126, 112,113,116,121, 115,117,119,123}),
        new Fork("用过人形借技，解锁十八种形态","在两个不同的界域，空手右击亮起的心灯","异种移植 龙息与宝物 试试新兵甲 附魔与共鸣",
            new int[]{135,136,137,138, 128,133,134,143, 129,130,131,139, 132,140,141,142}),
        new Fork("取得裂界资格，借过两种生物的战技","取得裂界资格，以下三选一。三封驿信 三族认可 三界救助","蠕虫与龙皇 跨界和借技 援军和补给 归途的灯火",
            new int[]{144,145,148,155, 152,156,159,150, 146,151,147,149, 153,154,157,158}),
        new Fork("以肢体掠夺击败龙皇","以肉身成圣击败龙皇","各地珍宝 化形与影袭 王印与再战 王庭和归家",
            new int[]{160,161,162,164, 170,171,172,173, 163,165,166,167, 168,169,174,175})
    };
    static final List<String> CORNERS=List.of("NW","NE","SW","SE");
    static final int[] GATES={5,11,17,23,29,35,41,47,54,56,65};
    static final int[] EXPLORATION={62,65,94,106,121};
    static int chapter(int id){
        if(id==55)return 8;
        for(int c=0;c<GATES.length;c++)if(GATES[c]==id)return c;
        return -1;
    }
    static boolean voyage(int r){
        for(int i:EXPLORATION)if(r==i)return true;
        return false;
    }
    static boolean stars(int r){return r==148||r==149;}
    static boolean special(int node,boolean[] done){
        int b=node-5;
        if(voyage(Trails.route(node)))return done[b+2]&&(done[b+3]||done[b+4]);
        int n=0;
        for(int i=1;i<=4;i++)if(done[b+i])n++;
        return n>=3;
    }
    // 星门之后才能完成的路线保留为出征后的延伸，不拿它们当开门前的选项。
    static boolean later(int r){return r==147||r==148||r==149||r==150||r==155;}
    static int choices(int c,int b){
        int count=0;
        for(int i=0;i<4;i++)if(!later(BOOK[c].routes[4*b+i]))count++;
        return count;
    }
    static int band(int route){
        int[] routes=BOOK[route/16].routes;
        for(int i=0;i<16;i++)if(routes[i]==route)return i/4;
        throw new IllegalArgumentException("未编入章节 "+route);
    }
    static boolean contributes(int count,boolean end){return count>=4||end&&count>=3;}
    record Support(int letters,int kin,int aid){
        boolean met(){return letters>=3||kin>=3||aid>=3;}
    }
    record Progress(long bands,int hunt,int guard,int trophies,int pledges,Support support){
        // 旧调用没有分项实绩，界面不据此推算进度。
        Progress(long bands,int hunt,int guard,int trophies,int pledges){
            this(bands,hunt,guard,trophies,pledges,null);
        }
        boolean band(int c,int b){return (bands&(1L<<(4*c+b)))!=0;}
        boolean proof(int c,boolean flesh){return ((flesh?hunt:guard)&1<<c)!=0;}
        boolean ready(int c,boolean flesh){
            int b=flesh?0:2;
            return proof(c,flesh)&&band(c,b)&&band(c,b+1);
        }
        boolean open(int c){return c<0||ready(c,true)||ready(c,false);}
    }
    static boolean has(CompoundTag t,String k){return t.m_128451_(Trails.KEY+k)>0;}
    static boolean used(CompoundTag t){return t.m_128451_("fanshen.bestiary.borrowed")>0;}
    // 支线未开放时也会保存原版制作统计。只认对应制作动作的峰值或旧完成记录，
    // 不提前结算支线，也不把背包持有、使用和放置计作制作。
    private static boolean crafted(CompoundTag t,IntPredicate done,int node){
        return done.test(node)||t.m_128451_(JourneyData.PEAKS[node])>0;
    }
    private static boolean provision(CompoundTag t,IntPredicate done){
        return crafted(t,done,Trails.first(3)+5)||crafted(t,done,Trails.first(6)+4)
            ||crafted(t,done,Trails.first(12)+4);
    }
    static boolean proof(CompoundTag t,IntPredicate done,int c,boolean flesh){
        return proof(t,done,c,flesh,support(t));
    }
    private static boolean proof(CompoundTag t,IntPredicate done,int c,boolean flesh,Support support){
        if(c>=3&&c<=7){
            int d=c-3;
            return flesh?has(t,"wild"+d+"hunt")&&has(t,"d"+d+"lord"):
                         has(t,"wild"+d+"peace")&&has(t,"d"+d+"vault");
        }
        var rack=t.m_128469_("fanshen.harvest.v1");
        return switch(c){
            case 0->flesh?!rack.m_128469_("stock").m_128431_().isEmpty():provision(t,done);
            case 1->flesh?used(t):done.test(10);
            case 2->flesh?done.test(14)&&t.m_128471_(JourneyData.FOREMAN_GRAFT):
                    done.test(Trails.first(47)+5)||done.test(Trails.first(40)+5);
            case 8->flesh?used(t)&&t.m_128451_("fanshen.bestiary.total")>=18:vaults(t)>=2;
            case 9->(done.test(54)||done.test(55))&&(flesh?twoDonors(t):support.met());
            case 10->(t.m_128451_(JourneyData.P+"wins")&(flesh?1:2))!=0;
            default->false;
        };
    }
    // 沿用旧档的三套实绩，只读不补发。狩猎也能留下 bond，救助只认各界的 peace。
    private static Support support(CompoundTag t){
        int mail=t.m_128451_("fanshen.relay.read");
        int letters=mail<0?0:Integer.bitCount(mail&255);
        int helped=0;
        for(int d=0;d<5;d++)if(t.m_128451_(FaunaRules.key(d,"peace"))==1)helped++;
        int kin=0;
        for(String token:t.m_128461_("fanshen.growth.v1").split(",")){
            kin|=switch(token){
                case "rzombie"->1;case "rwolf"->2;case "rspider"->4;case "rcow"->8;
                case "rrabbit"->16;case "rchicken"->32;case "riron_golem"->64;
                default->0;
            };
        }
        return new Support(Math.min(3,letters),Math.min(3,Integer.bitCount(kin)),Math.min(3,helped));
    }
    static int vaults(CompoundTag t){
        int n=0;for(int i=0;i<5;i++)if(has(t,"d"+i+"vault"))n++;return n;
    }
    static boolean twoDonors(CompoundTag t){
        int n=0;
        for(String key:t.m_128431_())if(key.startsWith(Trails.KEY+"borrow.")&&t.m_128451_(key)>0&&++n==2)return true;
        return false;
    }
    static Progress scan(CompoundTag t,IntPredicate done){
        long bands=0;int hunt=0,guard=0;
        Support support=support(t);
        for(int c=0;c<BOOK.length;c++){
            if(proof(t,done,c,true,support))hunt|=1<<c;
            if(proof(t,done,c,false,support))guard|=1<<c;
            for(int j=0;j<16;j++){
                long bit=1L<<(c*4+j/4);
                if((bands&bit)!=0)continue;
                int route=BOOK[c].routes[j];
                if(later(route)&&!done.test(56))continue;
                int first=Trails.first(route),count=0;
                for(int i=0;i<6;i++)if(done.test(first+i))count++;
                if(contributes(count,done.test(first+5)))bands|=bit;
            }
        }
        int trophies=0,pledges=0;
        for(int i=0;i<BOOK.length;i++){
            if((bands>>>(4*i)&3)==3)trophies|=hunt&1<<i;
            if((bands>>>(4*i+2)&3)==3)pledges|=guard&1<<i;
        }
        return new Progress(bands,hunt,guard,trophies,pledges,support);
    }
    private ChapterRoad(){}
}
