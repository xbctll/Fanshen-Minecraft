package fanshen.mine;

import java.util.ArrayList;
import java.util.List;
import fanshen.mine.JourneyData.Node;

/** 覆盖首章的前置回看、补给和章印分离。使用与任务卡相同的只读节点。 */
public final class FolioRouteCheck {
    private static int checks;
    private static void check(boolean ok,String reason){
        if(!ok)throw new AssertionError(reason);
        checks++;
    }
    private static Node node(int id,boolean open,boolean done,String reward,boolean any,int... parents){
        return new Node(id,0,0,0,"任务","minecraft:paper","",reward,done?1:0,1,parents,any,open,done);
    }
    private static List<Node> sample(int completed,int open,String reward){
        var list=new ArrayList<Node>();
        for(int i=0;i<6;i++)list.add(node(i,(open&1<<i)!=0,(completed&1<<i)!=0,i==5?reward:"",false));
        return List.copyOf(list);
    }
    private static void requirements(){
        Node lamp=node(5,false,false,"",false,4);
        check(FolioRoute.prerequisite(lamp,sample(0,0,"")).index()==4,"猎人出发应先指向锻造台");
        check(FolioRoute.prerequisite(lamp,sample(16,0,""))==null,"锻造台已达成，应可查看两途");
        for(int mask=0;mask<8;mask++){
            var state=sample(mask,0,"");
            var one=FolioRoute.prerequisite(node(5,false,false,"",true,0,1,2),state);
            var all=FolioRoute.prerequisite(node(5,false,false,"",false,0,1,2),state);
            check((one==null)==(mask!=0),"任选其一 "+mask);
            check((all==null)==(mask==7),"全部完成 "+mask);
            if(all!=null)check(all.index()==Integer.numberOfTrailingZeros(~mask),"第一个未完成项");
        }
    }
    public static void main(String[] args){
        requirements();
        for(int id:new int[]{54,55,5,11}){
            int[] seen={-1};
            int folio=ChapterRoad.chapter(id);
            var back=new JourneyScreen.ReturnTo(id,folio);
            back.reopen(chapter->seen[0]=chapter);
            check(back.node()==id&&back.folio(),"应恢复原卡片");
            check(seen[0]==(id>=54?8:id/6),"应返回实际打开的两途章节 "+id);
            var normal=new JourneyScreen.ReturnTo(id,-1);
            normal.reopen(chapter->{throw new AssertionError("回看普通前置不应弹出两途");});
            check(!normal.folio(),"普通前置");
        }
        for(int bits=0;bits<64;bits++){
            var nodes=sample(bits,63,"可领");
            var row=FolioRoute.read(nodes,0,false);
            boolean end=(bits&32)!=0;
            boolean met=Integer.bitCount(bits)>=(end?3:4);
            check(row.met()==met&&row.gift()==end,"路线判定 "+bits);
            int expected=end&&!met?Integer.numberOfTrailingZeros(~bits):5;
            check(row.focus(5)==expected,"普通回跳和补做回跳 "+bits);
            check(FolioRoute.read(nodes,0,true).focus(5)==5,"不强制选择星门后的路线");
        }
        // 裂隙探灯只做铁桶、熔岩桶也会结清末项。第 0 项尚未开放时应跳到可做的第 1 项。
        var pending=FolioRoute.read(sample(48,50,"经验 +12 · 补给"),0,false);
        check(pending.focus(5)==1&&pending.status().equals("差 1 项 · 可领"),"可领取仍需补做");
        var paid=FolioRoute.read(sample(48,50,"经验 +12 · 已领"),0,false);
        check(paid.focus(5)==1&&!paid.gift()&&paid.status().equals("差 1 项"),"领完依旧指向缺项");
        check(FolioRoute.read(sample(0,0,""),0,false).status().equals("未开"),"前置未开");
        check(FolioRoute.read(sample(0,1,""),0,true).status().equals("门后"),"星门后续");
        var old=FolioRoute.read(sample(0,1,"旧功保留 · 旧奖待领"),0,false);
        check(old.legacy()&&old.gift()&&!old.met()&&old.focus(3)==3,"旧奖与新行动分开");
        check(FolioRoute.read(sample(15,63,""),0,false).status().equals("已达成"),"非末项四格可计印");
        System.out.println("FolioRouteCheck OK "+checks);
    }
    private FolioRouteCheck(){}
}
