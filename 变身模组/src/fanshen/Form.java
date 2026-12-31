package fanshen;

import java.util.*;
import java.util.concurrent.ConcurrentHashMap;

enum Form {
    HUMAN("人形",0,0,0), ZOMBIE("僵尸",3,0,0),
    WOLF("狼",0,0.25,0), SPIDER("蜘蛛",0,0.12,2), COW("牛",0,0,5),
    RABBIT("兔子",0,0,0), CHICKEN("鸡",0,0,0), IRON_GOLEM("铁傀儡",2,0,7);
    double vertical(double y,boolean wall,boolean jump) {
        if(this==SPIDER && wall) return Math.max(y,0.2);
        if(this==CHICKEN) return Math.max(y,-0.12);
        if(this==RABBIT && jump) return Math.max(y,0.65);
        return y;
    }

    final String title;
    final double damage, speed, armor;
    Form(String title,double damage,double speed,double armor) {
        this.title=title; this.damage=damage; this.speed=speed; this.armor=armor;
    }
    String id() { return name().toLowerCase(Locale.ROOT); }
    static Form read(String value) {
        for (Form f:values()) if(f.id().equals(value)) return f;
        return HUMAN;
    }
}

final class Progress {
    final EnumSet<Form> known=EnumSet.of(Form.HUMAN);
    Form active=Form.HUMAN;
    boolean unlock(Form f) { return known.add(f); }
    boolean choose(Form f) {
        if(!known.contains(f)) return false;
        active=f;
        return true;
    }
    String encode() {
        StringJoiner ids=new StringJoiner(",");
        for(Form f:known) ids.add(f.id());
        return active.id()+"|"+ids;
    }
    static Progress decode(String data) {
        Progress p=new Progress();
        String[] parts=data.split("[|]",-1);
        if(parts.length==2) {
            for(String id:parts[1].split(",")) p.unlock(Form.read(id));
            p.choose(Form.read(parts[0]));
        }
        return p;
    }
}

// 只传递外观快照。将来可由网络消息替换本机传递实现。
interface Appearance {
    void publish(UUID player,Form form);
    void update(UUID id,Progress p);
    Set<Form> known(UUID id);
    Form lookup(UUID player);
    void forget(UUID player);
}
final class LocalAppearance implements Appearance {
    private final Map<UUID,Set<Form>> unlocked=new ConcurrentHashMap<>();
    public void update(UUID id,Progress p) { unlocked.put(id,Set.copyOf(p.known)); }
    public Set<Form> known(UUID id) { return unlocked.getOrDefault(id,Set.of(Form.HUMAN)); }
    private final Map<UUID,Form> forms=new ConcurrentHashMap<>();
    public void publish(UUID id,Form f) {
        if(f==Form.HUMAN) forms.remove(id); else forms.put(id,f);
    }
    public Form lookup(UUID id) { return forms.getOrDefault(id,Form.HUMAN); }
    public void forget(UUID id) { unlocked.remove(id); forms.remove(id); }
}
