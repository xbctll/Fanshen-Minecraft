package fanshen.mine;

import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.sounds.AbstractTickableSoundInstance;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.resources.ResourceKey;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.Level;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.ClientPlayerNetworkEvent;
import net.minecraftforge.client.event.sound.PlaySoundEvent;
import net.minecraftforge.client.event.sound.SoundEngineLoadEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import static fanshen.mine.MusicPlan.*;

@Mod.EventBusSubscriber(modid="fanshen_mine",value=Dist.CLIENT)
public final class CourtMusic {
    private static final MusicPlan plan=new MusicPlan();
    private static ResourceKey<Level> world;
    private static Zone zone;
    private static Voice playing;
    private static volatile boolean live,reloaded;

    private static final class Voice extends AbstractTickableSoundInstance {
        Voice(SoundEvent sound){
            super(sound,SoundSource.MUSIC,RandomSource.m_216327_());
            f_119578_=plan.current().loop();
            f_119580_=SoundInstance.Attenuation.NONE;
            f_119582_=true;
            f_119573_=plan.volume();
        }
        @Override public void m_7788_(){f_119573_=plan.volume();}
        void finish(){m_119609_();}
    }

    @Mod.EventBusSubscriber(modid="fanshen_mine",value=Dist.CLIENT,bus=Mod.EventBusSubscriber.Bus.MOD)
    public static final class Engine {
        // 加载事件不碰世界或通道。让客户端下一刻收掉旧引擎的引用。
        @SubscribeEvent public static void load(SoundEngineLoadEvent e){reloaded=true;}
    }
    private static void stop(Minecraft mc){
        live=false;
        if(playing!=null){
            playing.finish();
            mc.m_91106_().m_120399_(playing);
            playing=null;
        }
    }
    private static void clear(Minecraft mc){
        stop(mc);world=null;zone=null;plan.reset();
    }
    @SubscribeEvent public static void leave(ClientPlayerNetworkEvent.LoggingOut e){
        clear(Minecraft.m_91087_());
    }
    @SubscribeEvent(priority=EventPriority.LOWEST)
    public static void vanilla(PlaySoundEvent e){
        if(!live||reloaded)return;
        var sound=e.getSound();
        if(sound!=null&&sound.m_8070_()==SoundSource.MUSIC&&"minecraft".equals(sound.m_7904_().m_135827_()))
            e.setSound(null);
    }

    private static Zone region(Level level){
        if(VoidArena.here(level))return Zone.SUMMIT;
        if(Shaft.inside(level))return Zone.MINE;
        String id=level.m_46472_().m_135782_().toString();
        if("twilightforest:twilight_forest".equals(id))return Zone.FOREST;
        return Realms.index(id)>=0?Zone.REALM:Zone.LAND;
    }
    @SubscribeEvent public static void music(TickEvent.ClientTickEvent e){
        if(e.phase!=TickEvent.Phase.END)return;
        var mc=Minecraft.m_91087_();
        if(reloaded){reloaded=false;clear(mc);}
        var p=mc.f_91074_;
        if(p==null||mc.m_91092_()==null||!p.m_6084_()||p.m_5833_()){
            if(world!=null)clear(mc);
            return;
        }
        var level=p.m_9236_();
        if(world!=level.m_46472_()){
            plan.move();world=level.m_46472_();zone=region(level);
        }
        // 只读服务器已发布的并发快照。空王座、战后题签和胜利后的星庭都不算战斗。
        var id=p.m_20148_();
        Track cue=zone.select(zone==Zone.REALM&&Realms.crowned(id),
                              zone==Zone.SUMMIT&&VoidArena.skies.containsKey(id));
        var options=mc.f_91066_;
        boolean enabled=audible(options.m_92147_(SoundSource.MASTER),options.m_92147_(SoundSource.MUSIC));
        var sounds=mc.m_91106_();
        boolean active=playing!=null&&sounds.m_120403_(playing);
        switch(plan.tick(cue,enabled,mc.m_91104_(),active)){
            case STOP -> stop(mc);
            case START -> {
                var music=mc.m_91397_();
                if(!cue.loop()&&music.m_120187_(mc.m_91107_())&&plan.yieldToVanilla())return;
                var sound=Score.SOUNDS.get(cue.id);
                if(sound==null)return;
                playing=new Voice(sound);
                sounds.m_120367_(playing);
                // 音轨缺失、通道不足或播放被其他模组拒绝时，不打断已有背景音乐。
                live=sounds.m_120403_(playing);
                if(live)music.m_120186_();
            }
            case KEEP -> {}
        }
    }
}
