package fanshen.mine;

import java.io.*;
import java.nio.charset.StandardCharsets;
import java.util.*;
import org.objectweb.asm.ClassReader;
import org.objectweb.asm.Handle;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.InvokeDynamicInsnNode;
import org.objectweb.asm.tree.MethodNode;
import org.objectweb.asm.tree.MethodInsnNode;

/** 只检查任务栏文字。信札对白和实时战斗预警不受此限制。 */
public final class JourneyCopyCheck {
    private static List<String> rows(String file) throws IOException {
        try(var input=JourneyCopyCheck.class.getResourceAsStream("/"+file)){
            if(input==null)throw new IOException(file);
            return new String(input.readAllBytes(),StandardCharsets.UTF_8).lines()
                .filter(s->!s.isBlank()&&!s.startsWith("#")).toList();
        }
    }
    private static void check(String id,String text){
        if(text.isBlank()||text.length()>42||text.contains("undefined"))
            throw new AssertionError(id+" 缺少目标或超出两行 "+text);
        for(String tip:List.of("带一组方块","垫到黑石长廊","见她抬手","先找僵尸练","先留点耐久","随时能切到","想稳一点",
                "先穿好皮甲","盾挡吃力可切法师","用猎叉拉开距离"))
            if(text.contains(tip))throw new AssertionError(id+" 混入打法教学 "+tip);
    }
    // 只测正文函数会漏掉更新时绕回旧攻略的情况，因此还要检查成品的实际调用。
    private static ClassNode readClass(Class<?> owner) throws IOException {
        var type=new ClassNode();
        String file=owner.getSimpleName()+".class";
        try(var input=owner.getResourceAsStream(file)){
            if(input==null)throw new IOException("缺少 "+file);
            new ClassReader(input).accept(type,ClassReader.SKIP_DEBUG|ClassReader.SKIP_FRAMES);
        }
        // 同时查共享工厂和辅助方法，防止把旧攻略移到另一层后漏检。
        for(var method:type.methods)for(var op:method.instructions)
            if(op instanceof MethodInsnNode call&&call.owner.equals("fanshen/mine/Relay")&&call.name.equals("hint"))
                throw new AssertionError(type.name+"."+method.name+" 仍由 Relay.hint 覆盖");
        return type;
    }
    private static MethodNode method(ClassNode type,String name,String desc){
        var matches=type.methods.stream().filter(m->m.name.equals(name)&&(desc==null||m.desc.equals(desc))).toList();
        if(matches.size()!=1)throw new AssertionError("找不到唯一方法 "+type.name+"."+name);
        return matches.get(0);
    }
    private static boolean calls(MethodNode caller,ClassNode owner,MethodNode target){
        for(var op:caller.instructions)
            if(op instanceof MethodInsnNode call&&call.owner.equals(owner.name)
                &&call.name.equals(target.name)&&call.desc.equals(target.desc))return true;
        return false;
    }
    private static void requireCall(ClassNode from,String entry,ClassNode to,String target){
        if(!calls(method(from,entry,null),to,method(to,target,null)))
            throw new AssertionError("远征正文调用中断 "+from.name+"."+entry+" → "+to.name+"."+target);
    }
    // 只认 claimed 实际传给 computeIfPresent 的回调，不猜编译器生成的名称或序号。
    private static void checkClaimRefresh(ClassNode data){
        var claimed=method(data,"claimed",null);
        var node=method(data,"node",null);
        for(var op:claimed.instructions){
            if(!(op instanceof InvokeDynamicInsnNode dyn)||!dyn.name.equals("apply")
                ||!dyn.desc.endsWith(")Ljava/util/function/BiFunction;")
                ||!dyn.bsm.getOwner().equals("java/lang/invoke/LambdaMetafactory")
                ||!(dyn.bsm.getName().equals("metafactory")||dyn.bsm.getName().equals("altMetafactory")))continue;
            var next=op.getNext();
            while(next!=null&&next.getOpcode()<0)next=next.getNext();
            if(!(next instanceof MethodInsnNode use)||!use.owner.equals("java/util/Map")
                ||!use.name.equals("computeIfPresent")
                ||!use.desc.equals("(Ljava/lang/Object;Ljava/util/function/BiFunction;)Ljava/lang/Object;"))continue;
            // LambdaMetafactory 的第二个静态参数是实现方法句柄，按所属类、方法名和签名精确解析。
            if(dyn.bsmArgs.length<3||!(dyn.bsmArgs[1] instanceof Handle impl)
                ||!impl.getOwner().equals(data.name))continue;
            var body=method(data,impl.getName(),impl.getDesc());
            if(calls(body,data,node))return;
        }
        throw new AssertionError("领奖刷新未通过 claimed 的 computeIfPresent 回调调用 node");
    }
    // 正常刷新和领奖刷新都要从同一个节点工厂取正文，不能只查其中一条。
    private static void checkEntry() throws IOException {
        var data=readClass(JourneyData.class);
        requireCall(data,"update",data,"node");
        requireCall(readClass(Trails.class),"tick",data,"claimed");
        checkClaimRefresh(data);
        requireCall(data,"node",data,"goalText");
    }
    private static void checkGoal(int index,String expected){
        var spec=JourneyData.GRAPH.get(index);
        String id="节点 "+index+" "+spec.name();
        check(id,expected);
        String actual=JourneyData.goalText(spec);
        if(!expected.equals(spec.tip())||!expected.equals(actual))
            throw new AssertionError(id+" 原表「"+expected+"」载入「"+spec.tip()+"」显示「"+actual+"」");
    }
    // 交差读的是委托表，不能把远征已记下的物品峰值当作当前库存。
    private static void checkOrders() throws IOException {
        var notes=rows("field_notes.tsv");
        if(notes.size()!=168||Orders.byKey.size()!=notes.size()||Orders.BOOK.size()!=26)
            throw new AssertionError("委托数量或分组变化");
        int count=0;
        for(String line:notes){
            String[] a=line.split("[|]",-1);
            if(a.length!=7)throw new AssertionError("委托缺列 "+a[0]);
            var job=Orders.byKey.get(a[0]);
            if(job==null||job.chapter()!=Integer.parseInt(a[1])-1||!job.group().equals(a[2])||
                !job.title().equals(a[3])||!job.text().equals(a[4]))
                throw new AssertionError("委托载入后与原表不符 "+a[0]);
            check(job.key(),job.text());
            var goals=new StringJoiner(" ");
            for(var g:job.goals()){
                goals.add(g.kind()+g.key()+(g.count()==1?"":"*"+g.count()));
                count++;
            }
            var prize=job.prize();
            String reward=prize.key()+(prize.count()==1?"":"*"+prize.count());
            if(!goals.toString().equals(a[5])||!reward.equals(a[6]))
                throw new AssertionError("委托条件或报酬错位 "+job.key());
        }
        if(count!=296)throw new AssertionError("委托条件总数错误 "+count);
        // 委托页能在信件解锁前翻阅，题名和正文都不能提前揭底。
        var tower=Orders.byKey.get("p4_13");
        if(tower==null||!tower.goals().equals(List.of(new Orders.Goal('r',"3",1)))||
            !tower.text().contains("塔上的来信"))
            throw new AssertionError("塔窗委托与第四封信不对应");
        String teaser=tower.title()+tower.text();
        for(String spoiler:List.of("我写","你写","亲笔","笔迹","字迹","明天","城","在烧"))
            if(teaser.contains(spoiler))throw new AssertionError("塔窗委托提前揭晓 "+spoiler);
        var feather=Orders.byKey.get("p4_3");
        var quiet=Orders.byKey.get("p4_4");
        if(!feather.title().contains("渡鸦")||!feather.text().contains("渡鸦羽毛")||
            !feather.goals().contains(new Orders.Goal('i',"twilightforest:raven_feather",1))||
            !quiet.prize().key().equals("twilightforest:raven_feather"))
            throw new AssertionError("渡鸦羽毛的委托与奖励不对应");
        for(var job:List.of(Orders.byKey.get("p3_3"),quiet)){
            if(!job.goals().contains(new Orders.Goal('q',"17",1))||
                !job.text().contains(JourneyData.GRAPH.get(17).name()))
                throw new AssertionError("委托须说明护符入匣的整项条件 "+job.key());
        }
    }
    public static void main(String[] args) throws IOException {
        checkOrders();
        checkEntry();
        var main=rows("expedition.tsv");var routes=rows("routes.tsv");
        if(main.size()!=66||routes.size()!=176||JourneyData.GRAPH.size()!=1122)
            throw new AssertionError("主线、路线或远征节点数量变化");
        for(int n=0;n<main.size();n++){
            var fields=main.get(n).split("\\|",-1);
            if(!fields[1].equals(JourneyData.GRAPH.get(n).name()))
                throw new AssertionError("主线标题与表不符 "+n);
            if(ChapterRoad.chapter(n)>=0&&!fields[6].contains("章印"))
                throw new AssertionError("关口说明漏了章印 "+fields[1]);
            checkGoal(n,fields[6]);
        }
        // 三种凭证只说明成圣页的条件，不限制取得章印后的入场选择。
        String gate=JourneyData.goalText(JourneyData.GRAPH.get(56));
        for(String part:List.of("裂界资格","任一终焉章印","三封驿信","三族认可","三界救助"))
            if(!gate.contains(part))throw new AssertionError("破开星门漏写 "+part);
        // 信札按稳定路线号取值，不能让生产解析器同时生成预期和实际值。
        Map<Integer,String[]> stories=new HashMap<>();
        for(String line:rows("route_story.tsv")){
            var row=line.split("\\|",-1);
            int route=Integer.parseInt(row[0]);
            if(row.length!=11||route<0||route>=routes.size()||stories.put(route,row)!=null)
                throw new AssertionError("信札列数或路线编号异常 "+route);
        }
        int goals=main.size();
        Set<String> longNames=new TreeSet<>();
        for(int i=0;i<routes.size();i++){
            var fields=routes.get(i).split("\\|",-1);
            var story=stories.get(i);
            if(story==null||!story[2].equals(RouteStory.after(i)))
                throw new AssertionError("路线收尾缺失或错位 "+i);
            var route=Trails.ROUTES.get(i);
            if(!fields[2].equals(route.name())||!fields[3].equals(route.story())||
                !story[1].equals(RouteStory.line(i))||!story[3].equals(RouteStory.supply(i)))
                throw new AssertionError("路线预览或补给错位 "+i);
            check(fields[2],fields[3]);check(fields[2],story[2]);
            for(int j=0;j<6;j++){
                String text=story[5+j];
                checkGoal(goals,text);
                var goal=fields[4+j].split("~");
                if(!goal[3].equals(Trails.step(goals).label()))
                    throw new AssertionError("路线目标短名错位 "+goals);
                if(text.startsWith("来源 · ")||text.equals("暮色森林"))
                    throw new AssertionError("只写了地点，没写要做的事 "+goals);
                // 原表物品与方块的最长短名为八字，超出时列出候选，字形宽度留给窄屏实测。
                if("imcu".contains(goal[0])&&goal[3].codePointCount(0,goal[3].length())>8)
                    longNames.add(goals+" "+goal[3]);
                if(goal[0].equals("k")&&goal[1].equals("cataclysm:scylla")&&
                    !(text.contains("卫城")&&text.contains("右击")))
                    throw new AssertionError("卫城缺少开战条件");
                goals++;
            }
        }
        if(!longNames.isEmpty())System.out.println("窄屏需复核的素材名 "+longNames);
        System.out.println("JourneyCopyCheck OK: "+goals+" goals, "+routes.size()+" routes");
    }
}
