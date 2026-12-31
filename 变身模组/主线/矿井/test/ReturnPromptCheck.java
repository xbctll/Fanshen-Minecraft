package fanshen.mine;

import java.io.IOException;
import java.util.*;
import org.objectweb.asm.ClassReader;
import org.objectweb.asm.Handle;
import org.objectweb.asm.tree.*;

/** 只读成品字节码，不加载客户端 Screen。返程落点和次数另由 WaymarkReturnCheck 检查。 */
public final class ReturnPromptCheck {
    private static List<String> strings(MethodNode method){
        var result=new ArrayList<String>();
        for(var op:method.instructions)
            if(op instanceof LdcInsnNode value&&value.cst instanceof String text)result.add(text);
        return result;
    }
    private static void check(boolean ok,String reason){
        if(!ok)throw new AssertionError(reason);
    }
    public static void main(String[] args)throws IOException{
        var type=new ClassNode();
        try(var in=ReturnPromptCheck.class.getResourceAsStream("/fanshen/mine/ReturnPrompt.class")){
            if(in==null)throw new IOException("找不到成品 ReturnPrompt.class");
            new ClassReader(in).accept(type,ClassReader.SKIP_DEBUG|ClassReader.SKIP_FRAMES);
        }
        var init=type.methods.stream().filter(m->m.name.equals("m_7856_")).findFirst().orElseThrow();
        var draw=type.methods.stream().filter(m->m.name.equals("m_88315_")).findFirst().orElseThrow();
        var title=type.methods.stream().filter(m->m.name.equals("<init>")).findFirst().orElseThrow();
        check(strings(title).equals(List.of("空手返程")),"窗口标题与纸面标题不符");
        check(strings(init).equals(List.of("取消","确认返程")),"返程按钮文字或顺序变化");
        var lines=strings(draw).stream().filter(s->s.chars().anyMatch(c->c>127)).toList();
        check(lines.equals(List.of("空手返程","要回到上次倒下的地点附近吗？",
            "空手只能返回一次，那里可能还有敌人。","找不到安全落点，不会用掉这次机会。")),"返程提示变化 "+lines);

        // 按按钮注册顺序找实际回调，不能依赖编译器分配的匿名方法编号。
        var actions=new ArrayList<MethodNode>();
        for(var op:init.instructions){
            if(op instanceof InvokeDynamicInsnNode dyn&&dyn.bsm.getOwner().equals("java/lang/invoke/LambdaMetafactory")
                &&dyn.bsmArgs[1] instanceof Handle impl&&impl.getOwner().equals(type.name))
                actions.add(type.methods.stream().filter(m->m.name.equals(impl.getName())&&m.desc.equals(impl.getDesc()))
                    .findFirst().orElseThrow());
        }
        check(actions.size()==2,"返程按钮缺少回调");
        for(int i=0;i<actions.size();i++){
            var action=actions.get(i);
            int requests=0,submit=0,close=0;
            for(var op:action.instructions){
                if(op instanceof FieldInsnNode field&&field.owner.equals("fanshen/mine/Waymarks")&&field.name.equals("requests"))requests++;
                if(op instanceof MethodInsnNode call){
                    if(call.name.equals("putIfAbsent"))submit++;
                    if(call.name.equals("m_7379_"))close++;
                }
            }
            check(requests==i&&submit==i&&close==1,"取消应只关闭，确认应提交一次并关闭");
        }
        check(strings(actions.get(1)).equals(List.of("recover","","")),"空手返程不能指定目标或名称");
        System.out.println("ReturnPromptCheck OK 返程提示和两个按钮回调");
    }
}
