package fanshen.mine;

import java.util.function.BiPredicate;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;

/** 只交换探险家指南针的定位字段。历史里其他模组的内容和无法判断的旧记录原样保留。 */
final class CompassHistory {
    static final String HISTORY="fanshen.structure.traces";
    private static final String[] POSITION={"State","StructureKey","FoundX","FoundZ","Samples","SearchRadius"};

    static boolean complete(CompoundTag t){
        if(t==null||!t.m_128425_("State",3)||t.m_128451_("State")!=2||
            !t.m_128425_("FoundX",3)||!t.m_128425_("FoundZ",3)||!t.m_128425_("StructureKey",8))return false;
        var key=ResourceLocation.m_135820_(t.m_128461_("StructureKey"));
        return key!=null&&!key.m_135815_().isBlank();
    }
    private static void moveResult(CompoundTag src,CompoundTag dst){
        for(String field:POSITION){
            if(src.m_128441_(field)){
                dst.m_128365_(field,src.m_128423_(field));
                src.m_128473_(field);
            }else dst.m_128473_(field);
        }
    }
    // 仅在新结果确实需要占用同一键时，给冲突的旧值留位。不覆盖早先保留的记录。
    private static void keep(CompoundTag parent,String key){
        String old=key+"#legacy";
        for(int i=2;parent.m_128441_(old);i++)old=key+"#legacy"+i;
        parent.m_128365_(old,parent.m_128423_(key));
    }
    private static boolean usable(CompoundTag record,String dimension,BiPredicate<String,ResourceLocation> allowed){
        return complete(record)&&allowed.test(dimension,ResourceLocation.m_135820_(record.m_128461_("StructureKey")));
    }
    private static boolean hasFields(CompoundTag record){
        for(String field:POSITION)if(record.m_128441_(field))return true;
        return false;
    }
    static boolean exchange(CompoundTag tag,String from,String to,BiPredicate<String,ResourceLocation> allowed){
        if(tag==null||from.equals(to))return false;
        int state=tag.m_128451_("State");
        if(tag.m_128441_("State")&&!tag.m_128425_("State",3))return false;
        if(state!=0&&state!=2&&state!=3)return false;
        if(state==2&&!complete(tag))return false;
        var history=tag.m_128469_(HISTORY);
        var incoming=history.m_128469_(to);
        boolean restore=usable(incoming,to,allowed);
        if(state!=2&&!restore)return false;
        if(state==2){
            // 重生后若再收到相同方向的换维通知，不能把刚恢复的目的地结果存回出发地。
            if(!restore&&!usable(tag,from,allowed)&&usable(tag,to,allowed))return false;
            if(tag.m_128441_(HISTORY)&&!tag.m_128425_(HISTORY,10))keep(tag,HISTORY);
            var previous=history.m_128469_(from);
            if(history.m_128441_(from)&&(!history.m_128425_(from,10)||
                hasFields(previous)&&!usable(previous,from,allowed))){
                keep(history,from);
                previous=new CompoundTag();
            }
            moveResult(tag,previous);
            history.m_128365_(from,previous);
            tag.m_128405_("State",0);
        }
        if(restore){
            moveResult(incoming,tag);
            if(incoming.m_128431_().isEmpty())history.m_128473_(to);
        }
        if(history.m_128431_().isEmpty())tag.m_128473_(HISTORY);
        else tag.m_128365_(HISTORY,history);
        return true;
    }
    private CompassHistory(){}
}
