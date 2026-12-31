package fanshen;

import java.io.IOException;
import java.util.*;
import org.objectweb.asm.ClassReader;
import org.objectweb.asm.tree.*;

/** 用普通档的选择顺序和前后属性做对照。内存中只读写装备编码，不启动游戏。 */
public final class GearChangeCheck {
    private static int checks;
    private static void check(boolean ok,String message){
        if(!ok)throw new AssertionError(message);
        checks++;
    }
    private static void near(double actual,double expected,String what){
        check(Math.abs(actual-expected)<1e-8,what+" "+actual+" / "+expected);
    }
    private static Loadout.Receipt change(Anatomy a,int slot,Integer before,int choice){
        return Loadout.change(a,new Growth(),null,Harvest.EMPTY,slot,before,choice);
    }
    private static void rejected(Anatomy a,int slot,int before,int choice){
        String was=a.encode();
        var result=change(a,slot,before,choice);
        check(!result.ok()&&!result.text().isBlank()&&was.equals(a.encode()),"应拒绝并保持全部槽位 "+slot+"/"+choice);
    }
    private static void replay(){
        // run2046–2047，从戒指 1 到护符 26。这里用界面槽号，前缀编号从 1 开始。
        int[] slots={1,2,3,4,11,12,13,15,16,17,19,20,23,24,25,26};
        int[] values={5,1,3,6,4,5,2,3,4,1,2,3,1,2,6,4};
        String[] names={"沉钟戒指","归途戒指","赤牙戒指","流火戒指","夜鸦项链","沉钟项链","霜枝项链",
            "赤牙耳饰","夜鸦耳饰","归途耳饰","霜枝腕轮","赤牙腕轮","归途护符","霜枝护符","流火护符","夜鸦护符"};
        int[] expected=new int[80];
        Anatomy gear=new Anatomy();
        gear.kills=15;
        for(int i=0;i<slots.length;i++){
            int slot=slots[i]-1;
            var result=change(gear,slot,0,values[i]);
            expected[slot]=values[i];
            check(result.ok()&&result.text().contains(names[i]),"第 "+(i+1)+" 件回执 "+result.text());
            check(Arrays.equals(gear.slots,expected),"连装时改了别的格 "+i);
            rejected(gear,slot,0,values[i]);
            if(i==10){
                var first=Anatomy.read(gear.encode()).totals(false);
                near(first[0],.8,"十一件攻击");near(first[1],1.2,"十一件护甲");near(first[3],.15,"十一件攻速");
            }
        }
        var rejoin=Anatomy.read(gear.encode());
        check(rejoin.kills==15&&Arrays.equals(rejoin.slots,expected),"重登后十六件完整");
        // 日志 2456、2736 行为同一把归雁刀。外部属性仅作基准，不把回放冒充实时装备。
        for(double[] stats:List.of(gear.totals(false),FleshRules.account(new Growth(),rejoin,null).stats())){
            near(7.5+stats[0],8.7,"攻击");
            near(13.039055+stats[1],14.839055,"护甲");
            near(1.75+stats[3],1.95,"攻速");
            near(stats[2],0,"移速");near(stats[4],0,"韧性");near(stats[5],0,"咒印");
        }
        for(int i=0;i<slots.length;i++){
            int slot=slots[i]-1;
            var result=change(rejoin,slot,values[i],0);
            check(result.ok()&&result.text().contains(names[i]),"逐件卸下 "+i);
            expected[slot]=0;
            check(Arrays.equals(rejoin.slots,expected),"卸下时改写了其他格 "+i);
        }
        check(Arrays.equals(rejoin.slots,new int[80]),"卸下后槽位还原");
    }
    private static void stale(){
        var a=new Anatomy();
        rejected(a,0,0,1);
        a.kills=31;
        for(int slot:new int[]{-1,80,Integer.MAX_VALUE})rejected(a,slot,0,1);
        for(int choice:new int[]{-1,17,Integer.MAX_VALUE})rejected(a,0,0,choice);
        rejected(a,50,0,8);rejected(a,79,0,16);rejected(a,0,0,0);
        check(change(a,0,0,1).ok(),"装入第一格");
        rejected(a,1,0,1);
        check(change(a,0,null,5).ok(),"手输命令共用校验");
        rejected(a,0,1,0);rejected(a,0,1,2);rejected(a,0,5,5);
        check(a.slots[0]==5&&a.slots[1]==0,"旧页不能改写新装备");
    }
    private static void deadline(){
        // 也覆盖 nanoTime 在截止前回绕的情形。所有时间均由测试提供。
        for(long start:new long[]{0L,Long.MAX_VALUE-1_000_000_000L}){
            var now=new java.util.concurrent.atomic.AtomicLong(start);
            var closed=new Loadout.Request(0,5,1,now::get);
            var open=new Loadout.Request(0,5,1,now::get);
            var inTime=new Loadout.Request(0,5,1,now::get);
            now.set(start+2_999_999_999L);
            check(open.poll()==null,"页面不得提前取消");
            check(inTime.begin(),"提前关页且仍在三秒内的选择可以执行");
            now.incrementAndGet();
            var timeout=open.poll();
            check(timeout!=null&&!timeout.ok()&&timeout.text().contains("过期"),"页面在截止点收回未开始的选择");
            open.accept(null);
            check(!open.begin()&&open.poll()==timeout,"被页面收回的选择不可重放");
            check(inTime.poll()==null&&!inTime.begin(),"已开始的操作不被超时覆盖，也不能重复领取");
            inTime.accept(null);
            check(inTime.poll()==null,"重复提交不触发第二次装配");
            // 关页后不再轮询，首次触碰过期请求的是服务端。不能访问角色或修改装备。
            now.incrementAndGet();
            closed.accept(null);
            check(!closed.begin(),"服务端已拒绝的过期选择不可重放");
            var late=closed.poll();
            check(late!=null&&!late.ok()&&late.text().equals(timeout.text()),"关页后服务端也必须拒绝迟到操作");
        }
    }
    private static void body(){
        var a=new Anatomy();
        rejected(a,50,0,1);
        a.stock[1]=1;
        check(change(a,50,0,1).ok()&&a.owned(1)==0,"消耗可用库存");
        rejected(a,51,0,1);
        check(change(a,50,1,0).ok()&&a.owned(1)==1,"卸下归还库存");
        a.stock[1]=3;
        check(change(a,70,0,1).ok()&&change(a,71,0,1).ok(),"同源两指");
        rejected(a,72,0,1);
        var g=new Growth();
        var trial=Objects.requireNonNull(Species.ALL.get("minecraft:zombie"));
        var fresh=new Anatomy();fresh.stock[1]=1;
        String was=fresh.encode();
        var clash=Loadout.change(fresh,g,trial,Harvest.EMPTY,50,0,1);
        check(!clash.ok()&&clash.text().contains("试接")&&was.equals(fresh.encode()),"保留已生效的试接");
        var eye=OrganRules.Mount.read("minecraft:husk/EYE@0");
        var eyes=new Harvest.Rack(Map.of(eye.piece(),1),List.of(eye));
        var occupied=Loadout.change(fresh,g,null,eyes,50,0,1);
        check(!occupied.ok()&&occupied.text().contains("眼球")&&was.equals(fresh.encode()),"服务端占位冲突");
        var heart=OrganRules.Mount.read("twilightforest:naga/HEART@0");
        var head=OrganRules.Mount.read("twilightforest:naga/HEAD@0");
        var rack=new Harvest.Rack(Map.of(heart.piece(),1,head.piece(),1),List.of(heart,head));
        for(Form f:Form.values())if(f!=Form.HUMAN&&f!=Form.ZOMBIE)g.grafts.add(f);
        var active=OrganRules.resolve(Harvest.context(g,fresh,null),rack.fitted());
        check(active.active().equals(Set.of(heart,head))&&active.free()==21,"心脏、头颅都已生效，余 21 意识");
        var blocked=Loadout.change(fresh,g,null,rack,50,0,1);
        check(!blocked.ok()&&blocked.text().contains("头颅")&&blocked.text().contains("占位")
            &&was.equals(fresh.encode()),"头颅占用眼位，优先提示占位");
        // 肺与眼同耗 5，头颅不占肺位。装上后只余 16，不能暂停原本生效的头颅。
        check((active.used()&(1L<<3))==0&&FleshRules.burden(53)==5,"肺位空闲");
        var limit=Loadout.change(fresh,g,null,rack,53,0,1);
        check(!limit.ok()&&limit.text().contains("头颅")&&limit.text().contains("须保留 20 意识")
            &&was.equals(fresh.encode()),"不能挤掉原有器官或透支意识");
    }
    private static void release(){
        // 用旧存档可保留的三个同源主位，验证卸载不会令停用格抢走实际装备。
        var body=new Anatomy();body.stock[1]=3;
        check(body.equip(50,1)&&body.equip(51,1)&&body.equip(52,1),"旧档的三个主位");
        var g=new Growth();
        var heart=OrganRules.Mount.read("twilightforest:naga/HEART@0");
        var rack=new Harvest.Rack(Map.of(heart.piece(),1),List.of(heart));
        var was=body.encode();
        check(!FleshRules.account(g,body,null).active()[52]
            &&OrganRules.resolve(Harvest.context(g,body,null),rack.fitted()).active().contains(heart),"旧心脏格停用，娜迦心脏生效");
        var denied=Loadout.change(body,g,null,rack,50,1,0);
        check(!denied.ok()&&denied.text().contains("心脏")&&denied.text().contains("占位")
            &&was.equals(body.encode()),"卸眼不能令旧心脏格重新占位");
        check(Loadout.change(body,g,null,rack,52,1,0).ok()&&Loadout.change(body,g,null,rack,50,1,0).ok(),
            "先卸下停用格，再卸眼可正常完成");
        check(body.slots[51]==1&&body.owned(1)==2
            &&OrganRules.resolve(Harvest.context(g,body,null),rack.fitted()).active().contains(heart),"保留右眼、库存与娜迦心脏");
        var wolf=Objects.requireNonNull(Species.ALL.get("minecraft:wolf"));
        var leg=Anatomy.read(was);
        check(leg.equip(52,0)&&leg.equip(FleshRules.site(Form.WOLF),1)&&FleshRules.account(g,leg,wolf).preview(),
            "旧腿部组织停用，狼试接生效");
        var before=leg.encode();
        var trial=Loadout.change(leg,g,wolf,Harvest.EMPTY,50,1,0);
        check(!trial.ok()&&trial.text().contains("试接")&&before.equals(leg.encode()),"卸眼不能抢走狼试接");
    }
    private static Set<String> calls(String type,String method) throws IOException{
        var c=new ClassNode();
        try(var in=GearChangeCheck.class.getResourceAsStream("/fanshen/"+type+".class")){
            new ClassReader(Objects.requireNonNull(in)).accept(c,ClassReader.SKIP_DEBUG|ClassReader.SKIP_FRAMES);
        }
        var calls=new HashSet<String>();
        for(var m:c.methods)if(m.name.startsWith(method))for(var op:m.instructions)
            if(op instanceof MethodInsnNode hit)calls.add(hit.owner.substring(hit.owner.lastIndexOf('/')+1)+"."+hit.name);
        return calls;
    }
    private static void wiring() throws IOException{
        var screen=calls("GearScreen","");
        check(screen.contains("LocalAction.submit")&&screen.stream().noneMatch(s->s.endsWith(".m_246623_")),"装备页不得发送聊天命令");
        check(calls("Loadout$Request","accept").contains("Loadout.wear")&&calls("Loadout","lambda$commands$").contains("Loadout.wear"),
            "按钮和旧命令须共用服务端入口");
        var wear=calls("Loadout","wear");
        check(wear.containsAll(List.of("Loadout.read","Harvest.read","Loadout.change","Loadout.save","Loadout.apply","BeastArts.refresh"))
            &&!wear.contains("Morph.tell"),"按实有装备处理，刷新属性，界面回执不刷聊天");
    }
    public static void main(String[] args) throws IOException{
        replay();stale();deadline();body();release();wiring();
        System.out.println("GearChangeCheck OK "+checks+" 项，连续装卸、旧槽、库存、意识与装备入口");
    }
    private GearChangeCheck(){}
}
