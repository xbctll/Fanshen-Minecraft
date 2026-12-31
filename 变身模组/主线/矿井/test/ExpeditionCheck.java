package fanshen.mine;

import java.util.*;
import static fanshen.mine.JourneyData.*;

/** 从发货用模组读取实际节点，保留 0..65 旧进度。按所有可选前置组合穷举。 */
public final class ExpeditionCheck {
    static int checks;
    static void require(boolean ok,String label){
        if(!ok)throw new AssertionError(label);
        checks++;
    }
    public static void main(String[] args){
        require(CHAPTERS.length==11,"章节");
        require(GRAPH.size()==66+Trails.ROUTES.size()*6,"节点编号");
        int[] counts=new int[11];int edges=0;
        boolean[] done=new boolean[GRAPH.size()],open=new boolean[done.length];
        Set<String> distinct=new HashSet<>();
        for(int index=0;index<GRAPH.size();index++){
            var spec=GRAPH.get(index);
            int chapter=Trails.chapter(index);
            counts[chapter]++;
            int[] parents=spec.before();edges+=parents.length;
            require(Trails.start(chapter,Trails.page(index))==index-index%6,"页面 "+index);
            require(!spec.name().isBlank()&&!spec.tip().isBlank()&&spec.xp()>0&&spec.need()>0,"目标缺条件或奖励 "+index);
            for(int p:parents)require(p<index&&p>=0,"非法前置 "+index);
            if(index>=66){
                var step=Trails.step(index);
                require(distinct.add(step.kind()+"/"+step.key()+"/"+step.need()),"重复条件 "+index);
                require(parents.length>0||chapter==0,"漏挂主线 "+index);
                require(spec.metric().equals("route"),"路线未接入口 "+index);
            }
            for(int bits=0;bits<(1<<parents.length);bits++){
                int n=Integer.bitCount(bits);
                for(int pos=0;pos<parents.length;pos++)done[parents[pos]]=(bits&(1<<pos))!=0;
                boolean expected=Trails.stronghold(Trails.route(index))&&index%6==5?n>=3:spec.any()?n>=1:n==parents.length;
                if(index>=66&&index%6==5&&ChapterRoad.voyage(Trails.route(index)))expected=(bits&1)!=0&&(bits&6)!=0;
                if(index>=66&&index%6==5&&ChapterRoad.stars(Trails.route(index)))expected=n>=3;
                require(complete(index,spec,done)==expected,"前置解锁 "+index+"/"+bits);
            }
        }
        for(int i=0;i<counts.length;i++)require(counts[i]>=100,"章节不够 "+i);
        Arrays.fill(done,false);
        for(int i=0;i<GRAPH.size();i++){open[i]=complete(i,GRAPH.get(i),done);require(open[i],"无法到达 "+i);done[i]=true;}
        for(int i=0;i<GRAPH.size();i++){
            int next=Trails.follow(i,2,done,open);
            require(next==-1,"全图完成后追踪未停 "+i);
        }
        for(int i=0;i<5;i++){
            var group=Trails.ROUTES.get(63+16*i);
            require(group.steps().get(5).key().equals("d"+i+"lord"),"王庭与地区不符");
            require(Realms.index(Realms.world(i))==i,"维度映射");
            for(int j=0;j<6;j++)require(Realms.SITES[i][j]!=null&&!Realms.SITES[i][j].isBlank(),"未命名地点");
        }
        require(Realms.Battle.danger(0,10,1)&&!Realms.Battle.danger(0,1,1),"潮汐");
        require(Realms.Battle.danger(1,1,1)&&!Realms.Battle.danger(1,4,0),"砂柱");
        require(Realms.Battle.danger(2,6,0)&&!Realms.Battle.danger(2,3,0)&&!Realms.Battle.danger(2,10,0),"冰环");
        require(Realms.Battle.danger(3,1,12)&&!Realms.Battle.danger(3,4,4),"火道");
        require(Realms.Battle.danger(4,5,3)&&!Realms.Battle.danger(4,0,4),"坠星");
        require(Openings.ice(5,0)<.3f&&Openings.ice(5,3)<1&&Openings.ice(5,6)==1,"冰盾角度");
        var blade=Openings.Move.BLADE;
        var skill=Openings.Move.BORROW;
        require(Openings.bonus(skill,blade,12,80)==5&&Openings.bonus(blade,skill,12,80)==3,"换手");
        require(Openings.bonus(skill,blade,12,5)==0&&Openings.bonus(skill,blade,66,80)==0&&Openings.bonus(blade,blade,12,80)==0,"连段冷却");
        System.out.println("ExpeditionCheck OK "+checks+" assertions, "+GRAPH.size()+" nodes, "+edges+" edges "+Arrays.toString(counts));
    }
    private ExpeditionCheck(){}
}
