package fanshen.mine;

import java.nio.file.*;
import java.util.*;
import static fanshen.mine.Dispatch.*;

/** 用任务实际依赖校验自动追踪。不能为了过测试写入任何生存存档。 */
public final class DispatchCheck {
    static int checked;
    static void ok(boolean condition){if(!condition)throw new AssertionError("case "+checked);checked++;}
    static boolean available(String req,boolean[] done){
        if(req.equals("-"))return true;
        boolean any=req.contains("/");
        for(String s:req.split("[&/]"))if(done[Integer.parseInt(s)]==any)return any;
        return !any;
    }
    // 模拟主线普通前置和章印分开到账的快照。两途任选其一，不写回角色进度。
    static boolean[] progress(int... ids){
        boolean[] done=new boolean[JourneyData.GRAPH.size()];
        for(int id:ids)done[id]=true;
        return done;
    }
    static boolean[] unlocked(boolean[] done,int missing){
        int ready=missing<0?-1:~(1<<missing);
        var roads=new ChapterRoad.Progress(-1L,ready,ready,ready,ready);
        boolean[] open=new boolean[done.length];
        for(int i=0;i<open.length;i++)open[i]=JourneyData.canOpen(i,done,roads);
        return open;
    }
    static JourneyData.Node node(int n,boolean[] done,boolean[] open){
        var g=JourneyData.GRAPH.get(n);
        return new JourneyData.Node(n,Trails.chapter(n),g.col(),g.row(),g.name(),g.icon(),g.tip(),"",
            0,g.need(),g.before(),g.any(),open[n],done[n]);
    }
    static void sealCases(List<String> lines){
        // 用实际表格逐项组合，验证服务端与任务书对同一目标不会给出相反的缺印状态。
        for(int n=0;n<lines.size();n++){
            var g=JourneyData.GRAPH.get(n);
            String req=lines.get(n).split("[|]")[5];
            int chapter=ChapterRoad.chapter(n);
            for(int bits=0;bits<1<<g.before().length;bits++){
                boolean[] done=new boolean[lines.size()],open=new boolean[lines.size()];
                for(int j=0;j<g.before().length;j++)done[g.before()[j]]=(bits&1<<j)!=0;
                var nodes=new JourneyData.Node[lines.size()];
                for(int k:g.before())nodes[k]=node(k,done,open);
                for(int status=0;status<3;status++){
                    done[n]=status==2;
                    open[n]=status!=0;
                    boolean expected=status==0&&chapter>=0&&available(req,done);
                    ok(needsSeal(n,done,open)==expected);
                    ok(needsSeal(node(n,done,open),Arrays.asList(nodes))==expected);
                }
            }
        }
        ok(ChapterRoad.chapter(54)==8&&ChapterRoad.chapter(55)==8&&ChapterRoad.chapter(56)==9);
    }
    static void sequence(int from,int to,int missing,int... reached){
        boolean[] done=progress(reached),open=unlocked(done,missing);
        ok(done[from]);
        int next=Trails.follow(from,0,done,open);
        if(next!=to)throw new AssertionError("目标 "+from+" 应接 "+to+"，实际 "+next);
        ok(next<0||!done[next]&&(open[next]||needsSeal(next,done,open)));
    }
    static void choiceCases(){
        sequence(0,2,-1,0);
        sequence(1,3,-1,1);
        sequence(1,3,-1,0,1);
        sequence(0,2,-1,0,1);
        sequence(0,4,-1,0,1,3);
        sequence(1,4,-1,0,1,2);
        sequence(2,4,-1,0,2);
        sequence(3,4,-1,1,3);
        sequence(4,5,0,0,2,4);
        sequence(5,6,-1,1,3,4,5);
        sequence(6,11,1,0,2,4,5,6,10);
        // 能先下矿，也能先去暮色。不因另一章正好开放就离开当前章节。
        sequence(12,13,-1,0,2,4,5,12);
        sequence(16,17,2,0,2,4,5,12,13,14,15,16);
        sequence(18,20,-1,0,2,4,5,6,10,11,18);
        sequence(20,22,-1,0,2,4,5,6,10,11,18,20);
        sequence(22,23,3,0,2,4,5,6,10,11,18,20,22);
        sequence(22,23,-1,0,2,4,5,6,10,11,18,20,22);
        int last=Trails.first(63)+5;
        sequence(last,23,3,0,2,4,5,6,10,11,18,20,22,last-5,last-4,last-3,last);
        for(int choice:new int[]{26,27,28}){
            boolean[] done=progress(0,2,4,5,6,10,11,24,25,choice);
            boolean[] open=unlocked(done,4);
            ok(!open[29]&&needsSeal(29,done,open));
            ok(Trails.follow(choice,0,done,open)==29);
            ok(Trails.follow(29,0,done,open)==29);
            ok(Trails.follow(-1,0,done,open)==-1);
            done[29]=true;open=unlocked(done,-1);
            ok(Trails.follow(29,0,done,open)!=28);
            if(choice!=28)ok(Trails.follow(28,0,done,open)==28);
        }
        sequence(29,25,-1,0,2,4,5,6,10,11,24,26,29);
        sequence(34,35,5,22,30,34);
        sequence(40,41,6,15,17,23,25,29,35,36,37,40);
        sequence(45,47,7,41,42,43,45);
        sequence(47,-1,8,47);
        sequence(54,56,9,47,54);
        sequence(55,56,9,47,55);
        sequence(56,-1,-1,47,54,56);
    }
    public static void main(String[] arg)throws Exception{
        var lines=Files.readAllLines(Path.of(arg[0]));
        ok(lines.size()==66);
        sealCases(lines);
        choiceCases();
        Page last=PAGES.get(7);
        ok(last.gate()==59&&!last.first().contains("你怕")&&!last.first().contains("送到了"));
        ok(last.second().contains("你怕")&&last.second().contains("牵住"));
        for(int bits=0;bits<256;bits++){
            boolean[] done=new boolean[66];Arrays.fill(done,true);
            int next=next(bits,done);
            ok(next==(bits==255?-1:Integer.numberOfTrailingZeros(~bits)));
            if(next>=0){done[PAGES.get(next).gate()]=false;ok(next(bits,done)!=next);}
        }
        // 四种流派都要走完两次独立选择，不能改写默认追踪结果来模拟分支。
        for(int style=0;style<4;style++)for(int worm:new int[]{54,55})for(int path:new int[]{57,58}){
            boolean[] done=new boolean[66],open=new boolean[66];
            int tracked=0;
            for(int step=0;step<=66;step++){
                for(int j=0;j<66;j++){
                    String[] f=lines.get(j).split("[|]");
                    open[j]=available(f[5],done);
                    if(open[j]&&f[3].equals("auto"))done[j]=true;
                }
                ok(follow(-1,style,done,open)==-1);
                int target=follow(tracked,style,done,open);
                if(done[47]&&!done[56]){
                    ok(target==-1&&open[54]&&open[55]);
                    target=worm;
                    ok(follow(target,style,done,open)==target);
                }else if(done[56]&&!open[59]){
                    ok(target==-1&&open[57]&&open[58]);
                    target=path;
                    ok(follow(target,style,done,open)==target);
                }else if(open[59]&&!done[59]){
                    ok(target==59);
                }
                if(target<0)break;
                ok(open[target]&&!done[target]);
                if(target>=6&&target<=9)ok(target==style+6);
                if(target==28)target-=style%3;
                if(target==30)target+=style%2;
                ok(open[target]);
                done[target]=true;tracked=target;
            }
            ok(done[worm]&&done[54]!=done[55]);
            ok(done[path]&&done[57]!=done[58]);
            ok(done[59]);ok(!done[53]);
            ok(follow(59,style,done,open)==-1);
        }
        for(Page p:PAGES){
            ok(p.gate()>=0&&p.gate()<66);
            ok(p.enemies().length>=3&&p.gifts().length>0);
            for(String gift:p.gifts())ok(Integer.parseInt(gift.split(":")[1])>0);
        }
        System.out.println("DispatchCheck OK "+checked);
    }
}
