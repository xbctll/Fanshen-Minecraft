package fanshen.mine;

import java.util.Arrays;
import static fanshen.mine.TrackEcho.*;
import static fanshen.mine.TrackEcho.Result.*;

/** 只驱动服务端节拍与领奖门禁。满包补领与真正发放物品由实机另验。 */
public final class TrackEchoCheck {
    private static int checks;
    private static void check(boolean ok,String why){
        if(!ok)throw new AssertionError("废轨回声 "+why);
        checks++;
    }
    private static void gates(){
        check(BEAT==14&&GAP==4&&TIMEOUT==240,"节拍或输入窗口变化");
        int[] copper={-14,-12,-10,-8};
        for(int x=-16;x<=-6;x++)for(int y=29;y<=31;y++)for(int z=18;z<=20;z++){
            int want=-1;
            for(int i=0;i<copper.length;i++)if(x==copper[i]&&y==30&&z==19)want=i;
            check(index(x,y,z)==want,"坐标 "+x+","+y+","+z);
        }
        check(index(-13,30,17)==-1,"粗铁暗袋不能当作铜块");
        for(int phase=-1;phase<=8;phase++)for(int run:new int[]{-3,0,1,2,101}){
            check(eligible(phase,run,false)==(phase>=2&&phase<=6&&run>0),"阶段 "+phase+" 趟 "+run);
            check(!eligible(phase,run,true),"已领奖者换趟后不得再领");
        }
    }
    private static int[] patternOf(TrackEcho game,int round){
        int[] notes=game.pattern();
        check(game.round()==round&&notes.length==round+2,"轮数与长度");
        for(int i=0;i<notes.length;i++){
            check(notes[i]>=0&&notes[i]<4,"铜块索引越界");
            if(i>0)check(notes[i]!=notes[i-1],"相邻两拍重复");
        }
        int[] outside=game.pattern();
        outside[0]=-1;
        check(Arrays.equals(notes,game.pattern()),"外部不能修改答案");
        return notes;
    }
    private static void listen(TrackEcho game,long start,int[] notes){
        check(game.justStarted(start)&&!game.justStarted(start+1),"首拍由点击触发，下一刻不能重复播");
        check(game.cue(start-1)==-1&&game.ready()==start+notes.length*BEAT,"演示起止刻");
        for(int i=0;i<notes.length;i++){
            long beat=start+(long)i*BEAT;
            check(game.cue(beat)==notes[i]&&game.cue(beat+BEAT-1)==notes[i],"首尾拍点错位");
        }
        check(game.cue(game.ready())==-1,"输入期不能继续泄露答案");
        // 点击、换轮和错拍重播共用相同的画面快照。首拍当刻恢复，直到输入期都不显示上一轮进度。
        for(int tick=0;tick<notes.length*BEAT;tick++){
            var cue=CopperGallery.snapshot(game,start+tick);
            int i=tick/BEAT;
            check(!cue.full()&&cue.total()==notes.length&&cue.beat()==i+1&&cue.lit()==notes[i]&&cue.progress()==0,
                "第 "+(i+1)+" 拍的声光或次序不同步");
        }
        var answer=CopperGallery.snapshot(game,game.ready());
        check(answer.lit()==-1&&answer.beat()==0&&answer.progress()==0&&!answer.full(),"应答开始未清除演示");
    }
    private static long play(TrackEcho game,int round){
        int[] notes=patternOf(game,round);
        long now=game.ready();
        for(int i=0;i<notes.length;i++,now+=GAP){
            check(game.progress()==i,"提前记入输入");
            var cue=CopperGallery.snapshot(game,now);
            check(cue.lit()==-1&&cue.beat()==0&&cue.progress()==i&&cue.total()==notes.length&&!cue.full(),"应答进度或答案泄露");
            Result expected=i+1<notes.length?RIGHT:round==1?NEXT:WON;
            check(game.press(notes[i],now)==expected,"第 "+round+" 轮第 "+(i+1)+" 拍");
        }
        return now-GAP;
    }
    private static void demonstration(int seed){
        long start=10_000_000_000L;
        var game=new TrackEcho(19,seed,start);
        check(game.run()==19&&game.progress()==0,"触发不能记作首拍");
        int[] first=patternOf(game,1);
        listen(game,start,first);
        for(int i=0;i<first.length;i++){
            long beat=start+i*BEAT;
            check(game.cue(beat)==first[i],"演示顺序");
            check(game.press(first[0],beat)==IGNORED,"演示中抢答");
        }
        long ready=game.ready();
        check(ready>start+2*BEAT&&game.cue(ready)==-1,"最后一拍和输入阶段重叠");
        check(game.press(first[0],ready-1)==IGNORED&&game.progress()==0,"提前一刻抢答");
        for(int bad:new int[]{-1,4,Integer.MAX_VALUE})
            check(game.press(bad,ready)==IGNORED,"非法键不可占用首拍");
        long next=play(game,1);
        int[] second=patternOf(game,2);
        listen(game,next,second);
        check(game.progress()==0&&game.ready()>next,"切段后应重新演示");
        check(game.press(second[0],game.ready()-1)==IGNORED,"第二段提前作答");
        long won=play(game,2);
        for(int delta:new int[]{0,1,GAP,GAP+1,TIMEOUT+1})for(int key=0;key<4;key++)
            check(game.press(key,won+delta)==IGNORED,"通关后重复点击不得再次结算");
    }
    private static void wrong(int round,int at,int offset){
        var game=new TrackEcho(2,727,501);
        if(round==2)play(game,1);
        int[] notes=patternOf(game,round);
        long now=game.ready();
        for(int i=0;i<at;i++,now+=GAP)
            check(game.press(notes[i],now)==RIGHT,"答错前的正确前缀");
        int key=(notes[at]+offset)%4;
        if(at>0&&key==notes[at-1]){
            check(game.press(key,now)==IGNORED&&game.progress()==at,"自动重复上一拍不能重置");
            return;
        }
        check(game.press(key,now)==MISS,"真正的错拍未触发重播");
        check(game.round()==round&&game.progress()==0&&game.ready()>now,"失败后应只重置当前段");
        check(Arrays.equals(game.pattern(),notes),"重听时答案变了");
        listen(game,now,notes);
        check(game.press(notes[0],now)==IGNORED,"错拍后同刻补按");
        play(game,round);
        if(round==1)play(game,2);
    }
    // 原版长按右键每隔四刻会再次使用方块，恰好等于两次有效输入的最小间隔。
    private static void heldUse(){
        for(int round=1;round<=2;round++){
            var game=new TrackEcho(8,31,200);
            if(round==2)play(game,1);
            int[] notes=game.pattern();
            long start=game.ready();
            for(int i=0;i<notes.length-1;i++){
                long now=start+12L*i;
                check(game.press(notes[i],now)==RIGHT,"换键可继续输入");
                for(int delay:new int[]{4,8,12}){
                    check(game.press(notes[i],now+delay)==IGNORED,"长按右键 "+delay+" 刻误判");
                    check(game.progress()==i+1&&game.round()==round&&game.ready()==start,"长按后进度或时序改变");
                }
            }
            check(game.press(notes[notes.length-1],start+12L*(notes.length-1))==(round==1?NEXT:WON),
                "自动连发不应吞掉同刻换键");
        }
        var idle=new TrackEcho(8,31,200);
        long t=idle.ready();int key=idle.pattern()[0];
        check(idle.press(key,t)==RIGHT,"长按起点");
        for(int delay=4;delay<=TIMEOUT;delay+=4)
            check(idle.press(key,t+delay)==IGNORED,"持续连发不应推进");
        check(idle.stale(8,t+TIMEOUT+1),"长按不可无限延长输入期");

        // 未答对任何一拍时不存在上一个正确键，连错两次都要从头重播。
        var miss=new TrackEcho(8,31,200);
        int bad=(miss.pattern()[0]+1)%4;
        for(int i=0;i<2;i++){
            long now=miss.ready();
            check(miss.press(bad,now)==MISS&&miss.progress()==0,"错键不能当成可忽略的上一拍");
            check(miss.cue(now)==miss.pattern()[0]&&miss.justStarted(now),"错拍当刻应恢复第一拍提示");
        }
    }
    // 旧逻辑在第二轮 ready 时会把上一轮的末拍重发判成 RIGHT 或 MISS。
    private static void heldAcrossRounds(){
        boolean same=false,different=false;
        for(int seed=0;seed<256&&!(same&&different);seed++){
            var game=new TrackEcho(5,seed,300);
            int held=game.pattern()[2];
            long start=play(game,1),ready=game.ready();
            int[] notes=game.pattern();
            boolean match=held==notes[0];
            if(match?same:different)continue;
            if(match)same=true;else different=true;
            for(long now=start+4;now<=ready+12;now+=4){
                check(game.press(held,now)==IGNORED,"末拍连发误判第二轮首拍，首尾同键="+match);
                check(game.ready()==ready&&game.progress()==0&&game.round()==2,"连发改变第二轮进度或重播");
            }
            long t=match?ready+20:ready+12;
            check(game.press(notes[0],t)==RIGHT,match?"松开一拍后重按同键无效":"连发后同刻换键无效");
            for(int i=1;i<notes.length;i++)
                check(game.press(notes[i],t+4L*i)==(i==3?WON:RIGHT),"恢复后未正常通关");

            // 松开过的同一键可在首拍准点重新敲。单次提前点击也不等于持续按住。
            var fresh=new TrackEcho(5,seed,300);
            play(fresh,1);
            if(match)check(fresh.press(held,ready-4)==IGNORED,"演示末尾抢答");
            check(fresh.press(held,ready)==(match?RIGHT:MISS),"没有连续重发时，首拍应当正常判定");

            var timeout=new TrackEcho(5,seed,300);
            play(timeout,1);
            for(long now=start+4;now<=ready+TIMEOUT;now+=4)
                check(timeout.press(held,now)==IGNORED,"跨轮长按不能推进");
            check(!timeout.stale(5,ready+TIMEOUT)&&timeout.stale(5,ready+TIMEOUT+1),"跨轮长按不能延长时限");
        }
        check(same&&different,"须覆盖两段首尾相同和不同的情况");
    }
    private static void heldAcrossReplay(){
        var game=new TrackEcho(6,37,0);
        long start=game.ready();
        int first=game.pattern()[0],miss=(first+1)%4;
        check(game.press(miss,start)==MISS,"首拍选错应重听");
        long ready=game.ready();
        // 三拍演示共 42 刻，原版重发会落在第 44 刻，不能只拦截 ready 当刻。
        for(long now=start+4;now<=ready+2;now+=4)
            check(game.press(miss,now)==IGNORED,"错拍按住导致反复重播");
        check(game.ready()==ready&&game.press(first,ready+2)==RIGHT,"错拍后改敲正确键");
    }
    private static void timing(){
        var game=new TrackEcho(7,21,100);
        int[] notes=game.pattern();
        long t=game.ready();
        check(!game.stale(7,t+TIMEOUT)&&game.stale(7,t+TIMEOUT+1),"首拍超时从演示结束开始算");
        check(game.press(notes[0],t)==RIGHT,"准点首拍");
        check(game.stale(7,t-1)&&game.press(notes[1],t-1)==IGNORED,"回退时钟不能继续作答");
        for(int i=0;i<GAP;i++){
            check(game.press(notes[0],t+i)==IGNORED,"连点误判成错拍");
            check(game.press(notes[1],t+i)==IGNORED,"连点跳步");
            check(game.progress()==1,"连点改变进度");
        }
        check(game.press(notes[1],t+GAP)==RIGHT,"忽略的按键不能推迟下一拍");
        long last=t+GAP;
        check(!game.stale(7,last+TIMEOUT),"最后可用一刻被吞");
        check(game.press(notes[2],last+TIMEOUT)==NEXT,"超时边界应仍可输入");
        var expired=new TrackEcho(7,21,100);
        check(expired.press(notes[0],t)==RIGHT,"重现首拍");
        check(expired.press(4,t+TIMEOUT)==IGNORED,"非法按键不能续时");
        check(expired.stale(7,t+TIMEOUT+1),"空闲超时");
        check(expired.press(notes[1],t+TIMEOUT+1)==IGNORED,"逾期输入推进");
    }
    private static void lifecycle(){
        check("hexi.echo.opened".equals(CopperGallery.CLAIMED)&&!CopperGallery.CLAIMED.equals(CopperGallery.PENDING),
            "旧版已领奖标记不能重命名或兼作待领标记");
        var a=new TrackEcho(4,19,1000);
        var b=new TrackEcho(4,19,1000);
        check(a.stale(4,999),"时间倒退");
        check(a.stale(5,1000),"换趟应丢弃旧状态");
        play(a,1);
        check(b.round()==1&&b.progress()==0,"其他玩家进度串入");
        long t=a.ready();
        check(a.press(a.pattern()[0],t)==RIGHT,"第二轮前缀");
        // 服务端离场或断开会移除临时对象。用新对象模拟同一趟重进。
        var rejoin=new TrackEcho(4,19,t+1);
        check(rejoin.round()==1&&rejoin.progress()==0,"重进不能沿用第二轮进度");
        play(rejoin,1);
        play(rejoin,2);
        check(!eligible(2,4,true)&&!eligible(6,5,true),"换趟或重连不得重发");
        check(eligible(2,4,false),"另一名玩家仍可挑战");
        play(b,1);
        play(b,2);
    }
    public static void main(String[] args){
        gates();
        for(int seed=0;seed<256;seed++)demonstration(seed);
        for(int round=1;round<=2;round++)for(int at=0;at<round+2;at++)
            for(int offset=1;offset<4;offset++)wrong(round,at,offset);
        timing();
        heldUse();
        heldAcrossRounds();
        heldAcrossReplay();
        lifecycle();
        System.out.println("TrackEchoCheck OK "+checks+" 项，覆盖两轮错键、段内连发和跨段长按");
    }
}
