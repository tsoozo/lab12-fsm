package mn.edu.must.sqat;

import static mn.edu.must.sqat.GumballMachine.State.*;
import static org.junit.jupiter.api.Assertions.*;

import org.junit.jupiter.api.Test;

/**
 * Хэсэг B: шилжилтийн 100% хамралт.
 * Шилжилт бүрд НЭГ тест: бэлтгэл (тухайн төлөвт хүргэх) + event + assert.
 */
class GumballMachineTest {

    // ---------- Бэлтгэл туслахууд ----------
    private GumballMachine idle(int n)  { return new GumballMachine(n); }               // n > 0
    private GumballMachine ready(int n) { GumballMachine m = new GumballMachine(n); m.insertCoin(); return m; }
    private GumballMachine soldOut()    { return new GumballMachine(0); }

    // ---------- Эхлэлийн шилжилтүүд ----------
    @Test
    void init_positive_toIdle() {
        GumballMachine m = new GumballMachine(3);
        assertEquals(IDLE, m.getState());
        assertFalse(m.hasCoin());
        assertEquals(3, m.getGumballs());
        assertEquals(0, m.getDispensed());
    }

    @Test
    void init_zero_toSoldOut() {
        GumballMachine m = new GumballMachine(0);
        assertEquals(SOLD_OUT, m.getState());
        assertFalse(m.hasCoin());
        assertEquals(0, m.getGumballs());
    }

    // ---------- IDLE (4) ----------
    @Test
    void t01_idle_insertCoin_toReady() {
        GumballMachine m = idle(3);
        assertTrue(m.insertCoin());
        assertEquals(READY, m.getState());
        assertTrue(m.hasCoin());
        assertEquals(3, m.getGumballs());
    }

    @Test
    void t02_idle_ejectCoin_ignored() {
        GumballMachine m = idle(3);
        assertFalse(m.ejectCoin());
        assertEquals(IDLE, m.getState());
        assertFalse(m.hasCoin());
        assertEquals(3, m.getGumballs());
    }

    @Test
    void t03_idle_turnCrank_ignored() {
        GumballMachine m = idle(3);
        assertFalse(m.turnCrank());
        assertEquals(IDLE, m.getState());
        assertEquals(3, m.getGumballs());
        assertEquals(0, m.getDispensed());
    }

    @Test
    void t04_idle_refill_staysIdle() {
        GumballMachine m = idle(3);
        assertTrue(m.refill(2));
        assertEquals(IDLE, m.getState());
        assertEquals(5, m.getGumballs());
    }

    // ---------- READY (5) ----------
    @Test
    void t05_ready_insertCoin_ignored() {
        GumballMachine m = ready(3);
        assertFalse(m.insertCoin());
        assertEquals(READY, m.getState());
        assertTrue(m.hasCoin());
        assertEquals(3, m.getGumballs());
    }

    @Test
    void t06_ready_ejectCoin_toIdle() {
        GumballMachine m = ready(3);
        assertTrue(m.ejectCoin());
        assertEquals(IDLE, m.getState());
        assertFalse(m.hasCoin());
        assertEquals(3, m.getGumballs());
    }

    @Test
    void t07_ready_turnCrank_manyLeft_toIdle() {
        GumballMachine m = ready(3);              // guard: gumballs > 1
        assertTrue(m.turnCrank());
        assertEquals(IDLE, m.getState());
        assertFalse(m.hasCoin());
        assertEquals(2, m.getGumballs());
        assertEquals(1, m.getDispensed());
    }

    @Test
    void t08_ready_turnCrank_lastOne_toSoldOut() {
        GumballMachine m = ready(1);              // guard: gumballs == 1
        assertTrue(m.turnCrank());
        assertEquals(SOLD_OUT, m.getState());
        assertEquals(0, m.getGumballs());
        assertEquals(1, m.getDispensed());
    }

    @Test
    void t09_ready_refill_staysReady() {
        GumballMachine m = ready(3);
        assertTrue(m.refill(2));
        assertEquals(READY, m.getState());
        assertTrue(m.hasCoin());
        assertEquals(5, m.getGumballs());
    }

    // ---------- SOLD_OUT (4) ----------
    @Test
    void t10_soldOut_insertCoin_rejected() {
        GumballMachine m = soldOut();
        assertFalse(m.insertCoin());
        assertEquals(SOLD_OUT, m.getState());
        assertFalse(m.hasCoin());
    }

    @Test
    void t11_soldOut_ejectCoin_ignored() {
        GumballMachine m = soldOut();
        assertFalse(m.ejectCoin());
        assertEquals(SOLD_OUT, m.getState());
    }

    @Test
    void t12_soldOut_turnCrank_ignored() {
        GumballMachine m = soldOut();
        assertFalse(m.turnCrank());
        assertEquals(SOLD_OUT, m.getState());
        assertEquals(0, m.getDispensed());
    }

    @Test
    void t13_soldOut_refill_toIdle() {
        GumballMachine m = soldOut();
        assertTrue(m.refill(2));
        assertEquals(IDLE, m.getState());
        assertEquals(2, m.getGumballs());
    }

    // ---------- Нэмэлт мөр: refill(n <= 0) ----------
    @Test
    void t14_any_refillNonPositive_noChange() {
        GumballMachine m = idle(3);
        assertFalse(m.refill(0));
        assertFalse(m.refill(-1));
        assertEquals(IDLE, m.getState());
        assertEquals(3, m.getGumballs());
    }

    // ---------- Регресс: Хэсэг C-ийн хамгийн богино сөрөг жишээ ----------
    // эхний бохь=1, [insertCoin, turnCrank] -> SOLD_OUT болсон ч hasCoin=true үлдсэн (I3 зөрчил)
    @Test
    void regression_lastGumball_insertCoin_turnCrank_clearsCoin() {
        GumballMachine m = new GumballMachine(1);
        assertTrue(m.insertCoin());
        assertTrue(m.turnCrank());
        assertEquals(SOLD_OUT, m.getState());
        assertEquals(0, m.getGumballs());
        assertFalse(m.hasCoin(), "I3: SOLD_OUT төлөвт hasCoin false байх ёстой");
    }
}
