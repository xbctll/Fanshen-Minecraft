package fanshen;

import java.util.*;
import static fanshen.OrganRules.*;
import static fanshen.OrganRules.Part.*;

/** 按两次普通生存拾取时的在身顺序重建预览，不打开世界或写入装配。 */
public final class PairNoticeCheck {
    private static final Context FULL=new Context(100,0,Set.of());
    private static final String TOME="twilightforest:death_tome",LICH="twilightforest:lich";
    private static final List<Mount> EQUIPPED=List.of(
        worn("minecraft:spider",THIGH),worn("minecraft:husk",UPPER),worn("minecraft:spider",FOOT),
        worn("minecraft:husk",STOMACH),worn("twilightforest:naga",HEART),worn("twilightforest:naga",HEAD));
    private static Mount worn(String id,Part part){return new Mount(new Piece(id,part),0);}
    private static void check(boolean ok,String why){if(!ok)throw new AssertionError(why);}

    private static PairNotice pick(Context c,List<Mount> worn,boolean human,String donor,Part fresh,Part... prior){
        return sample(c,worn,Set.of(),human,donor,fresh,prior);
    }
    private static PairNotice sample(Context c,List<Mount> worn,Set<Mount> paused,boolean human,String donor,Part fresh,Part... prior){
        var count=new LinkedHashMap<Piece,Integer>();
        for(Mount m:worn)count.merge(m.piece(),1,Integer::sum);
        for(Part part:prior)count.merge(new Piece(donor,part),1,Integer::sum);
        var piece=new Piece(donor,fresh);
        check(piece.valid()&&count.putIfAbsent(piece,1)==null,"输入须为新部位 "+piece);
        var rack=new Harvest.Rack(Map.copyOf(count),List.copyOf(worn));
        var state=resolve(c,worn);
        check(state.active().size()+paused.size()==worn.size()&&state.suspended().keySet().equals(paused),
            "在身或暂停样本失效 "+state.suspended());
        var active=learned(worn,state.active());
        var view=new Harvest.View(rack,c,state,human,"",Species.ALL.get(active));
        var notice=PairNotice.pickup(piece,view);
        check(rack.stock().equals(count)&&rack.fitted().equals(worn)&&active.equals(learned(worn,state.active())),
            "提示不能代卸、扣掉库存或切换借技");
        return notice;
    }
    private static void blocked(PairNotice notice,String... evidence){
        String s=notice.text();
        check(notice.firstPair()&&s.contains("已入库")&&!s.contains("可借")&&!s.contains("凑齐一对"),s);
        for(String part:evidence)check(s.contains(part),part+" 缺失 "+s);
    }
    private static void suspended(){
        // 用真实占位顺序生成暂停记录。两只眼睛分别作为旧档唯一的一件，内核为新拾取部位。
        var head=worn("twilightforest:naga",HEAD);
        for(int side=0;side<2;side++){
            var eye=new Mount(new Piece(LICH,EYE),side);
            var result=sample(FULL,List.of(head,eye),Set.of(eye),true,LICH,CORE);
            blocked(result,"内核可单装",side==0?"巫妖左眼球":"巫妖右眼球","娜迦头颅","已暂停");
            check(!result.text().contains("眼球可单装")&&!result.text().contains("："),result.text());
        }
        // 左掌暂停，右侧空着。必须有第二件库存才能建议右掌，不能把暂停件当闲置。
        var palm=worn(LICH,PALM);
        var order=List.of(worn("minecraft:zombie",ARM),palm);
        var single=sample(FULL,order,Set.of(palm),true,LICH,CORE);
        blocked(single,"巫妖左手掌","僵尸左整臂","已暂停");
        var spare=sample(FULL,order,Set.of(palm),true,LICH,CORE,PALM);
        check(spare.text().contains("内核和右手掌可借")&&!spare.text().contains("左手掌"),spare.text());
        // 意识不足使整臂先暂停，后来才装上的手掌不能被算作原始原因。
        var arm=worn("minecraft:zombie",ARM);
        var tired=sample(new Context(29,0,Set.of()),List.of(arm,palm),Set.of(arm),true,"minecraft:zombie",DIGIT);
        blocked(tired,"整臂已暂停","保留 20 意识");
        check(!tired.text().contains("手掌"),tired.text());
    }
    public static void main(String[] args){
        suspended();
        var tower=new ArrayList<>(EQUIPPED);
        tower.add(worn(TOME,SPINE));
        for(boolean reverse:new boolean[]{false,true}){
            // run2044 内核与娜迦心脏冲突，脊柱仍可单装。run2068 又有头颅挡住两个眼位。
            blocked(pick(FULL,EQUIPPED,true,TOME,reverse?SPINE:CORE,reverse?CORE:SPINE),
                "脊柱可单装","内核与娜迦心脏冲突");
            blocked(pick(FULL,tower,true,LICH,reverse?CORE:EYE,reverse?EYE:CORE),
                "眼球与娜迦头颅冲突","内核与娜迦心脏冲突");
        }
        blocked(pick(FULL,tower,true,TOME,CORE),"脊柱已装","娜迦心脏");
        blocked(pick(FULL,EQUIPPED,false,TOME,CORE,SPINE),"恢复人形");
        blocked(pick(new Context(100,0,Set.of(TOME)),List.of(),true,TOME,CORE,SPINE),"同源");
        blocked(pick(new Context(100,1L<<2,Set.of()),List.of(),true,TOME,SPINE,CORE),"原有移植","脊柱可单装");
        blocked(pick(new Context(33,0,Set.of()),List.of(),true,TOME,CORE,SPINE),"还差 1 点意识");
        blocked(pick(new Context(24,0,Set.of()),List.of(),true,TOME,SPINE,CORE),"保留 20 意识");
        var exact=pick(new Context(34,0,Set.of()),List.of(),true,TOME,CORE,SPINE);
        check(exact.firstPair()&&exact.text().contains("装上内核和脊柱可借「飞页割裂」"),exact.text());
        var one=pick(FULL,List.of(worn(TOME,SPINE)),true,TOME,CORE);
        check(one.text().contains("装上内核可借"),one.text());
        var left=List.of(worn("minecraft:zombie",ARM));
        var right=pick(FULL,left,true,LICH,PALM,CORE);
        check(right.text().contains("右手掌和内核可借"),right.text());
        blocked(pick(FULL,left,true,"minecraft:husk",ARM,PALM),"位置重叠");
        var doubleLeg=List.of(worn("minecraft:spider",THIGH),new Mount(new Piece("minecraft:spider",THIGH),1));
        blocked(pick(FULL,doubleLeg,true,"minecraft:spider",FOOT),"同一物种限装两件");
        var third=pick(FULL,EQUIPPED,true,"twilightforest:snow_guardian",SHELL,CORE,SPINE);
        check(!third.firstPair()&&third.text().contains("甲壳和脊柱可借")&&!third.text().contains("内核"),third.text());
        var choice=pick(FULL,List.of(worn("minecraft:husk",MOUTH)),true,LICH,PALM,HEAD,EYE);
        check(choice.firstPair()&&choice.text().contains("左手掌和左眼球可借「镜盾反射」"),choice.text());
        blocked(pick(FULL,List.of(worn("minecraft:spider",FOOT)),true,"minecraft:skeleton",FOOT,SHIN),
            "蜘蛛左脚不能同时生效","左小腿可单装");
        var incompatible=pick(FULL,List.of(),true,LICH,HEAD,EYE);
        check(!incompatible.firstPair()&&!incompatible.text().contains("可借"),incompatible.text());
        System.out.println("PairNoticeCheck OK 死灵书、巫妖、双侧、旧档暂停、意识与第三候选");
    }
    private PairNoticeCheck(){}
}
