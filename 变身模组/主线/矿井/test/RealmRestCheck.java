package fanshen.mine;

import java.util.UUID;

/** 以独立的游戏刻序列核对各地胜后等待，不需要启动游戏。 */
public final class RealmRestCheck {
    private static final UUID A=new UUID(0,1),B=new UUID(0,2);

    private static void check(boolean ok,String message){
        if(!ok)throw new AssertionError(message);
    }

    private static void boundaries(){
        var rest=new RealmRest();
        for(int d=0;d<5;d++)for(int s=0;s<6;s++){
            long start=d*6+s;
            check(rest.remaining(A,d,s,start)==0,"阵地编号冲突 "+d+"/"+s);
            rest.won(A,d,s,start);
        }
        check(rest.size()==1,"同一名玩家的三十处阵地只需一份记录");
        for(int d=0;d<5;d++)for(int s=0;s<6;s++){
            long start=d*6+s,duration=s==5?360:120;
            check(rest.remaining(A,d,s,start)==duration,"胜利当刻立即生效");
            check(rest.remaining(A,d,s,start)==duration,"同刻重复查询不能延长或缩短等待");
            check(rest.remaining(A,d,s,start+duration-1)==1,"最后一刻仍需等待");
            check(rest.remaining(A,d,s,start+duration)==0,"到期当刻可以再战");
            check(rest.remaining(A,d,s,start+duration+1)==0,"到期后不再拦截");
        }
    }

    private static void travel(){
        var rest=new RealmRest();
        rest.won(A,0,5,100);
        check(rest.remaining(A,0,1,101)==0,"同界换场可开战");
        check(rest.remaining(A,1,5,101)==0,"跨界同号王庭不能串场");
        check(rest.remaining(B,0,5,101)==0,"另一名玩家不受影响");
        rest.won(A,0,1,150);
        rest.won(A,1,5,160);
        rest.won(B,0,5,170);
        check(rest.remaining(A,0,5,270)==190,"换场取胜后折返仍按原王庭计时");
        check(rest.remaining(A,0,1,270)==0,"普通据点独立到期");
        check(rest.remaining(A,1,5,270)==250,"第二座王庭单独计时");
        rest.won(A,0,1,270);
        check(rest.remaining(A,0,1,271)==119,"同地再胜开启新一轮等待");
        check(rest.remaining(A,0,5,271)==189,"再次折返不刷新旧王庭");
        rest.remove(A);
        check(rest.size()==1&&rest.remaining(A,0,5,272)==0&&rest.remaining(A,1,5,272)==0,
            "退出时清理该玩家的所有阵地");
        check(rest.remaining(B,0,5,272)==258,"一人退出不清其他玩家");
        rest.clear();
        check(rest.size()==0&&rest.remaining(B,0,5,273)==0,"停服清空记录");
    }

    private static void clock(){
        var rest=new RealmRest();
        rest.won(A,0,1,100);
        rest.won(A,0,2,100);
        check(rest.remaining(A,0,1,99)==0&&rest.remaining(A,0,1,101)==0,"回退至胜利前不复活旧记录");
        check(rest.remaining(A,0,2,110)==110,"另一场不受影响");
        check(rest.remaining(A,0,2,105)==0&&rest.remaining(A,0,2,111)==0,"回退到上次查询前不延长等待");
        rest.won(A,1,5,Long.MAX_VALUE-1);
        check(rest.remaining(A,1,5,Long.MAX_VALUE)==359,"大刻数下不能溢出");
        check(rest.remaining(A,1,5,Long.MIN_VALUE)==0,"时钟绕回后不能永久锁定");
        rest.won(A,1,0,0);
        check(rest.remaining(A,1,0,Long.MAX_VALUE)==0,"跨越极长时间也应到期");
    }

    private static void admission(){
        // 调用磁石入口共用的判定。只清除此测试创建的角色，不影响其他记录。
        UUID id=UUID.randomUUID();
        try{
            Realms.lockout.won(id,1,5,100);
            String missing=Realms.challengeBlock(id,0,5,2,101);
            check(missing.contains("还差 1 座")&&!missing.contains("再等"),"赤砂胜后苔潮应说明缺少的据点");
            check(Realms.challengeBlock(id,0,5,3,101).isEmpty(),"苔潮收复三处即可跨界开战");
            Realms.lockout.won(id,0,5,110);
            check(Realms.challengeBlock(id,0,5,2,111).equals(missing),"同场冷却期间仍先说明王庭门槛");
            check(Realms.challengeBlock(id,0,5,3,111).contains("再等 18 秒"),"门槛满足后才显示本场冷却");
            check(Realms.challengeBlock(id,0,2,0,112).isEmpty(),"王庭冷却不阻挡普通据点");
            Realms.lockout.won(id,0,2,120);
            check(Realms.challengeBlock(id,0,2,0,120).contains("再等 6 秒"),"普通据点只等六秒");
            check(Realms.challengeBlock(id,0,2,0,239).contains("再等 1 秒"),"普通据点第119刻仍需等待");
            check(Realms.challengeBlock(id,0,2,0,240).isEmpty(),"普通据点第120刻解锁");
            check(Realms.challengeBlock(id,1,5,3,459).contains("再等 1 秒"),"折返赤砂第359刻仍需等待");
            check(Realms.challengeBlock(id,1,5,3,460).isEmpty(),"赤砂第360刻解锁");
            check(Realms.challengeBlock(id,0,5,3,469).contains("再等 1 秒"),"苔潮第359刻独立计时");
            check(Realms.challengeBlock(id,0,5,3,470).isEmpty(),"苔潮第360刻解锁");
        }finally{
            Realms.lockout.remove(id);
        }
    }

    public static void main(String[] args){
        var rest=new RealmRest();
        for(int i=0;i<10000;i++)
            check(rest.remaining(new UUID(1,i),i%5,i%6,i)==0,"未胜利不得产生等待");
        check(rest.size()==0,"频繁查询不能创建玩家记录");
        rest.won(A,0,6,1);
        rest.won(A,1,-1,1);
        rest.won(B,5,0,1);
        rest.won(B,-1,5,1);
        check(rest.size()==0,"无效地点不应落入相邻阵地");
        boundaries();
        travel();
        clock();
        admission();
        System.out.println("RealmRestCheck OK");
    }

    private RealmRestCheck(){}
}
