package fanshen.mine;

import java.util.List;
import java.util.UUID;

/** 模拟逻辑服务器发布菜单与界面提交的交错顺序。 */
public final class LedgerChoiceCheck {
    static int checks;
    static void expect(boolean ok){
        if(!ok)throw new AssertionError("河西菜单 "+checks);
        checks++;
    }
    static Delve.Menu menu(Delve.Page page,int serial,int phase,String note){
        return new Delve.Menu(page,serial,null,phase,"河西",note,List.of("甲","乙"));
    }
    public static void main(String[] args){
        var a=new UUID(0,1);
        var b=new UUID(0,2);
        for(var kind:Delve.Page.values()){
            var first=menu(kind,17,2,"上次打开");
            Delve.publish(a,first);
            expect(Delve.view.remove(a)==first);
            // 按住右键第二次交互尚未出现在屏幕，此时玩家已经点了第一张。
            Delve.publish(a,menu(kind,18,2,"上次打开"));
            expect(Delve.take(a,new Delve.Pick(17,0))==first);
            expect(!Delve.view.containsKey(a));
            expect(Delve.take(a,new Delve.Pick(17,0))==null);
            expect(Delve.take(a,new Delve.Pick(18,1))==null);
            var next=menu(kind,20,2,"余额变化");
            Delve.publish(a,first);
            Delve.publish(b,first);
            Delve.publish(a,next);
            expect(Delve.take(a,new Delve.Pick(17,0))==null);
            expect(Delve.view.remove(a)==next);
            expect(Delve.take(a,new Delve.Pick(20,2))==null);
            expect(Delve.take(a,new Delve.Pick(20,-1))==null);
            expect(Delve.take(a,new Delve.Pick(20,1))==next);
            expect(Delve.take(b,new Delve.Pick(17,1))==first);
            var later=menu(kind,19,3,"上次打开");
            Delve.publish(a,first);
            Delve.publish(a,later);
            expect(Delve.take(a,new Delve.Pick(17,1))==null);
            expect(Delve.take(a,new Delve.Pick(19,0))==later);
            expect(Delve.active.isEmpty()&&Delve.view.isEmpty());
        }
        System.out.println("LedgerChoiceCheck OK "+checks+" 项，六类选择、长按、失效、重复提交和分角色隔离");
    }
}
