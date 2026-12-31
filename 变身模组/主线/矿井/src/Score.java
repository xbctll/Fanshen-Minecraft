package fanshen.mine;

import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.registries.*;
import java.util.*;

@Mod.EventBusSubscriber(modid="fanshen_mine",bus=Mod.EventBusSubscriber.Bus.MOD)
public final class Score {
    static final List<String> NAMES=List.of("roar","signal","stamp","chapter","throne","wilds","hunt","twilight","lantern","palace");
    static final Map<String,SoundEvent> SOUNDS=new HashMap<>();
    @SubscribeEvent public static void registerTracks(RegisterEvent e){
        for(String name:NAMES){
            var id=new ResourceLocation("fanshen_mine",name);
            e.register(ForgeRegistries.Keys.SOUND_EVENTS,id,()->{
                var event=SoundEvent.m_262824_(id);SOUNDS.put(name,event);return event;
            });
        }
    }
    static void cue(ServerPlayer p,String name,float pitch){
        SoundEvent sound=SOUNDS.get(name);
        if(sound==null)return;
        boolean reward="stamp".equals(name)||"chapter".equals(name);
        p.m_6330_(sound,reward?SoundSource.PLAYERS:SoundSource.HOSTILE,reward?.6F:.75F,pitch);
    }
}
