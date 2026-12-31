package fanshen.mine;

/** 同轮结算时保留最先完成的章末，支线奖励仍由各自的提示显示。 */
public final class JourneyNoticeCheck {
    private static int checks;

    private static void expect(int wanted,int... completed){
        int shown=-1;
        for(int id:completed)shown=JourneyData.headline(shown,id);
        if(shown!=wanted)throw new AssertionError("结算顺序 "+java.util.Arrays.toString(completed)
            +"，预期标题 "+wanted+"，实际 "+shown);
        checks++;
    }

    private static void realms(int headline,boolean live,int... completed){
        var tag=new net.minecraft.nbt.CompoundTag();
        int shown=-1,notices=0;
        for(int id:completed){
            if(!JourneyData.record(tag,id))continue;
            shown=JourneyData.headline(shown,id);
            if(JourneyData.announceRealms(id,live))notices++;
        }
        if(shown!=headline||notices!=(live?1:0)||!Realms.gate(tag,0).isEmpty()||!Realms.gate(tag,2).isEmpty())
            throw new AssertionError("巫塔同批开放 "+java.util.Arrays.toString(completed)+" 标题 "+shown+" 双界提示 "+notices);
        var receipt=JourneyNotice.make(shown,449,449,2,85,12);
        if(headline==22?!receipt.note().contains("悬霜天脊"):!receipt.chapter())
            throw new AssertionError("双界或章末回执被补给覆盖 "+shown);
        checks++;
    }
    public static void main(String[] args){
        // 娜迦加三次矿井清场后击败巫妖，攻破巫塔和重访故地会同时结算。
        realms(22,true,22,37);
        realms(23,true,22,23,37,22);
        realms(17,true,17,22,37);
        realms(22,false,22,37);
        // run1725 中「实战磨炼」与「战印储备」同批完成，另有借技接刀和尸壳路线末项。
        expect(11,11,36,195,209);
        expect(11,36,11);
        expect(11,10,11,17,23,36,65);
        expect(17,17,11,5);
        expect(65,64,65,0,5,11);
        expect(5,5,5,12,13);
        expect(13,12,13);
        expect(0,64,0);
        expect(36,10,36,66,71,1121);
        expect(-1);
        expect(-1,-1,66,71,1121);
        expect(10,10,-1,1122);

        // 用实际任务图枚举所有路线，尤其防止第六格被当作关键章末。
        for(int id=66;id<JourneyData.GRAPH.size();id++){
            expect(-1,id);
            expect(36,36,id);
            expect(11,11,id);
        }
        for(int last=5;last<66;last+=6){
            expect(last,0,last,64);
            for(int next=5;next<66;next+=6)expect(last,last,next);
        }
        System.out.println("JourneyNoticeCheck OK "+checks+" 项并发结算标题检查");
    }

    private JourneyNoticeCheck(){}
}
