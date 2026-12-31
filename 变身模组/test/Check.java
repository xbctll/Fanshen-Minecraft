package fanshen;
import java.util.UUID;
public class Check {
    static int count;
    static void test(boolean ok) { if(!ok) throw new AssertionError("失败 "+(count+1)); count++; }
    public static void main(String[] args) throws Exception {
        for(String name:new String[]{"fanshen.Kin","fanshen.Morph","fanshen.Visual","fanshen.FormsScreen","fanshen.FormsScreen$Page","fanshen.FormsScreen$Keys"}) {
            Class<?> c=Class.forName(name,false,Check.class.getClassLoader());
            test(c.getDeclaredMethods().length>0);
        }
        Progress p=Progress.decode("");
        test(p.active==Form.HUMAN);
        test(!p.choose(Form.WOLF));
        for(Form f:Form.values()) if(f!=Form.HUMAN) {
            test(p.unlock(f)); test(!p.unlock(f)); test(p.choose(f));
            p=Progress.decode(p.encode());
            test(p.active==f && p.known.contains(f));
        }
        test(p.known.size()==8);
        test(Form.CHICKEN.vertical(-2,false,false)==-0.12);
        test(Form.CHICKEN.vertical(1,false,false)==1);
        test(Form.SPIDER.vertical(-2,true,false)==0.2);
        test(Form.SPIDER.vertical(-2,false,false)==-2);
        test(Form.RABBIT.vertical(.42,false,true)==.65);
        test(Form.RABBIT.vertical(.42,false,false)==.42);
        test(Form.RABBIT.vertical(1,false,true)==1);
        Progress old=Progress.decode("wolf|human,zombie,wolf,spider,cow");
        test(old.active==Form.WOLF && old.known.size()==5);
        test(!old.choose(Form.CHICKEN));
        test(p.choose(Form.HUMAN));
        test(Progress.decode("wolf|cow").active==Form.HUMAN);
        test(Progress.decode("new|unknown").known.size()==1);
        test(Progress.decode("bad").active==Form.HUMAN);
        var view=new LocalAppearance();
        UUID a=UUID.randomUUID(),b=UUID.randomUUID();
        view.update(a,old);
        old.unlock(Form.CHICKEN);
        test(!view.known(a).contains(Form.CHICKEN));
        test(view.known(b).size()==1);
        view.publish(a,Form.SPIDER);
        test(view.lookup(b)==Form.HUMAN);
        view.publish(b,Form.COW);view.forget(a);
        test(view.lookup(a)==Form.HUMAN && view.lookup(b)==Form.COW);
        view.publish(b,Form.HUMAN);
        test(view.lookup(b)==Form.HUMAN);
        for(Form f:Form.values()){
            test(Form.read(f.id())==f);
            test(f.speed>=0 && f.armor>=0 && f.damage>=0);
        }
        test(Form.HUMAN.armor+Form.HUMAN.speed+Form.HUMAN.damage==0);
        test(Form.WOLF.speed>Form.SPIDER.speed);
        test(Form.COW.armor>Form.SPIDER.armor);
        test(Form.ZOMBIE.damage>0);
        var fresh=Progress.decode(p.encode());
        test(fresh.encode().equals(p.encode()));
        test(fresh.known!=p.known);
        Growth g=Growth.read("");
        test(!g.offer(Form.HUMAN,8));
        for(Form f:Form.values()) if(f!=Form.HUMAN){
            test(!g.offer(f,7));
            test(!g.graft(f));
            test(g.offer(f,8));
            test(!g.offer(f,8));
            test(g.power(f)==.25);
            g.parts.add(f);
            g=Growth.read(g.encode());
            test(g.graft(f));
            test(!g.graft(f));
            test(g.power(f)==1);
        }
        g=Growth.read(g.encode());
        test(g.grafts.size()==7 && g.parts.isEmpty());
        test(g.damage()==5 && g.armor()==14);
        test(g.vertical(-1,false,false)==-.12);
        test(g.vertical(-1,true,false)==.2);
        test(g.vertical(.42,false,true)==.65);
        test(Growth.read("999,pwolf,gwolf,runknown").training==100);
        test(Growth.read("0,pwolf,gwolf").parts.isEmpty());
        test(Growth.read("10").damage()==.25);
        test(Deal.inRange(16) && !Deal.inRange(16.01) && !Deal.inRange(Double.NaN));
        Growth preview=new Growth();
        for(Form f:Form.values()) if(f!=Form.HUMAN){
            test(!Deal.canGraft(preview,Form.HUMAN,f));
            preview.parts.add(f);
            test(!Deal.canGraft(preview,f,f));
            int before=Deal.mind(preview);
            test(Deal.canGraft(preview,Form.HUMAN,f));
            test(!Deal.reward(f,false).isBlank() && !Deal.reward(f,true).isBlank());
            test(Deal.mind(preview)==before && preview.parts.contains(f));
            test(preview.graft(f) && Deal.mind(preview)==before-10);
            test(!Deal.canGraft(preview,Form.HUMAN,f));
        }
        test(Deal.mind(preview)==30);
        System.out.println("通过 "+count+" 项核心断言");
    }
}
