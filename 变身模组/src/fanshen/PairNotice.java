package fanshen;

import java.util.*;
import static fanshen.OrganRules.*;

/** 首次收齐决定拾取声光。只有当前装配能容纳这一对，才提示借技。 */
record PairNotice(boolean firstPair,String text) {
    private static final String MENU="  §7G › 肢体移植 › 异种移植";

    // 仅在首次拾到某种部位、库存已同步后调用。不修改在身顺序、库存或当前借技。
    static PairNotice pickup(Piece fresh,Harvest.View v){
        var earlier=EnumSet.noneOf(Part.class);
        for(Part part:POOLS.get(fresh.donor()).pool()){
            if(part!=fresh.part()&&v.rack().owned(new Piece(fresh.donor(),part))>0)earlier.add(part);
        }
        String label=Harvest.label(fresh);
        var plain=new PairNotice(false,"§6拾取 §f"+label+"  ×1"+(earlier.isEmpty()?MENU:""));
        boolean hadPair=pairIn(earlier);
        earlier.removeIf(part->!together(part,fresh.part()));
        if(earlier.isEmpty())return plain;
        String stored="§e"+label+"已入库"+MENU+"\n";
        if(!v.human())return hadPair?plain:new PairNotice(true,stored+"§7恢复人形后再查看配对。");

        // 先让移植页的预览在所有左右位置和搭档中选择。第三件可能恰好绕过旧冲突。
        Preview option=preview(fresh,v);
        if(option!=null&&option.partner()!=null){
            String parts=where(option.slot());
            if(!option.completes())parts+="和"+where(option.partner());
            String art=Species.ALL.get(fresh.donor()).art();
            return new PairNotice(!hadPair,stored+"§b装上"+parts+"可借「"+art+"」。");
        }
        if(hadPair)return plain;
        return new PairNotice(true,stored+"§7"+blocked(fresh,option,earlier,v)+"。");
    }

    private static Preview preview(Piece p,Harvest.View v){
        return previewSlot(p,-1,v.context(),v.plan(),other->v.rack().spare(other)>0);
    }
    private static String where(Mount m){return m.piece().part().where(m.side());}

    private static String source(Mount m){return Species.ALL.get(m.piece().donor()).name()+where(m);}

    private static String blocked(Piece fresh,Preview option,Set<Part> earlier,Harvest.View v){
        if(v.context().sources().contains(fresh.donor()))
            return conflict(v.context(),v.plan().active(),new Mount(fresh,0),v.plan().free());
        for(Mount m:v.rack().fitted()){
            if(v.plan().active().contains(m)&&m.piece().donor().equals(fresh.donor())&&earlier.contains(m.piece().part()))
                return where(m)+"已装，"+reason(fresh,v);
        }
        Piece other=new Piece(fresh.donor(),earlier.iterator().next());
        int least=Integer.MAX_VALUE;
        boolean separate=false;
        for(Part part:earlier){
            var candidate=new Piece(fresh.donor(),part);
            Preview one=preview(candidate,v);
            if(one==null)continue;
            if(option==null)return where(one.slot())+"可单装，"+reason(fresh,v);
            separate=true;
            // 两件可能都只能装在同一侧。先排除位置互斥，再报实际缺少的意识。
            for(int i=0;i<part.bits.length;i++)for(int j=0;j<fresh.part().bits.length;j++){
                long a=part.mask(i),b=fresh.part().mask(j);
                if((a&b)==0&&((a|b)&v.plan().used())==0)
                    least=Math.min(least,part.price+fresh.part().price+FleshRules.RESERVE-v.plan().free());
            }
        }
        if(least!=Integer.MAX_VALUE&&least>0)return "两件可分开装，一起装还差 "+least+" 点意识";
        if(separate)return "两件都能单装，但位置重叠";
        if(option!=null)return where(option.slot())+"可单装，"+reason(other,v);
        return reason(other,v)+"，"+reason(fresh,v);
    }

    // 暂停件仍在原位。只查它之前生效的部位，后来装上的部位不能成为当时的冲突来源。
    private static String paused(Mount held,String why,Harvest.View v){
        Part part=held.piece().part();
        if((v.context().used()&held.mask())==0&&!v.context().sources().contains(held.piece().donor())){
            for(Mount old:v.rack().fitted()){
                if(old.equals(held))break;
                if(!v.plan().active().contains(old))continue;
                if((old.mask()&held.mask())!=0)return source(held)+"与"+source(old)+"冲突，已暂停";
                if(part.unique()&&old.piece().part()==part)return source(held)+"已暂停，"+source(old)+"已生效";
            }
        }
        return source(held)+"已暂停，"+why;
    }

    // 当前件的可选侧均不可用。按实际占位列出来源，不让左右侧重复报同一件头颅。
    private static String reason(Piece p,Harvest.View v){
        String why="";
        int spare=v.rack().spare(p);
        if(spare==0)for(Mount held:v.rack().fitted()){
            if(!held.piece().equals(p))continue;
            String cause=v.plan().suspended().get(held);
            if(cause!=null)return paused(held,cause,v);
        }
        var occupied=new LinkedHashSet<String>();
        for(int side=0;side<p.part().bits.length;side++){
            Mount m=new Mount(p,side);
            why=OrganSelection.fitReason(v.context(),v.plan(),m,v.rack().owned(p),spare);
            if(why.isEmpty())return where(m)+"可单装";
            if((v.plan().used()&m.mask())==0&&spare>0){
                if(p.part().unique())for(Mount old:v.plan().active())if(old.piece().part()==p.part())
                    return p.part().title+"与"+source(old)+"不能同时生效";
                return p.part().title+" · "+why;
            }
            if((v.context().used()&m.mask())!=0)continue;
            for(Mount old:v.rack().fitted()){
                if(v.plan().active().contains(old)&&(old.mask()&m.mask())!=0)
                    occupied.add(source(old));
            }
        }
        if(occupied.size()>2)return p.part().title+"的位置已被占用";
        if(!occupied.isEmpty())return p.part().title+"与"+String.join("、",occupied)+"冲突";
        return p.part().title+" · "+why;
    }
}
