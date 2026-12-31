package fanshen.mine;

import java.util.UUID;

record Combat(UUID target, long start, long until, long cooldown, int bonus) {
    static final Combat IDLE = new Combat(null, 0, 0, 0, 0);

    static int region(String id) {
        return switch (id) {
            case "twilightforest:hydra" -> 1;
            case "twilightforest:ur_ghast" -> 2;
            case "twilightforest:snow_queen" -> 4;
            default -> 0;
        };
    }

    // H 以盾挡起手，F 必须先压低身子，再松开潜行追击同一目标。
    Combat act(int path, int mask, long tick, UUID enemy, boolean shield, boolean sneak) {
        if (path != 7 && path != 8 || enemy == null || tick < cooldown) return IDLE.cool(cooldown);
        if (!shield && tick > start && tick <= until && enemy.equals(target)
                && (path == 7 || !sneak)) {
            return new Combat(null, 0, 0, tick + ((mask & 4) != 0 ? 45 : 65),
                    2 + ((mask & 1) != 0 ? 1 : 0) + (mask == 7 ? 1 : 0));
        }
        if (tick <= until && target != null) return this;
        if (path == 7 ? shield : !shield && sneak) {
            return new Combat(enemy, tick, tick + ((mask & 2) != 0 ? 60 : 36), 0, 0);
        }
        return IDLE;
    }

    private Combat cool(long end) {
        return end == 0 ? IDLE : new Combat(null, 0, 0, end, 0);
    }
}
