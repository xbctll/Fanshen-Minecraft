package fanshen;

final class Deal {
    static boolean inRange(double square){ return square>=0 && square<=16; }
    static int mind(Growth g){ return 100-10*g.grafts.size(); }
    static boolean canGraft(Growth g,Form active,Form f){
        return active==Form.HUMAN && f!=Form.HUMAN && g.parts.contains(f) && !g.grafts.contains(f);
    }
    static String reward(Form f,boolean full){
        return switch(f){
            case HUMAN -> "恢复人形";
            case WOLF -> full?"移速 +25%":"移速 +6.25%";
            case COW -> full?"护甲 +5":"护甲 +1.25";
            case ZOMBIE -> full?"攻击 +3":"攻击 +0.75";
            case CHICKEN -> full?"羽翼缓降":"轻度缓降";
            case RABBIT -> full?"高跳":"轻度高跳";
            case IRON_GOLEM -> full?"攻击 +2  护甲 +7  抗退 +60%":"攻击 +0.5  护甲 +1.75  抗退 +15%";
            case SPIDER -> full?"攀墙  护甲 +2  移速 +12%":"慢攀  护甲 +0.5  移速 +3%";
        };
    }
}
