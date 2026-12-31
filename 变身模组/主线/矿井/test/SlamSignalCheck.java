package fanshen.mine;

import static fanshen.mine.SlamSignal.*;

/** 核对血条预警及采场文字，不创建玩家或世界。 */
public final class SlamSignalCheck {
    private static void check(boolean ok,String reason){
        if(!ok)throw new AssertionError(reason);
    }
    private static void title(SlamSignal signal,String attack,String position){
        String text=signal.title();
        check(text.contains("铸钟矿监")&&text.contains(attack)&&text.contains(position),
            signal+" 标题缺少矿监、招式或位置 "+text);
        check(!text.contains(attack.equals("重锤")?"落锤":"重锤")
            &&!text.contains(position.equals("圈内")?"圈外":"圈内"),signal+" 标题互相矛盾 "+text);
    }
    private static void crossing(boolean half){
        double x=-2.25,z=51.5;
        int r=half?4:3;
        var hit=QuarryRound.warn(x,z,half);
        var in=half?HEAVY_IN:LIGHT_IN;
        var out=half?HEAVY_OUT:LIGHT_OUT;
        var atCenter=detect(hit,x,z);
        check(atCenter==in,"圆心应在圈内 "+in);
        check(detect(hit,x+.5,z-.25)==atCenter,"圈内移动不应切换状态");
        for(int sign:new int[]{-1,1}){
            check(detect(hit,x+sign*(r-.01),z)==in,"靠近边线内侧仍危险");
            check(detect(hit,x+sign*r,z)==out&&detect(hit,x,z+sign*r)==out,"压线应在圈外");
            check(detect(hit,x,z+sign*(r+.01))==out,"圈外移动不应切换状态");
            check(detect(hit,x+sign*r*.75,z-r*.75)==out,"斜向走出圆形范围");
            check(detect(hit,x+sign*r*.6,z-r*.6)==in,"斜向折返应重新提示圈内");
        }
    }
    private static void restart(){
        var first=QuarryRound.warn(.5,54.5,false);
        var heavy=QuarryRound.warn(.5,54.5,true);
        check(detect(heavy,4,54.5)==HEAVY_IN,"半血后新招覆盖三格半");
        check(detect(first,4,54.5)==LIGHT_OUT,"跨半血不能扩大已预警的落锤");
        check(detect(null,4,54.5)==IDLE,"撤退后不能沿用原预警");
        var next=QuarryRound.warn(-5.5,48.5,false);
        check(detect(next,.5,54.5)==LIGHT_OUT,"新一轮不能沿用旧圆心");
        check(detect(next,-5.5,48.5)==LIGHT_IN,"下一轮应重置招式与圆心");
        check(detect(null,-5.5,48.5)==IDLE,"落锤结束后恢复常态");
    }
    private static void timeline(){
        QuarryRound.Slam hit=null;
        for(int age=49;age<=183;age++){
            if(QuarryRound.warning(age))hit=QuarryRound.warn(0,0,age>=60);
            if(QuarryRound.impact(age))hit=null;
            double x=age%100<60?0:3.5;
            SlamSignal expected=IDLE;
            if(age>=50&&age<82)expected=age<60?LIGHT_IN:LIGHT_OUT;
            if(age>=150&&age<182)expected=HEAVY_IN;
            check(detect(hit,x,0)==expected,"跨半血或落锤后提示异常 "+age);
        }
    }
    private static void notices(){
        for(int phase=0;phase<=7;phase++){
            check(Quarry.Notices.reward(phase,true)==null,"铜匣回声被领奖提醒打断 "+phase);
            String notice=Quarry.Notices.reward(phase,false);
            if(phase==2||phase==4)check(notice!=null&&notice.contains("三选一"),"采场强化提醒未恢复");
            else if(phase==6)check(notice!=null&&notice.contains("护符"),"护符提醒未恢复");
            else check(notice==null,"非领奖阶段出现提醒 "+phase);
        }
        check(Quarry.Notices.smith(0).contains("锻造台"),"没选工具时应指出锻造台");
        for(int stage=1;stage<=8;stage++){
            String smith=Quarry.Notices.smith(stage);
            check(!smith.contains("选工具"),"已选工具后重复催选 "+stage);
            if(stage<5)continue;
            String cage=Quarry.Notices.cage(stage);
            check(!cage.contains("空手")&&!smith.contains("空手"),"持物主手也能应答");
            check(!smith.contains("绞盘"),"脱困后不能再催稳住绞盘");
            if(stage<=6)check(cage.contains("右击老六"),"待应答时需要交互提示");
            else check(!cage.contains("右击")&&!smith.contains("右击"),"已应答后不能再催交互");
        }
    }
    public static void main(String[] args){
        check(detect(null,0,0)==IDLE&&"铸钟矿监 · 沉锤".equals(IDLE.title()),"无预警时显示默认名称");
        title(LIGHT_IN,"落锤","圈内");
        title(LIGHT_OUT,"落锤","圈外");
        title(HEAVY_IN,"重锤","圈内");
        title(HEAVY_OUT,"重锤","圈外");
        crossing(false);
        crossing(true);
        restart();
        timeline();
        notices();
        System.out.println("SlamSignalCheck OK");
    }
    private SlamSignalCheck(){}
}
