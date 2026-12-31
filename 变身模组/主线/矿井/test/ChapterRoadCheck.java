package fanshen.mine;

import java.util.*;
import net.minecraft.nbt.CompoundTag;
import static fanshen.mine.JourneyData.*;

/** 用合成的行动输入验拓扑和两条路径。不启动游戏，不给真实存档加进度。 */
public final class ChapterRoadCheck {
    private static int tests;
    private static void check(boolean ok,String why){
        if(!ok)throw new AssertionError(why);tests++;
    }
    private static void put(CompoundTag t,String k){t.m_128405_(k,1);}
    private static void evidence(CompoundTag t,boolean flesh,int missing,boolean ending){
        if(flesh){
            var rack=new CompoundTag();var stock=new CompoundTag();
            put(stock,"minecraft:husk/THIGH");rack.m_128365_("stock",stock);
            rack.m_128359_("fitted","minecraft:husk/THIGH@0");
            t.m_128365_("fanshen.harvest.v1",rack);
            QuarryProof.record(t,true);
            put(t,"fanshen.bestiary.borrowed");t.m_128405_("fanshen.bestiary.total",18);
            put(t,Trails.KEY+"borrow.minecraft:husk");put(t,Trails.KEY+"borrow.minecraft:spider");
        } // 成圣只用五界原有的和平实绩，不能预填信件。
        for(int d=0;d<5;d++){
            if(d==missing)continue;
            FaunaRules.resolve(t,d,flesh,400);
            put(t,Realms.key(d,flesh?"lord":"vault"));
        }
        t.m_128405_(P+"wins",ending?1:2);
    }
    private static boolean[] simulate(int style,boolean flesh,boolean kill,boolean ending,int missing){
        var t=new CompoundTag();
        evidence(t,flesh,missing,ending);
        boolean[] done=new boolean[GRAPH.size()];
        for(int pass=0;pass<48;pass++){
            boolean changed=false;
            var v=ChapterRoad.scan(t,i->done[i]);
            for(int n=0;n<done.length;n++){
                if(done[n]||!canOpen(n,done,v))continue;
                if(n>=6&&n<10&&n!=6+style)continue;
                if(n==54&&!kill||n==55&&kill||n==57&&!ending||n==58&&ending)continue;
                if(n==64||n==53||n==63)continue; // 双途胜利、百炼全收集和万影不是片尾入场券
                if(n>=66){
                    int r=Trails.route(n),c=Trails.chapter(n);
                    boolean hunt=c==10?ending:flesh;
                    if((ChapterRoad.band(r)<2)!=hunt)continue;
                    if(!flesh&&(r==15||r==45||r==61||r==158))continue;
                    if(ChapterRoad.voyage(r)&&n%6==(hunt?4:3))continue;
                    if(!hunt&&(Trails.stronghold(r)||"gpf".indexOf(Trails.step(n).kind())>=0))continue;
                    if(!kill&&r==145||kill&&r==146)continue;
                }
                done[n]=true;changed=true;
            }
            if(!changed)return done;
        }
        throw new AssertionError("未收敛");
    }
    private static void support(){
        String mail="fanshen.relay.read",growth="fanshen.growth.v1";
        var letters=new CompoundTag();
        for(int mask=0;mask<256;mask++){
            letters.m_128405_(mail,mask);
            check(ChapterRoad.proof(letters,n->n==54,9,false)==(Integer.bitCount(mask)>=3),"驿信 "+mask);
            check(ChapterRoad.scan(letters,n->false).support().letters()==Math.min(3,Integer.bitCount(mask)),"驿信进度 "+mask);
        }
        letters.m_128405_(mail,7);
        var kin=new CompoundTag();
        String[] forms={"zombie","wolf","cow","spider","rabbit","chicken","iron_golem"};
        for(int mask=0;mask<128;mask++){
            StringJoiner tokens=new StringJoiner(",");tokens.add("100");
            for(int i=0;i<forms.length;i++)if((mask&1<<i)!=0)tokens.add("r"+forms[i]);
            kin.m_128359_(growth,tokens.toString());
            check(ChapterRoad.proof(kin,n->n==55,9,false)==(Integer.bitCount(mask)>=3),"族群 "+mask);
            check(ChapterRoad.scan(kin,n->false).support().kin()==Math.min(3,Integer.bitCount(mask)),"认可进度 "+mask);
        }
        kin.m_128359_(growth,"26,rwolf,rcow,riron_golem");
        for(int mask=0;mask<32;mask++){
            var world=new CompoundTag();
            for(int d=0;d<5;d++)FaunaRules.resolve(world,d,(mask&1<<d)==0,400);
            check(ChapterRoad.proof(world,n->n==54,9,false)==(Integer.bitCount(mask)>=3),"和平救助 "+mask);
            check(ChapterRoad.scan(world,n->false).support().aid()==Math.min(3,Integer.bitCount(mask)),"救助进度 "+mask);
        }
        var aid=new CompoundTag();
        for(int d:new int[]{4,0,4,2})FaunaRules.resolve(aid,d,false,400);
        var mixed=new CompoundTag();
        mixed.m_128405_(mail,0x103);
        mixed.m_128359_(growth,"100,rcow,rwolf,rcow,rhuman,rfox,rspider2,gzombie,pchicken");
        for(int d=0;d<5;d++)FaunaRules.resolve(mixed,d,d>=2,400);
        FaunaRules.resolve(mixed,0,false,800);
        put(mixed,FaunaRules.key(3,"gift"));put(mixed,FaunaRules.key(5,"peace"));
        check(!ChapterRoad.proof(mixed,n->n==54,9,false),"不得混加、重复、越界或以狩猎和移植充数");
        var partial=ChapterRoad.scan(mixed,n->false);
        check(partial.support().equals(new ChapterRoad.Support(2,2,2)),"同族、同界不重复，三组独立计数");
        var all=mixed.m_6426_();
        all.m_128405_(mail,255);
        var next=ChapterRoad.scan(all,n->false);
        check(!next.equals(partial)&&!next.proof(9,false),"未获裂界时也刷新计数，不提前给凭证");
        check(next.support().equals(new ChapterRoad.Support(3,2,2)),"一组达标不遮挡另两组");
        all.m_128359_(growth,"26,rwolf,rcow,rchicken,riron_golem");
        for(int d=2;d<5;d++)FaunaRules.resolve(all,d,false,800);
        check(ChapterRoad.scan(all,n->n==54).support().equals(new ChapterRoad.Support(3,3,3)),"三组各自封顶");
        for(var t:List.of(letters,kin,aid)){
            t.m_128379_(Trails.taken(154),true);
            var old=t.m_6426_();
            for(int choice:new int[]{54,55}){
                boolean[] done=new boolean[GRAPH.size()];done[47]=true;
                check(!ChapterRoad.proof(t,n->done[n],9,false),"无裂界资格");
                done[choice]=true;
                check(ChapterRoad.proof(t,n->done[n],9,false)&&!ChapterRoad.proof(t,n->done[n],9,true),"凭证只认成圣");
                // 破晓补给做四项，回程的箱子做末项和另两项。两条都不依赖来信或门后战斗。
                for(int i:new int[]{0,1,2,4})step(done,151,i);
                check(!canOpen(56,done,ChapterRoad.scan(t,n->done[n])),"漏掉第二组");
                for(int i:new int[]{0,1,5})step(done,154,i);
                check(canOpen(56,done,ChapterRoad.scan(t,n->done[n])),"两组齐备仍未开门 "+choice);
                done[choice]=false;
                check(!canOpen(56,done,ChapterRoad.scan(t,n->done[n])),"两组不能代替裂界");
                done[choice]=true;
                done[Trails.first(151)+4]=false;
                check(!canOpen(56,done,ChapterRoad.scan(t,n->done[n])),"漏掉第一组");
            }
            check(t.equals(old),"核对凭证不能改旧档或领奖记录");
        }
    }
    private static void step(boolean[] done,int route,int offset){
        int id=Trails.first(route)+offset;
        check(complete(id,GRAPH.get(id),done),"实际前置未满足 "+id);
        done[id]=true;
    }
    private static void firstCamp(){
        int[] nodes={Trails.first(3)+5,Trails.first(6)+4,Trails.first(12)+4};
        String[] names={"bread","campfire","beehive"};
        boolean[] done=new boolean[GRAPH.size()];
        done[0]=true;done[4]=true;
        for(int i=0;i<4;i++){
            done[Trails.first(0)+i]=true;
            done[Trails.first(4)+i]=true;
        }
        for(int i=0;i<nodes.length;i++){
            int n=nodes[i];
            String kind="minecraft:"+names[i];
            var step=Trails.step(n);
            check(step.kind()=='c'&&step.need()==1&&step.key().equals(kind),"制作动作或编号变化 "+kind);
            CompoundTag t=new CompoundTag();
            String peak=P+"peak."+n+".";
            put(t,peak+"i."+kind);
            put(t,peak+"u."+kind);
            put(t,peak+"c.minecraft:torch");
            var before=ChapterRoad.scan(t,k->done[k]);
            check(before.band(0,2)&&before.band(0,3)&&!before.proof(0,false),"两组已做，拿到或放下不能算制作");
            check(!canOpen(5,done,before),"伪造的制作凭证不通行");
            put(t,peak+"c."+kind);
            var after=ChapterRoad.scan(t,k->done[k]);
            check(after.ready(0,false)&&!after.ready(0,true)&&canOpen(5,done,after),"先制作也能通行 "+kind);
            check(!t.m_128471_(CHECKED[n])&&!t.m_128471_(Trails.taken(Trails.route(n))),"不得补做支线或代领");
            check(!ChapterRoad.scan(t,k->false).open(0),"只有制作不能替代两组路线");
            check(ChapterRoad.proof(new CompoundTag(),k->k==n,0,false),"旧档制作凭证 "+kind);
        }
        CompoundTag player=new CompoundTag();
        check(welcomeText(player).contains("原木")&&!welcomeText(player).contains("驿路"),"新档先看伐木");
        put(player,P+"done.0");
        check(welcomeText(player).contains("灯笼"),"首章提示");
        put(player,P+"done.5");
        player.m_128473_(P+"done.0");
        check(!welcomeText(player).contains("原木"),"从第一场遭遇过章后，不回头催伐木");
        put(player,"fanshen.bestiary.casts");
        check(welcomeText(player).contains("两种部位")&&!ChapterRoad.proof(player,k->false,1,true),"变形未借技");
        put(player,"fanshen.bestiary.borrowed");
        check(ChapterRoad.proof(player,k->false,1,true)&&welcomeText(player).contains("借技已记"),"人形借技凭证");
        put(player,P+"done.17");
        check(welcomeText(player).contains("四艺")&&welcomeText(player).contains("两途"),"先过河西的角色需明确是哪一章");
        put(player,P+"done.11");
        check(!welcomeText(player).contains("借技"),"完成后不再催促");
    }
    public static void main(String[] args){
        firstCamp();support();
        Set<Integer> all=new HashSet<>();
        for(int c=0;c<11;c++){
            int goals=0;
            for(int r:ChapterRoad.BOOK[c].routes()){
                check(r/16==c&&all.add(r),"路线重复或串章 "+r);
                for(int j=0;j<6;j++){
                    int id=Trails.first(r)+j;
                    check(Trails.chapter(id)==c,"错章");
                    goals++;
                    for(int mask=0;mask<64;mask++){
                        int next=mask|1<<j;
                        if((mask&1<<j)==0&&ChapterRoad.contributes(Integer.bitCount(next),(next&32)!=0)
                            &&!ChapterRoad.contributes(Integer.bitCount(mask),(mask&32)!=0))break;
                        check(mask!=63,"该节点永远不能贡献 "+id);
                    }
                }
            }
            for(int j=c*6;j<c*6+6;j++)if(!GRAPH.get(j).metric().equals("auto"))goals++;
            check(goals>=100,"扣除自动汇合后不足百项 "+c);
        }
        check(all.size()==176,"路线数");
        for(boolean hunt:new boolean[]{false,true}){
            for(boolean kill:new boolean[]{false,true})for(boolean ending:new boolean[]{false,true})for(int style=0;style<4;style++){
                boolean[] d=simulate(style,hunt,kill,ending,-1);
                for(int c=0;c<11;c++){
                    int id=c==8&&!kill?55:ChapterRoad.GATES[c];
                    check(d[id],"卡章 "+c+" 掠夺="+hunt+" 杀虫="+kill+" 终途="+ending+" 流派="+style);
                }
                check(d[59]&&d[65]&&!d[64]&&!d[53]&&!d[63],"片尾或全收集条件");
                check(d[57]!=d[58]&&d[54]!=d[55],"强制双通");
            }
            for(int d=0;d<5;d++){
                var run=simulate(1,hunt,true,hunt,d);
                check(!run[ChapterRoad.GATES[d+3]]&&!run[56],"跳过界域 "+d);
            }
        }
        for(int gate:new int[]{5,11,17,23,29,35,41,47,54,55,56,65})
            check(ChapterRoad.chapter(gate)>=0,"路口漏接 "+gate);
        for(int b=0;b<4;b++)check(ChapterRoad.choices(9,b)>=2,"星门前无解 "+b);
        for(int id:RETOLD){
            CompoundTag history=new CompoundTag();
            history.m_128379_(P+"done."+id,true);
            String paid=Trails.taken(Trails.route(id));history.m_128379_(paid,true);
            check(!history.m_128471_(CHECKED[id]),"老档冒认新动作 "+id);
            check(!record(history,id)&&history.m_128471_(CHECKED[id]),"重做须更新但不重发奖");
            check(history.m_128471_(paid)&&history.m_128471_(P+"done."+id),"抹去历史 "+id);
            var fresh=new CompoundTag();
            check(record(fresh,id)&&!record(fresh,id),"重复结算 "+id);
        }
        for(int r:new int[]{147,148,149,150,155}){
            int b=ChapterRoad.band(r);
            var x=ChapterRoad.scan(new CompoundTag(),n->Trails.route(n)==r);
            var y=ChapterRoad.scan(new CompoundTag(),n->n==56||Trails.route(n)==r);
            check(!x.band(9,b)&&y.band(9,b),"门后路线不能反锁入场 "+r);
        }
        var kings=new CompoundTag();
        for(int i=0;i<5;i++){
            put(kings,Realms.key(i,"loot"));
            check((Realms.total(kings,"relics")>=GRAPH.get(1049).need())==(i==4),"王印误计");
        }
        check(RoadGifts.strength(0)==0&&RoadGifts.strength(7)==1&&RoadGifts.strength(15)==2&&RoadGifts.strength(255)==3,"成长分段");
        check(RoadGifts.chain(3,80,true,0)==3&&RoadGifts.chain(3,81,true,0)==0&&RoadGifts.chain(3,15,false,0)==0&&RoadGifts.chain(3,9,true,1)==0,"换敌窗口");
        check(RoadGifts.ward(3,10,20,2,0)==1&&RoadGifts.ward(3,14,20,10,0)==4&&RoadGifts.ward(3,14,20,5,0)==0&&RoadGifts.ward(3,4,20,5,1)==0,"众守上限及冷却");
        var empty=new CompoundTag();
        boolean[] legacy=new boolean[GRAPH.size()];
        var none=ChapterRoad.scan(empty,i->false);
        for(int gate:ChapterRoad.GATES){
            Arrays.fill(legacy,true);legacy[gate]=false;
            check(!canOpen(gate,legacy,none),"六个旧节点可绕过 "+gate);
            legacy[gate]=true;check(canOpen(gate,legacy,none),"老档被锁 "+gate);
        }
        for(int r:ChapterRoad.EXPLORATION){
            int first=Trails.first(r);
            check(progress(first,1,0,0,5,false)==0,"旧探点串入遗迹");
            for(int which:new int[]{3,4}){
                Arrays.fill(legacy,false);
                legacy[first+2]=true;legacy[first+which]=true;
                check(complete(first+5,GRAPH.get(first+5),legacy),"未允许任选");
                legacy[first+5]=true;
                check(Trails.follow(first+5,0,legacy,new boolean[legacy.length])!=first+7-which,"强推另一路");
            }
        }
        System.out.println("ChapterRoadCheck OK 32 条路径，10 个缺界反例，"+tests+" 项断言");
    }
}
