package fanshen;

final class PathPower {
    static double step(int training){return training>=30?1.41:training>=5?.41:0;}
    static double speed(int training){return Math.min(training,100)/5*.015;}
    static double armor(int training,int pieces){
        double x=Math.min(100,training)/100.0;
        return pieces*5*x*x*x;
    }
    static double toughness(int training,int pieces){return training>=90?pieces*2:0;}
}
