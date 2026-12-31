package fanshen.mine;

import java.util.*;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import static fanshen.mine.VaultPlans.*;
import static fanshen.mine.RealmVault.*;

/** 读取实际建造图纸与心灯结算规则。背包能否收下由测试替身答复，不模拟游戏库存。 */
public final class RealmVaultCheck {
    static int checks;
    static void check(boolean ok,String label){
        if(!ok)throw new AssertionError(label);
        checks++;
    }
    static final int[][] MOVE={{1,0},{-1,0},{0,1},{0,-1}};
    static boolean feet(Map<Cell,String> plan,Cell at){
        int x=at.x(),y=at.y(),z=at.z();
        return plan.containsKey(new Cell(x,y-1,z))&&!plan.containsKey(at)&&!plan.containsKey(new Cell(x,y+1,z));
    }
    static Set<Cell> reach(Map<Cell,String> plan){
        var seen=new HashSet<Cell>();var q=new ArrayDeque<Cell>();
        check(feet(plan,LAND),"入口堵塞");seen.add(LAND);q.add(LAND);
        while(!q.isEmpty()){
            var from=q.remove();
            for(int[] step:MOVE)for(int up=-1;up<=1;up++){
                if(up>0&&plan.containsKey(new Cell(from.x(),from.y()+2,from.z())))continue;
                var dest=new Cell(from.x()+step[0],from.y()+up,from.z()+step[1]);
                if(up<0&&plan.containsKey(new Cell(dest.x(),dest.y()+2,dest.z())))continue;
                if(dest.y()>=1&&feet(plan,dest)&&seen.add(dest))q.add(dest);
            }
        }
        return seen;
    }
    static void usable(Map<Cell,String> plan,Set<Cell> seen,Cell marker,String item){
        check(item.equals(plan.get(marker)),item+" 被建筑覆盖 "+marker);
        for(int[] step:MOVE)if(seen.contains(new Cell(marker.x()+step[0],marker.y()-1,marker.z()+step[1])))return;
        throw new AssertionError("玩家无法靠近 "+marker);
    }
    static void room(int d){
        var plan=draw(d);
        check(plan.equals(draw(d)),NAME[d]+" 首次建造须稳定");
        check(plan.size()<12000,NAME[d]+" 方块预算");
        check(plan.values().stream().noneMatch(Set.of("lava","water","fire","air","spawner","chest")::contains),"危险方块");
        for(var c:plan.keySet()){
            check(Math.abs(((x(d)+c.x())>>4)-(x(d)>>4))<=2&&Math.abs(((z(d)+c.z())>>4)-(z(d)>>4))<=2,"跨越预载区 "+c);
            check(Math.abs(c.x())<=27&&Math.abs(c.z())<=27&&c.y()<26,"超过选址范围 "+c);
        }
        int guarded=0;
        for(int a=-13;a<=13;a++)for(int b=0;b<=13;b++)for(int c=-19;c<=19;c++){
            var p=new Cell(a,b,c);String tag=critical(d,p);
            if(tag==null)continue;
            check(tag.equals(plan.get(p)),NAME[d]+" 机关材质错误 "+p);
            guarded++;
        }
        int[] expected={14,7,11,7,8};
        check(guarded==expected[d]&&critical(d,new Cell(0,0,-24))==null,"只保留机关和线索 "+d);
        check(nearMechanism(d,new BlockPos(x(d)+25,65,z(d)+10)),"漏掉秘库侧面的活塞 "+d);
        if(d==1){
            for(int h=3;h<=24;h++)check(!plan.containsKey(new Cell(0,h,5)),"中井天窗被遮住");
            check(plan.containsKey(new Cell(-12,11,-1))&&plan.containsKey(new Cell(12,13,-1)),"侧井缺顶");
        }
        if(d==3){
            var shell=casing(plan);
            check(shell.size()<15000&&shell.entrySet().containsAll(plan.entrySet()),"炉胆覆盖原图纸");
            for(int a=-26;a<=26;a++)for(int c=-27;c<=27;c++)
                check(shell.containsKey(new Cell(a,0,c))&&shell.containsKey(new Cell(a,20,c)),"炉胆缺口");
            var interior=reach(shell);
            usable(shell,interior,TABLET,STELA[d]);usable(shell,interior,HEART,LIGHT[d]);
            for(var dial:DIALS)usable(shell,interior,dial,MARK[d]);
            for(var nest:NESTS)check(interior.contains(nest),"炉胆内兽径堵塞");
        }
        for(int i=0;i<6;i++)
            check(Math.hypot(x(d)-Realms.x(d,i),z(d)-Realms.z(d,i))>130,"旧遗迹间距");
        var seen=reach(plan);
        for(int a=-2;a<=2;a++)for(int c=-2;c<=2;c++)
            check(seen.contains(new Cell(a,1,LAND.z()+c)),"入口净空");
        for(int z=-23;z<-17;z++)for(int y=1;y<=2;y++)
            check(!plan.containsKey(new Cell(0,y,z)),"门碑视线");
        usable(plan,seen,TABLET,STELA[d]);usable(plan,seen,HEART,LIGHT[d]);
        for(var nest:NESTS)for(int a=-2;a<=2;a++)for(int c=-2;c<=2;c++){
            var cell=new Cell(nest.x()+a,1,nest.z()+c);
            check(seen.contains(cell)&&!plan.containsKey(new Cell(cell.x(),3,cell.z())),"兽径 "+d+" "+cell);
        }
        for(int i=0;i<3;i++){
            if(d==2){
                var plate=STEPS[i];
                check(MARK[d].equals(plan.get(plate))&&seen.contains(new Cell(plate.x(),1,plate.z())),"雪桥 "+i);
            }else if(i!=1||d==1||d==3)usable(plan,seen,DIALS[i],MARK[d]);
        }
        System.out.println(NAME[d]+" "+plan.size()+" 块，可达 "+seen.size()+" 格");
    }
    static void puzzle(int d,int... sequence){
        int state=0;
        for(int action:sequence){
            check(state!=GOAL[d],"提前完成");
            state=turn(d,state,action);
        }
        check(state==GOAL[d],"无法解开 "+NAME[d]);
        for(int k=0;k<3;k++)check(turn(d,state,k)==state,"解开后不能误触重置");
        // 穷举所有能走到的中间状态。每个状态都必须存在恢复路线。
        Set<Integer> all=new HashSet<>(Set.of(0));
        for(int round=0;round<18;round++)for(int s:List.copyOf(all))for(int k=0;k<3;k++)all.add(turn(d,s,k));
        Set<Integer> solved=new HashSet<>(Set.of(state));
        for(int round=0;round<18;round++)for(int s:all)for(int k=0;k<3;k++)if(solved.contains(turn(d,s,k)))solved.add(s);
        check(solved.equals(all),"错序软锁 "+NAME[d]);
    }
    private static void heldInput(){
        // 每行对应已完成的步数，三列依次对应风轮、锻锤、水轮，雪桥的三块踏板顺序相同。
        int[][] expected={{1,0,0},{1,2,0},{1,2,3},{3,3,3}};
        for(int d:new int[]{2,3})for(int state=0;state<=3;state++){
            for(int dial=0;dial<3;dial++)
                check(turn(d,state,dial)==expected[state][dial],NAME[d]+" 步骤 "+state+" 输入 "+dial);
        }
        int state=0;
        for(int dial=0;dial<2;dial++)for(int repeat=0;repeat<12;repeat++){
            state=turn(3,state,dial);
            check(state==dial+1,"按住"+(dial==0?"风轮":"锻锤")+"时进度异常，输入次数 "+(repeat+1));
        }
        check(turn(3,state,2)==3,"长按过锻锤后应能打开水轮");
        check(turn(3,state,-1)==2&&turn(3,state,3)==2,"无效输入不能重置已保存的第二步");
        check(turn(3,turn(3,state,0),2)==0,"回风轮后跳过锻锤仍须熄火");
        check(turn(1,1,1)==1&&turn(1,1,0)==0,"风井重复取光与走错井口要分开");
        // 两座调档机关必须能在同一侧连续转动，不能套用顺序机关的防连发规则。
        check(turn(0,1,0)==2&&turn(0,3,2)==6,"船坞连续调水位");
        check(turn(4,1,0)==2&&turn(4,2,0)==3&&turn(4,4,2)==8,"天仪连续转星轨");
    }
    private static void terrain(){
        for(int r:new int[]{17,18,19,23}){
            int[] visits={0};
            int floor=Haven.surface(r,64,320,(a,c)->{
                visits[0]++;
                return (r-Math.abs(a))+(r-Math.abs(c))<4?287:64;
            });
            check(floor==65&&visits[0]==(2*r+1)*(2*r+1)-40,"削角的高柱不占地基 "+r);
            check(Haven.surface(r,64,320,(a,c)->a==r&&c==r-4?286:64)==287,"地基边缘恰好到顶");
            check(Haven.surface(r,64,320,(a,c)->a==-r&&c==4-r?287:64)==-1,"边缘实物超高必须停建");
            var seen=new HashSet<Cell>();
            int cave=Haven.cavern(r,256,(a,y,c)->{
                if(!seen.add(new Cell(a,y,c)))throw new AssertionError("洞厅重复探测同一格");
                if(a==0&&c==-12&&y==94)return false; // 首次落脚点被占用
                if(a==r&&c==r-4&&y==89)return false;
                return (r-Math.abs(a))+(r-Math.abs(c))>=4;
            });
            check(cave==83&&seen.contains(new Cell(0,cave+1,-12))&&seen.contains(new Cell(0,cave+2,-12)),"入口脚下和头顶净空");
            check(Haven.cavern(r,100,(a,y,c)->true)==67&&Haven.cavern(r,72,(a,y,c)->true)==-1,"洞厅同样服从高度上限");
        }
    }
    private static void outposts(){
        String stone="minecraft:lodestone";
        int[] xs={8,456,-392,-520,328,88},zs={8,-264,-440,216,536,-904};
        String[] foes={"射手","射手","蜘蛛","烈焰人","射手"};
        for(int d=0;d<5;d++){
            String brief=Realms.Battle.objective(d,1);
            check(brief.contains(foes[d])&&brief.contains("十字火道")&&!brief.contains("钟楼"),"第二据点 "+d);
            if(d==2)check("spider".equals(Realms.GUARD[d][1])&&brief.contains("两只蜘蛛")&&!brief.contains("射手"),"断索驿站");
            check(!Realms.Battle.objective(d,0).contains("身后"),"第二波方位不取决于玩家朝向");
            check(Realms.Battle.objective(d,5).equals(Realms.MECHANIC[d]),"王庭独立预警");
            for(int s=0;s<6;s++){
                int y=55+d*9+s;
                var center=new BlockPos(xs[s]+(s==0?0:d*64),y+1,zs[s]+(s==0?0:d*32));
                var tag=new CompoundTag();
                tag.m_128405_("y"+s,y);
                check(!Haven.load(tag).altar(d,s,center,stone),"尚未生成的地点");
                tag.m_128405_("built",1<<s);
                var hall=Haven.load(tag);
                check(Realms.site(d,center,0)==s&&hall.altar(d,s,center,stone),"开战位置 "+d+"/"+s);
                var q=new Realms.Cue(d,s,1,-1,0,0,"据点",0,y+1,false,false);
                check(Realms.clientAltar(q,d,center,stone)&&!Realms.clientAltar(null,d,center,stone),"客户端只认有记录的开战点");
                check(!Realms.clientAltar(q,(d+1)%5,center,stone)&&!Realms.clientAltar(q,d,center.m_7494_(),stone),"跨界或错层不得拦截");
                check(!Realms.clientAltar(q,d,center.m_7918_(1,0,0),stone)&&!Realms.clientAltar(q,d,center,"minecraft:chest"),"普通磁石和箱子照常交互");
                check(nearMechanism(d,center.m_7918_(12,0,0)),"漏掉据点侧面的活塞");
                check(!hall.altar(d,s,center.m_7494_(),stone)&&!hall.altar(d,s,center.m_7495_(),stone),"同柱错层");
                for(var step:MOVE)check(!hall.altar(d,s,center.m_7918_(step[0],0,step[1]),stone),"相邻磁石");
                check(!hall.altar(Realms.index("minecraft:overworld"),s,center,stone)&&!nearMechanism(-1,center),"五界之外");
                for(String block:List.of("minecraft:air","minecraft:chest","minecraft:stone","other:lodestone"))
                    check(!hall.altar(d,s,center,block),"原址上的其他方块 "+block);
                check(Haven.load(hall.m_7176_(new CompoundTag())).altar(d,s,center,stone),"重读保留原高");
                tag.m_128473_("y"+s);
                var partial=Haven.load(tag);
                check(!partial.built(s)&&!partial.altar(d,s,new BlockPos(center.m_123341_(),1,center.m_123343_()),stone)
                    &&!partial.m_7176_(new CompoundTag()).m_128441_("y"+s),"缺失高度不能猜成零");
            }
        }
    }
    private static boolean unexpected(String item,int count){
        throw new AssertionError("尚未具备领取条件却尝试入包 "+item+" ×"+count);
    }
    private static void payouts(int d,String gift,int... steps){
        String prefix="fanshen.trails.d"+d,slot=prefix+".vault.step",last=prefix+".vault.paid",done=prefix+"vault";
        var t=new CompoundTag();
        t.m_128405_("unrelated",17);
        check(nextStep(t,d,steps[0],100)==0&&claim(t,d,100,RealmVaultCheck::unexpected)==Claim.UNLIT,"未读碑");
        t.m_128405_(prefix+"clue",1);
        for(int dial:steps)t.m_128405_(slot,nextStep(t,d,dial,100));
        check(t.m_128451_(slot)==GOAL[d]&&status(t,d,100).contains("空手右击"),"首次点亮 "+d);
        var solved=t.m_6426_();
        var full=claim(t,d,100,(item,count)->{
            check(solved.equals(t),"入包前已经扣掉进度");
            check(gift.equals(item)&&count==3,"首礼物品或数量不符 "+d);
            return false;
        });
        check(full==Claim.FULL&&full.xp==0&&t.equals(solved),"首礼满包误记 "+d);
        var saved=t.m_6426_();
        var first=claim(saved,d,120,(item,count)->gift.equals(item)&&count==3);
        check(first==Claim.FIRST&&first.xp==30,"重登补领首礼 "+d);
        var paid=solved.m_6426_();
        paid.m_128405_(done,1);paid.m_128356_(last,120);paid.m_128405_(slot,0);
        check(saved.equals(paid),"只在实际入包后按成功时刻计时 "+d);
        check(status(saved,d,120).contains("20分钟")&&status(saved,d,140).contains("19分59秒"),"显示剩余分秒");
        check(status(saved,d,24119).contains("1秒")&&status(saved,d,24120).contains("再解"),"到期边界 "+d);
        for(long now:new long[]{0,120,121,24000,24119}){
            check(claim(saved,d,now,RealmVaultCheck::unexpected)==Claim.COOLING,"连点或时钟回退 "+d);
            for(int dial:steps)check(nextStep(saved,d,dial,now)==0,"冷却中不启动机关 "+d);
            check(saved.equals(paid),"冷却期间修改了记录 "+d);
        }
        check(claim(saved,d,24120,RealmVaultCheck::unexpected)==Claim.UNLIT,"到期后仍需重解");
        for(int dial:steps)saved.m_128405_(slot,nextStep(saved,d,dial,24120));
        check(saved.m_128451_(slot)==GOAL[d],"到期后机关不能重解 "+d);
        // 旧版允许在冷却内提前解题。重登后保留已点亮和部分完成两种状态。
        var old=paid.m_6426_();old.m_128405_(slot,1);
        check(status(old,d,200).contains("保留"),"旧机关未提示保留进度");
        for(int dial=0;dial<3;dial++)check(nextStep(old,d,dial,200)==1,"旧机关冷却中被重置");
        old.m_128405_(slot,GOAL[d]);
        check(status(old,d,24119).contains("1秒后可领")&&claim(old,d,24119,RealmVaultCheck::unexpected)==Claim.COOLING,
            "旧灯提前领取");
        check(old.equals(saved)&&status(old,d,24120).contains("空手右击"),"旧灯到期后应能直接领");
        var retry=old.m_6426_();
        var denied=claim(retry,d,24120,(item,count)->{
            check(item.equals(gift)&&count==1,"再访奖励 "+d);
            return false;
        });
        check(denied==Claim.FULL&&retry.equals(saved)&&denied.xp==0,"再访满包不能重计时 "+d);
        var reload=retry.m_6426_();
        var again=claim(reload,d,24132,(item,count)->gift.equals(item)&&count==1);
        check(again==Claim.REPEAT&&again.xp==0&&reload.m_128454_(last)==24132&&reload.m_128451_(slot)==0,"再访补领 "+d);
        check(claim(reload.m_6426_(),d,24132,RealmVaultCheck::unexpected)==Claim.COOLING,"再访重登重复支付");
    }
    public static void main(String[] args){
        payouts(0,"minecraft:prismarine_shard",0,2);
        payouts(1,"minecraft:gold_ingot",1,2);
        payouts(2,"minecraft:packed_ice",0,1,2);
        payouts(3,"minecraft:blaze_powder",0,1,2);
        payouts(4,"minecraft:chorus_fruit",0,0,0,2);
        check(remaining(true,120,0)==24120&&remaining(true,120,24120)==0,"时钟回退和到期");
        check(remaining(true,Long.MAX_VALUE-1,Long.MAX_VALUE)==23999,"截止时间相加溢出");
        terrain();
        outposts();
        heldInput();
        for(int d=0;d<5;d++)room(d);
        puzzle(0,0,2);puzzle(0,2,0);puzzle(1,1,2);puzzle(2,0,1,2);puzzle(3,0,1,2);puzzle(4,0,0,0,2);
        check(turn(1,0,2)==0&&turn(2,0,2)==0&&turn(3,0,2)==0,"不能跳到末步");
        check(turn(2,1,0)==1&&turn(2,2,1)==2,"停在板上不重复计步");
        check(!due(true,25000,48999)&&due(true,25000,49000)&&!due(true,25000,0)&&due(false,0,0),"重领奖励");
        System.out.println("RealmVaultCheck OK "+checks);
    }
    private RealmVaultCheck(){}
}
