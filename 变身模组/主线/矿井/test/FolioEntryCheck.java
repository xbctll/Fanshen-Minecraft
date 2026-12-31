package fanshen.mine;

import java.util.Arrays;
import fanshen.mine.JourneyData.Node;

/** 用实表核对初猎入口，再验证混排、旧奖和返回卡片。 */
public final class FolioEntryCheck {
    private static int checks;
    private static void check(boolean ok,String why){
        if(!ok)throw new AssertionError(why);
        checks++;
    }
    private static Node gate(int id,int have){
        var s=JourneyData.GRAPH.get(id);
        return new Node(id,0,s.col(),s.row(),s.name(),s.icon(),s.tip(),"",have,s.need(),s.before(),s.any(),true,have>=s.need());
    }
    private static FolioEntry locked(Node gate){
        return new FolioEntry(new FolioRoute(0,-1,false,false,false,false),gate);
    }
    private static void hunt(int kills){
        var first=gate(1,kills);
        var entries=new FolioEntry[4];
        for(int i=0;i<4;i++){
            int r=ChapterRoad.BOOK[0].routes()[i],base=Trails.first(r);
            check(Trails.ROUTES.get(r).gate()==1,"初猎共同入口 "+r);
            check(Arrays.equals(JourneyData.GRAPH.get(base).before(),new int[]{1}),"实表首项前置 "+r);
            entries[i]=first.done()?new FolioEntry(new FolioRoute(0,base,false,false,false,false),first):locked(first);
            check(entries[i].target(base)==(first.done()?base:1),"行跳转 "+r);
        }
        String expected=first.done()?"4 选 1":"先过第一场遭遇 "+kills+"/3";
        check(FolioEntry.group(entries,0,false).equals(expected),"初猎标题 "+kills);
        check(FolioEntry.group(entries,0,true).equals("已达成"),"不覆盖旧章印");
    }
    private static void cave(){
        var t=new net.minecraft.nbt.CompoundTag();
        var done=new boolean[JourneyData.GRAPH.size()];
        var roads=ChapterRoad.scan(t,i->done[i]);
        int start=Trails.first(13);
        check(Trails.ROUTES.get(13).gate()==0,"探灯入口改为伐木扎营");
        check(!JourneyData.canOpen(start,done,roads),"扎营前不能直接领进度");
        done[0]=true;
        check(!done[1]&&!done[2],"不预置首猎和八枚铁");
        for(int offset:new int[]{0,1,3,4})check(JourneyData.canOpen(start+offset,done,roads),"扎营后可直接做 "+offset);
        check(!JourneyData.canOpen(start+2,done,roads),"保留滴水石前置");
        check(!JourneyData.canOpen(start+5,done,roads),"保留铁桶前置");
        done[start+4]=true;
        check(JourneyData.canOpen(start+5,done,roads),"有铁桶后可取熔岩");
        done[start+5]=true;
        check(!ChapterRoad.scan(t,i->done[i]).band(0,1),"仅铁桶与熔岩不足以达成寻迹");
        done[start+3]=true;
        var explored=ChapterRoad.scan(t,i->done[i]);
        check(explored.band(0,1)&&!explored.ready(0,true),"下矿可达成寻迹，仍需初猎和遗蜕");
        check(!JourneyData.canOpen(Trails.first(10),done,explored),"山羊的崖道仍需八铁");
    }
    public static void main(String[] args){
        cave();
        for(int n=0;n<=3;n++)hunt(n);
        var a=locked(gate(0,0));var b=locked(gate(1,0));
        var old=new FolioEntry(new FolioRoute(0,-1,false,true,false,true),gate(1,1));
        var open=new FolioEntry(new FolioRoute(0,66,false,false,false,false),null);
        var later=new FolioEntry(new FolioRoute(0,-1,false,false,true,false),gate(56,0));
        var mixed=new FolioEntry[]{a,b,a,b};
        check(FolioEntry.group(mixed,0,false).equals("点路线看前置"),"不同入口不能合并");
        check(a.target(82)==0&&b.target(90)==1,"逐行定位");
        mixed[1]=open;
        check(FolioEntry.group(mixed,0,false).equals("任选一条 · 已开 1/4"),"部分开启");
        mixed[2]=later;
        check(FolioEntry.group(mixed,0,false).equals("任选一条 · 已开 1/3"),"门后路线不充数");
        check(later.target(948)==948&&old.target(99)==99,"不截走门后探索与旧奖");
        var same=new JourneyScreen.ReturnTo(1,0);
        check(same.needed(1)&&!new JourneyScreen.ReturnTo(1,-1).needed(1),"同卡只保留两途返回");
        check(!new JourneyScreen.ReturnTo(-1,0).needed(1),"无效入口不入栈");
        int[] page={-1};
        same.reopen(i->page[0]=i);
        check(page[0]==0,"同卡回初猎");
        var other=new JourneyScreen.ReturnTo(55,8);
        check(other.needed(47),"跨章前置");
        other.reopen(i->page[0]=i);
        check(page[0]==8,"跨章回百炼");
        System.out.println("FolioEntryCheck OK "+checks);
    }
    private FolioEntryCheck(){}
}
