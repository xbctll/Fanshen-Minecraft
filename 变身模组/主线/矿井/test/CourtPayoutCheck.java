package fanshen.mine;

import java.lang.invoke.MethodHandle;
import java.lang.invoke.MethodHandles;
import java.lang.invoke.MethodType;
import java.util.*;
import net.minecraft.nbt.CompoundTag;
import org.objectweb.asm.*;
import org.objectweb.asm.tree.*;
import static org.objectweb.asm.Opcodes.*;

/** 在独立测试进程复用本次构建的领奖分支。核对交付调用，不启动游戏或访问存档。 */
public final class CourtPayoutCheck {
    private static int checks;
    private static void check(boolean ok,String message){
        if(!ok)throw new AssertionError(message);
        checks++;
    }

    enum Phase { START,END }
    static final class Event {
        Phase phase=Phase.END;
        final Player player;
        Event(Player player){this.player=player;}
    }
    static final class Player {
        final UUID id;
        CompoundTag state=new CompoundTag();
        JourneyData.View before;
        int room=64,route=-1;
        final List<String> deliveries=new ArrayList<>();
        Player(int id){this.id=new UUID(55,id);}
        UUID m_20148_(){return id;}
        boolean m_6084_(){return true;}
        boolean m_5833_(){return false;}
        void m_5661_(String text,boolean bar){}
    }
    static CompoundTag data(Player p){return p.state.m_6426_();}
    static void save(Player p,CompoundTag t){p.state=t.m_6426_();}
    static boolean fits(Player p,int r){return p.room>=Trails.supply(r).count();}
    static void give(Player p,String id,int count){
        check(p.state.m_128471_(paid(p.route)),"发放前应先保存领取位 "+p.route);
        check(p.before!=null&&JourneyData.view(p.id)==p.before,"交付中原视图失效 "+p.route);
        p.deliveries.add(id+"*"+count);
    }

    // 只把自研 Trails.tick 的指令复制到测试进程内的临时类。替换游戏对象边界，
    // 保留原有的资格、去重、满包、写回顺序及发放参数，不改原类，不保存字节码。
    private static MethodHandle delivery() throws Exception {
        var source=new ClassNode();
        try(var stream=Trails.class.getResourceAsStream("Trails.class")){
            new ClassReader(Objects.requireNonNull(stream)).accept(source,ClassReader.SKIP_DEBUG|ClassReader.SKIP_FRAMES);
        }
        var tick=source.methods.stream().filter(m->m.name.equals("tick")&&m.desc.endsWith("$PlayerTickEvent;)V"))
            .findFirst().orElseThrow();
        String self=Type.getInternalName(CourtPayoutCheck.class),event=Type.getInternalName(Event.class);
        String player=Type.getInternalName(Player.class),phase=Type.getInternalName(Phase.class);
        String actor="net/minecraft/server/level/ServerPlayer",base="net/minecraft/world/entity/player/Player";
        int handoffs=0,publications=0;
        var boundaries=Set.of("data","save","fits","give");
        for(var ins:tick.instructions.toArray()){
            if(ins instanceof TypeInsnNode type&&type.desc.equals(actor))type.desc=player;
            if(ins instanceof FieldInsnNode field){
                if(field.owner.endsWith("$PlayerTickEvent")||
                    field.owner.equals("net/minecraftforge/event/TickEvent")&&field.name.equals("phase")){
                    field.owner=event;
                    field.desc="L"+(field.name.equals("player")?player:phase)+";";
                }else if(field.owner.endsWith("TickEvent$Phase")){
                    field.owner=phase;field.desc="L"+phase+";";
                }else if(field.owner.equals("fanshen/mine/Trails$Route")&&field.name.equals("name")){
                    tick.instructions.set(field,new MethodInsnNode(INVOKEVIRTUAL,field.owner,"name","()Ljava/lang/String;",false));
                }
            }
            if(!(ins instanceof MethodInsnNode call))continue;
            if(call.owner.equals("net/minecraft/network/chat/Component")&&call.name.equals("m_237113_")){
                // 让文本原样留在栈顶，测试玩家直接接收字符串。
                tick.instructions.remove(call);
                continue;
            }
            if(call.owner.equals(actor)||call.owner.equals(base)||
                call.owner.equals("net/minecraft/world/entity/Entity"))call.owner=player;
            // 快照和回执走生产代码，只有游戏对象被替换。
            if(call.owner.equals("fanshen/mine/JourneyData")&&call.name.equals("claimed")){
                check(handoffs==1,"交付前发布已领状态");
                publications++;
            }
            if(call.owner.startsWith("fanshen/mine/")&&boundaries.contains(call.name)){
                if(call.name.equals("give"))handoffs++;
                call.owner=self;
            }
            call.desc=call.desc.replace(actor,player).replace(base,player).replace("net/minecraft/network/chat/Component","java/lang/String");
        }
        check(handoffs==1&&publications==1,"交付或发布点发生变化，需复核实际发放");
        var out=new ClassWriter(ClassWriter.COMPUTE_FRAMES);
        out.visit(V17,ACC_FINAL|ACC_SUPER,self+"$Delivery",null,"java/lang/Object",null);
        var run=out.visitMethod(ACC_STATIC,"run","(L"+event+";)V",null,null);
        run.visitCode();
        tick.instructions.accept(run);
        run.visitMaxs(0,0);run.visitEnd();out.visitEnd();
        var lookup=MethodHandles.lookup().defineHiddenClass(out.toByteArray(),true);
        return lookup.findStatic(lookup.lookupClass(),"run",MethodType.methodType(void.class,Event.class));
    }

    // 没有游戏注册表，按实际信札预置物品缓存。对照值独立写出，避免误把首领掉落作补给。
    private static void prepare(int route,String expected){
        String raw=RouteStory.supply(route);
        check(expected.equals(raw),"补给内容变化 "+route+" "+raw);
        String[] fields=raw.split("[*]");
        Trails.supplies.put(route,new Trails.Prize(fields[0],Integer.parseInt(fields[1]),fields[0]));
    }
    private static void request(MethodHandle tick,Player p,int route) throws Throwable {
        p.route=route;
        Trails.claim(p.id,route);
        tick.invokeExact(new Event(p));
        check(!Trails.requests.containsKey(p.id),"请求未消费 "+route);
    }
    private static String paid(int r){return "fanshen.trails.paid."+r;}
    private static String done(int n){return "fanshen.roadmap.done."+n;}
    private static String status(Player p,int route){
        int n=Trails.first(route)+5;
        var goal=JourneyData.GRAPH.get(n);
        boolean finished=p.state.m_128471_(JourneyData.checked(n));
        var end=new JourneyData.Node(n,Trails.chapter(n),goal.col(),goal.row(),goal.name(),goal.icon(),goal.tip(),
            Trails.bonus(n,p.state),finished?1:0,1,goal.before(),goal.any(),true,finished);
        return CourtState.status(route,Realms.won(p.state,(route-63)/16),finished,FolioRoute.claimable(end));
    }
    private static void show(Player p,int route){
        // 用实际任务表填入当前路线的六格。其他位置共用占位节点，交付不能替换它们。
        int first=Trails.first(route);
        var row=steps(p.state,route);
        var nodes=new ArrayList<>(Collections.nCopies(JourneyData.GRAPH.size(),row.get(0)));
        Collections.copy(nodes.subList(first,first+6),row);
        var roads=ChapterRoad.scan(p.state,i->p.state.m_128471_(JourneyData.checked(i)));
        p.before=new JourneyData.View(JourneyData.CHAPTERS,List.copyOf(nodes),2,first,
            JourneyData.STYLES,JourneyData.PERKS,"追踪中",roads);
        JourneyData.snapshots.put(p.id,p.before);
        check(FolioRoute.claimable(row.get(5)),"交付前末项不可领 "+route);
    }
    private static void verifyPaid(Player p,int route){
        int n=Trails.first(route)+5;
        var before=p.before;
        var after=JourneyData.view(p.id);
        check(after!=null&&before!=after,"未发布完整的已领快照 "+route);
        var old=before.nodes().get(n);
        var paid=after.nodes().get(n);
        check(FolioRoute.claimable(old)&&!FolioRoute.claimable(paid)&&paid.reward().contains("已领"),"旧快照被改写或新快照仍可领 "+route);
        check(old.done()==paid.done()&&old.have()==paid.have()&&old.unlocked()==paid.unlocked(),"发奖改变任务进度 "+route);
        check(otherStateUnchanged(before,after,n),"领奖影响了当前追踪、流派、提示或其他目标 "+route);
        if(!old.done())check(paid.reward().contains("旧功保留"),"旧奖补领冒充新行动 "+route);
        p.before=null;
    }
    private static boolean otherStateUnchanged(JourneyData.View a,JourneyData.View b,int n){
        if(a.tracked()!=b.tracked()||a.style()!=b.style()||a.roads()!=b.roads()||!a.message().equals(b.message())
                ||a.nodes().size()!=b.nodes().size())return false;
        for(int i=0;i<a.nodes().size();i++)if(i!=n&&a.nodes().get(i)!=b.nodes().get(i))return false;
        return true;
    }
    private static void courts(MethodHandle tick,Player p) throws Throwable {
        String[] drops={"heart_of_the_sea","golden_apple","blue_ice","ghast_tear","end_crystal"};
        String[] gifts={"nautilus_shell*1","golden_apple*1","packed_ice*8","magma_cream*3","ender_pearl*4"};
        var expected=new ArrayList<String>();
        for(int d=0;d<5;d++){
            int route=63+16*d,end=449+96*d;
            String gift="minecraft:"+gifts[d];
            prepare(route,gift);
            check(drops[d].equals(Realms.UNIQUE[d]),"首领掉落变更 "+d);
            check(Trails.first(route)+5==end&&Trails.taken(route).equals(paid(route)),"王庭编号变化 "+route);
            // 已开三座据点仍未击败王庭，提前申请不得发放。
            for(int site:new int[]{0,2,4}){
                p.state.m_128379_(done(end-5+site),true);
                p.state.m_128405_(Realms.key(d,"k"+(char)('a'+site)),1);
            }
            check(Realms.won(p.state,d)==3,"据点计数 "+route);
            request(tick,p,route);
            check(!p.state.m_128471_(paid(route))&&p.deliveries.equals(expected),"提前领奖 "+route);
            check(!Realms.recordLordWin(p.state,d)&&JourneyData.record(p.state,end),"首胜 "+route);
            show(p,route);
            var parcel=JourneyNotice.make(-1,end,end,1,18,10);
            JourneyNotice.post(p.id,parcel);
            p.room=Trails.supply(route).count()-1;
            request(tick,p,route);
            check(p.deliveries.equals(expected)&&status(p,route).equals("路线补给待领"),"背包差一件仍扣奖 "+route);
            check(JourneyData.view(p.id)==p.before&&JourneyNotice.visible(p.id,11)==parcel,"满包误清视图或回执 "+route);
            p.room++;p.route=route;
            Trails.claim(p.id,route);
            Trails.claim(p.id,route);
            Trails.claim(p.id,route==127?63:route+16);
            var start=new Event(p);start.phase=Phase.START;
            tick.invokeExact(start);
            check(p.deliveries.equals(expected)&&Objects.equals(Trails.requests.get(p.id),route),"同刻请求被覆盖");
            var after=p.state.m_6426_();after.m_128379_(paid(route),true);
            tick.invokeExact(new Event(p));
            verifyPaid(p,route);
            check(JourneyNotice.visible(p.id,12)==null,"成功后仍显示可领 "+route);
            expected.add(gift);
            check(p.deliveries.equals(expected)&&p.state.equals(after),"领取数量或写回错误 "+route);
            check(status(p,route).equals(RouteStory.after(route)),"领取后遮挡结语 "+route);
            // 只复制内存标签模拟重读。重胜有本次战利品，不可解锁第二份路线补给。
            JourneyData.remove(p.id);
            p.state=p.state.m_6426_();
            request(tick,p,route);
            check(Realms.recordLordWin(p.state,d)&&!JourneyData.record(p.state,end),"重战重复结算经验 "+route);
            request(tick,p,route);
            check(p.deliveries.equals(expected)&&p.state.m_128471_(paid(route)),"重登或再胜重领 "+route);
        }
    }

    private static void missingSeal(MethodHandle tick,Player p) throws Throwable {
        // 8c801af 的五方归信仅需一枚王印。保留旧补给，但不能凭五场胜利推断五枚王印。
        int route=163,end=1049;
        prepare(route,"minecraft:experience_bottle*10");
        p.state.m_128379_(done(1044),true);
        p.state.m_128379_(done(end),true);
        p.state.m_128473_(Realms.key(2,"loot"));
        check(Realms.total(p.state,"lords")==5&&Realms.total(p.state,"relics")==4,"缺王印时的独立计数");
        check(Trails.bonus(end,p.state).contains("旧奖待领")&&!p.state.m_128471_(JourneyData.checked(end)),"旧功提前顶替新行动");
        show(p,route);
        request(tick,p,route);
        verifyPaid(p,route);
        check(p.deliveries.size()==6&&p.deliveries.get(5).equals("minecraft:experience_bottle*10"),"旧奖未交付");
        check(!Realms.hasSeal(p.state,2),"领取旧奖误补王印");
        check(!Realms.recordLordWin(p.state,2)&&Realms.total(p.state,"relics")==5,"实际再胜后未补回缺失的印");
        check(!JourneyData.record(p.state,end)&&p.state.m_128471_(JourneyData.checked(end)),"补齐新目标重复给经验");
        request(tick,p,route);
        request(tick,p,95);
        check(p.deliveries.size()==6&&p.state.m_128471_(paid(route))&&p.state.m_128471_(paid(95)),"补印重复发奖");
    }
    // 只使用实际任务表生成六格。已完成的旧项即便缺入口记录，也保留原有进度。
    private static List<JourneyData.Node> steps(CompoundTag t,int route){
        boolean[] done=new boolean[JourneyData.GRAPH.size()];
        for(int i=0;i<done.length;i++)done[i]=t.m_128471_(JourneyData.checked(i));
        var rows=new ArrayList<JourneyData.Node>();
        int start=Trails.first(route);
        for(int n=start;n<start+6;n++){
            var s=JourneyData.GRAPH.get(n);
            rows.add(new JourneyData.Node(n,Trails.chapter(n),s.col(),s.row(),s.name(),s.icon(),s.tip(),Trails.bonus(n,t),
                done[n]?s.need():0,s.need(),s.before(),s.any(),done[n]||JourneyData.complete(n,s,done),done[n]));
        }
        return rows;
    }
    private static void preview(CompoundTag t,int route,String expected){
        var row=FolioRoute.read(steps(t,route),0,ChapterRoad.later(route)&&!t.m_128471_(done(56)));
        String actual=RoutePreview.of(row).text(row.count());
        check(expected.equals(actual),"路线 "+route+" 预览期望 "+expected+"，实际 "+actual);
    }
    private static void forkAfterClaim(MethodHandle tick,Player p) throws Throwable {
        // 百窑风井已有到访、近看、读碑。补领旧奖后，末项虽锁着，狩猎与和平仍然都能选。
        prepare(65,"minecraft:gold_ingot*4");
        p.state.m_128379_(done(461),true);
        p.state.m_128379_(done(24),true);
        for(int n=456;n<=458;n++)JourneyData.record(p.state,n);
        preview(p.state,65,"可领");
        int size=p.deliveries.size();
        show(p,65);
        var chapter=JourneyNotice.make(29,461,461,2,65,20);
        JourneyNotice.post(p.id,chapter);
        request(tick,p,65);
        verifyPaid(p,65);
        check(JourneyNotice.visible(p.id,21)==chapter,"补领旧奖误清章末");
        preview(p.state,65,"3/6");
        p.state=p.state.m_6426_();
        request(tick,p,65);
        check(p.deliveries.size()==size+1&&p.deliveries.get(size).equals("minecraft:gold_ingot*4"),"旧奖发放次数或内容错误");
        preview(p.state,65,"3/6");
        var rows=steps(p.state,65);
        var row=FolioRoute.read(rows,0,false);
        check(!row.gift()&&!row.end()&&row.count()==3&&row.missing()==3,"补领旧奖不应清空或完成新路线");
        check(rows.get(3).unlocked()&&rows.get(4).unlocked()&&!rows.get(5).unlocked(),"可选两支，不可按末项锁定判定整线未开");
    }
    private static void otherPreviews(){
        int[] routes={62,65,94,106,121},gates={22,24,22,29,45};
        String[] gifts={"prismarine_crystals*4","gold_ingot*4","packed_ice*5","blaze_powder*3","chorus_fruit*8"};
        for(int i=0;i<routes.length;i++){
            int route=routes[i],start=Trails.first(route);
            prepare(route,"minecraft:"+gifts[i]);
            var t=new CompoundTag();
            preview(t,route,"未开");
            t.m_128379_(done(gates[i]),true);
            preview(t,route,"0/6");
            for(int n=start;n<start+3;n++)JourneyData.record(t,n);
            preview(t,route,"3/6");
            for(int choice:new int[]{3,4}){
                var branch=t.m_6426_();
                JourneyData.record(branch,start+choice);
                preview(branch,route,"4/6");
                check(steps(branch,route).get(5).unlocked(),"任选一路均可点亮心灯 "+route);
                JourneyData.record(branch,start+5);
                preview(branch,route,"可领");
                branch.m_128379_(paid(route),true);
                preview(branch,route,"已通");
            }
        }
        var lamp=new CompoundTag();
        for(int n:new int[]{0,148,149})JourneyData.record(lamp,n);
        prepare(13,"minecraft:torch*16");
        preview(lamp,13,"可领");
        lamp.m_128379_(paid(13),true);
        preview(lamp,13,"2/6");
        var court=new CompoundTag();
        for(int n:new int[]{22,444,445,446,447})JourneyData.record(court,n);
        preview(court,63,"4/6");
        var old=new CompoundTag();
        old.m_128379_(done(449),true);
        old.m_128379_(paid(63),true);
        preview(old,63,"1/6");
        // 星门尚未打开时，可以先备好哭泣的黑曜石，但还不能计入章印。
        prepare(147,"minecraft:golden_carrot*6");
        var later=new CompoundTag();
        for(int n:new int[]{47,949,950})JourneyData.record(later,n);
        preview(later,147,"2/6");
    }
    public static void main(String[] args) throws Throwable {
        MethodHandle tick=delivery();
        var p=new Player(1);
        var old=new HashMap<>(Trails.supplies);
        try{
            courts(tick,p);
            p.room=64;
            missingSeal(tick,p);
            forkAfterClaim(tick,p);
            otherPreviews();
        }finally{
            JourneyData.remove(p.id);
            Trails.requests.remove(p.id);
            Trails.supplies.clear();Trails.supplies.putAll(old);
        }
        System.out.println("CourtPayoutCheck OK "+checks+" 项，五份补给、连点、满包、重读、再胜、旧奖补领与平行分支预览");
    }
    private CourtPayoutCheck(){}
}
