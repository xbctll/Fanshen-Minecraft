package fanshen;

public class ReleaseCheck {
    static int count;
    static void verify(boolean ok){ if(!ok)throw new AssertionError(count); count++; }
    public static void main(String[] args){
        Form[] forms=Form.values();
        verify(forms.length==8);
        for(int flags=0;flags<16384;flags++){
            Growth g=new Growth();
            for(int i=0;i<7;i++){
                Form f=forms[i+1];
                if((flags&(1<<i))!=0){
                    verify(!g.offer(f,7));
                    verify(g.offer(f,8));
                    verify(!g.offer(f,16));
                }
                if((flags&(128<<i))!=0){
                    g.parts.add(f);
                    verify(!Deal.canGraft(g,f,f));
                    verify(Deal.canGraft(g,Form.HUMAN,f));
                    verify(g.graft(f));
                    verify(!g.graft(f));
                }
            }
            Growth copy=Growth.read(g.encode());
            verify(copy.encode().equals(g.encode()));
            verify(Deal.mind(copy)==100-10*Integer.bitCount(flags>>7));
            for(int i=0;i<7;i++)
                verify(copy.power(forms[i+1])==((flags&(128<<i))!=0?1:(flags&(1<<i))!=0?.25:0));
            verify(copy.armor()<=14 && copy.damage()<=5 && copy.speed()<=.37);
        }
        for(int mask=0;mask<128;mask++){
            Progress p=new Progress();
            for(int i=0;i<7;i++) if((mask&(1<<i))!=0) p.unlock(forms[i+1]);
            for(Form f:forms){
                Form prev=p.active;
                boolean allowed=p.known.contains(f);
                verify(p.choose(f)==allowed);
                var restored=Progress.decode(p.encode());
                verify(restored.active==(allowed?f:prev));
                verify(restored.known.equals(p.known));
            }
        }
        System.out.println("Release assertions: "+count);
    }
}
