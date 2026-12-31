package fanshen.mine;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/** 仅由服务端读写。每人每处阵地独立计时，离线后不保留。 */
final class RealmRest {
    private static final int REALMS=5,SITES=6,COURT=5;
    private final Map<UUID,Win[]> players=new HashMap<>();

    private static final class Win {
        final long tick;
        long last;
        Win(long now){tick=last=now;}
    }

    private static int slot(int realm,int site){
        return realm>=0&&realm<REALMS&&site>=0&&site<SITES?realm*SITES+site:-1;
    }

    long remaining(UUID id,int realm,int site,long now){
        int i=slot(realm,site);
        Win[] wins=players.get(id);
        if(i<0||wins==null||wins[i]==null)return 0;
        Win win=wins[i];
        // 先排除时钟回退，再算已过刻数，避免在长整型上限附近加出负的截止时间。
        if(now>=win.last){
            long elapsed=now-win.tick;
            int duration=site==COURT?360:120;
            if(elapsed<duration){
                win.last=now;
                return duration-elapsed;
            }
        }
        // 过期或回退的记录不能在时钟恢复后再次拦截，也不影响别处阵地。
        wins[i]=null;
        return 0;
    }

    void won(UUID id,int realm,int site,long now){
        int i=slot(realm,site);
        if(id==null||i<0||now<0)return;
        players.computeIfAbsent(id,k->new Win[REALMS*SITES])[i]=new Win(now);
    }

    void remove(UUID id){players.remove(id);}
    void clear(){players.clear();}
    int size(){return players.size();}
}
