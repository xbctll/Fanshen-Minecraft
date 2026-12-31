package fanshen;

import java.util.Objects;
import org.objectweb.asm.ClassReader;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.tree.*;

/** 不初始化游戏注册表。直接检查打包后的遗蜕构造器传给 Item 的属性。 */
public final class SampleFireCheck {
    private static final String ITEM="net/minecraft/world/item/Item", PROPS=ITEM+"$Properties";

    static void check(boolean condition,String message){
        if(!condition)throw new AssertionError(message);
    }
    public static void main(String[] args)throws Exception{
        var node=new ClassNode();
        try(var in=Objects.requireNonNull(SampleFireCheck.class.getResourceAsStream("/fanshen/Harvest$Sample.class"))){
            new ClassReader(in).accept(node,ClassReader.SKIP_DEBUG|ClassReader.SKIP_FRAMES);
        }
        MethodNode init=node.methods.stream().filter(m->m.name.equals("<init>")&&m.desc.equals("()V")).findFirst().orElseThrow();
        boolean fire=false,single=false,constructed=false;
        for(var op:init.instructions){
            if(!(op instanceof MethodInsnNode call))continue;
            if(call.owner.equals(PROPS)&&call.name.equals("<init>")){
                fire=false;single=false;
            }else if(call.owner.equals(PROPS)&&call.name.equals("m_41487_")){
                single=call.getPrevious().getOpcode()==Opcodes.ICONST_1;
            }else if(call.owner.equals(PROPS)&&call.name.equals("m_41486_")){
                fire=true;
            }else if(call.owner.equals(ITEM)&&call.name.equals("<init>")){
                check(single,"遗蜕仍须一件一格");
                check(fire,"构造遗蜕时没有启用耐火属性");
                constructed=true;
            }
        }
        check(constructed,"未找到遗蜕的 Item 构造调用");
        System.out.println("SampleFireCheck OK 遗蜕耐火且单件堆叠");
    }
}
