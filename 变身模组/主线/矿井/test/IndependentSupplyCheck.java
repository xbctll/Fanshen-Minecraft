package fanshen.mine;

import java.util.*;
import net.minecraft.nbt.CompoundTag;
import static fanshen.mine.JourneyData.*;
import static fanshen.mine.RoutePreview.*;

/** 核对领取前后六格、分组和预览是否一致。实物交付由 CourtPayoutCheck 另验。 */
public final class IndependentSupplyCheck {
    private static void check(boolean ok,String message){
        if(!ok)throw new AssertionError(message);
    }
    private static boolean[] completed(CompoundTag tag){
        var done=new boolean[GRAPH.size()];
        for(int n=0;n<done.length;n++)done[n]=tag.m_128471_(CHECKED[n]);
        return done;
    }
    private static Node node(int n,CompoundTag tag,boolean[] done,ChapterRoad.Progress roads){
        var s=GRAPH.get(n);
        return new Node(n,Trails.chapter(n),s.col(),s.row(),s.name(),s.icon(),s.tip(),Trails.bonus(n,tag),
            done[n]?s.need():0,s.need(),s.before(),s.any(),canOpen(n,done,roads),done[n]);
    }
    // bits 从低到高对应页面的六格，单独指定实做项，防止领取后把其他格也涂亮。
    private static FolioRoute inspect(CompoundTag tag,int route,RoutePreview expected,int bits){
        var before=tag.m_6426_();
        var done=completed(tag);
        var roads=ChapterRoad.scan(tag,n->done[n]);
        int start=Trails.first(route),gate=Trails.ROUTES.get(route).gate();
        var nodes=new ArrayList<Node>(Collections.nCopies(GRAPH.size(),null));
        for(int n=start;n<start+6;n++)nodes.set(n,node(n,tag,done,roads));
        var row=FolioRoute.read(nodes,start,ChapterRoad.later(route)&&!done[56]);
        var entry=new FolioEntry(row,gate<0?null:node(gate,tag,done,roads));
        var line=FolioLine.read(entry,nodes,start);
        check(row.count()==Integer.bitCount(bits)&&line.bits()==bits,"已完成的格子错位 "+route);
        for(int i=0;i<6;i++)check(line.done(i)==((bits&(1<<i))!=0),"行卷刻度不符 "+route+"/"+i);
        check(line.paid()==tag.m_128471_("fanshen.trails.paid."+route),"领取标记与行卷不符 "+route);
        check(!line.paid()||!row.gift(),"已领路线仍有可领提示 "+route);
        check(row.gift()==(expected==CLAIM)&&RoutePreview.of(row)==expected,"路线预览不符 "+route+" "+row);
        check(roads.band(Trails.chapter(start),ChapterRoad.band(route))==row.met(),"单线计组与行卷不符 "+route);
        check(tag.equals(before),"查看进度改动了角色记录 "+route);
        return row;
    }
    // 仅改变领取位并复制角色标签，模拟交付成功后重新读档。
    private static CompoundTag paid(CompoundTag tag,int route){
        var copy=tag.m_6426_();
        copy.m_128379_("fanshen.trails.paid."+route,true);
        return copy;
    }
    private static void crystal(){
        int r=39,b=Trails.first(r);
        var tag=new CompoundTag();
        record(tag,Trails.ROUTES.get(r).gate());
        record(tag,b+4);
        check(complete(b+5,GRAPH.get(b+5),completed(tag)),"制作紫水晶块后应能做望远镜末项");
        record(tag,b+5);
        var unclaimed=inspect(tag,r,CLAIM,0b110000);
        var saved=paid(tag,r);
        var taken=inspect(saved,r,PROGRESS,0b110000);
        check(unclaimed.end()&&!unclaimed.met()&&taken.end()&&!taken.met(),"只领补给不能达成分组");
        check(unclaimed.focus(b+5)==b&&taken.focus(b+5)==b,"领取前后均应能回到缺项");
        check(record(saved,b+2)&&inspect(saved,r,COMPLETE,0b110100).met(),"补上浆果后应计组，不能再领");
    }
    private static void oldCredit(){
        int r=163,b=Trails.first(r),end=b+5;
        var old=new CompoundTag();
        record(old,Trails.ROUTES.get(r).gate());
        for(int i=0;i<4;i++)record(old,b+i);
        old.m_128379_("fanshen.roadmap.done.1049",true);
        var row=inspect(old,r,CLAIM,0b001111);
        check(row.met()&&!row.end(),"旧奖可领，四项计组，但五枚王印的目标还没完成");

        var first=paid(old,r);
        check(!inspect(first,r,PROGRESS,0b001111).end(),"补领旧奖不能补写王印目标");
        check(!record(first,end),"领后补做不应重发经验");
        inspect(first,r,COMPLETE,0b101111);

        var second=old.m_6426_();
        check(!record(second,end)&&inspect(second,r,CLAIM,0b101111).end(),"先补做也应保留旧奖领取权");
        second=paid(second,r);
        check(first.equals(second)&&!record(second,end),"两种顺序结算不一致或重登重复计奖");
        inspect(second,r,COMPLETE,0b101111);
    }
    private static void oldCourt(){
        int r=79;
        var tag=new CompoundTag();
        tag.m_128379_("fanshen.roadmap.done.545",true);
        String ending=RouteStory.after(r);
        var a=inspect(tag,r,CLAIM,0b100000);
        var b=inspect(paid(tag,r),r,PROGRESS,0b100000);
        check(!ending.isBlank()&&!b.met()&&b.end(),"旧王庭缺少据点记录，仍应保留末项");
        check(!ending.equals(CourtState.status(r,0,a.end(),a.gift()))&&
            ending.equals(CourtState.status(r,0,b.end(),b.gift())),"已领旧王庭的结语被进度遮住");
    }
    public static void main(String[] args){
        // 只从实际信札填充物品显示缓存，不启动游戏注册表。
        var previous=new HashMap<>(Trails.supplies);
        try{
            for(int r:new int[]{39,163,79}){
                var raw=RouteStory.supply(r);
                if(raw.isBlank())continue;
                var fields=raw.split("[*]");
                Trails.supplies.put(r,new Trails.Prize(fields[0],fields.length==1?1:Integer.parseInt(fields[1]),fields[0]));
            }
            crystal();
            oldCredit();
            oldCourt();
        }finally{
            Trails.supplies.clear();
            Trails.supplies.putAll(previous);
        }
        System.out.println("IndependentSupplyCheck OK");
    }
    private IndependentSupplyCheck(){}
}
