package fanshen.mine;

import java.util.Arrays;
import java.util.Set;
import net.minecraft.nbt.CompoundTag;

/** 按 24ee8c5 的存档编号独立验收。每行四栏，栏内顺序可变，跨栏会改变旧进度。 */
public final class IndependentJourneyCheck {
    private static final String[] OLD={
        "初猎 寻迹 营地 行旅","取蜕 换手 锤炼 补给","井下 夺宝 支护 归途",
        "截潮 伏魔 渡口 同盟","夺砂 火猎 渡火 锻造","狩王 战利 雪路 搜寻",
        "劫火 采样 后勤 集结","追星 异猎 踏空 返航","异躯 取器 重铸 传承",
        "噬界 备猎 烽火 归乡","征服 百相 巡境 家书"
    };
    private static final int[][] ROUTES={
        {1,7,11,14, 2,8,10,13, 0,3,6,12, 4,5,9,15},
        {20,21,22,23, 16,18,28,31, 17,19,27,30, 24,25,26,29},
        {32,37,38,46, 36,39,41,43, 33,34,35,44, 40,42,45,47},
        {48,50,52,63, 49,51,53,57, 54,55,56,62, 58,59,60,61},
        {67,69,72,79, 71,73,77,78, 64,65,66,68, 70,74,75,76},
        {80,83,89,95, 81,86,88,91, 84,87,92,94, 82,85,90,93},
        {97,101,105,111, 99,100,102,107, 96,103,104,106, 98,108,109,110},
        {114,118,120,127, 122,124,125,126, 112,113,116,121, 115,117,119,123},
        {135,136,137,138, 128,133,134,143, 129,130,131,139, 132,140,141,142},
        {144,145,148,155, 150,152,156,159, 146,147,149,151, 153,154,157,158},
        {160,161,162,164, 170,171,172,173, 163,165,166,167, 168,169,174,175}
    };
    private static final Set<Integer> AFTER=Set.of(147,148,149,150,155);

    private static void check(boolean ok,String why){
        if(!ok)throw new AssertionError(why);
    }
    private static void complete(boolean[] done,int route){
        // 独立使用旧档的 66 个关键节点和每线 6 格，不能让错误的偏移自行通过。
        int start=66+6*route;
        Arrays.fill(done,start,start+6,true);
    }
    private static void columns(){
        check(ChapterRoad.BOOK.length==11&&Trails.ROUTES.size()==176,"章节或路线总数改变");
        check(JourneyData.GRAPH.size()==1122,"远征节点总数改变");
        boolean[] seen=new boolean[176];
        for(int c=0;c<11;c++){
            var fork=ChapterRoad.BOOK[c];
            String[] old=OLD[c].split(" ");
            check(fork.routes().length==16,"章节路线数异常 "+(c+1));
            for(int b=0;b<4;b++){
                String where="第 "+(c+1)+" 章第 "+(b+1)+" 栏";
                String title=fork.title(b);
                check(title!=null&&!title.isBlank()&&title.equals(title.strip()),where+" 栏名为空或有首尾空白");
                check(!old[b].equals(title),where+" 仍用旧名 "+title);
                int[] actual=Arrays.copyOfRange(fork.routes(),4*b,4*b+4);
                Arrays.sort(actual);
                for(int j=0;j<4;j++){
                    int r=actual[j];
                    check(r>=0&&r<176&&!seen[r],where+" 编号越界或重复 "+r);
                    seen[r]=true;
                    check(r==ROUTES[c][4*b+j],where+" 路线错组，预期 "+ROUTES[c][4*b+j]+" 实际 "+r);
                    check(Trails.ROUTES.get(r).chapter()==c&&ChapterRoad.band(r)==b,where+" 反查不符 "+r);
                    check(ChapterRoad.later(r)==AFTER.contains(r),"星门前后归类错误 "+r);
                    boolean[] done=new boolean[1122];
                    done[56]=true;
                    complete(done,r);
                    var only=ChapterRoad.scan(new CompoundTag(),n->done[n]);
                    check(only.bands()==(1L<<(4*c+b)),where+" 单线点亮了错误栏目 "+r);
                }
            }
        }
        for(int r=0;r<176;r++)check(seen[r],"遗漏路线 "+r);
    }
    private static void gate(boolean hunt,int prerequisite,int first,int second,boolean allowed){
        var tag=new CompoundTag();
        if(hunt){
            tag.m_128405_("fanshen.trails.borrow.minecraft:spider",1);
            tag.m_128405_("fanshen.trails.borrow.minecraft:husk",1);
        }else tag.m_128405_("fanshen.relay.read",7);
        boolean[] done=new boolean[1122];
        done[prerequisite]=true;
        complete(done,first);
        complete(done,second);
        String pair=prerequisite+" / "+first+" + "+second;
        var before=ChapterRoad.scan(tag,n->done[n]);
        check(before.proof(9,hunt),"未满足页首，无法验证路线 "+pair);
        check(before.ready(9,hunt)==allowed&&!before.ready(9,!hunt),"门前章印错误 "+pair);
        check(JourneyData.canOpen(56,done,before)==allowed,"开门资格错误 "+pair);
        // 模拟另一路已开门。此时 canOpen 会因 done[56] 直接返回真，必须查实际章印。
        done[56]=true;
        var after=ChapterRoad.scan(tag,n->done[n]);
        check(after.ready(9,hunt)&&!after.ready(9,!hunt),"门后未计入对应章印 "+pair);
    }
    public static void main(String[] args){
        columns();
        int[] choices={2,3,2,4};
        for(int b=0;b<4;b++)check(ChapterRoad.choices(9,b)==choices[b],"门前可选数错误 "+b);
        for(int prerequisite:new int[]{54,55}){
            gate(true,prerequisite,144,152,true);
            gate(false,prerequisite,151,153,true);
            gate(true,prerequisite,148,152,false);
            gate(true,prerequisite,155,152,false);
            gate(true,prerequisite,144,150,false);
            gate(false,prerequisite,147,153,false);
            gate(false,prerequisite,149,153,false);
        }
        System.out.println("IndependentJourneyCheck OK 44 栏、176 路线、14 组星门条件");
    }
    private IndependentJourneyCheck(){}
}
