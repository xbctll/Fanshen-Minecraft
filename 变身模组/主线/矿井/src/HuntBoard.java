package fanshen.mine;

import java.util.Set;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.entity.monster.Monster;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.eventbus.api.*;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.registries.ForgeRegistries;

import static fanshen.mine.Mine.*;

@Mod.EventBusSubscriber(modid="fanshen_mine")
public final class HuntBoard {
    static final String PREFIX="fanshen.battle.hunt.",STEPS=PREFIX+"steps",ROUND=PREFIX+"round",LAST=PREFIX+"last";
    private static final Set<String> LEADERS=Set.of(
        "fanshen_mine:dragon_emperor","minecraft:ender_dragon","minecraft:wither","minecraft:elder_guardian","minecraft:warden",
        "cataclysm:ancient_remnant","cataclysm:the_harbinger","cataclysm:maledictus","cataclysm:the_leviathan",
        "cataclysm:scylla","cataclysm:netherite_monstrosity","cataclysm:ignis","cataclysm:ender_guardian",
        "twilightforest:naga","twilightforest:hydra","twilightforest:ur_ghast","twilightforest:snow_queen","twilightforest:minoshroom",
        "meetyourfight:swampjaw","meetyourfight:bellringer","meetyourfight:dame_fortuna","meetyourfight:rosalyne");
    static String[] lines(ServerPlayer p){
        int points=get(p,STEPS);
        return new String[]{"追猎 "+(get(p,ROUND)+1)+"  ·  "+points+" / 12    战印 "+get(p,BattleData.SEALS),
                "野怪近战 +1，换种再 +1，首领 +6",
                "每 4 点得 1 矿心，满 12 点得战印和经验"};
    }
    static int gain(boolean boss,boolean field,boolean melee,boolean changed){
        if(boss)return 6;
        return field&&melee?(changed?2:1):0;
    }
    @SubscribeEvent(priority=EventPriority.LOWEST)
    public static void trophy(LivingDeathEvent e){
        if(!(e.getSource().m_7639_() instanceof ServerPlayer p)||!p.m_6084_()||p.m_5833_()||e.getEntity().m_7307_(p))return;
        var target=e.getEntity();
        // 界主以普通生物为原型。等据点确认归属后再结算，避免先被当成野怪。
        if(target.getPersistentData().m_128441_(Realms.CROWN))return;
        String key=String.valueOf(ForgeRegistries.ENTITY_TYPES.getKey(target.m_6095_()));
        boolean boss=LEADERS.contains(key)||QuarryBoss.isForeman(target);
        if(!boss&&(!(target instanceof Monster)||Shaft.inside(p.m_9236_())))return;
        var tag=p.getPersistentData().m_128469_(net.minecraft.world.entity.player.Player.PERSISTED_NBT_TAG);
        String prev=tag.m_128461_(LAST);
        int more=gain(boss,true,e.getSource().m_276093_(DamageTypes.f_268464_)&&e.getSource().m_7640_()==p,
                !prev.isEmpty()&&!prev.equals(key));
        award(p,target.getPersistentData(),key,more,boss);
    }
    static boolean claim(net.minecraft.nbt.CompoundTag target,int points){
        if(points<=0||target.m_128441_(PREFIX+"counted"))return false;
        target.m_128379_(PREFIX+"counted",true);
        return true;
    }
    static void award(ServerPlayer p,net.minecraft.nbt.CompoundTag target,String key,int more,boolean boss){
        if(!claim(target,more))return;
        var tag=p.getPersistentData().m_128469_(net.minecraft.world.entity.player.Player.PERSISTED_NBT_TAG);
        if(!boss){
            tag.m_128359_(LAST,key);
            p.getPersistentData().m_128365_(net.minecraft.world.entity.player.Player.PERSISTED_NBT_TAG,tag);
        }
        int before=get(p,STEPS), total=before+more, ore=total/4-before/4;
        put(p,STEPS,total%12);
        if(ore>0)put(p,Delve.ORE,get(p,Delve.ORE)+ore);
        if(total>=12){
            put(p,ROUND,get(p,ROUND)+1);
            put(p,BattleData.SEALS,get(p,BattleData.SEALS)+1);
            p.m_6756_(30);
        }
        if(get(p,BattleData.QUIET)==0&&(total>=12||ore>0||boss))
            p.m_5661_(Component.m_237113_("§6追猎 +"+more+"  §f"+(total%12)+"/12"+(ore>0?"  §b矿心 +"+ore:"")+
                    (total>=12?"  §e战印 +1  经验 +30":"")),false);
    }
}
