package fanshen.kit;

import java.util.Iterator;
import java.util.function.IntFunction;
import java.util.function.IntPredicate;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameRules;
import net.minecraftforge.common.util.FakePlayer;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.event.entity.living.LivingDropsEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(modid = "fanshen_kit")
public final class Recovery {
    private Recovery() {
    }

    private static boolean eligible(ServerPlayer p, CompoundTag t, ItemStack s) {
        if (s.m_41619_() || !t.m_128471_(Kit.KEY+".network")) return false;
        var n = s.m_41783_();
        if (n == null) return false;
        boolean owner = p.m_20148_().toString().equals(n.m_128461_("FanshenOwner"));
        boolean bound = "minecraft:overworld".equals(n.m_128461_("Dimension"))
            && axis(t,n,"x","NodeX") && axis(t,n,"y","NodeY") && axis(t,n,"z","NodeZ");
        return ReturnRule.take(false, s.m_41720_()==Kit.stack("refinedstorageaddons:creative_wireless_crafting_grid").m_41720_(),
            bound, owner, s.m_41613_());
    }
    private static boolean axis(CompoundTag t, CompoundTag n, String suffix, String node) {
        String k=Kit.KEY+"."+suffix;
        return t.m_128425_(k,3) && n.m_128425_(node,3) && n.m_128451_(node)==t.m_128451_(k);
    }

    // 仅在有本地主人的内置服启用。原版负责复制装备、物品和三项经验，世界正常保存时一并保存规则。
    private static void keepInventory(ServerPlayer player) {
        var server = player.m_20194_();
        if (server == null || server.m_6982_() || !server.m_129792_() || player instanceof FakePlayer) return;
        enable(server.m_129900_(), server);
    }

    static void enable(GameRules rules, MinecraftServer server) {
        var keep = rules.m_46170_(GameRules.f_46133_);
        if (!keep.m_46223_()) keep.m_46246_(true, server);
    }

    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public static void onDeath(LivingDeathEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) keepInventory(player);
    }

    @SubscribeEvent(priority = EventPriority.HIGH)
    public static void onLivingDrops(LivingDropsEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer player)) {
            return;
        }
        // 保留物品时原件仍随玩家重生，不能再从模组产生的掉落中登记一份。
        if (player.m_9236_().m_46469_().m_46207_(GameRules.f_46133_)) return;
        CompoundTag t = Kit.data(player);
        String key = Kit.KEY + ".pending";
        if (t.m_128441_(key)) {
            return;
        }
        Iterator<ItemEntity> it = event.getDrops().iterator();
        while (it.hasNext()) {
            ItemStack stack = it.next().m_32055_();
            if (!eligible(player, t, stack)) {
                continue;
            }
            var saved = stack.m_41739_(new CompoundTag());
            it.remove();
            t.m_128365_(key, saved);
            Kit.save(player, t);
            return;
        }
    }

    @SubscribeEvent
    public static void onPlayerRespawn(PlayerEvent.PlayerRespawnEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            giveBack(player);
        }
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void onPlayerLoggedIn(PlayerEvent.PlayerLoggedInEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            keepInventory(player);
            giveBack(player);
        }
    }

    static final int HELD = -2, CONFLICT = -3;

    // 旧终端没有独立编号。基站相同只证明绑定相同，只有完整物品记录相同才消除待返。
    static int destination(int size, CompoundTag pending, IntFunction<CompoundTag> bound, IntPredicate vacant) {
        boolean conflict = false;
        for (int i = 0; i < size; i++) {
            CompoundTag existing = bound.apply(i);
            if (existing == null) continue;
            if (pending.equals(existing)) return HELD;
            conflict = true;
        }
        if (conflict) return CONFLICT;
        boolean[] empty = new boolean[Math.min(36, size)];
        for (int i = 0; i < empty.length; i++) empty[i] = vacant.test(i);
        return ReturnRule.slot(-1, empty);
    }

    private static void giveBack(ServerPlayer player) {
        CompoundTag t = Kit.data(player);
        String key = Kit.KEY + ".pending";
        if (!t.m_128441_(key)) {
            return;
        }
        CompoundTag pending = t.m_128469_(key);
        ItemStack stack = ItemStack.m_41712_(pending);
        if (!player.m_6084_() || !eligible(player,t,stack)) return;
        Inventory inventory = player.m_150109_();
        int slot = destination(inventory.m_6643_(), pending, i -> {
            ItemStack existing = inventory.m_8020_(i);
            return existing.m_41720_() == stack.m_41720_() && eligible(player, t, existing)
                ? existing.m_41739_(new CompoundTag()) : null;
        }, i -> inventory.m_8020_(i).m_41619_());
        if (slot == HELD) {
            t.m_128473_(key);
            Kit.save(player, t);
            return;
        }
        if (slot == CONFLICT) {
            Kit.tell(player,"身上已有同一基站的终端，另一台的记录不同，仍在保管。");
            return;
        }
        if (slot < 0 || !inventory.m_8020_(slot).m_41619_()) {
            Kit.tell(player,"无线终端已保管，腾出一格后重新进入世界即可领取。");
            return;
        }
        inventory.m_6836_(slot, stack);
        if (inventory.m_8020_(slot) != stack) return;
        t.m_128473_(key);
        Kit.save(player, t);
        Kit.tell(player,"无线终端已返还，按 E 打开仓库。");
    }
}
