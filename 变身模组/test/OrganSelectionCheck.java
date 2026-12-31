package fanshen;

import java.io.IOException;
import java.util.*;
import org.objectweb.asm.ClassReader;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.MethodInsnNode;
import static fanshen.OrganRules.*;
import static fanshen.OrganSelection.*;

/** 切换借技、列表重排及暂停部位的回归检查，不需要客户端和存档。 */
public final class OrganSelectionCheck {
    private static final Context FULL=new Context(100,0,Set.of());
    private static final Mount EYE=piece("spider",Part.EYE,0),SHELL=piece("spider",Part.SHELL,0);
    private static final Mount UPPER=piece("zombie",Part.UPPER,0),FORE=piece("zombie",Part.FORE,0);
    private static Mount piece(String id,Part part,int side){
        return new Mount(new Piece("minecraft:"+id,part),side);
    }
    private static void check(boolean ok,String reason){
        if(!ok)throw new AssertionError(reason);
    }
    private static void focus(){
        var order=List.of(EYE,SHELL,UPPER,FORE,piece("pig",Part.HEART,0),piece("cow",Part.NECK,0),
            piece("husk",Part.DIGIT,2),piece("husk",Part.DIGIT,7),piece("bat",Part.WING,0));
        var before=resolve(FULL,order);
        check(learned(order,before.active()).equals("minecraft:zombie"),"切换前为僵尸");
        var ready=switchTo(FULL,order,EYE);
        check(ready.allowed()&&ready.label().equals("可切换借技")&&ready.reason().isEmpty(),"允许的切换才显示可切");
        var result=ready.order();
        var after=resolve(FULL,result);
        check(before.active().equals(after.active())&&before.free()==after.free(),"切换不能扣意识或替换生效部位");
        check(learned(result,after.active()).equals("minecraft:spider"),"目标战技未启用");
        check(result.get(0).equals(SHELL)&&order.get(0).equals(EYE),"复现旧行变甲壳，原记录不动");
        var restored=restore(result,Mount.read(EYE.key()),0,true);
        check(restored.picked()&&restored.index()==8&&result.get(restored.index()).equals(EYE),"重排仍选眼球");
        for(int rows:new int[]{6,7,8})check(restored.index()/rows==1,"选中件在第二页");
        check(!switchTo(FULL,result,EYE).allowed()&&!switchTo(FULL,result,SHELL).allowed(),"重复切换");
        check(switchTo(FULL,result,EYE).label().equals("当前借技"),"刷新后不再显示可切换");
        check(!switchTo(FULL,order,order.get(6)).allowed(),"同种同件两侧不成对");
        var shorter=new ArrayList<>(result);
        shorter.remove(EYE);
        var removed=restore(shorter,EYE,restored.index(),true);
        check(!removed.picked()&&removed.index()==7,"末行消失不能误卸前一件");
        var outdated=switchTo(FULL,shorter,EYE);
        check(!outdated.allowed()&&outdated.reason().contains("已卸下"),"旧视图不能切换刚被卸下的部位");
        check(!restore(result,piece("pig",Part.EYE,0),0,true).picked(),"同部位不同来源不能替选");
        check(!restore(result,piece("spider",Part.EYE,1),0,true).picked(),"左右眼不能替选");
        check(!restore(List.of(),EYE,3,true).picked(),"空列表不得保留操作对象");
        var finger=order.get(7);
        var left=order.get(6);
        var same=restore(List.of(left,finger),finger,0,true);
        check(same.picked()&&same.index()==1&&same.side()==7,"分辨同源手指的侧别");
        var stock=restore(List.of(EYE,new Mount(finger.piece(),0)),finger,0,false);
        check(stock.picked()&&stock.index()==1&&stock.side()==7,"库存重排保留手指预览");
        check(!restore(List.of(SHELL),EYE,0,false).picked(),"最后一件用尽后不自动移植甲壳");
    }
    private static void reject(Context c,Mount sleeping){
        var order=List.of(EYE,SHELL,UPPER,FORE,sleeping);
        var before=resolve(c,order);
        check(before.suspended().containsKey(sleeping)&&paired(before,EYE),"测试前置无效");
        var unsafe=resolve(c,List.of(SHELL,UPPER,FORE,sleeping,EYE));
        check(unsafe.active().contains(sleeping)&&!unsafe.active().contains(EYE),"旧逻辑应会误激活暂停件");
        var blocked=switchTo(c,order,EYE);
        check(!blocked.allowed()&&blocked.label().equals("暂不可切换")&&blocked.reason().contains("生效部位"),
            "切换预览与服务端必须拒绝同一冲突");
        var disabled=switchTo(c,order,sleeping);
        check(!disabled.allowed()&&disabled.reason().equals(before.suspended().get(sleeping)),"暂停件显示真实停用原因");
        check(fitReason(c,before,sleeping,1,0).contains(disabled.reason()),"掉落表不能将暂停件标成未拾取");
        check(order.get(0).equals(EYE)&&resolve(c,order).free()==before.free(),"拒绝后不改变顺序和意识");
    }
    private static void stock(){
        var empty=resolve(FULL,List.of());
        check(fitReason(FULL,empty,EYE,0,0).contains("拾取"),"未拾取");
        check(fitReason(FULL,empty,EYE,1,1).isEmpty(),"有一件闲置");
        var worn=resolve(FULL,List.of(EYE));
        check(fitReason(FULL,worn,EYE,1,0).equals("已移植，无闲置"),"唯一眼球刚装上");
        var right=piece("spider",Part.EYE,1);
        check(fitReason(FULL,worn,right,1,0).contains("左眼球"),"已在另一侧");
        check(fitReason(FULL,worn,EYE,2,1).contains("先卸下"),"仍有闲置但位置被占");
        check(fitReason(FULL,worn,right,2,1).contains("只生效一次"),"同类唯一能力");
        var paused=new Context(100,EYE.mask(),Set.of());
        var blocked=resolve(paused,List.of(EYE));
        for(var eye:List.of(EYE,right)){
            String reason=fitReason(paused,blocked,eye,1,0);
            check(reason.contains("暂停")&&reason.contains("占位")&&!reason.contains("拾取"),"在身但暂停");
        }
        check(fitReason(FULL,resolve(FULL,List.of()),EYE,1,1).isEmpty(),"卸下后恢复闲置");
    }
    private static void inventoryKeys(){
        // 库存键不带侧别，装配键必须保留侧别。同名手指不能跨物种共用数量。
        var husk=Piece.read("minecraft:husk/DIGIT");
        var zombie=Piece.read("minecraft:zombie/DIGIT");
        var left=Mount.read("minecraft:husk/DIGIT@2");
        var right=Mount.read("minecraft:husk/DIGIT@7");
        check(left.piece().equals(husk)&&right.piece().equals(husk)&&!zombie.equals(husk),"库存键或侧别解析错误");
        var counts=Map.of(husk,2,zombie,1);
        var rack=new Harvest.Rack(counts,List.of(left,right));
        check(rack.owned(husk)==2&&rack.spare(husk)==0&&rack.spare(zombie)==1,"两件同源不能扣到别的物种");
        var plan=resolve(FULL,rack.fitted());
        check(plan.active().size()==2&&!paired(plan,left)&&!paired(plan,right),"两侧同件可生效，不能借技");
        check(fitReason(FULL,plan,right,rack.owned(husk),rack.spare(husk)).contains("无闲置"),"双手都在身");
        var pending=new Context(100,right.mask(),Set.of());
        var blocked=resolve(pending,rack.fitted());
        check(blocked.suspended().containsKey(right)&&rack.spare(husk)==0,"暂停仍占库存");
        check(fitReason(pending,blocked,right,rack.owned(husk),rack.spare(husk)).contains("暂停"),"状态更新后显示暂停");
        var returned=new Harvest.Rack(counts,List.of(left));
        check(returned.spare(husk)==1&&returned.spare(zombie)==1,"只归还被卸下的右手部位");
        var remaining=resolve(FULL,returned.fitted());
        check(fitReason(FULL,remaining,right,returned.owned(husk),returned.spare(husk)).isEmpty(),"右侧可重装");
        check(!fitReason(FULL,remaining,left,returned.owned(husk),returned.spare(husk)).isEmpty(),"左侧仍有占位");
    }
    private static void refresh(){
        var order=List.of(EYE,SHELL,UPPER,FORE);
        check(switchTo(FULL,order,EYE).allowed(),"预览原本可切换");
        var trial=new Context(100,0,Set.of("minecraft:spider"));
        var rejected=switchTo(trial,order,EYE);
        check(!rejected.allowed()&&rejected.reason().contains("同源"),"提交前新增同源试接，必须按新状态拒绝");
        // 结果发布后，旧回调再点原位置，不能将选择转给甲壳或另一侧眼球。
        var replacement=piece("spider",Part.EYE,1);
        var rows=List.of(SHELL,replacement,UPPER,FORE);
        var cursor=restore(rows,EYE,0,true);
        check(!cursor.picked()&&cursor.side()==-1,"旧部位已卸下");
        for(var page:List.of(rows,List.<Mount>of(),order)){
            cursor=restore(page,null,cursor.index(),true);
            check(!cursor.picked()&&cursor.side()==-1,"无选择时刷新或旧件重新出现均不能自动选中");
        }
        check(!switchTo(FULL,rows,EYE).allowed(),"同物种另一侧不能接管旧请求");
    }
    // 离线核对实际成品中的调用顺序，不加载客户端、注册表或真实玩家。
    private static void calls(String owner,String method,String... expected)throws IOException{
        var type=new ClassNode();
        try(var in=Objects.requireNonNull(OrganSelectionCheck.class.getResourceAsStream("/fanshen/"+owner+".class"))){
            new ClassReader(in).accept(type,ClassReader.SKIP_DEBUG|ClassReader.SKIP_FRAMES);
        }
        var body=type.methods.stream().filter(m->m.name.equals(method)).findFirst().orElseThrow();
        int step=0;
        for(var op:body.instructions){
            if(!(op instanceof MethodInsnNode call))continue;
            String key=call.owner.substring(call.owner.lastIndexOf('/')+1)+"."+call.name;
            if(key.equals("Map.remove")){
                check(step==2&&call.desc.equals("(Ljava/lang/Object;Ljava/lang/Object;)Z"),"请求尚未处理或未按原请求解除锁定");
            }
            if(key.equals(expected[step])&&++step==expected.length)return;
        }
        throw new AssertionError(owner+"."+method+" 调用顺序缺少 "+expected[step]);
    }
    private static void synchronization()throws IOException{
        calls("OrganScreen","submit","Harvest.view","OrganScreen.selected","Map.putIfAbsent");
        calls("Harvest","tick","Map.get","Harvest.act","Map.remove");
        calls("Harvest","act","OrganSelection.switchTo","WildBook.store","Harvest.sync","Harvest.art");
        calls("Harvest","sync","OrganRules.resolve","OrganRules.learned","Map.put");
        calls("OrganScreen","m_86600_","Map.containsKey","Harvest.view","OrganScreen.selected","OrganSelection.restore");
    }
    public static void main(String[] args)throws IOException{
        focus();
        stock();
        inventoryKeys();
        refresh();
        synchronization();
        reject(FULL,piece("cow",Part.EYE,0));
        reject(new Context(41,0,Set.of()),piece("cow",Part.NECK,0));
        var dormant=piece("pig",Part.HEART,0);
        var locked=new Context(100,0,Set.of("minecraft:pig"));
        var order=List.of(EYE,SHELL,UPPER,FORE,dormant);
        var changed=switchTo(locked,order,EYE).order();
        check(resolve(locked,changed).suspended().containsKey(dormant),"无关暂停槽应保持暂停");
        check(!switchTo(new Context(100,EYE.mask(),Set.of()),order,EYE).allowed(),"旧槽占位优先");
        System.out.println("OrganSelectionCheck OK 选中身份、翻页、互换冲突、意识预算、库存侧别与请求同步顺序");
    }
    private OrganSelectionCheck(){}
}
