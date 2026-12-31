package fanshen;

import java.util.Map;

/** 用实际图鉴信物核对七族分流和确认扣料。事件顺序与背包同步另做实机验收。 */
public final class KinTradeCheck {
    private static void check(boolean ok,String message){
        if(!ok)throw new AssertionError(message);
    }
    public static void main(String[] args){
        var materials=Map.of(Form.ZOMBIE,"rotten_flesh",Form.WOLF,"bone",Form.COW,"wheat",
            Form.SPIDER,"string",Form.RABBIT,"carrot",Form.CHICKEN,"wheat_seeds",Form.IRON_GOLEM,"iron_ingot");
        var labels=Map.of("rotten_flesh","腐肉","bone","骨头","wheat","小麦","string","线","carrot","胡萝卜",
            "wheat_seeds","小麦种子","iron_ingot","铁锭");
        check(Kin.offeringText(Form.HUMAN).isEmpty(),"人形没有同族信物");
        for(var entry:materials.entrySet()){
            Form form=entry.getKey();
            Species target=Species.ALL.get("minecraft:"+form.id());
            String item="minecraft:"+entry.getValue();
            check(Kin.offeringText(form).equals(labels.get(entry.getValue())+" × 8"),"交易与扣料提示不符 "+form);
            check(target!=null&&target.playable()&&target.legacy()==form,"图鉴映射 "+form);
            check(target.offering().equals(form==Form.SPIDER?"spider_eye":entry.getValue()),"结契信物 "+form);
            for(Form active:Form.values()){
                boolean shared=active==form&&form!=Form.SPIDER;
                check(Kin.sharedGift(active,target)==shared,"结契与认可分流 "+active+" / "+form);
            }
            Growth g=new Growth();
            check(Kin.accept(g,form,item,7)==0,"材料不足 "+form);
            check(Kin.accept(g,form,"minecraft:book",8)==0,"不能扣书 "+form);
            check(Kin.accept(g,form,"other:"+entry.getValue(),8)==0,"异源物品 "+form);
            if(form==Form.SPIDER)check(Kin.accept(g,form,"minecraft:spider_eye",8)==0,"蛛眼只用于结契");
            check(g.respect.isEmpty(),"失败不得获得认可 "+form);
            check(Kin.accept(g,form,item,16)==8&&g.respect.contains(form),"首次只扣八件 "+form);
            check(Kin.accept(g,form,item,8)==0,"连点 "+form);
            var again=Growth.read(g.encode());
            check(again.respect.contains(form)&&Kin.accept(again,form,item,8)==0,"重登重领 "+form);
            check(Kin.accept(new Growth(),form,item,8)==8,"恰好八件，另一角色 "+form);
        }
        check(Kin.accept(new Growth(),Form.HUMAN,"minecraft:",8)==0,"人形不得交易");
        System.out.println("KinTradeCheck OK 七族信物、材料、连点与重登");
    }
    private KinTradeCheck(){}
}
