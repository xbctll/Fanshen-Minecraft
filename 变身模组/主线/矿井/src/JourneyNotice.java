package fanshen.mine;

import java.util.HashMap;
import java.util.UUID;

/** 只在真实结算时送出一张回执。客户端不推断奖励，也不回写角色。 */
final class JourneyNotice {
    enum Kind { TASK, PARCEL, CHAPTER }
    static final String REALMS="苔潮列岛、悬霜天脊已开";
    private static final int MAX_AGE=240; // 含让位时间，最多保留十二秒游戏时间。

    record Event(int id,Kind kind,int count,int xp,long tick){
        Event {
            if(id<0||id>=Trails.BASE+Trails.PER*11*Trails.SIZE||count<1||xp<0)
                throw new IllegalArgumentException("无效的远征回执");
        }
        boolean chapter(){return kind==Kind.CHAPTER;}
        int duration(){return chapter()?80:kind==Kind.PARCEL?58:43;}
        String title(){
            if(chapter())return JourneyData.CHAPTERS[id/6]+" · 主线已过";
            if(kind==Kind.PARCEL)return Trails.ROUTES.get(Trails.route(id)).name();
            return JourneyData.GRAPH.get(id).name();
        }
        String note(){
            if(kind==Kind.PARCEL)return "补给可领 · "+Trails.prize(Trails.route(id));
            if(id==22)return REALMS;
            return (count==1?"经验 +":"共 "+count+" 项 · 经验 +")+xp;
        }
    }

    // 发奖与绘制分属两个线程。只在换回执或恢复显示时分配事件，同刻重复绘制不推进计时。
    private static final class Pending {
        final long posted;
        long observed,hidden=-1;
        Event event;
        Pending(Event event){this.event=event;posted=observed=event.tick();}
        boolean expired(long now){
            return now-posted>=MAX_AGE||(hidden<0?now:hidden)-event.tick()>=event.duration();
        }
        void resume(long now){
            if(hidden>=0&&now>hidden)
                event=new Event(event.id(),event.kind(),event.count(),event.xp(),event.tick()+(now-hidden));
            hidden=-1;
        }
    }
    private static final HashMap<UUID,Pending> latest=new HashMap<>();
    static Event visible(UUID player,long tick){return visible(player,tick,true);}
    static synchronized Event visible(UUID player,long tick,boolean allowed){
        var pending=latest.get(player);
        if(pending==null||tick<pending.observed)return null;
        if(pending.expired(tick)){latest.remove(player);return null;}
        pending.observed=tick;
        if(!allowed){
            if(pending.hidden<0)pending.hidden=tick;
            return null;
        }
        if(pending.hidden>=0)pending.resume(tick);
        return pending.event;
    }
    static synchronized String post(UUID player,Event fresh){
        var prior=latest.get(player);
        if(prior!=null&&prior.expired(fresh.tick()))prior=null;
        if(prior!=null){
            // 让位不降低优先级。合并只看服务端结算间隔，不能把久候的回执当作刚发出的新消息。
            var old=prior.event;
            long gap=fresh.tick()-prior.posted;
            if(gap<0||old.kind().ordinal()>fresh.kind().ordinal())return "";
            if(old.kind()==fresh.kind()&&gap<=12){
                int lead=old.chapter()||old.id()==22?old.id():fresh.id();
                prior.event=new Event(lead,old.kind(),old.count()+fresh.count(),old.xp()+fresh.xp(),old.tick());
                return "";
            }
        }
        var pending=new Pending(fresh);
        if(prior!=null&&prior.hidden>=0)pending.hidden=fresh.tick();
        latest.put(player,pending);
        return fresh.chapter()?"chapter":"stamp";
    }
    static synchronized void claimed(UUID player,int route){
        var current=latest.get(player);
        if(current!=null&&current.event.kind()==Kind.PARCEL&&Trails.route(current.event.id())==route)
            latest.remove(player);
    }
    static Event make(int main,int parcel,int last,int count,int xp,long tick){
        if(main>=0&&main<Trails.BASE&&main%6==5)return new Event(main,Kind.CHAPTER,count,xp,tick);
        if(main==22)return new Event(main,Kind.TASK,count,xp,tick);
        if(parcel>=Trails.BASE)return new Event(parcel,Kind.PARCEL,count,xp,tick);
        return new Event(main>=0?main:last,Kind.TASK,count,xp,tick);
    }
    static synchronized void remove(UUID player){latest.remove(player);}
    static synchronized void clear(){latest.clear();}
    private JourneyNotice(){}
}
