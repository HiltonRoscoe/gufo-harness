package com.hiltonroscoe.gufo.harness.gate;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ClauseOrderTest {

    @Test
    void numberedClausesSortByIntegerThenAnnexes() {
        assertBefore("1", "1.2");
        assertBefore("1.2", "1.10");
        assertBefore("1", "A");
        assertBefore("A", "A.1");
        assertBefore("A.1", "B");
        assertBefore("hytime:4.35", "sgml:4.35");
    }

    @Test
    void tokensThatAreNotDottedNumbersStillHaveAKey() {
        for (String clause : new String[] {"NT-1", "NT-2", "3.2.1-det", "Cor.1", "WFC-PE", "12.6.29.1"}) {
            assertDoesNotThrow(() -> ClauseOrder.orderKey(clause));
        }
        assertTrue(ClauseOrder.orderKey("NT-1").compareTo(ClauseOrder.orderKey("NT-2")) < 0);
    }

    private static void assertBefore(String left, String right) {
        assertTrue(ClauseOrder.orderKey(left).compareTo(ClauseOrder.orderKey(right)) < 0,
                left + " before " + right);
    }
}
