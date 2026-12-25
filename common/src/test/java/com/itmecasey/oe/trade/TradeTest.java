package com.itmecasey.oe.trade;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import java.util.Map;
import java.util.Random;
import org.junit.jupiter.api.Test;

class TradeTest {
    private static final long HOUR = 3_600_000;

    @Test
    void changeIsRightAndShort() {
        assertArrayEquals(new int[] {4, 3, 2, 1}, Money.change(1234));
        assertArrayEquals(new int[4], Money.change(0));
        assertThrows(IllegalArgumentException.class, () -> Money.change(-1));
    }

    @Test
    void payingTakesEnoughAndNothingNeedless() {
        Random random = new Random(1);
        for (int i = 0; i < 20_000; i++) {
            int[] have = {random.nextInt(30), random.nextInt(12), random.nextInt(12), random.nextInt(4)};
            long due = Math.round(random.nextDouble() * Money.total(have));
            int[] take = Money.pay(have, due);
            long over = Money.total(take) - due;
            assertTrue(over >= 0);
            for (int k = 0; k < Money.KINDS; k++) {
                assertTrue(take[k] >= 0 && take[k] <= have[k]);
                assertTrue(take[k] == 0 || over < Money.value(k), "a piece too many");
            }
        }
        assertThrows(IllegalArgumentException.class, () -> Money.pay(new int[] {9, 0, 0, 0}, 10));
    }

    @Test
    void pricesFallToTheLowestAndComeBack() {
        Drift.Rule epic = new Drift.Rule(.12, .5);
        Sale sale = new Sale(item -> 1);
        assertEquals(1000 + 880 + 760 + 640 + 520 + 500 + 500, sale.add("a", 1000, 1, epic, 7));
        Account account = new Account();
        account.sold(sale, 0, .05);
        assertEquals(.5, account.part("a", 0, .05), 1e-9);
        assertEquals(.6, account.part("a", 2 * HOUR, .05), 1e-9);
        assertEquals(1, account.part("a", 11 * HOUR, .05), 1e-9);
        assertEquals(.5, account.part("a", -HOUR, .05), 1e-9, "a clock set back");
        account.sold(new Sale(item -> 1), 11 * HOUR, .05);
        assertTrue(account.drifts().isEmpty());
    }

    @Test
    void splittingASaleGainsNothing() {
        Drift.Rule rule = new Drift.Rule(.04, .5);
        Sale once = new Sale(item -> 1);
        once.add("a", 37, .85, rule, 20);
        Sale often = new Sale(item -> 1);
        for (int i = 0; i < 20; i++) {
            often.add("a", 37, .85, rule, 1);
        }
        assertEquals(once.earned(), often.earned());
        assertEquals(once.part("a"), often.part("a"), 1e-12);
    }

    @Test
    void nothingForWhatIsNotWanted() {
        assertEquals(0, Sale.price(0, 1, 1));
        assertEquals(0, Sale.price(50, 0, 1));
        assertEquals(1, Sale.price(1, .2, .5));
    }

    @Test
    void oneKitAtATime() {
        Account account = new Account();
        assertEquals(0, account.untilKit(5 * HOUR, 4 * HOUR));
        account.takeKit(5 * HOUR);
        assertEquals(4 * HOUR, account.untilKit(5 * HOUR, 4 * HOUR));
        assertEquals(1, account.untilKit(9 * HOUR - 1, 4 * HOUR));
        assertEquals(0, account.untilKit(9 * HOUR, 4 * HOUR));
        assertEquals(0, account.untilKit(HOUR, 4 * HOUR), "a clock set back");
        assertEquals(0, account.untilRefill(5 * HOUR, 4 * HOUR), "the stock has its own time");
    }

    @Test
    void stockRunsOutAndRefills() {
        Account account = new Account();
        account.take("a", 2, 100);
        account.take("b", 1, 2 * HOUR);
        assertEquals(1, account.left("a", 3));
        assertEquals(0, account.left("a", 1), "less stock after a data pack changed");
        account.refill(4 * HOUR, 4 * HOUR);
        assertEquals(1, account.left("a", 3));
        assertEquals(100, account.untilRefill(4 * HOUR, 4 * HOUR));
        account.refill(4 * HOUR + 100, 4 * HOUR);
        assertEquals(3, account.left("a", 3));
        assertEquals(0, account.untilRefill(4 * HOUR + 100, 4 * HOUR));
    }

    @Test
    void levels() {
        List<Integer> steps = List.of(4000, 20000);
        assertEquals(1, new Account(3999, 0, 0, Map.of(), Map.of()).level(steps));
        assertEquals(2, new Account(4000, 0, 0, Map.of(), Map.of()).level(steps));
        assertEquals(3, new Account(20000, 0, 0, Map.of(), Map.of()).level(steps));
        Account account = new Account();
        account.earn(-5);
        assertEquals(0, account.standing());
    }

    @Test
    void shelfSteps() {
        List<ShelfStep> steps = List.of(new ShelfStep(2, .02, 1), new ShelfStep(6, .04, 1.5));
        assertEquals(ShelfStep.NONE, ShelfStep.of(steps, 1));
        assertEquals(.02, ShelfStep.of(steps, 5).pays());
        assertEquals(1.5, ShelfStep.of(steps, 8).back());
    }
}
