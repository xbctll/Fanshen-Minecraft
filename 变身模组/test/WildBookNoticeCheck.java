package fanshen;

import java.util.*;
import org.objectweb.asm.ClassReader;
import org.objectweb.asm.tree.*;

/** 用成品图鉴和登录、重生事件入口检查提示，不启动游戏。 */
public final class WildBookNoticeCheck {
    private static void check(boolean ok,String why){
        if(!ok)throw new AssertionError(why);
    }
    private static void notices(){
        Species lich=Species.ALL.get("twilightforest:lich"),zombie=Species.ALL.get("minecraft:zombie");
        String first=WildBook.grantText(lich,WildBook.SEEN,true,12);
        check(first.contains("首次讨伐 · 巫妖  12/"+WildBook.SPECIES_COUNT)&&first.contains("经验 +40"),first);
        check(first.contains("解锁试接 · 巫妖指环（暗视）")&&!first.contains("获得")&&first.contains("减号"),first);
        String bond=WildBook.grantText(zombie,0,false,1);
        check(bond.contains("结契 · 僵尸")&&bond.contains("解锁试接")&&!bond.contains("经验"),bond);
        check(bond.contains("减号")&&bond.contains("G")&&bond.contains("永久部位"),bond);
        String later=WildBook.grantText(zombie,WildBook.SEEN|WildBook.KNOWN|WildBook.PART,true,1);
        check(later.contains("首次讨伐 · 僵尸  1/")&&later.contains("经验 +8")&&!later.contains("解锁试接"),later);

        check(WildBook.needsIntro(new WildBook.View(Map.of(),null,null,0,0,0)),"新角色缺少万灵谱入口");
        for(int f:new int[]{WildBook.SEEN,WildBook.KNOWN,WildBook.PART,WildBook.SEEN|WildBook.KNOWN|WildBook.KILLED}){
            var entries=Map.of(zombie.id(),f);
            check(!WildBook.needsIntro(new WildBook.View(entries,null,null,(f&WildBook.KNOWN)==0?0:1,0,0)),"已有记录 "+f);
        }
        check(!WildBook.needsIntro(new WildBook.View(Map.of(),lich,null,0,0,0)),"已有化形");
        check(!WildBook.needsIntro(new WildBook.View(Map.of(),null,zombie,0,0,0)),"已有试接");
    }
    private static List<String> calls(ClassNode book,String method){
        var result=new ArrayList<String>();
        var body=book.methods.stream().filter(m->m.name.equals(method)).findFirst().orElseThrow();
        for(var op:body.instructions)if(op instanceof MethodInsnNode call&&
            (call.owner.equals(book.name)||call.owner.equals("fanshen/FormMotion")||call.owner.equals("fanshen/BeastArts")))
            result.add(call.name);
        return result;
    }
    public static void main(String[] args)throws Exception{
        notices();
        var book=new ClassNode();
        try(var in=WildBookNoticeCheck.class.getResourceAsStream("/fanshen/WildBook.class")){
            new ClassReader(Objects.requireNonNull(in)).accept(book,ClassReader.SKIP_DEBUG);
        }
        check(calls(book,"grant").contains("grantText"),"首杀与结契未使用试接提示");
        check(calls(book,"join").equals(List.of("remove","resetCombo","sync","refresh")),"保留动作清理与同步，公共入口不发教程");
        check(calls(book,"login").equals(List.of("join","needsIntro","note")),"登录应先同步再判断是否提示");
        check(calls(book,"respawn").equals(List.of("join")),"重生仅清理和同步，不重复提示");
        System.out.println("万灵谱试接、登录与重生提示检查通过");
    }
}
