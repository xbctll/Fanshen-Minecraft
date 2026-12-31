package fanshen.mine;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.level.block.Blocks;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;
import net.minecraftforge.eventbus.api.*;
import net.minecraftforge.fml.common.Mod;
import static fanshen.mine.Mine.*;

@Mod.EventBusSubscriber(modid="fanshen_mine")
public final class BattleData {
    static final String SEALS="fanshen.battle.seals", HIDE="fanshen.battle.hide", QUIET="fanshen.battle.quiet";
    record Snapshot(int path,int ore,int seals,int mask,String[] styles,String[] hunt,String[] relics,
                    String[] names,String[][] details,boolean hud,boolean notice){}
    private static final String[] STYLES={
        "肉身  盾挡后回击同一怪物，获得抗性",
        "血肉  潜行起手，站起再击同一怪物回血",
        "追击蓄两格势，连续命中也能蓄势",
        "三格满后疾跑攻击：肉身震退，血肉汲取"
    };
    static Snapshot snapshot(ServerPlayer p){
        String[] names=Arsenal.names();
        String[][] details=new String[names.length][];
        for(int i=0;i<names.length;i++)details[i]=Arsenal.detail(i);
        int path=Delve.path(p);
        return new Snapshot(path<7?0:path,get(p,Delve.ORE),get(p,SEALS),Relics.mask(p),
            STYLES,HuntBoard.lines(p),Relics.lines(p),names,details,get(p,HIDE)==0,get(p,QUIET)==0);
    }
    static String act(ServerPlayer p,int command){
        if(!p.m_6084_()||p.m_5833_())return "角色不可用";
        if(command==20||command==21){
            String key=command==20?HIDE:QUIET;
            int value=get(p,key)==0?1:0;
            put(p,key,value);
            return (command==20?"战斗状态条":"追猎提示")+(value==0?"已开启":"已关闭");
        }
        if(command>=10&&command<=15)return Arsenal.craft(p,command-10);
        if(command!=7&&command!=8)return "未知打法";
        if(Delve.path(p)==command)return "当前已使用此打法";
        int phase=get(p,Delve.PHASE);
        if(phase>0&&phase<7)return "本趟矿井未结束，结算后可切换";
        if(BattleFlow.busy(p))return "脱离战斗 4 秒后再切换";
        put(p,Delve.PATH,command);
        fights.remove(p.m_20148_());
        BattleFlow.clear(p);
        return command==7?"已切换：肉身 · 盾反":"已切换：血肉 · 追击";
    }
    @SubscribeEvent(priority=EventPriority.HIGHEST)
    public static void smith(PlayerInteractEvent.RightClickBlock e){
        var p=e.getEntity();
        if(p.m_5833_()||!p.m_6144_()||e.getHand()!=InteractionHand.MAIN_HAND||!e.getItemStack().m_41619_()
          ||Shaft.inside(p.m_9236_())||!p.m_9236_().m_8055_(e.getPos()).m_60713_(Blocks.f_50625_))return;
        e.setCanceled(true);
        e.setCancellationResult(InteractionResult.SUCCESS);
        if(p instanceof ServerPlayer server)BattleBridge.open(server,e.getPos());
    }
}
