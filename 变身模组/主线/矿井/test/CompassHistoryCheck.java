package fanshen.mine;

import net.minecraft.nbt.CompoundTag;
import static fanshen.mine.CompassHistory.HISTORY;

/** 只模拟一件指南针的持久化数据，换维和死亡复制后走相同的交换入口。 */
public final class CompassHistoryCheck {
    private static final String HOME="minecraft:overworld",TF="twilightforest:twilight_forest";
    private static final String TOWER="twilightforest:lich_tower",CAVE="twilightforest:yeti_cave",FORT="minecraft:stronghold";
    private static int checks;
    private static void check(boolean ok,String reason){
        if(!ok)throw new AssertionError(reason);
        checks++;
    }
    private static CompoundTag result(String key,int x,int z){
        var t=new CompoundTag();
        t.m_128405_("State",2);t.m_128359_("StructureKey",key);
        t.m_128405_("FoundX",x);t.m_128405_("FoundZ",z);
        return t;
    }
    private static boolean travel(CompoundTag tag,String from,String to){
        // 只为本例的三个结构提供可用维度，退役结构和未知旧迹不猜归属。
        return CompassHistory.exchange(tag,from,to,(dim,id)->switch(id.toString()){
            case TOWER,CAVE->dim.equals(TF);
            case FORT->dim.equals(HOME);
            default->false;
        });
    }
    private static boolean at(CompoundTag tag,String structure,int x,int z){
        var current=CompassTravel.current(tag);
        return current!=null&&current.key().toString().equals(structure)&&current.x()==x&&current.z()==z;
    }
    private static void death(){
        var tower=result(TOWER,-32,-2288);
        tower.m_128405_("SearchRadius",1250);tower.m_128405_("Samples",73);
        tower.m_128379_("DisplayCoordinates",true);tower.m_128359_("custom","保留");
        var history=new CompoundTag();
        var home=result(FORT,512,-64);
        home.m_128359_("other","原迹");
        history.m_128365_(HOME,home);
        history.m_128359_("other:lost","未知版本");
        tower.m_128365_(HISTORY,history);
        for(int pass=0;pass<2;pass++){
            // run2058、2064 死亡后保留背包。重生的主世界只恢复自己的定位。
            var kept=tower.m_6426_();
            check(travel(kept,TF,HOME)&&at(kept,FORT,512,-64),"重生串用暮色坐标");
            var afterDeath=kept.m_6426_();
            check(!travel(kept,TF,HOME)&&kept.equals(afterDeath),"重复换维通知写错来源");
            check(!kept.m_128441_("Samples")&&!kept.m_128441_("SearchRadius"),"旧搜索统计串用");
            var log=kept.m_128469_(HISTORY);
            check(at(log.m_128469_(TF),TOWER,-32,-2288),"丢失原维度结果");
            check(log.m_128469_(HOME).m_128461_("other").equals("原迹"),"误删其他历史标签");
            check(kept.m_128471_("DisplayCoordinates")&&kept.m_128461_("custom").equals("保留"),"误动主手物品数据");
            tower=kept.m_6426_();
            check(travel(tower,HOME,TF)&&at(tower,TOWER,-32,-2288),"返程后未恢复巫妖塔");
            check(tower.m_128451_("Samples")==73&&tower.m_128451_("SearchRadius")==1250,"返程未还原搜索统计");
            check(tower.m_128469_(HISTORY).m_128461_("other:lost").equals("未知版本"),"其他维度记录改变");
        }
        var only=result(CAVE,-816,-3328);
        check(travel(only,TF,HOME)&&CompassTravel.current(only)==null&&only.m_128451_("State")==0,"主世界本无结果");
        check(travel(only,HOME,TF)&&only.equals(result(CAVE,-816,-3328)),"空白维度往返");
    }
    private static void replay(){
        var tower=result(TOWER,-32,-2288);
        var history=new CompoundTag();history.m_128365_(HOME,tower.m_6426_());
        var tag=result(CAVE,-816,-3328);tag.m_128365_(HISTORY,history);
        tag.m_128405_("State",1);
        var searching=tag.m_6426_();
        check(CompassTravel.current(tag)==null,"run2080 不得误读旧迹里的 State=2");
        check(!travel(tag,TF,HOME)&&tag.equals(searching),"正在搜索时不得改写");
        tag.m_128405_("State",2);tag.m_128405_("Samples",16656);
        check(at(tag,CAVE,-816,-3328),"run2081 顶层定位");
        var same=tag.m_6426_();
        check(!travel(tag,TF,TF)&&tag.equals(same),"同维重生改写指南针");
        check(travel(tag,TF,HOME)&&CompassTravel.current(tag)==null,"主世界误恢复旧巫妖塔");
        check(tag.m_128469_(HISTORY).m_128469_(HOME).equals(tower),"不应盲删旧迹");
        check(travel(tag,HOME,TF)&&tag.equals(same),"旧迹和新定位应能同时保留");
    }
    private static void unknown(){
        var absent=result("retired:ruins",21,42);
        var incomplete=result(TOWER,-32,-2288);incomplete.m_128473_("FoundZ");
        var malformed=result("invalid key",2,3);
        for(var old:new CompoundTag[]{absent,incomplete,malformed}){
            var t=new CompoundTag();var h=new CompoundTag();h.m_128365_(HOME,old.m_6426_());t.m_128365_(HISTORY,h);
            var before=t.m_6426_();
            check(!travel(t,TF,HOME)&&t.equals(before),"未知定位不能消费");
            var active=result(FORT,-10,10);
            active.m_128365_(HISTORY,h);
            check(travel(active,HOME,TF),"新定位未保存");
            check(h.m_128469_(HOME+"#legacy").equals(old)&&at(h.m_128469_(HOME),FORT,-10,10),"冲突旧迹遭覆盖");
        }
        var invalid=result(CAVE,-816,-3328);invalid.m_128359_("FoundX","-816");
        var copy=invalid.m_6426_();
        check(CompassTravel.current(invalid)==null&&!travel(invalid,TF,HOME)&&invalid.equals(copy),"错型坐标不能解释为零");
        var opaque=result(FORT,1,2);opaque.m_128359_(HISTORY,"旧版格式");
        opaque.m_128359_(HISTORY+"#legacy","已保留");
        check(travel(opaque,HOME,TF)&&opaque.m_128461_(HISTORY+"#legacy2").equals("旧版格式")&&
            opaque.m_128461_(HISTORY+"#legacy").equals("已保留"),"不能覆盖历史或留存值");
    }
    public static void main(String[] args){
        death();replay();unknown();
        System.out.println("CompassHistoryCheck OK "+checks);
    }
    private CompassHistoryCheck(){}
}
