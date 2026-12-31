package fanshen.mine;

import java.util.UUID;

/** 每名角色一份临时连段。计数来自实际施法键；首次进服或载入旧档只记录基线。 */
final class RouteTiming {
    record Knock(long place,long tick,int taps){}
    static Knock tap(Knock old,long place,long tick){
        if(old==null||old.place!=place||tick<old.tick||old.taps>=3)return new Knock(place,tick,1);
        if(tick-old.tick<3)return old;
        return new Knock(place,tick,old.taps+1);
    }
    private static final long NONE=Long.MIN_VALUE;
    private int casts,loans,ice,phantom,hydra,queen;
    private long borrowed=NONE,formed=NONE,iced=NONE,hidden=NONE,breath=NONE,frozen=NONE;
    private long ranged=NONE,blocked=NONE,swung=NONE,ate=NONE,killed=NONE;
    private UUID rangedEnemy,shieldEnemy,meleeEnemy;
    private String lastItem,lastSpecies;
    private boolean primed;

    static boolean recent(long tick,long start,int limit){
        return start!=NONE&&tick>=start&&tick-start<=limit;
    }
    boolean observe(long tick,int casts,int loans,int ice,int phantom,int hydra,int queen){
        boolean paired=false;
        if(primed&&casts>=this.casts&&loans>=this.loans){
            if(casts>this.casts){
                formed=tick;
                paired=recent(tick,borrowed,400);
            }
            if(loans>this.loans){
                borrowed=tick;
                paired|=recent(tick,formed,400);
            }
            if(ice>this.ice)iced=tick;
            if(phantom>this.phantom)hidden=tick;
            if(hydra>this.hydra)breath=tick;
            if(queen>this.queen)frozen=tick;
        }
        this.casts=casts;this.loans=loans;this.ice=ice;this.phantom=phantom;
        this.hydra=hydra;this.queen=queen;primed=true;
        return paired;
    }
    void shoot(long tick,UUID target){ranged=tick;rangedEnemy=target;}
    void guard(long tick,UUID target){blocked=tick;shieldEnemy=target;}
    void meal(long tick){ate=tick;}
    boolean afterBlock(long now,UUID id){return id.equals(shieldEnemy)&&recent(now,blocked,60);}
    boolean afterShot(long now,UUID id){return id.equals(rangedEnemy)&&recent(now,ranged,100);}
    boolean fed(long now){return recent(now,ate,400);}
    boolean icy(long now){return recent(now,iced,80);}
    boolean ambush(long now){return recent(now,hidden,45);}
    boolean burning(long now){return recent(now,breath,100);}
    boolean frost(long now){return recent(now,frozen,80);}
    boolean loan(long now){return recent(now,borrowed,100);}
    boolean shifted(long now){return recent(now,formed,100);}
    boolean change(long tick,UUID id,String item){
        boolean combo=!item.isEmpty()&&id.equals(meleeEnemy)&&recent(tick,swung,80)
            &&tick>swung&&!lastItem.equals(item);
        swung=tick;meleeEnemy=id;lastItem=item;
        return combo;
    }
    boolean hunt(long tick,String species){
        boolean streak=recent(tick,killed,160)&&!species.equals(lastSpecies);
        killed=tick;lastSpecies=species;
        return streak;
    }
}
