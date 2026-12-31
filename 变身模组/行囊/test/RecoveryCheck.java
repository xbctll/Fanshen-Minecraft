package fanshen.kit;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.level.GameRules;

/** 独立的原版规则对象，不创建世界。终端位置表示已通过归属与基站校验。 */
public final class RecoveryCheck {
    public static void main(String[] args) {
        var current = new GameRules();
        var separate = new GameRules();
        for (int pass = 0; pass < 2; pass++) {
            Recovery.enable(current, null);
            if (!current.m_46207_(GameRules.f_46133_) || separate.m_46207_(GameRules.f_46133_))
                throw new AssertionError("当前世界应开启死亡保留，其他世界不变");
        }
        var pending = new CompoundTag();
        pending.m_128359_("id", "refinedstorageaddons:creative_wireless_crafting_grid");
        pending.m_128405_("NodeX", 25);
        var same = pending.m_6426_();
        var different = pending.m_6426_();
        different.m_128359_("display", "另一台");
        int checks = 0;
        for (int terminal = -1; terminal < 41; terminal++) {
            for (int free = -1; free < 41; free++) {
                int held = terminal, empty = free;
                int actual = Recovery.destination(41, pending, i -> i == held ? same : null,
                    i -> i == empty && i != held);
                int expected = held >= 0 ? Recovery.HELD : empty >= 0 && empty < 36 ? empty : -1;
                if (actual != expected) throw new AssertionError("终端 " + held + " 空位 " + empty);
                checks++;
            }
        }
        CompoundTag[] bag = new CompoundTag[41];
        int first = Recovery.destination(bag.length, pending, i -> bag[i], i -> i == 35);
        if (first != 35) throw new AssertionError("末格应可领取");
        bag[first] = different;
        if (Recovery.destination(bag.length, pending, i -> bag[i], i -> i == 0) != Recovery.CONFLICT)
            throw new AssertionError("同站不同物品必须保留待返记录");
        bag[40] = same;
        if (Recovery.destination(bag.length, pending, i -> bag[i], i -> i == 0) != Recovery.HELD)
            throw new AssertionError("返还后重登不能因为首格腾空再领");
        bag[first] = null;
        if (Recovery.destination(bag.length, pending, i -> bag[i], i -> i == 0) != Recovery.HELD)
            throw new AssertionError("副手原件不能漏判");
        System.out.println("世界规则隔离、终端查重、满包、装备、副手、重登 " + (checks + 6) + " 项");
    }
}
