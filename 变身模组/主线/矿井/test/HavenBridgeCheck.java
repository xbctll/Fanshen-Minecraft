package fanshen.mine;

import java.util.*;
import net.minecraft.core.BlockPos;
import static fanshen.mine.HavenBridge.*;
import static fanshen.mine.HavenBridge.Surface.*;

/** 直接检查包含 RealmDetails 装饰的最终图纸，不生成世界。坐标相对磁石下方的地基。 */
public final class HavenBridgeCheck {
    private static int checks;
    private static void check(boolean ok,String why){
        if(!ok)throw new AssertionError(why);
        checks++;
    }
    private static BlockPos pos(int x,int h,int z){return new BlockPos(8+x,128+h,8+z);}
    private static Map<BlockPos,String> layout(int d,int s,Terrain terrain){
        int r=Haven.radius(s);
        var result=new Haven.Mason(pos(0,0,0),d,s).layout((x,y,z)->true,(x,z)->{
            check(Math.abs(x)<=2&&Math.abs(z)>r&&Math.abs(z)<=39,"桥位探测越界");
            return terrain.column(x,z);
        });
        check("lodestone".equals(result.get(pos(0,1,0))),"误动开战磁石");
        Set<BlockPos> placed=new HashSet<>();
        for(var entry:result.entrySet()){
            var at=entry.getKey();
            int x=at.m_123341_()-8,h=at.m_123342_()-128,z=at.m_123343_()-8;
            check(Math.abs(at.m_123341_()>>4)<=2&&Math.abs(at.m_123343_()>>4)<=2,"超出预载区 "+at);
            if(Math.abs(z)>r){
                Column cell=terrain.column(x,z);
                check(h>cell.top()+(cell.surface()==DEVICE?2:0),"侵入已有地形或封住箱盖 "+at);
            }
            if(entry.getValue().startsWith("ladder:")){
                int side=Integer.signum(z);
                check(entry.getValue().equals(side>0?"ladder:south":"ladder:north"),"梯子反向");
                var back=pos(x,h,z-side);
                check(placed.contains(back)&&!result.get(back).startsWith("ladder:"),"没有先造实心梯背 "+at);
            }
            placed.add(at);
        }
        return result;
    }
    private static void passage(Map<BlockPos,String> map,int r,int side,Route route){
        int[] deck=route.deck();
        int end=deck.length-1,lip=side*(r+end),top=deck[end];
        check(deck[0]==0,"桥头和平台有落差");
        for(int i=1;i<r;i++)for(int x=-1;x<=1;x++){
            check(map.containsKey(pos(x,0,side*i)),"平台通道缺地面");
            for(int h=1;h<=4;h++)check(!map.containsKey(pos(x,h,side*i)),"装饰封住桥口 "+i);
        }
        for(int i=0;i<=end;i++){
            int z=side*(r+i),y=deck[i];
            if(i>0)check(Math.abs(y-deck[i-1])<=1,"上下行台阶断开 "+i);
            check(map.containsKey(pos(0,y,z)),"桥面断开");
            int before=i==0?0:deck[i-1];
            int next=i<end?deck[i+1]:route.exit()==Exit.PATH?route.bottom():y;
            int high=Math.max(y,Math.max(before,next));
            for(int h=y+1;h<=high+3;h++){
                boolean blocked=i==end&&route.exit()==Exit.CLOSED;
                check(map.containsKey(pos(0,h,z))==blocked,"中线净空或收口异常");
                for(int x:new int[]{-2,2})check(map.containsKey(pos(x,h,z)),"斜跨时侧栏不足三格");
                if(i==end)for(int x:new int[]{-1,1})check(map.containsKey(pos(x,h,z)),"桥尾肩部缺口");
            }
        }
        if(route.exit()==Exit.CLOSED)return;
        if(route.exit()==Exit.PATH){
            check(Math.abs(top-route.bottom())<=1,"桥尾到岸超过一级");
            return;
        }
        int base=route.bottom(),shaft=lip+side,outer=shaft+side;
        check(map.containsKey(pos(0,base,shaft))&&map.containsKey(pos(0,base,outer)),"梯下没有平台");
        int crest=Math.max(top,deck[end-1])+3;
        for(int y=base+1;y<=crest;y++){
            String block=map.get(pos(0,y,shaft));
            check(y<=top?block!=null&&block.startsWith("ladder:"):block==null,"梯子中断或顶部封死");
            for(int x:new int[]{-1,1})check(map.containsKey(pos(x,y,shaft))&&map.containsKey(pos(x,y,outer)),"梯井侧面有缺口");
            check(map.containsKey(pos(0,y,outer))==(route.exit()==Exit.LOOKOUT||y>base+3),"下层出口或护墙错误");
        }
    }
    private static void both(int d,int s,Terrain terrain,Exit expected){
        var map=layout(d,s,terrain);
        int r=Haven.radius(s);
        for(int side:new int[]{-1,1}){
            var route=plan(r,side,terrain);
            check(route.exit()==expected,"错误收口 "+d+"/"+s+" "+route.exit()+" 预期 "+expected);
            passage(map,r,side,route);
            int end=route.deck().length-1;
            if(expected==Exit.PATH){
                Column edge=terrain.column(0,side*(r+end+1));
                check(edge.surface()==LAND&&edge.top()==route.bottom(),"台阶没有接到实地");
                Column ahead=terrain.column(0,side*(r+end+2));
                check(ahead.surface()==LAND&&Math.abs(ahead.top()-edge.top())<=1,"桥尾前方仍有断差");
            }else if(expected==Exit.PIER||expected==Exit.SHORE){
                int z=side*(r+end+3);
                var ground=terrain.column(0,z);
                check(ground.top()+1==route.bottom(),"码头悬空");
                check(ground.surface()==(expected==Exit.PIER?WATER:LAND),"错误的下层落点");
                if(expected==Exit.PIER)check(map.getOrDefault(pos(0,route.bottom(),z),"").startsWith("ladder:"),"缺水面登梯");
            }
        }
    }
    private static void arrivals(){
        // 正负区块边界各取一组。步行只就绪地基附近，地点簿已准备整片。
        for(int center:new int[]{8,-440})for(int r:new int[]{17,18,19,23}){
            for(boolean walking:new boolean[]{true,false}){
                int start=center>>4;
                Set<Integer> available=new HashSet<>(),read=new HashSet<>(),added=new HashSet<>();
                for(int offset=-2;offset<=2;offset++)if(!walking||Math.abs(offset)<=1)available.add(offset);
                var heights=HavenBridge.heights(center,center,(cx,cz)->{
                    int offset=cz-start;
                    check(cx==start&&Math.abs(offset)<=2&&read.add(offset),"越界或重复取得桥列区块");
                    if(available.add(offset))added.add(offset);
                    return (u,v)->{
                        check(u>=0&&u<16&&v>=0&&v<16,"错用全局列坐标");
                        int x=16*cx+u-center,z=16*cz+v-center;
                        return x*100+z;
                    };
                });
                Terrain sea=(a,c)->{
                    check(heights.applyAsInt(a,c)==a*100+c,"负坐标高度列错位");
                    return new Column(-66,WATER);
                };
                for(int side:new int[]{-1,1})check(plan(r,side,sea).exit()==Exit.PIER,"首次步行和地点簿应同样接到水面");
                check(read.containsAll(List.of(-2,2)),"未读外侧桥列就封口");
                check(walking?added.equals(Set.of(-2,2)):added.isEmpty(),"只补步行首访缺失的区块");
            }
        }
    }
    private static void containers(){
        int r=Haven.radius(5);
        for(int offset:new int[]{1,5}){
            int level=offset==1?-5:-9;
            Terrain box=(x,z)->x==2&&Math.abs(z)==r+offset?new Column(-2,DEVICE):new Column(level,LAND);
            both(0,5,box,Exit.PATH);
            var map=layout(0,5,box);
            for(int side:new int[]{-1,1}){
                check(map.containsKey(pos(2,1,side*(r+offset))),"桥段必须实际越过箱子");
                for(int h=-2;h<=0;h++)check(!map.containsKey(pos(2,h,side*(r+offset))),"侧边桥面或桥柱封盖");
            }
        }
    }
    public static void main(String[] args){
        arrivals();
        containers();
        var under=new Haven.Mason(pos(0,0,0),3,0).layout(
            (x,y,z)->!new BlockPos(x,y,z).equals(pos(11,-1,0)),(x,z)->{throw new AssertionError("洞厅误探桥列");});
        check(!under.containsKey(pos(11,-1,0))&&under.containsKey(pos(-11,-1,0)),"烬海灯带不能封住已有箱盖");
        // 普通地面覆盖四界全部桥口。烬海沿用无外桥的洞厅。
        for(int d:new int[]{0,1,2,4})for(int s=0;s<6;s++)both(d,s,(x,z)->new Column(-5,LAND),Exit.PATH);
        layout(3,5,(x,z)->{throw new AssertionError("烬海不探外桥");});
        // 赤砂旧王座高 141，末段地面从 128 抬到 131。须提前抬桥，不能留三级断差。
        Terrain cliff=(x,z)->new Column(Math.abs(z)<37?-13:-10,LAND);
        both(1,5,cliff,Exit.PATH);
        both(2,1,(x,z)->new Column(1,LAND),Exit.PATH);
        var raised=plan(23,1,cliff);
        check(raised.deck().length==14&&raised.deck()[13]==-11&&raised.bottom()==-10,"赤砂反坡应提前升至 130，接到 131");
        // 涡心神庙南侧水面 62、地基 128。竹林、虚空和孤柱均不能伪装成登陆点。
        both(0,5,(x,z)->new Column(-66,WATER),Exit.PIER);
        both(0,5,(x,z)->new Column(8,OTHER),Exit.CLOSED);
        both(4,5,(x,z)->new Column(-1000,OTHER),Exit.LOOKOUT);
        both(2,2,(x,z)->new Column(-63,LAND),Exit.SHORE);
        both(1,1,(x,z)->new Column(-45,OTHER),Exit.LOOKOUT);
        both(4,4,(x,z)->x==0&&Math.abs(z)==25?new Column(-6,LAND):new Column(-1000,OTHER),Exit.LOOKOUT);
        both(0,0,(x,z)->new Column(1000,OTHER),Exit.CLOSED);
        System.out.println("HavenBridgeCheck OK "+checks);
    }
    private HavenBridgeCheck(){}
}
