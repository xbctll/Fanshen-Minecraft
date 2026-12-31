package fanshen.mine;

import java.io.*;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.util.*;

/** 纯 Java 17 验证，不启动游戏。可传入一份实际客户端导出的 available.tsv 核对物品。 */
public final class RouteStoryCheck {
    private static int checks;
    private static void check(boolean ok,String message){
        checks++;if(!ok)throw new AssertionError(message);
    }
    private static List<String> lines(String file) throws IOException{
        try(var input=RouteStoryCheck.class.getResourceAsStream("/"+file)){
            if(input==null)throw new IOException("缺少 "+file);
            return new String(input.readAllBytes(),StandardCharsets.UTF_8).lines()
                .filter(l->!l.isBlank()&&!l.startsWith("#")).toList();
        }
    }
    private static void pairings(){
        UUID a=new UUID(2,6),b=new UUID(1,8);RouteTiming t=new RouteTiming();
        check(!t.observe(100,4,11,3,2,1,2),"旧存档不能凭历史值触发连段");
        check(!t.icy(101)&&!t.loan(101)&&!t.shifted(101),"入服基线");
        check(!t.observe(110,4,12,4,2,1,2),"首次借技没有前置化形");
        check(t.icy(190)&&!t.icy(191)&&!t.icy(109),"落冰四秒窗口");
        check(t.loan(210)&&!t.loan(211),"借技五秒窗口");
        check(t.observe(510,5,12,4,3,1,2),"人形接借形二十秒边界");
        check(t.ambush(555)&&!t.ambush(556),"影剑窗口");
        check(!t.observe(912,5,13,4,3,2,2),"超过二十秒");
        check(t.burning(1012)&&!t.burning(1013),"烈息五秒窗口");
        check(t.observe(920,6,13,4,3,2,3)&&t.frost(1000),"借形接人形");
        check(!t.observe(921,6,13,4,3,2,3),"重复检查不得重触发");
        t.guard(1000,a);
        check(t.afterBlock(1060,a)&&!t.afterBlock(1060,b)&&!t.afterBlock(1061,a),"格挡追同一敌人");
        t.shoot(1010,b);
        check(t.afterShot(1110,b)&&!t.afterShot(1011,a)&&!t.afterShot(1111,b),"弓后接刀");
        t.meal(1100);
        check(t.fed(1500)&&!t.fed(1501),"饱餐二十秒");
        check(!t.change(1200,a,"sword")&&!t.change(1200,a,"axe"),"同一刻两次伤害不算换刀");
        check(!t.change(1201,b,"sword")&&!t.change(1202,b,"sword"),"换人或重复武器不能触发");
        check(t.change(1282,b,"axe")&&!t.change(1363,b,"sword"),"换手四秒窗口");
        check(!t.hunt(1300,"husk")&&!t.hunt(1340,"husk")&&t.hunt(1500,"spider")&&!t.hunt(1661,"witch"),"异种连斩八秒");
        var fresh=new RouteTiming();fresh.observe(1700,6,13,4,3,2,3);
        var first=RouteTiming.tap(null,5,9);
        check(first.taps()==1&&RouteTiming.tap(first,5,10)==first,"同一按键去抖");
        var twice=RouteTiming.tap(first,5,120);
        check(twice.taps()==2&&RouteTiming.tap(twice,5,810).taps()==3,"回家不催第三声");
        check(RouteTiming.tap(twice,3,130).taps()==1&&RouteTiming.tap(twice,5,0).taps()==1,"换门与时间异常");
        check(!fresh.shifted(1701)&&!fresh.ambush(1701)&&!fresh.afterBlock(1701,a),"临时连段不会跨角色复用");
    }
    private static void legacy(){
        String[] forms={"zombie","wolf","spider","cow","rabbit","chicken","iron_golem"};
        int[] slots={9,13,14,5,16,6,4};
        String[] parts={"ARM","UPPER","FORE","PALM","DIGIT","HEAD","NECK","EYE","MOUTH","TORSO","SPINE","SKIN",
            "HEART","LUNG","LIVER","STOMACH","GUT","THIGH","SHIN","FOOT","HIP","TAIL","WING","SHELL","GILL","TENTACLE","CORE"};
        for(int mask=0;mask<128;mask++){
            StringBuilder raw=new StringBuilder("55,rcow,piron_golem,other");
            long bits=0;
            for(int j=0;j<forms.length;j++)if((mask&(1<<j))!=0){
                raw.append(",g").append(forms[j]);bits|=1L<<slots[j];
            }
            var state=LegacySlots.read(raw.toString());
            for(String part:parts){
                long[] candidates=switch(part){
                    case "ARM"->new long[]{7L<<6|31L<<20,7L<<9|31L<<25};
                    case "UPPER"->new long[]{1L<<6,1L<<9};
                    case "SHIN"->new long[]{1L<<13,1L<<16};
                    case "FOOT"->new long[]{1L<<14,1L<<17};
                    case "SKIN","SHELL"->new long[]{1L<<5};
                    case "SPINE"->new long[]{1L<<4};
                    case "TORSO"->new long[]{15L<<2|7L<<33|1L<<32};
                    default->new long[]{0};
                };
                boolean all=true;for(long candidate:candidates)if((bits&candidate)==0)all=false;
                check(all==state.hard(part),"永久占位 "+raw+" "+part);
            }
            check(state.onePairOnly()==(100-Integer.bitCount(mask)*10-20<12),"旧档共存预算 "+raw);
        }
        check(!LegacySlots.hard("7,rcow,pcow","SKIN"),"认可和未移植的部件不能顶替实操");
        check(!LegacySlots.hard("gzombie,gzombie","ARM"),"重复记录不占另一侧");
        check(!LegacySlots.hard(null,"ARM")&&!LegacySlots.hard("gcow",null),"空档与无效部位");
    }
    // 路线编号从零起。完成见闻、取得战利品和领取路线补给是不同的事件。
    private static void checkRealms(List<String> source){
        int[] vaults={62,65,94,106,121};
        String[] drops={"海洋之心","金苹果","蓝冰","恶魂之泪","末地水晶"};
        String[] supplies={"nautilus_shell*1","golden_apple*1","packed_ice*8","magma_cream*3","ender_pearl*4"};
        for(int d=0;d<vaults.length;d++){
            int vault=vaults[d],court=63+d*16,rematch=165+d;
            String name="第 "+(d+1)+" 界";
            var light=RouteStory.step(vault,5);
            check(light.contains("心灯")&&light.contains("亮")&&light.contains("右击"),name+" 解开机关后还须右击心灯");
            check(RouteStory.step(court,5).contains(drops[d]),name+" 王庭战利品");
            check(RouteStory.supply(court).equals("minecraft:"+supplies[d]),name+" 路线补给");
            String[] row=source.get(rematch).split("[|]",-1);
            check(row[4].startsWith("x~d"+d+"evade~")&&RouteStory.step(rematch,0).contains("阵内"),
                name+" 躲过攻击必须在阵内");
            check(row[7].startsWith("x~d"+d+"loot~")&&RouteStory.step(rematch,3).contains("王印")&&
                RouteStory.step(rematch,3).contains(drops[d]),name+" 王印记录与战利品");
            check(row[8].startsWith("x~d"+d+"set~")&&row[9].startsWith("x~d"+d+"again~")&&
                RouteStory.links(rematch,4).equals("3")&&RouteStory.links(rematch,5).equals("3"),
                name+" 借技与复胜分别接王印");
            check(!RouteStory.after(rematch).contains("学会了"),name+" 复胜不保证学会借技");
        }
        // 即使没读灯塔见闻，玩家也能先看到这些路线。不能在预览里直接播出回话。
        for(int r:new int[]{63,108,165})
            check(!RouteStory.line(r).contains("你上岸了没"),"路线预览抢先回话 "+r);
    }
    // 「门框余火」可先于暮色开放，连末项结语也可能早于第四封信。
    private static void checkLetterAndWorkshop(List<String> routes){
        for(int r:new int[]{61,64}){
            String[] row=routes.get(r).split("[|]",-1);
            String preview=row[2]+row[3]+RouteStory.line(r);
            if(r==64)preview+=RouteStory.after(r);
            for(String spoiler:List.of("我写","你写","亲笔","笔迹","字迹","明天","城","在烧"))
                check(!preview.contains(spoiler),"第四封信未取回，路线 "+r+" 泄露「"+spoiler+"」");
        }
        // 井与塔的信：只有在第四封信首胜后才能看见落款日期。
        check(routes.get(61).split("[|]",-1)[5].startsWith("x~letter3~1~")
            &&RouteStory.links(61,5).equals("1"),"落款结语必须依赖第四封信");
        String workshop=routes.get(106).split("[|]",-1)[3]+RouteStory.step(106,5);
        check(!workshop.contains("风轮")&&!workshop.contains("锻锤")&&!workshop.contains("水轮"),
            "换火车间的机关顺序应从现场线索推断");
    }
    public static void main(String[] args)throws IOException{
        pairings();legacy();
        var source=lines("routes.tsv");var prose=lines("route_story.tsv");var main=lines("expedition.tsv");
        check(main.size()==66&&source.size()==176&&prose.size()==source.size(),"主线与信札行数");
        String book=RouteStory.step(112,3);
        check(source.get(112).split("[|]",-1)[7].startsWith("i~minecraft:enchanted_book~1~")
            &&book.contains("附魔书")&&!book.contains("遗迹")&&!book.contains("书库"),"持有附魔书即可，不限来源");
        checkLetterAndWorkshop(source);
        checkRealms(source);
        Set<String> loaded=null;
        if(args.length>0){
            loaded=new HashSet<>();
            for(String raw:Files.readAllLines(Path.of(args[0]),StandardCharsets.UTF_8))loaded.add(raw.split("\\t",2)[0]);
        }
        Set<String> actions=new HashSet<>(),stats=new HashSet<>(),baseKeys=new HashSet<>(),practice=new HashSet<>();
        var staged=Set.of("x/pitshelf","x/crystal","x/dragon","x/feed","x/seal");
        Set<String> names=new HashSet<>(),quotes=new HashSet<>(),goals=new HashSet<>(),gifts=new HashSet<>();
        int[] chapters=new int[11];Arrays.fill(chapters,6);
        for(int i=0;i<source.size();i++){
            var row=source.get(i).split("[|]",-1);var name="第 "+(i+1)+" 条路线";
            check(row.length==10&&Integer.parseInt(row[0])==1+i/16,name+" 所在章节");
            check(Integer.parseInt(row[1])>=-1&&Integer.parseInt(row[1])<main.size(),name+" 主线入口");
            check(names.add(row[2])&&!row[3].isBlank()&&row[3].length()<=42,name+" 题名及提示");
            var line=RouteStory.line(i);var after=RouteStory.after(i);var supply=RouteStory.supply(i);
            check(!line.isBlank()&&quotes.add(line)&&line.length()<=30,name+" 信札");
            check(!after.isBlank()&&after.length()<=22,name+" 去向");
            check(supply.matches("[a-z0-9_]+:[a-z0-9_]+\\*[1-9][0-9]?"),name+" 补给");
            var tokens=supply.split("\\*");
            check(Integer.parseInt(tokens[1])<=64&&(loaded==null||loaded.contains(tokens[0])),name+" 补给物品");
            gifts.add(tokens[0]);
            for(int j=0;j<6;j++){
                var node=row[4+j].split("~",-1);String item=name+" 目标 "+(j+1);
                check(node.length==5&&node[0].matches("[imcuknpgfxsa]")&&Integer.parseInt(node[2])>0,item+" 类型与数量");
                String signature=node[0]+"/"+node[1];
                check(baseKeys.add(signature)||staged.contains(signature),item+" 不应靠增加数量重复目标 "+signature);
                if(node[0].equals("x")&&node[1].startsWith("feat_"))actions.add(node[1]);
                if(node[0].equals("s"))stats.add(node[1]);
                if(node[0].equals("a"))practice.add(node[1]);
                check(goals.add(node[0]+"/"+node[1]+"/"+node[2]),item+" 重复计数目标");
                check(!node[3].isBlank()&&!node[3].contains("不可合成的")&&!node[3].startsWith("item."),item+" 名称");
                if(loaded!=null){
                    check(loaded.contains(node[4]),item+" 图标 "+node[4]);
                    if("imcu".contains(node[0]))check(loaded.contains(node[1]),item+" 物品 "+node[1]);
                }
                String tip=RouteStory.step(i,j);
                check(!tip.isBlank()&&tip.length()<=42,item+" 行动指引");
                String prereq=RouteStory.links(i,j);
                if(!prereq.isBlank()&&!prereq.equals("-")){
                    var parents=new HashSet<Integer>();
                    for(String index:prereq.split("[&/]")){
                        int k=Integer.parseInt(index);
                        check(k>=0&&k<j&&parents.add(k),item+" 非法前置 "+index);
                    }
                }
                chapters[i/16]++;
            }
        }
        check(RouteStory.line(-1).isEmpty()&&RouteStory.step(0,6).isEmpty()&&RouteStory.after(source.size()).isEmpty(),"缺省信札");
        for(int n:chapters)check(n>=100,"章节未达百节点");
        System.out.println("RouteStoryCheck OK "+checks+" checks, "+source.size()+" routes, "+goals.size()+" goals, "+gifts.size()+" supplies, "+actions.size()+" actions, "+stats.size()+" stats, "+practice.size()+" species trials, "+Arrays.toString(chapters));
    }
    private RouteStoryCheck(){}
}
