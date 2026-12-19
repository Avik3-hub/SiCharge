package app.sicharge;

public final class RulesRegression {
    public static void main(String[] args) {
        for (int old = 0; old <= 100; old++) {
            for (int now = 0; now <= 100; now++) {
                int expected = Rules.NONE;
                for (int threshold : new int[]{20, 10, 5}) {
                    if (now <= threshold && threshold < old) expected = threshold;
                }
                Rules state = new Rules();
                state.restore(old, true);
                assert state.update(now, false, 90, 0, 1000, false, false) == expected
                        : old + " -> " + now;
                assert state.update(now, false, 90, 1, 1000, false, false) == Rules.NONE;
            }
        }
        for (int minute = 0; minute < 1440; minute++) {
            int elapsed = (minute + 120) % 1440;
            assert Rules.inside(minute, 1320, 420) == (elapsed < 540) : minute;
        }
    }
}
