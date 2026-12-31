package fanshen.mine;

public class RescueTest {
    public static void main(String[] args) {
        for(boolean low:new boolean[]{true,false}){
            int s=Rescue.click(0,low);
            s=Rescue.click(s,low);
            s=Rescue.click(s,!low);
            eq("escaped",s,low?5:6);
            eq("hold",Rescue.click(s,!low),s);
            eq("answer",Rescue.click(s,low),low?7:8);
        }
        wellAndSelect();
        hOrderRetryAndFinish();
        fOrderRetryAndFinish();
        switchRoad();
        terminals();
        learnRepeatAndThreeCombos();
        System.out.println("RescueTest OK");
    }

    private static void wellAndSelect() {
        eq("0-h", Rescue.next(0, "h"), 1);
        eq("0-f", Rescue.next(0, "f"), 3);
        eq("1-h-repeat", Rescue.next(1, "h"), 1);
        eq("3-f-repeat", Rescue.next(3, "f"), 3);
    }

    private static void hOrderRetryAndFinish() {
        eq("1-block", Rescue.next(1, "block"), 2);
        eq("2-step", Rescue.next(2, "step"), 5);
        eq("1-step-back", Rescue.next(1, "step"), 1);
        eq("1-grip-back", Rescue.next(1, "grip"), 1);
        eq("1-release-back", Rescue.next(1, "release"), 1);
        eq("2-block-back", Rescue.next(2, "block"), 1);
        eq("2-grip-back", Rescue.next(2, "grip"), 1);
        eq("2-release-back", Rescue.next(2, "release"), 1);

        int state = Rescue.next(0, "h");
        state = Rescue.next(state, "block");
        state = Rescue.next(state, "block");
        eq("h-retry-start", state, 1);
        state = Rescue.next(state, "block");
        state = Rescue.next(state, "step");
        eq("h-escaped", state, 5);
        state = Rescue.next(state, "answer");
        eq("h-done", state, 7);
        eq("h-done-repeat", Rescue.next(state, "answer"), 7);
    }

    private static void fOrderRetryAndFinish() {
        eq("3-grip", Rescue.next(3, "grip"), 4);
        eq("4-release", Rescue.next(4, "release"), 6);
        eq("3-release-back", Rescue.next(3, "release"), 3);
        eq("3-block-back", Rescue.next(3, "block"), 3);
        eq("3-step-back", Rescue.next(3, "step"), 3);
        eq("4-grip-back", Rescue.next(4, "grip"), 3);
        eq("4-block-back", Rescue.next(4, "block"), 3);
        eq("4-step-back", Rescue.next(4, "step"), 3);

        int state = Rescue.next(0, "f");
        state = Rescue.next(state, "grip");
        state = Rescue.next(state, "grip");
        eq("f-retry-start", state, 3);
        state = Rescue.next(state, "grip");
        state = Rescue.next(state, "release");
        eq("f-escaped", state, 6);
        state = Rescue.next(state, "answer");
        eq("f-done", state, 8);
        eq("f-done-repeat", Rescue.next(state, "answer"), 8);
    }

    private static void switchRoad() {
        eq("2-h-reset", Rescue.next(2, "h"), 1);
        eq("4-f-reset", Rescue.next(4, "f"), 3);
        eq("1-f", Rescue.next(1, "f"), 3);
        eq("2-f", Rescue.next(2, "f"), 3);
        eq("3-h", Rescue.next(3, "h"), 1);
        eq("4-h", Rescue.next(4, "h"), 1);

        int state = Rescue.next(0, "h");
        state = Rescue.next(state, "block");
        state = Rescue.next(state, "f");
        eq("switch-to-f", state, 3);
        state = Rescue.next(state, "grip");
        state = Rescue.next(state, "h");
        eq("switch-back-h", state, 1);
        state = Rescue.next(state, "f");
        state = Rescue.next(state, "grip");
        state = Rescue.next(state, "release");
        state = Rescue.next(state, "answer");
        eq("switch-then-f-done", state, 8);
    }

    private static void terminals() {
        String[] actions = {"h", "f", "block", "step", "grip", "release", "answer"};
        for (String action : actions) {
            eq("7-" + action, Rescue.next(7, action), 7);
            eq("8-" + action, Rescue.next(8, action), 8);
        }
    }

    private static void learnRepeatAndThreeCombos() {
        int door = Rescue.learn(0, 1);
        eq("learn-1", door, 1);
        eq("learn-1-repeat", Rescue.learn(door, 1), 1);
        isFalse("ready-0", Rescue.ready(0));
        isFalse("ready-1", Rescue.ready(1));
        isFalse("ready-2", Rescue.ready(2));
        isFalse("ready-4", Rescue.ready(4));
        isFalse("ready-after-one", Rescue.ready(door));

        int pair12 = Rescue.learn(door, 2);
        eq("learn-1-2", pair12, 3);
        isTrue("ready-1-2", Rescue.ready(pair12));
        isTrue("ready-3", Rescue.ready(3));

        int pair14 = Rescue.learn(Rescue.learn(0, 1), 4);
        eq("learn-1-4", pair14, 5);
        isTrue("ready-1-4", Rescue.ready(pair14));
        isTrue("ready-5", Rescue.ready(5));

        int pair24 = Rescue.learn(Rescue.learn(0, 2), 4);
        eq("learn-2-4", pair24, 6);
        isTrue("ready-2-4", Rescue.ready(pair24));
        isTrue("ready-6", Rescue.ready(6));

        int all = Rescue.learn(pair12, 4);
        eq("learn-all", all, 7);
        eq("learn-all-repeat", Rescue.learn(all, 4), 7);
        isTrue("ready-7", Rescue.ready(all));
    }

    private static void eq(String name, int actual, int expected) {
        if (actual != expected) {
            throw new AssertionError(name + " expected " + expected + " but was " + actual);
        }
    }

    private static void isTrue(String name, boolean actual) {
        if (!actual) {
            throw new AssertionError(name + " expected true");
        }
    }

    private static void isFalse(String name, boolean actual) {
        if (actual) {
            throw new AssertionError(name + " expected false");
        }
    }
}
