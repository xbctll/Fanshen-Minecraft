package fanshen;

/** 旧槽与万灵谱同时参与“人形”判定，旧版僵尸仍能对暗号。 */
public final class FirstHuntFormCheck {
    private static int tested;
    private static void check(boolean ok,String text){
        if(!ok)throw new AssertionError(text);
        tested++;
    }
    public static void main(String[] args){
        for(Trail t:Trail.values()){
            for(boolean room:new boolean[]{false,true}){
                check(FirstHunt.spoken(t,Form.HUMAN,false,room)==t,"万灵谱化形不算人形 "+t);
                for(Form f:Form.values()){
                    check(FirstHunt.spoken(t,f,f==Form.HUMAN,room)==t.talk(f,room),"旧版交谈发生变化 "+t+" "+f);
                }
            }
            check(FirstHunt.hunted(t,false,true)==t,"化形击杀不能推进 "+t);
            check(FirstHunt.hunted(t,true,false)==t,"非近战击杀不能推进 "+t);
        }
        Trail t=FirstHunt.spoken(Trail.START,Form.HUMAN,true,false);
        check(t==Trail.HUNT,"正常接下委托");
        t=FirstHunt.hunted(t,true,true);
        check(t==Trail.DISGUISE,"人形近战击败僵尸");
        t=FirstHunt.spoken(t,Form.ZOMBIE,false,false);
        check(t==Trail.RETURN,"僵尸辨认暗号");
        check(FirstHunt.spoken(t,Form.HUMAN,false,true)==Trail.RETURN,"万灵谱形态不能领罗盘");
        check(FirstHunt.spoken(t,Form.HUMAN,true,false)==Trail.RETURN,"无空位不能领罗盘");
        t=FirstHunt.spoken(t,Form.HUMAN,true,true);
        check(t==Trail.DONE&&FirstHunt.spoken(t,Form.HUMAN,true,true)==t,"恢复人形后只结算一次");
        System.out.println("FirstHuntFormCheck OK "+tested);
    }
}
