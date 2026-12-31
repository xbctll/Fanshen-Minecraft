package fanshen.mine;

import java.util.Arrays;
import java.util.HashSet;
import java.util.UUID;
import static fanshen.mine.GearRules.*;

public final class ArsenalCheck {
    private static int checks;
    private static void expect(boolean ok,String label){
        if(!ok)throw new AssertionError(label);
        checks++;
    }

    public static void main(String[] args){
        catalog();
        payments();
        chains();
        defense();
        System.out.println("ArsenalCheck OK · "+checks+" 项图纸、扣料、连击和减伤检查");
    }

    private static void catalog(){
        String[] names={"逐风·铁剑","留锚·铁斧","鸣隙·钻石剑","巡灯·铁盔","固堤·铁护腿","归潮·钻石靴"};
        String[] bases={"iron_sword","iron_axe","diamond_sword","iron_helmet","iron_leggings","diamond_boots"};
        String[] materials={"iron_ingot","copper_ingot","diamond","amethyst_shard","iron_ingot","diamond"};
        int[] ore={5,7,16,4,8,12},seals={0,0,2,0,0,1},units={3,4,3,1,5,2},cooldown={120,100,80,160,0,160};
        expect(Arrays.equals(names,Arsenal.names()),"图纸和界面顺序");
        HashSet<Integer> codes=new HashSet<>();
        for(int i=0;i<names.length;i++){
            GearRules r=at(i);
            expect(r!=null && r.code==i+1 && codes.add(r.code) && byCode(r.code)==r,"装备标识 "+i);
            expect(Arsenal.base(i).equals("minecraft:"+bases[i]),"物品底材 "+i);
            expect(r.part.equals("minecraft:"+materials[i]) && r.units==units[i],"实物材料 "+i);
            expect(r.ore==ore[i] && r.seals==seals[i] && r.cooldown==cooldown[i],"图纸参数 "+i);
            String[] lines=Arsenal.detail(i);
            expect(lines.length==3 && Arrays.stream(lines).allMatch(s->!s.isEmpty() && s.length()<=26),"详情长度 "+i);
            expect(lines[0].contains("战印 ")==(r.seals>0),"战印预览 "+i);
            expect(lines[1].contains("冷却")==(r.cooldown>0),"冷却预览 "+i);
        }
        Arsenal.names()[0]="";
        Arsenal.detail(1)[0]="";
        expect(!Arsenal.names()[0].isEmpty() && !Arsenal.detail(1)[0].isEmpty(),"图鉴不暴露内部数组");
        for(int invalid:new int[]{-1,6,Integer.MIN_VALUE,Integer.MAX_VALUE}){
            expect(at(invalid)==null && Arsenal.base(invalid).equals("minecraft:air"),"拒绝非法图纸 "+invalid);
            expect(!Arsenal.craft(null,invalid).isBlank(),"非法请求不访问角色 "+invalid);
        }
        expect(byCode(0)==null && byCode(7)==null && byCode(-1)==null,"非装备标识");
    }

    private static void blocked(GearRules r,int ore,int seals,int free,int[] slots){
        int[] before=slots.clone();
        Plan plan=r.plan(ore,seals,free,slots);
        expect(!plan.valid() && plan.output()==-1 && Arrays.stream(plan.consume()).sum()==0,"拒绝时不扣料 "+r);
        expect(Arrays.equals(before,slots),"拒绝时不改背包 "+r);
    }

    private static void payments(){
        for(GearRules r:values()){
            int[] slots=new int[41];
            // 最后一格主背包，加上四个防具槽和一个副手，排除误扣装备的可能。
            Arrays.fill(slots,35,41,64);
            blocked(r,r.ore-1,r.seals,0,slots);
            if(r.seals>0)blocked(r,r.ore,r.seals-1,0,slots);
            blocked(r,r.ore,r.seals,-1,slots);
            blocked(r,r.ore,r.seals,36,slots);
            Plan last=r.plan(r.ore,r.seals,0,slots);
            expect(last.valid() && last.consume()[35]==r.units,"可用最后一格主背包 "+r);
            slots[35]=r.units-1;
            blocked(r,r.ore,r.seals,0,slots);
            slots[1]=1;
            int[] before=slots.clone();
            Plan exact=r.plan(r.ore,r.seals,0,slots);
            expect(exact.valid() && exact.output()==0 && exact.consume()[0]==0,"角色留一空格 "+r);
            expect(Arrays.equals(before,slots),"预检不得改动材料 "+r);
            expect(exact.consume()[1]==1 && exact.consume()[35]==r.units-1 &&
                Arrays.stream(exact.consume()).sum()==r.units,"跨堆扣料 "+r);
            for(int i=0;i<SLOTS;i++)slots[i]-=exact.consume()[i];
            blocked(r,r.ore,r.seals,2,slots);
        }
    }

    private static void chains(){
        UUID a=new UUID(0,1),b=new UUID(0,2);
        Streak first=Streak.EMPTY.hit(a,100);
        expect(first.hit(a,100)==first && first.hit(b,100)==first,"同刻多段和横扫只计一次");
        expect(first.hit(null,101)==first && first.hit(a,99)==first,"无目标或乱序");
        Streak second=first.hit(a,140);
        expect(second.count()==2 && second.hit(a,180).count()==3,"两秒窗边界");
        expect(second.hit(a,181).count()==1,"间隔超时");
        expect(second.hit(b,150).count()==1 && second.hit(b,150).hit(a,160).count()==1,"换敌后重新计数");
        expect(first.count()==1 && Streak.EMPTY.count()==0,"玩家间不共享连击进度");
    }

    private static void defense(){
        expect(guarded(10,20,10)==8,"半血生效");
        expect(guarded(9,20,20)==18,"单次减伤封顶");
        expect(guarded(11,20,20)==20,"超过半血无减伤");
        expect(guarded(10,20,5)==4 && guarded(10,20,0)==0,"小额伤害和零伤害");
        expect(guarded(0,20,5)==5 && guarded(0,0,5)==5,"死亡无减伤");
    }
}
