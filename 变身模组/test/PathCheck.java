package fanshen;
public class PathCheck {
    public static void main(String[] args) throws Exception {
        Class.forName("fanshen.Homebound",false,PathCheck.class.getClassLoader()).getDeclaredMethods();
        for(int t=0;t<=100;t++){
            if(PathPower.speed(t)>.301 || PathPower.armor(t,0)!=0) throw new AssertionError();
            if((.6+PathPower.step(t)>=2)!=(t>=30)) throw new AssertionError();
            if(t>0 && PathPower.armor(t,4)<PathPower.armor(t-1,4)) throw new AssertionError();
        }
        if(PathPower.armor(50,4)!=2.5 || PathPower.armor(100,4)!=20 || PathPower.toughness(90,4)!=8) throw new AssertionError();
        System.out.println("101 training stages OK");
    }
}
