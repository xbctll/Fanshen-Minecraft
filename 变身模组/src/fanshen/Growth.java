package fanshen;
import java.util.*;

final class Growth {
    final EnumSet<Form> respect=EnumSet.noneOf(Form.class), parts=respect.clone(), grafts=respect.clone();
    int training;
    static String part(Form f) {
        return switch(f) {
            case ZOMBIE -> "腐化臂";
            case WOLF -> "狼腱";
            case COW -> "厚皮";
            case SPIDER -> "蛛足";
            case CHICKEN -> "羽翼";
            case RABBIT -> "兔腿";
            case IRON_GOLEM -> "铁骨";
            default -> "";
        };
    }
    boolean graft(Form f) {
        return f!=Form.HUMAN && parts.remove(f) && grafts.add(f);
    }
    boolean offer(Form f,int count) {
        return f!=Form.HUMAN && count>=8 && respect.add(f);
    }
    double power(Form f) { return grafts.contains(f)?1:respect.contains(f)?0.25:0; }
    double damage(){return training/10*0.25+3*power(Form.ZOMBIE)+2*power(Form.IRON_GOLEM);}
    double armor(){return 5*power(Form.COW)+2*power(Form.SPIDER)+7*power(Form.IRON_GOLEM);}
    double speed(){return .25*power(Form.WOLF)+.12*power(Form.SPIDER);}
    double vertical(double y,boolean wall,boolean jump){
        if(wall) y=Math.max(y,power(Form.SPIDER)>0?.2*power(Form.SPIDER):y);
        if(jump && power(Form.RABBIT)>0) y=Math.max(y,.42+.23*power(Form.RABBIT));
        if(power(Form.CHICKEN)>0) y=Math.max(y,grafts.contains(Form.CHICKEN)?-.12:-.42);
        return y;
    }
    String encode(){
        StringJoiner out=new StringJoiner(",");
        out.add(""+training);
        for(Form f:Form.values()){
            if(respect.contains(f)) out.add("r"+f.id());
            if(parts.contains(f)) out.add("p"+f.id());
            if(grafts.contains(f)) out.add("g"+f.id());
        }
        return out.toString();
    }
    static Growth read(String s){
        Growth g=new Growth();
        for(String key:s.split(",")){
            if(key.matches("[0-9]{1,3}")) g.training=Math.min(100,Integer.parseInt(key));
            else if(key.length()>1){
                Form f=Form.read(key.substring(1));
                if(f==Form.HUMAN) continue;
                switch(key.charAt(0)){
                    case 'r' -> g.respect.add(f);
                    case 'p' -> g.parts.add(f);
                    case 'g' -> g.grafts.add(f);
                }
            }
        }
        g.parts.removeAll(g.grafts);
        return g;
    }
}
