package fanshen.kit;

final class ReturnRule {
    static boolean take(boolean pending, boolean sameItem, boolean bound, boolean sameOwner, int count) {
        return !pending && sameItem && bound && sameOwner && count == 1;
    }

    static int slot(int preferred, boolean[] empty) {
        if (preferred >= 0 && preferred < empty.length && empty[preferred]) {
            return preferred;
        }
        for (int i = 0; i < empty.length; i++) {
            if (empty[i]) {
                return i;
            }
        }
        return -1;
    }
}
