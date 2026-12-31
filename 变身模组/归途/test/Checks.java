package fanshen.road;

public class Checks {
    private static final String[] EVENTS = {
        "start", "enter", "naga", "lich", "home", "bogus", ""
    };

    private static final String[] UNKNOWN_EVENTS = {
        "", "bogus", "START", "Enter", "start ", " home", "naga2", "1", "undefined"
    };

    private static long checks;

    public static void main(String[] args) {
        int[] legalStates = legalStates();
        for(int bad : new int[]{-1,16,17,30,32,Integer.MAX_VALUE})
            check(Road.step(bad,null)==0,"非法存档未重置");
        int run=0;
        for(String event : new String[]{"lich","naga","home","enter","start"})
            run=Road.step(run,event);
        check(run==15 && Road.stage(run)==4,"提前击杀或越级归家");
        check(Road.step(run,"home")==31,"无法归家");

        for (int bits : legalStates) {
            checkStage(bits);
            for (String event : UNKNOWN_EVENTS) {
                int actual = Road.step(bits, event);
                int expected = expectedStep(bits, event);
                check(actual == expected,
                    "unknown event must be idempotent: bits=" + bits
                        + ", event=\"" + event + "\", expected=" + expected
                        + ", actual=" + actual);
            }
        }

        StringBuilder path = new StringBuilder();
        for (int initial : legalStates) {
            explore(initial, initial, 0, 5, path);
        }

        for (int bits : legalStates) {
            checkStage(bits);
        }

        System.out.println("OK: " + checks + " checks passed");
    }

    private static int[] legalStates() {
        int[] states = new int[17];
        for (int i = 0; i < 16; i++) {
            states[i] = i;
        }
        states[16] = 31;
        return states;
    }

    private static void explore(int initial, int bits, int depth, int maxDepth, StringBuilder path) {
        checkStage(bits);

        if (depth == maxDepth) {
            return;
        }

        for (String event : EVENTS) {
            int oldLength = path.length();
            if (oldLength > 0) {
                path.append(',');
            }
            path.append(event);

            int actual = Road.step(bits, event);
            int expected = expectedStep(bits, event);
            check(actual == expected,
                "step mismatch: initial=" + initial + ", depth=" + depth
                    + ", bits=" + bits + ", event=\"" + event + "\""
                    + ", path=[" + path + "]"
                    + ", expected=" + expected + ", actual=" + actual);

            checkStage(actual);
            explore(initial, actual, depth + 1, maxDepth, path);

            path.setLength(oldLength);
        }
    }

    private static void checkStage(int bits) {
        int actual = Road.stage(bits);
        int expected = expectedStage(bits);
        check(actual == expected,
            "stage mismatch: bits=" + bits + ", expected=" + expected
                + ", actual=" + actual);
    }

    private static int expectedStep(int bits, String event) {
        if ("start".equals(event)) {
            return bits | 1;
        }
        if ("enter".equals(event)) {
            return bits | 2;
        }
        if ("naga".equals(event)) {
            return bits | 4;
        }
        if ("lich".equals(event)) {
            return bits | 8;
        }
        if ("home".equals(event)) {
            return (bits & 15) == 15 ? (bits | 16) : bits;
        }
        return bits;
    }

    private static int expectedStage(int bits) {
        for (int i = 0; i <= 4; i++) {
            if ((bits & (1 << i)) == 0) {
                return i;
            }
        }
        return 5;
    }

    private static void check(boolean condition, String message) {
        checks++;
        if (!condition) {
            throw new AssertionError(message);
        }
    }
}
