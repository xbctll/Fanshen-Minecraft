package fanshen.road;

final class Road {
    private Road() {}

    static int step(int bits, String event) {
        int state = valid(bits) ? bits : 0;
        if (event == null) {
            return state;
        }

        switch (event) {
            case "start":
                return state | 1;
            case "enter":
                return state | 2;
            case "naga":
                return state | 4;
            case "lich":
                return state | 8;
            case "home":
                return (state & 15) == 15 ? state | 16 : state;
            default:
                return state;
        }
    }

    static int stage(int bits) {
        int state = valid(bits) ? bits : 0;
        for (int i = 0; i < 5; i++) {
            if ((state & (1 << i)) == 0) {
                return i;
            }
        }
        return 5;
    }

    private static boolean valid(int bits) {
        if (bits < 0 || bits > 31) {
            return false;
        }
        return (bits & 16) == 0 || (bits & 15) == 15;
    }
}
