package fanshen.mine;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.HashSet;
import java.util.Set;
import static fanshen.mine.MusicPlan.*;
import static fanshen.mine.MusicPlan.Action.*;
import static fanshen.mine.MusicPlan.Track.*;

/** 逻辑时钟模拟启动、切换、断流和菜单。不需要声音设备或加载客户端。 */
public final class MusicPlanCheck {
    private static int checks;
    private static void check(boolean ok,String why){
        if(!ok)throw new AssertionError(why);
        checks++;
    }
    private static Action step(MusicPlan p,Track cue){
        return p.tick(cue,true,false,p.current()!=SILENCE);
    }
    private static void begin(MusicPlan p,Track cue){
        for(int i=0;i<cue.lead;i++)
            check(step(p,cue)==KEEP&&p.current()==SILENCE,"入场未稳定就起播 "+cue);
        check(step(p,cue)==START&&p.current()==cue&&p.volume()>0,"开始 "+cue);
        for(int i=1;i<FADE;i++){
            float old=p.volume();
            check(step(p,cue)==KEEP&&p.volume()>old&&p.volume()<=cue.gain,"淡入 "+cue);
        }
        check(p.volume()==cue.gain,"目标音量 "+cue);
    }
    private static void scenes(){
        for(boolean crown:new boolean[]{true,false})for(boolean duel:new boolean[]{true,false}){
            check(Zone.LAND.select(crown,duel)==WILDS,"普通世界不读取残留战斗");
            check(Zone.MINE.select(crown,duel)==HUNT,"河西");
            check(Zone.FOREST.select(crown,duel)==TWILIGHT,"暮色");
            check(Zone.REALM.select(crown,duel)==(crown?PALACE:LANTERN),"到访与开战");
            check(Zone.SUMMIT.select(crown,duel)==(duel?THRONE:SILENCE),"星庭无战不奏");
        }
        check(!audible(0,1)&&!audible(1,0)&&audible(.3f,.7f),"主音量与音乐音量");
        var ids=new HashSet<String>();
        for(Track cue:Track.values())if(cue!=SILENCE){
            check(ids.add(cue.id),"曲名重复");
            check(cue.loop()==Set.of(HUNT,THRONE,PALACE).contains(cue),"探索曲不能循环");
        }
        check(ids.equals(Set.of("wilds","hunt","throne","twilight","lantern","palace")),"六首曲名");
    }
    private static void lifecycle(Track cue){
        MusicPlan p=new MusicPlan();
        for(int i=0;i<500;i++)check(p.tick(cue,false,false,false)==KEEP,"静音启动");
        begin(p,cue);
        for(int i=0;i<180;i++)check(step(p,cue)==KEEP,"同曲重复");
        check(p.tick(cue,true,false,false)==STOP&&p.volume()==0,"自然结束或播放失活");
        int delay=cue.loop()?RETRY:cue.rest;
        check(delay>=600,"过早重试");
        for(int i=1;i<delay;i++){
            check(step(p,cue)==KEEP&&p.current()==SILENCE,"播放间歇 "+cue);
            check(p.tick(cue,true,true,false)==KEEP,"暂停不得偷跑计时");
        }
        check(step(p,cue)==START,"休息后恢复");
        check(p.tick(cue,false,true,true)==STOP&&p.current()==SILENCE,"暂停中关音乐");
        check(p.tick(cue,false,true,false)==KEEP,"静音不得重复停止");
        begin(p,cue);
        p.reset();
        check(p.current()==SILENCE&&p.volume()==0,"退出、死亡或资源重载");
        begin(p,cue);

        p.reset();
        for(int i=0;i<=cue.lead;i++)step(p,cue);
        check(p.tick(cue,true,false,false)==STOP,"资源缺失、播放遭拒");
        for(int i=1;i<RETRY;i++)
            check(step(p,cue)==KEEP&&p.current()==SILENCE,"通道拒绝后每秒重试 "+cue);
        check(step(p,cue)==START,"异常等待期结束");
        check(p.yieldToVanilla()!=cue.loop(),"探索曲复播等待原版，战斗不延误");
        if(!cue.loop()){
            check(p.current()==SILENCE&&p.volume()==0,"让位时不占用通道");
            for(int i=1;i<RETRY;i++)check(step(p,cue)==KEEP,"不逐刻打断原版");
            check(step(p,cue)==START,"再试时原版已结束");
        }
    }
    private static void change(){
        MusicPlan p=new MusicPlan();begin(p,LANTERN);
        for(int i=1;i<=FADE;i++){
            float prior=p.volume();
            check(step(p,PALACE)==(i==FADE?STOP:KEEP)&&p.volume()<prior,"淡离五界");
        }
        check(step(p,PALACE)==START&&p.current()==PALACE,"王战起奏");
        float quiet=p.volume();
        for(int i=0;i<200;i++)
            check(p.tick(PALACE,true,true,true)==KEEP&&p.volume()==quiet,"暂停时淡入冻结");
        for(int i=0;i<FADE;i++)step(p,PALACE);
        for(int i=0;i<FADE;i++)step(p,LANTERN);
        check(p.current()==SILENCE,"战后题签不续战歌");
        for(int i=0;i<150;i++)check(step(p,LANTERN)==KEEP,"原探索曲过早重播");
        p.reset();begin(p,THRONE);
        for(int i=0;i<FADE;i++)step(p,SILENCE);
        for(int i=0;i<1200;i++)check(step(p,SILENCE)==KEEP&&p.current()==SILENCE,"星庭空场");
        p.reset();begin(p,WILDS);
        p.move();
        for(int i=0;i<FADE;i++)step(p,WILDS);
        check(p.current()==SILENCE,"同曲跨界清理");
        p.move();
        begin(p,TWILIGHT);
        p.move();
        check(p.tick(HUNT,true,false,false)==STOP,"切维度时声音系统已释放通道");
        for(int i=1;i<HUNT.lead;i++)check(step(p,HUNT)==KEEP,"切换确认期");
        check(step(p,HUNT)==START&&p.current()==HUNT,"失活不阻塞其他场景");
    }
    private static void commonCode() throws IOException {
        for(String type:new String[]{"Score","MusicPlan","MusicPlan$Track","MusicPlan$Zone"}){
            try(var in=MusicPlanCheck.class.getResourceAsStream(type+".class")){
                String bytes=new String(in.readAllBytes(),StandardCharsets.ISO_8859_1);
                check(!bytes.contains("net/minecraft/client/")&&!bytes.contains("net/minecraftforge/client/")
                    &&!bytes.contains("fanshen/mine/CourtMusic"),"公共代码引入客户端类 "+type);
            }
        }
    }
    public static void main(String[] args) throws IOException{
        scenes();change();
        for(Track cue:Track.values())if(cue!=SILENCE)lifecycle(cue);
        commonCode();
        System.out.println("MusicPlanCheck OK "+checks+" 项，静音、转场、间歇、异常重试、暂停与重连");
    }
}
