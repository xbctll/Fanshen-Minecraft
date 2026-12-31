package fanshen;
public class TrailCheck {
    static int count;
    static void check(boolean ok){ if(!ok) throw new AssertionError(count); count++; }
    public static void main(String[] args) throws Exception {
        for(String n:new String[]{"FirstHunt","Journal","Journal$Keys"})
            check(Class.forName("fanshen."+n,false,TrailCheck.class.getClassLoader()).getDeclaredMethods().length>0);
        check(Trail.read("")==Trail.START);
        check(Trail.read("unknown")==Trail.DONE);
        for(Trail t:Trail.values()) for(Form f:Form.values()){
            check(Trail.read(t.name())==t);
            for(boolean a:new boolean[]{false,true}) {
                Trail u=t.talk(f,a);
                boolean advance=(t==Trail.START && f==Form.HUMAN)||(t==Trail.DISGUISE && f==Form.ZOMBIE)||
                    (t==Trail.RETURN && a && f==Form.HUMAN);
                check(u.ordinal()==t.ordinal()+(advance?1:0));
                for(boolean b:new boolean[]{false,true})
                    check(t.kill(f,a,b).ordinal()==t.ordinal()+((t==Trail.HUNT && f==Form.HUMAN && a && b)?1:0));
            }
        }
        var t=Trail.START.talk(Form.HUMAN,true).kill(Form.HUMAN,true,true).talk(Form.ZOMBIE,true);
        check(t.talk(Form.HUMAN,false)==Trail.RETURN);
        t=Trail.read(t.name()).talk(Form.HUMAN,true);
        check(t==Trail.DONE && t.talk(Form.HUMAN,true)==t);
        System.out.println("Trail assertions: "+count);
    }
}
