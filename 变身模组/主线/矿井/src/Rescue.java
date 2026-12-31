package fanshen.mine;

public final class Rescue {
    private Rescue() {
    }

    static int click(int old,boolean low){
        if(old==5 && !low || old==6 && low)return old;
        return next(old,switch(old){
            case 0 -> low?"h":"f";
            case 1 -> low?"block":"f";
            case 2 -> low?"miss":"step";
            case 3 -> low?"h":"grip";
            case 4 -> low?"release":"miss";
            default -> "answer";
        });
    }

    public static int next(int state, String action) {
        if (state == 7 || state == 8) {
            return state;
        }
        if (state == 5) {
            return "answer".equals(action) ? 7 : 5;
        }
        if (state == 6) {
            return "answer".equals(action) ? 8 : 6;
        }
        if (state < 0 || state > 4) {
            return state;
        }
        if ("h".equals(action)) {
            return 1;
        }
        if ("f".equals(action)) {
            return 3;
        }
        if (state == 1 && "block".equals(action)) {
            return 2;
        }
        if (state == 2 && "step".equals(action)) {
            return 5;
        }
        if (state == 3 && "grip".equals(action)) {
            return 4;
        }
        if (state == 4 && "release".equals(action)) {
            return 6;
        }
        if (state == 0) {
            return 0;
        }
        return (state == 3 || state == 4) ? 3 : 1;
    }

    public static int learn(int mask, int bit) {
        if ((mask & ~7) != 0 || (bit != 1 && bit != 2 && bit != 4)) {
            throw new IllegalArgumentException();
        }
        return mask | bit;
    }

    public static boolean ready(int mask) {
        if ((mask & ~7) != 0) {
            throw new IllegalArgumentException();
        }
        return Integer.bitCount(mask) >= 2;
    }
}
