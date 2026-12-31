package fanshen;

import java.util.*;
import static fanshen.OrganRules.*;

/** 在身页按完整部位定位。库存按物种与部位合并显示，预览的左右位置另行保留。 */
record OrganSelection(int index,int side,boolean picked) {
    static OrganSelection restore(List<Mount> rows,Mount old,int index,boolean worn){
        if(old!=null)for(int i=0;i<rows.size();i++){
            Mount row=rows.get(i);
            if(worn?row.equals(old):row.piece().equals(old.piece()))
                return new OrganSelection(i,old.side(),true);
        }
        // 原件已经不在列表时，只保留页码锚点，不能让原按钮直接作用于相邻件。
        return new OrganSelection(Math.max(0,Math.min(index,rows.size()-1)),-1,false);
    }

    static boolean paired(State plan,Mount m){
        return plan.active().contains(m)&&plan.active().stream().anyMatch(other->
            other.piece().donor().equals(m.piece().donor())&&other.piece().part()!=m.piece().part());
    }

    /** 掉落表会保留已经用完的行，不能拿闲置数量判断是否拾取过。 */
    static String fitReason(Context context,State plan,Mount m,int owned,int spare){
        if(owned<=0)return "须先拾取该部位";
        if(spare>0)return conflict(context,plan.active(),m,plan.free());
        if(plan.suspended().containsKey(m))return "已装但暂停："+plan.suspended().get(m);
        if(plan.active().contains(m))return "已移植，无闲置";
        for(Mount other:plan.active())if(other.piece().equals(m.piece()))
            return "已装在"+other.piece().part().where(other.side())+"，无闲置";
        for(Mount other:plan.suspended().keySet())if(other.piece().equals(m.piece()))
            return "已装但暂停："+plan.suspended().get(other);
        return "没有闲置部位";
    }

    record SwitchPlan(String label,String reason,List<Mount> order){
        boolean allowed(){return !order.isEmpty();}
        SwitchPlan(String label,String reason){this(label,reason,List.of());}
    }

    /** 战技沿用原装配序列的末对优先规则。重排不能让暂停件抢走位置或意识。 */
    static SwitchPlan switchTo(Context context,List<Mount> order,Mount selected){
        State before=resolve(context,order);
        if(!order.contains(selected))return new SwitchPlan("装配已变","该部位已卸下");
        if(!before.active().contains(selected))
            return new SwitchPlan("部位暂停",before.suspended().get(selected));
        if(!paired(before,selected))return new SwitchPlan("尚未配对","需同种的两个不同部位");
        String donor=selected.piece().donor();
        if(donor.equals(learned(order,before.active())))return new SwitchPlan("当前借技","已在使用此战技");
        var next=new ArrayList<>(order);
        next.remove(selected);
        next.add(selected);
        State after=resolve(context,next);
        if(!before.active().equals(after.active())||before.free()!=after.free()
            ||!donor.equals(learned(next,after.active())))
            return new SwitchPlan("暂不可切换","切换会改变生效部位");
        return new SwitchPlan("可切换借技","",List.copyOf(next));
    }
}
