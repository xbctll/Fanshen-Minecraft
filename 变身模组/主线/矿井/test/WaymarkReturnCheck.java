package fanshen.mine;

import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import static fanshen.mine.Waymarks.*;

/** 直接使用地点簿读写的持久化字段，复制标签模拟重生和重进后的重新读取。 */
public final class WaymarkReturnCheck {
    static final String WILD="minecraft:overworld",MINE="fanshen_mine:hexi",END="fanshen_mine:terminus";
    static final BlockPos first=new BlockPos(20,64,30),second=new BlockPos(-21,66,13),safe=new BlockPos(-20,66,13);

    public static void main(String[] args){
        var root=new CompoundTag();
        store(root,"back","来处",WILD,first);
        store(root,"pin_a","营地",WILD,second);
        assert latestFall(root,null,null,true)==null;
        for(String dungeon:new String[]{MINE,END}){
            recordFall(root,WILD,first);
            // 老版本只留下野外足迹，原版最近死亡位置已经是副本。两种入口都不能指向旧地点。
            assert latestFall(root,dungeon,first,true)==null;
            assert latestFall(root,dungeon,first,false)==null;
            assert !entrance(dungeon).isEmpty();
            recordFall(root,dungeon,second);
            root=root.m_6426_();
            assert get(root,"fall")==null&&latestFall(root,null,null,true)==null;
            assert get(root,"back").pos().equals(first)&&get(root,"pin_a").pos().equals(second);
            // 即使旧存档里已有副本坐标，也不能借返程绕过副本条件。
            store(root,"fall","旧记录",dungeon,second);
            assert latestFall(root,null,null,false)==null&&latestFall(root,dungeon,second,true)==null;
        }
        recordFall(root,WILD,first);
        var old=latestFall(root,null,null,true);
        assert old!=null;
        recordFall(root,WILD,second);
        root=root.m_6426_();
        var now=latestFall(root,WILD,second,true);
        assert now!=null&&now.pos().equals(second)&&latestFall(root,WILD,first,true)==null;
        assert !finishFall(root,old,first,WILD,first);
        assert !finishFall(root,now,null,WILD,first);
        assert !finishFall(root,now,safe,WILD,first);
        assert !finishFall(root,now,safe,END,safe);
        assert now.equals(latestFall(root.m_6426_(),WILD,second,true));
        // 允许附近的安全落点。空手次数用完后仍可用指南针选择这条足迹。
        assert finishFall(root,now,safe,WILD,safe);
        root=root.m_6426_();
        assert latestFall(root,WILD,second,true)==null&&now.equals(latestFall(root,WILD,second,false));
        recordFall(root,WILD,second);
        assert latestFall(root,WILD,second,true)!=null;
        recordFall(root,MINE,first);
        assert latestFall(root.m_6426_(),WILD,second,true)==null;
        System.out.println("WaymarkReturnCheck OK");
    }
}
