package fanshen.mine;

import java.util.*;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import org.objectweb.asm.ClassReader;
import org.objectweb.asm.tree.*;

/** 用独立的动作栏记录收件人和最后一条消息。无须构造游戏世界或玩家。 */
public final class RealmHitNoticeCheck {
    private static int checks;
    private static void check(boolean ok,String why){
        if(!ok)throw new AssertionError(why);
        ++checks;
    }
    private static void timing(){
        var a=new Object();
        var b=new Object();
        Map<Object,String> notes=new IdentityHashMap<>(),bar=new IdentityHashMap<>();
        for(String later:List.of("投潮刺","霜裂 · 命中 1","镜盾抵挡")){
            notes.put(a,"破绽追击");
            notes.put(b,"打断");
            Realms.flushHits(TickEvent.Phase.START,notes,bar::put);
            check(bar.isEmpty()&&notes.size()==2,"起始刻不能抢报");
            bar.put(a,later);
            bar.put(b,later);
            Realms.flushHits(TickEvent.Phase.END,notes,bar::put);
            check("破绽追击".equals(bar.get(a))&&"打断".equals(bar.get(b)),"结果被遮挡或串人 "+later);
            check(notes.isEmpty(),"不可持有上刻的玩家");
            bar.clear();
            Realms.flushHits(TickEvent.Phase.END,notes,bar::put);
            check(bar.isEmpty(),"下一刻不能重发");
        }
    }
    private static int noteCalls(ClassNode type,String method,String action){
        var m=type.methods.stream().filter(v->v.name.equals(method)).findFirst().orElseThrow();
        boolean notes=false;
        int count=0;
        for(var op:m.instructions){
            if(op instanceof FieldInsnNode f&&f.owner.equals(type.name)&&f.name.equals("hitNotes"))notes=true;
            if(op instanceof MethodInsnNode call){
                if(method.equals("hit"))check(!call.name.equals("m_5661_"),"伤害事件中不能抢先发送动作栏");
                if(notes&&call.name.equals(action)){count++;notes=false;}
            }
        }
        return count;
    }
    private static void wiring()throws Exception{
        var type=new ClassNode();
        try(var in=Objects.requireNonNull(RealmHitNoticeCheck.class.getResourceAsStream("/fanshen/mine/Realms.class"))){
            new ClassReader(in).accept(type,ClassReader.SKIP_DEBUG|ClassReader.SKIP_FRAMES);
        }
        check(noteCalls(type,"hit","put")==2,"破绽和打断都要登记");
        check(noteCalls(type,"showHits","flushHits")==1,"服端刻末统一发送");
        var hook=Realms.class.getDeclaredMethod("showHits",TickEvent.ServerTickEvent.class);
        var event=hook.getAnnotation(SubscribeEvent.class);
        check(event!=null&&event.priority()==EventPriority.LOWEST,"不能在普通战技之前发送");
        for(String method:List.of("death","travel","leave"))
            check(noteCalls(type,method,"remove")==1,"玩家离场清理 "+method);
        check(noteCalls(type,"stop","clear")==1,"停服清理");
        check(noteCalls(type,"end","remove")==0,"击杀界主不能撤销最后一击");
    }
    public static void main(String[] args)throws Exception{
        timing();wiring();
        System.out.println("RealmHitNoticeCheck OK "+checks+" 项，王庭追击、打断和离场");
    }
}
