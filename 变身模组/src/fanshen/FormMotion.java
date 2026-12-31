package fanshen;

import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/** 单人服只发布已发动的战技。替身的取样和打断不改变技能冷却或伤害。 */
final class FormMotion {
    private static final int CAST_TICKS=11;
    private record Cast(String form,long tick){}
    private final ConcurrentHashMap<UUID,Cast> active=new ConcurrentHashMap<>();

    void start(UUID player,String form,long tick){
        // 人形借技没有替身。即使随后化成所借的物种，也不能补播动作。
        if(form==null)remove(player);
        else active.put(player,new Cast(form,tick));
    }
    void remove(UUID player){active.remove(player);}
    void clear(){active.clear();}

    /** 客户端只记上一次实际看见的起手。换形不取消攻击，也不清玩家身上的标记。 */
    static final class Swing {
        private Object owner,world,form;
        private int lastTick,lastStart,lastArm;
        private boolean hadMark,wasSwinging,skipMark,skipArm;

        boolean observe(Object player,Object level,Object shape,int tick,boolean marked,int start,
                        boolean swinging,int arm,boolean interpolating){
            boolean replaced=owner!=player||world!=level||tick<lastTick;
            boolean changed=replaced||form!=shape;
            boolean same=marked&&hadMark&&start==lastStart;
            // 重生时玩家刻可能归零。旧时间戳即使后来重新落入有效区间，也不能复活。
            // 同一玩家换形后，若起手已经更新，第一帧就交给新挥击。
            if(changed)skipMark=marked&&(same||start>tick||start<(replaced?tick:lastTick));
            else if(!same)skipMark=marked&&start>tick;

            // 原版还有上一帧手臂插值。只屏蔽跨过边界的这一刀，连挥重新起手时立即放行。
            boolean fresh=swinging&&(!wasSwinging||arm<lastArm);
            if(changed)skipArm=(swinging||interpolating)&&!(fresh&&arm<=(replaced?0:tick-lastTick));
            else if(fresh||!swinging&&!interpolating)skipArm=false;
            owner=player;world=level;form=shape;lastTick=tick;
            hadMark=marked;lastStart=start;wasSwinging=swinging;lastArm=arm;
            return changed;
        }
        int age(){return hadMark&&!skipMark?lastTick-lastStart:-1;}
        boolean arm(){return !skipArm;}
    }

    // 由本地渲染器复用，每次取样都覆盖两个字段。
    static final class Frame {
        float progress;
        boolean casting;
    }

    void sample(Frame frame,UUID player,String form,long worldTick,float partial,
                int swingAge,int length,boolean swinging,float vanilla){
        frame.casting=false;
        frame.progress=vanilla;
        boolean marked=swingAge>=0&&length>0;
        if(marked&&swingAge+partial<length)frame.progress=(swingAge+partial)/length;

        Cast cast=active.get(player);
        if(cast==null||!cast.form().equals(form))return;
        long elapsed=worldTick-cast.tick();
        if(elapsed<0)return;
        // 挥击用玩家刻，战技用世界刻。只比较各自的已过时长。
        // 即使整次挥击都在两帧之间，结束晚于战技起点就已打断它。恰好同刻结束则允许新战技。
        boolean interrupted=marked&&swingAge-length<elapsed;
        if(elapsed+partial>=CAST_TICKS||interrupted||swinging||vanilla>0){
            active.remove(player,cast);
            return;
        }
        frame.casting=true;
        frame.progress=(elapsed+partial)/CAST_TICKS;
    }
}
