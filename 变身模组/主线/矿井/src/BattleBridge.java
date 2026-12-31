package fanshen.mine;

import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicReference;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.event.server.ServerStoppedEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/** 只用于本机集成服务器。界面读取快照，动作交给玩家所在的服务端线程执行。 */
@Mod.EventBusSubscriber(modid="fanshen_mine")
public final class BattleBridge {
    private static final ConcurrentHashMap<UUID, Session> sessions = new ConcurrentHashMap<>();
    private static final int MAX_TICKS = 20 * 60 * 5;
    private static final double RANGE = 6.0;

    record View(int revision, BattleData.Snapshot data, String message) {}
    private record Request(int revision, int command) {}

    static final class Session {
        private final UUID owner;
        private final ResourceKey<Level> dimension;
        private final BlockPos pos;
        private final AtomicBoolean shown = new AtomicBoolean();
        private final AtomicReference<Request> pending = new AtomicReference<>();
        private volatile View view;
        private int ticks;

        private Session(ServerPlayer p, BlockPos pos) {
            this.owner = p.m_20148_();
            this.dimension = p.m_9236_().m_46472_();
            this.pos = pos.m_7949_();
            this.view = new View(0, BattleData.snapshot(p), "");
        }

        View read() { return view; }

        boolean current() { return sessions.get(owner) == this; }

        void close() { sessions.remove(owner, this); }

        boolean submit(int revision, int command) {
            return current() && allowed(command) && view.revision() == revision
                && pending.compareAndSet(null, new Request(revision, command));
        }

        private void update(ServerPlayer p) {
            if (++ticks >= MAX_TICKS || p.m_9236_().m_46472_() != dimension || !nearTable(p, pos)) {
                close();
                return;
            }
            Request request = pending.getAndSet(null);
            View before = view;
            // 以界面实例区分两次开窗。一次提交只消费一次版本号，旧按钮不能重新扣料。
            if (request != null && current() && request.revision() == before.revision() && allowed(request.command())) {
                String result = BattleData.act(p, request.command());
                view = new View(before.revision() + 1, BattleData.snapshot(p), result);
            } else if (shown.get() && ticks % 10 == 0) {
                view = new View(before.revision(), BattleData.snapshot(p), before.message());
            }
        }
    }

    private static boolean allowed(int command) {
        return command == 7 || command == 8 || command == 20 || command == 21
            || (command >= 10 && command <= 15);
    }

    private static boolean nearTable(ServerPlayer p, BlockPos pos) {
        Level level = p.m_9236_();
        return p.m_6084_() && !p.m_5833_() && !p.m_213877_()
            && p.m_20238_(Vec3.m_82512_(pos)) <= RANGE * RANGE
            && p.m_284548_().m_7726_().m_5563_(pos.m_123341_() >> 4, pos.m_123343_() >> 4)
            && level.m_8055_(pos).m_60713_(Blocks.f_50625_);
    }

    public static void open(ServerPlayer p) {
        if (p.m_19907_(RANGE, 1, false) instanceof BlockHitResult hit && hit.m_6662_() == HitResult.Type.BLOCK)
            open(p, hit.m_82425_());
    }

    public static void open(ServerPlayer p, BlockPos pos) {
        if (p.m_284548_().m_7654_().m_6982_() || !nearTable(p, pos)) return;
        sessions.put(p.m_20148_(), new Session(p, pos));
    }

    static Session claim(UUID owner) {
        Session s = sessions.get(owner);
        return s != null && s.shown.compareAndSet(false, true) ? s : null;
    }

    @SubscribeEvent public static void tick(TickEvent.PlayerTickEvent e) {
        if (e.phase != TickEvent.Phase.END || !(e.player instanceof ServerPlayer p)) return;
        Session s = sessions.get(p.m_20148_());
        if (s != null) s.update(p);
    }

    @SubscribeEvent public static void death(LivingDeathEvent e) {
        if (e.getEntity() instanceof ServerPlayer p) sessions.remove(p.m_20148_());
    }

    @SubscribeEvent public static void logout(PlayerEvent.PlayerLoggedOutEvent e) {
        if (e.getEntity() instanceof ServerPlayer p) sessions.remove(p.m_20148_());
    }

    @SubscribeEvent public static void travel(PlayerEvent.PlayerChangedDimensionEvent e) {
        if (e.getEntity() instanceof ServerPlayer p) sessions.remove(p.m_20148_());
    }

    @SubscribeEvent public static void stop(ServerStoppedEvent e) { sessions.clear(); }

    private BattleBridge() {}
}
