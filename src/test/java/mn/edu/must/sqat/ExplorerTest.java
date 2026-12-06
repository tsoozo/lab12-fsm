package mn.edu.must.sqat;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;

/**
 * Хэсэг C: мини bounded model checker.
 * Гүн 0..MAX_DEPTH хүртэлх БҮХ event дарааллыг, эхний бохь бүрээр ажиллуулж
 * I1–I3 инвариантыг шалгана. Гүнийг өсгөж хайдаг (iterative deepening) тул
 * эхний олдсон зөрчил нь хамгийн богино сөрөг жишээ болно.
 */
class ExplorerTest {

    static final String[] EVENTS = {"insertCoin", "ejectCoin", "turnCrank", "refill(2)"};
    static final int[] INITIAL = {0, 1, 3};
    static final int MAX_DEPTH = 5;

    static void apply(GumballMachine m, int e) {
        switch (e) {
            case 0 -> m.insertCoin();
            case 1 -> m.ejectCoin();
            case 2 -> m.turnCrank();
            case 3 -> m.refill(2);
            default -> throw new IllegalArgumentException("event " + e);
        }
    }

    /** Зөрчигдсөн инвариантуудын нэрс (хоосон бол зөрчилгүй). */
    static List<String> violations(GumballMachine m) {
        List<String> v = new ArrayList<>();
        if (!(m.getGumballs() >= 0)) v.add("I1 (gumballs >= 0)");
        if ((m.getState() == GumballMachine.State.SOLD_OUT) != (m.getGumballs() == 0))
            v.add("I2 (SOLD_OUT <=> gumballs == 0)");
        if (m.hasCoin() != (m.getState() == GumballMachine.State.READY))
            v.add("I3 (hasCoin <=> READY)");
        return v;
    }

    static String seqToString(int[] seq) {
        List<String> names = new ArrayList<>();
        for (int e : seq) names.add(EVENTS[e]);
        return names.isEmpty() ? "[] (хоосон)" : names.toString();
    }

    @Test
    void allSequencesUpToDepth5_keepInvariants() {
        long checked = 0;          // хоосон дарааллыг оруулсан нийт гүйцэтгэл
        long checkedNonEmpty = 0;  // хоосон дарааллыг тоолохгүй
        long violating = 0;
        String firstCounterexample = null;

        for (int depth = 0; depth <= MAX_DEPTH; depth++) {
            long depthViolations = 0;
            int total = (int) Math.pow(EVENTS.length, depth);
            for (int initial : INITIAL) {
                for (int code = 0; code < total; code++) {
                    // code-ийг 4-тын тооллын цифрүүд болгон задлаад дараалал гаргана
                    int[] seq = new int[depth];
                    int c = code;
                    for (int i = depth - 1; i >= 0; i--) { seq[i] = c % EVENTS.length; c /= EVENTS.length; }

                    GumballMachine m = new GumballMachine(initial);
                    for (int e : seq) apply(m, e);
                    checked++;
                    if (depth > 0) checkedNonEmpty++;

                    List<String> v = violations(m);
                    if (!v.isEmpty()) {
                        violating++;
                        depthViolations++;
                        if (firstCounterexample == null) {
                            firstCounterexample = "эхний бохь=" + initial
                                    + ", дараалал=" + seqToString(seq)
                                    + " (урт " + depth + ")"
                                    + " -> state=" + m.getState()
                                    + ", hasCoin=" + m.hasCoin()
                                    + ", gumballs=" + m.getGumballs()
                                    + "; зөрчигдсөн: " + v;
                        }
                    }
                }
            }
            System.out.printf("Гүн %d: %d дараалал x %d эхлэл, зөрчилтэй %d%n",
                    depth, total, INITIAL.length, depthViolations);
        }

        System.out.println("==== Bounded model checker (гүн 0.." + MAX_DEPTH + ") ====");
        System.out.println("Шалгасан нийт гүйцэтгэл: " + checked
                + " (хоосон дарааллыг тоолохгүй бол " + checkedNonEmpty + ")");
        System.out.println("Зөрчилтэй дараалал: " + violating);
        System.out.println("Хамгийн богино сөрөг жишээ: "
                + (firstCounterexample == null ? "байхгүй" : firstCounterexample));

        assertEquals(0, violating,
                "Инвариант зөрчигдлөө. Хамгийн богино сөрөг жишээ: " + firstCounterexample);
    }
}
