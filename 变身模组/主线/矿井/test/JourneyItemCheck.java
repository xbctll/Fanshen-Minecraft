package fanshen.mine;

import java.io.IOException;
import java.util.*;
import org.objectweb.asm.ClassReader;
import org.objectweb.asm.tree.*;

/** 用实际任务表核对范围，检查主图与追踪栏共用绘制入口，不启动客户端。 */
public final class JourneyItemCheck {
    private static void check(boolean ok,String why){
        if(!ok)throw new AssertionError(why);
    }
    public static void main(String[] args) throws IOException{
        var items=new HashSet<String>();
        for(var node:JourneyData.GRAPH)items.add(node.icon());
        String helmet="twilightforest:yeti_helmet";
        check(helmet.equals(JourneyData.GRAPH.get(431).icon())&&QuestSymbols.symbol(431,0)==-1,
            "制作雪怪角盔应使用物品入口");
        for(String item:items)check(HelmetIcon.target(item)==helmet.equals(item),"错误的角盔回退范围 "+item);
        for(String item:List.of("minecraft:spyglass","cataclysm:coral_chunk","cataclysm:ancient_spear",
                "twilightforest:yeti_boots","other:yeti_helmet"))
            check(!HelmetIcon.target(item),"其他模型不得走角盔回退 "+item);
        check(HelmetIcon.missing("minecraft:missingno")&&!HelmetIcon.missing("twilightforest:item/yeti_helmet")
            &&!HelmetIcon.missing("other:missingno"),"仅识别原版缺图标识");
        check(HelmetIcon.TEXTURE.equals("twilightforest:textures/item/yeti_helmet.png"),"需读取当前资源包的标准路径");

        var screen=new ClassNode();
        try(var in=JourneyItemCheck.class.getResourceAsStream("/fanshen/mine/JourneyScreen.class")){
            new ClassReader(Objects.requireNonNull(in)).accept(screen,ClassReader.SKIP_DEBUG|ClassReader.SKIP_FRAMES);
        }
        var calls=new HashMap<String,Set<String>>();
        for(var m:screen.methods)for(var op:m.instructions)
            if(op instanceof MethodInsnNode call)calls.computeIfAbsent(m.name,k->new HashSet<>()).add(call.name);
        for(String method:List.of("item","drawTracked"))
            check(calls.get(method).contains("drawItem"),method+" 未复用物品绘制");
        check(calls.get("drawItem").containsAll(List.of("target","helmetTexture","m_280411_","m_280203_")),
            "角盔回退与正常物品绘制都须保留");
        check(calls.get("helmetTexture").containsAll(List.of("m_174264_","brokenHelmet","m_213713_")),
            "须取得当前模型，并检查资源包可用性");
        check(calls.get("brokenHelmet").containsAll(List.of("m_7521_","m_6160_","m_213637_","m_173410_")),
            "须保留特殊渲染器及仍有可见面片的模型");
        System.out.println("JourneyItemCheck OK "+items.size()+" 种任务物品，雪怪角盔单例与共用绘制入口");
    }
    private JourneyItemCheck(){}
}
