package fanshen.mine;

import net.minecraft.nbt.CompoundTag;
import static fanshen.mine.JourneyData.*;

/** 不生成玩家或世界，验证旧档、卸装与迟到的清场结算。 */
public final class QuarryProofCheck {
    private static int checks;
    static void check(boolean yes,String why){
        if(!yes)throw new AssertionError(why);
        checks++;
    }
    static void route(boolean[] done,int r){
        int start=Trails.first(r);
        for(int i=0;i<4;i++)done[start+i]=true;
    }
    public static void main(String[] args){
        check(!QuarryProof.active(null),"缺少玩家不可取证");
        var tag=new CompoundTag();
        var rack=new CompoundTag();
        var stock=new CompoundTag();
        stock.m_128405_("minecraft:husk/THIGH",1);
        rack.m_128365_("stock",stock);
        tag.m_128365_("fanshen.harvest.v1",rack);
        var done=new boolean[GRAPH.size()];
        done[14]=done[16]=true;
        route(done,38);route(done,39);
        tag.m_128379_(CHECKED[14],true);
        tag.m_128379_(CHECKED[16],true);
        tag.m_128405_(Trails.KEY+"feat_foreman",1);
        String prize=Trails.taken(38);tag.m_128379_(prize,true);
        check(!QuarryProof.record(tag,false),"没带件不能取证");
        rack.m_128359_("fitted","minecraft:husk/THIGH@0");
        var late=ChapterRoad.scan(tag,n->done[n]);
        check(late.band(2,0)&&late.band(2,1),"两组应已完成");
        check(!late.proof(2,true)&&!canOpen(17,done,late),"先打后装不能补票");
        done[17]=true;
        tag.m_128379_(CHECKED[17],true);
        check(canOpen(17,done,late)&&!late.ready(2,true),"保留旧章节，不推断旧流派");
        check(!record(tag,17)&&tag.m_128471_(prize),"重复更新不重发或抹掉奖励");
        done[17]=false;
        check(QuarryProof.record(tag,true),"再次带件获胜可取证");
        rack.m_128359_("fitted","");
        check(!QuarryProof.record(tag,true)&&!QuarryProof.record(tag,false),"不能重复写或撤销凭证");
        var earned=ChapterRoad.scan(tag,n->done[n]);
        check(earned.ready(2,true)&&(earned.trophies()&4)!=0,"卸装不能掉章印");
        check(canOpen(17,done,earned)&&tag.m_128471_(prize),"已有主线条件和旧奖励未保留");
        check(!ChapterRoad.scan(tag,i->false).proof(2,true),"单有凭证不能绕过初胜");
        check(!ChapterRoad.scan(tag,i->i==14).ready(2,true),"凭证不替代路线");
        check(!ChapterRoad.scan(new CompoundTag(),n->done[n]).proof(2,true),"别的玩家不沾光");
        System.out.println("QuarryProofCheck OK "+checks);
    }
}
