package fanshen.mine;

import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.monster.Monster;

final class Feedback {
    // 只给完成追击的玩家播一次。普攻、挥空、冷却期沿用原有音效。
    static void finish(ServerPlayer player, Monster enemy, int path) {
        boolean counter = path == 7;
        player.m_6330_(counter ? SoundEvents.f_12057_ : SoundEvents.f_12317_,
                SoundSource.PLAYERS, counter ? 0.55F : 0.65F, counter ? 0.84F : 1.32F);
        double y = enemy.m_20186_() + Math.min(1.2, enemy.m_20206_() * 0.55);
        player.m_284548_().m_8624_(player,
                counter ? ParticleTypes.f_123797_ : ParticleTypes.f_123766_,
                false, enemy.m_20185_(), y, enemy.m_20189_(),
                counter ? 8 : 1, 0.18, 0.14, 0.18, 0.08);
    }
}
