package fanshen.mine;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraftforge.registries.ForgeRegistries;
import static fanshen.mine.Delve.*;
import static fanshen.mine.Mine.*;

/** 废轨铜匣。未答完的节拍只属于本趟。解锁与实际领取分开，满包不丢失。 */
final class CopperGallery {
    static final String CLAIMED=ROOT+"echo.opened",PENDING=ROOT+"echo.pending";
    private static final Map<UUID,TrackEcho> playing=new HashMap<>();
    private static final Map<UUID,Cue> visible=new ConcurrentHashMap<>();
    private static final double CX=-10.5,CY=30,CZ=17.5;
    record Cue(int lit,int beat,int total,int progress,boolean full){}
    private static final Cue RESERVED=new Cue(-1,0,0,0,true);

    static Cue cue(UUID id){return visible.get(id);}
    static boolean busy(ServerPlayer p){return visible.containsKey(p.m_20148_());}
    static boolean here(BlockPos at){return key(at)>=0;}
    static int key(BlockPos at){
        return TrackEcho.index(at.m_123341_(),at.m_123342_(),at.m_123343_());
    }
    static void clear(ServerPlayer p){
        UUID id=p.m_20148_();
        playing.remove(id);visible.remove(id);
    }
    static void stop(){playing.clear();visible.clear();}

    private static void ring(ServerPlayer p,int key,boolean echo){
        var sound=ForgeRegistries.SOUND_EVENTS.getValue(new ResourceLocation("minecraft",
            echo?"block.amethyst_block.chime":"block.copper.hit"));
        if(sound!=null)p.m_6330_(sound,SoundSource.BLOCKS,.8f,.68f+.24f*key);
    }
    private static void spark(ServerPlayer p,int key,boolean bright){
        p.m_284548_().m_8624_(p,ParticleTypes.f_175830_,false,-13.5+key*2,31.13,19.23,
            bright?9:2,.12,.1,.09,.006);
    }
    static void touch(ServerPlayer p,BlockPos at){
        int key=key(at);
        if(key<0||!Shaft.inside(p.m_9236_())||!p.m_6084_()||p.m_5833_()||p.m_7500_()
            ||p.m_20275_(at.m_123341_()+.5,30.5,19.5)>25
            ||!"minecraft:raw_copper_block".equals(Shaft.block(p.m_9236_(),at)))return;
        if(get(p,CLAIMED)!=0){say(p,"铜匣已经空了。",true);return;}
        if(get(p,PENDING)>0){collect(p,key);return;}
        int run=get(p,RUN),phase=get(p,PHASE);
        if(!TrackEcho.eligible(phase,run,false)){
            say(p,phase==0||phase==7?"回制图台开新一趟，清掉第一采场的守卫。":"先清掉第一采场的守卫。",true);return;
        }
        long now=p.m_9236_().m_46467_();
        TrackEcho echo=playing.get(p.m_20148_());
        if(echo==null||echo.stale(run,now)){
            echo=new TrackEcho(run,get(p,SEED),now);
            playing.put(p.m_20148_(),echo);
            say(p,"铜匣响了。等铜壁亮完，照顺序右击粗铜块。",false);
            display(p,echo,now);
            return;
        }
        switch(echo.press(key,now)){
            case IGNORED -> { }
            case MISS -> {
                say(p,"有一声没对上。再听一遍。",false);
                display(p,echo,now);
            }
            case NEXT -> {
                say(p,"匣盖松了。再听四声。",false);
                display(p,echo,now);
            }
            case RIGHT -> {ring(p,key,false);spark(p,key,false);display(p,echo,now);}
            case WON -> {
                clear(p);
                put(p,PENDING,1);
                collect(p,key);
            }
        }
    }

    private static void collect(ServerPlayer p,int key){
        if(!CopperParcel.deliver(p.m_150109_())){
            if(visible.put(p.m_20148_(),RESERVED)!=RESERVED)
                say(p,"铜匣开了。东西先留在里面，背包腾好后再点粗铜块。",false);
            return;
        }
        put(p,CLAIMED,1);put(p,PENDING,0);
        clear(p);
        ring(p,key,true);
        for(int i=0;i<4;i++)spark(p,i,true);
        say(p,"匣里有一把望远镜，镜筒上还黏着浆果汁。\n§e发光浆果 ×1　紫水晶碎片 ×4　望远镜 ×1",false);
    }

    static void tick(ServerPlayer p){
        UUID id=p.m_20148_();
        TrackEcho echo=playing.get(id);
        long now=p.m_9236_().m_46467_();
        if(echo==null){
            if(visible.get(id)==RESERVED&&p.m_20275_(CX,CY,CZ)>64)visible.remove(id);
            if(now%36==0&&p.m_20275_(CX,CY,CZ)<=36&&get(p,CLAIMED)==0&&
                (get(p,PENDING)>0||TrackEcho.eligible(get(p,PHASE),get(p,RUN),false)))spark(p,3,false);
            return;
        }
        if(!TrackEcho.eligible(get(p,PHASE),get(p,RUN),get(p,CLAIMED)!=0)
           ||p.m_20275_(CX,CY,CZ)>64){
            clear(p);return;
        }
        if(echo.stale(get(p,RUN),now)){
            clear(p);say(p,"回声散了。再敲一次粗铜块。",true);return;
        }
        if(echo.justStarted(now))return;
        long offset=now-echo.ready();
        if(offset<=0&&offset%TrackEcho.BEAT==0)display(p,echo,now);
        else if(offset<0&&offset%4==0)spark(p,echo.cue(now),false);
    }
    static Cue snapshot(TrackEcho echo,long now){
        int lit=echo.cue(now),total=echo.round()+2;
        return new Cue(lit,lit<0?0:total+1-(int)((echo.ready()-now+TrackEcho.BEAT-1)/TrackEcho.BEAT),total,echo.progress(),false);
    }
    private static void display(ServerPlayer p,TrackEcho echo,long now){
        var cue=snapshot(echo,now);
        visible.put(p.m_20148_(),cue);
        if(cue.lit()>=0){spark(p,cue.lit(),true);ring(p,cue.lit(),true);}
    }
    private CopperGallery(){}
}
