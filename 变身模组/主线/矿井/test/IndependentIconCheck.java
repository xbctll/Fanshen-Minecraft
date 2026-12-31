package fanshen.mine;

import java.io.*;
import java.nio.charset.StandardCharsets;
import java.util.*;
import java.util.regex.Pattern;
import org.objectweb.asm.ClassReader;
import org.objectweb.asm.tree.*;
import static org.objectweb.asm.Opcodes.ACC_STATIC;

/** 用玩家资源和存档编号对照任务主体。绘制接线只读成品类，不初始化客户端。 */
public final class IndependentIconCheck {
    private static final String PKG="fanshen/mine/",SCREEN=PKG+"JourneyScreen",ICONS=PKG+"QuestIcons";
    private static final String NODE=PKG+"JourneyData$Node",VIEW=PKG+"JourneyData$View";
    private static final Pattern ITEM=Pattern.compile("[a-z0-9_.-]+:[a-z0-9_./-]+");
    // 这三格过去共用图集里带勾的方块，尚未达成时也像已完成。
    private static final int CHECKED_BLOCK=2;
    private static final Map<Integer,String> BLOCK_CASES=Map.of(13,"oreEarned",26,"#ancient_debris",62,"clears");

    private static void check(boolean ok,String why){
        if(!ok)throw new AssertionError(why);
    }
    private static InputStream resource(String path){
        return Objects.requireNonNull(IndependentIconCheck.class.getResourceAsStream("/"+path),"缺少测试输入 "+path);
    }
    private static List<String[]> rows(String path) throws IOException {
        try(var in=new BufferedReader(new InputStreamReader(resource(path),StandardCharsets.UTF_8))){
            return in.lines().filter(s->!s.isBlank()).map(s->s.split("[|]",-1)).toList();
        }
    }
    private static void icon(int id,String expected){
        String actual=JourneyData.GRAPH.get(id).icon();
        check(expected.equals(actual)&&ITEM.matcher(actual).matches()&&!actual.equals("minecraft:air"),
            "任务 "+id+" 的物品回退错误，资源 "+expected+"，实际 "+actual);
    }
    private static void catalog() throws IOException {
        var graph=JourneyData.GRAPH;
        var main=rows("expedition.tsv");
        check(main.size()==Trails.BASE,"主图与路线编号边界不一致");
        for(int id=0;id<main.size();id++){
            String[] row=main.get(id);
            check(row[3].equals(graph.get(id).metric()),"主图目标错位 "+id);
            icon(id,"minecraft:"+row[2]);
        }
        BLOCK_CASES.forEach((id,key)->check(key.equals(graph.get(id).metric()),"带勾方块回归样例编号已变 "+id));
        int id=main.size(),route=0;
        for(String[] row:rows("routes.tsv")){
            check(Trails.first(route)==id,"路线起点错位 "+route);
            for(int col=4;col<row.length;col++,id++){
                String[] step=row[col].split("~",-1);
                var actual=Trails.step(id);
                check(Trails.route(id)==route&&actual.kind()==step[0].charAt(0)&&actual.key().equals(step[1]),
                    "路线目标错位 "+id);
                icon(id,step[4]);
            }
            route++;
        }
        check(id==graph.size(),"图标资源与实际任务表长度不一致");
        // 一件可放置物和一个试用目标，防止整段偏移后读写双方一起错位。
        anchor(71,'u',"minecraft:torch");
        anchor(153,'a',"minecraft:husk");
    }
    private static void anchor(int id,char kind,String key){
        var s=Trails.step(id);
        check(s.kind()==kind&&s.key().equals(key),"存档节点 "+id+" 不再对应 "+kind+" / "+key);
    }

    private static int subjects(){
        int end=JourneyData.GRAPH.size(),items=0;
        var mainIcons=new HashSet<Integer>();
        for(int id=0;id<Trails.BASE;id++){
            // 不规定画稿里各图的位置，只核对主图身份独立、回退值不改变主体。
            int icon=QuestSymbols.symbol(id,CHECKED_BLOCK);
            check(!BLOCK_CASES.containsKey(id)||icon!=CHECKED_BLOCK,"任务 "+id+" 仍以带勾方块表示本体");
            check(icon>=1000&&icon==QuestSymbols.symbol(id,-1)&&mainIcons.add(icon),"主图图形缺失或混用 "+id);
            check(QuestSymbols.action(id)==0,"主图误挂了支线动作 "+id);
        }
        for(int id:new int[]{-1,end}){
            check(QuestSymbols.symbol(id,73)==73&&QuestSymbols.symbol(id,-1)==-1,"未知任务没有保留回退值 "+id);
            check(QuestSymbols.action(id)==0,"未知任务冒出动作标记 "+id);
        }
        Map<String,Integer> creatures=new HashMap<>();
        Map<Character,Integer> actions=new HashMap<>();
        for(int id=Trails.BASE;id<end;id++){
            var s=Trails.step(id);
            int icon=QuestSymbols.symbol(id,-1),action=QuestSymbols.action(id);
            if("cimus".indexOf(s.kind())>=0){
                // 即使调用者传入通用图形，物品任务也应展示资源表中的实际物品。
                check(QuestSymbols.symbol(id,CHECKED_BLOCK)==-1,"物品任务被通用图形替代 "+id);
                items++;
            }else if("kanpf".indexOf(s.kind())>=0){
                check(icon>=0&&action>0,"生物任务缺主体或动作标记 "+id);
                check(actions.computeIfAbsent(s.kind(),k->action)==action,"同一动作的标记不一致 "+id);
                check(creatures.computeIfAbsent(s.key(),k->icon)==icon,"同一生物的主体图标不一致 "+id);
            }
        }
        check(items>0&&actions.size()>1&&new HashSet<>(actions.values()).size()==actions.size(),
            "物品回退未覆盖，或不同生物动作共用同一标记");
        // 砂丘送水的击败与试用，开凿之前的制作与放置。识别同一目标，区分不同动作。
        pair(151,153,'k','a',"minecraft:husk");
        pair(260,261,'c','u',"minecraft:lantern");
        // 同一进度键有两个投喂目标，凭目标量区分，不改进度键。
        anchor(944,'x',"feed");anchor(945,'x',"feed");
        check(Trails.step(944).need()!=Trails.step(945).need()&&
              QuestSymbols.symbol(944,-1)!=QuestSymbols.symbol(945,-1),"两次投喂使用了相同图形");
        return items;
    }
    private static void pair(int a,int b,char first,char second,String key){
        anchor(a,first,key);anchor(b,second,key);
        int x=QuestSymbols.action(a),y=QuestSymbols.action(b);
        check(x>0&&y>0&&x!=y,"同对象动作未区分 "+a+" / "+b);
        int icon=QuestSymbols.symbol(a,-1);
        check(icon==QuestSymbols.symbol(b,-1),"同对象的主体图标不同 "+key);
        if(first=='k')check(icon>=0,"击败与试用没有共同的生物图标 "+key);
    }

    // 经共用绘制方法转接也应通过。只检查可达调用，实际位置、遮挡和颜色仍需实机检查。
    private record Call(String owner,String name,String desc){}
    private static final Map<String,ClassNode> classes=new HashMap<>();
    private static ClassNode read(String owner) throws IOException {
        if(!classes.containsKey(owner)){
            var c=new ClassNode();
            try(var in=resource(owner+".class")){
                new ClassReader(in).accept(c,ClassReader.SKIP_DEBUG|ClassReader.SKIP_FRAMES);
            }
            classes.put(owner,c);
        }
        return classes.get(owner);
    }
    private static Set<Call> reachable(String owner,String entry) throws IOException {
        var todo=new ArrayDeque<Call>();
        for(var m:read(owner).methods)if(m.name.equals(entry))todo.add(new Call(owner,entry,m.desc));
        check(!todo.isEmpty(),"未找到显示入口 "+owner+"."+entry);
        var seen=new HashSet<Call>();
        while(!todo.isEmpty()){
            var call=todo.remove();
            if(!seen.add(call))continue;
            for(var m:read(call.owner).methods)if(m.name.equals(call.name)&&m.desc.equals(call.desc)){
                for(var ins:m.instructions)if(ins instanceof MethodInsnNode next&&next.owner.startsWith(PKG))
                    todo.add(new Call(next.owner,next.name,next.desc));
            }
        }
        return seen;
    }
    private static void wiring() throws IOException {
        String graphics="Lnet/minecraft/client/gui/GuiGraphics;";
        var symbol=new Call(ICONS,"symbol","(L"+NODE+";I)I");
        var draw=new Call(ICONS,"draw","("+graphics+"IIII)Z");
        var action=new Call(ICONS,"action","("+graphics+"L"+NODE+";III)V");
        var tile=reachable(SCREEN+"$Tile","m_87963_");
        var hud=reachable(SCREEN,"hud");
        for(var expected:List.of(symbol,draw,action)){
            check(read(ICONS).methods.stream().anyMatch(m->m.name.equals(expected.name)&&
                m.desc.equals(expected.desc)&&(m.access&ACC_STATIC)!=0),"图标接口不匹配 "+expected);
            check(tile.contains(expected),"主图未接入 "+expected.name);
        }
        check(hud.contains(symbol)&&hud.contains(draw),"追踪栏未接入任务图标的选择和绘制");
        var item=new Call(NODE,"icon","()Ljava/lang/String;");
        check(tile.contains(item)&&hud.contains(item),"主图或追踪栏失去物品图标回退入口");
        var state=Set.of(new Call(NODE,"done","()Z"),new Call(NODE,"unlocked","()Z"),new Call(VIEW,"tracked","()I"));
        check(tile.containsAll(state),"主图缺少完成、开放或追踪状态输入");
        var lookup=reachable(ICONS,"symbol");
        check(lookup.contains(new Call(NODE,"index","()I"))&&lookup.contains(new Call(PKG+"QuestSymbols","symbol","(II)I")),
            "客户端没有按任务编号查询已验收的图标映射");
        check(Collections.disjoint(lookup,state),"任务主体查询混入了完成、开放或追踪状态");
    }

    public static void main(String[] args) throws IOException {
        catalog();
        int items=subjects();
        String report="IndependentIconCheck 已核对节点 "+JourneyData.GRAPH.size()+" 项，物品回退 "+items+" 项";
        if(!Arrays.asList(args).contains("--wiring")){
            System.out.println(report+"，未验客户端显示接线（加 --wiring 检查）");
            return;
        }
        wiring();
        System.out.println(report+"，主图和追踪栏接线通过");
    }
    private IndependentIconCheck(){}
}
