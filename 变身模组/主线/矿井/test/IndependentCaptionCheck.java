package fanshen.mine;

import java.io.*;
import java.nio.charset.StandardCharsets;
import org.objectweb.asm.ClassReader;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.LdcInsnNode;

/** 独立检查远征节点标题与窄屏简称，不启动客户端。 */
public final class IndependentCaptionCheck {
    private static InputStream resource(String path){
        var stream=IndependentCaptionCheck.class.getResourceAsStream(path);
        if(stream==null)throw new AssertionError("缺少测试输入 "+path);
        return stream;
    }

    private static void routeCaption() throws IOException {
        int found=0;
        try(var rows=new BufferedReader(new InputStreamReader(resource("/routes.tsv"),StandardCharsets.UTF_8))){
            for(String row;(row=rows.readLine())!=null;){
                for(String cell:row.split("[|]")){
                    String[] step=cell.split("~",-1);
                    if(step.length<4||!step[1].equals("feat_finisher"))continue;
                    found++;
                    String name=step[3].strip();
                    // 可用中性的共同标题，点明招式时不能只剩一条打法。
                    if(name.isEmpty()||name.contains("借力")!=name.contains("松腕"))
                        throw new AssertionError("追击目标标题遗漏可选打法："+name);
                }
            }
        }
        if(found!=1)throw new AssertionError("应找到一个 feat_finisher 节点，实际 "+found);
    }

    private static void narrowCaption() throws IOException {
        // 只读成品类的实际载入指令，避免在独立服务端加载客户端类及字体。
        var screen=new ClassNode();
        try(var in=resource("/fanshen/mine/JourneyScreen.class")){
            new ClassReader(in).accept(screen,ClassReader.SKIP_DEBUG|ClassReader.SKIP_FRAMES);
        }
        for(var method:screen.methods){
            for(var insn:method.instructions){
                if(insn instanceof LdcInsnNode load&&"借力追击".equals(load.cst))
                    throw new AssertionError("JourneyScreen."+method.name+" 的旧简称漏掉松腕追击");
            }
        }
    }

    public static void main(String[] args) throws IOException {
        routeCaption();
        narrowCaption();
        System.out.println("远征追击节点及旧简称检查通过");
    }
}
