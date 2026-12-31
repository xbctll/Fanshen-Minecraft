package fanshen.kit;

public class ReturnChecks {
    public static void main(String[] args) {
        expect(ReturnRule.take(false, true, true, true, 1), true);
        expect(ReturnRule.take(true, true, true, true, 1), false);
        expect(ReturnRule.take(false, false, true, true, 1), false);
        expect(ReturnRule.take(false, true, false, true, 1), false);
        expect(ReturnRule.take(false, true, true, false, 1), false);
        expect(ReturnRule.take(false, true, true, true, 0), false);
        expect(ReturnRule.take(false, true, true, true, 2), false);
        expect(ReturnRule.take(false, true, true, true, -1), false);
        expect(ReturnRule.take(true, false, false, false, 1), false);

        expect(ReturnRule.slot(0, new boolean[] {true, true}), 0);
        expect(ReturnRule.slot(1, new boolean[] {false, true, false}), 1);
        expect(ReturnRule.slot(1, new boolean[] {true, false, true}), 0);
        expect(ReturnRule.slot(5, new boolean[] {false, false, true}), 2);
        expect(ReturnRule.slot(-1, new boolean[] {false, true}), 1);
        expect(ReturnRule.slot(0, new boolean[] {false, false}), -1);
        expect(ReturnRule.slot(0, new boolean[] {}), -1);
        for(int flags=0;flags<16;flags++)for(int n=-1;n<=2;n++)
            expect(ReturnRule.take((flags&8)!=0,(flags&4)!=0,(flags&2)!=0,(flags&1)!=0,n),flags==7 && n==1);
        System.out.println("OK 80 return checks");
    }

    private static void expect(boolean actual, boolean wanted) {
        if (actual != wanted) {
            throw new AssertionError(actual + " != " + wanted);
        }
    }

    private static void expect(int actual, int wanted) {
        if (actual != wanted) {
            throw new AssertionError(actual + " != " + wanted);
        }
    }
}
