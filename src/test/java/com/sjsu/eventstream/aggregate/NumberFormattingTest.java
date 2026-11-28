package com.sjsu.eventstream.aggregate;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class NumberFormattingTest {

    @Test
    void wholeNumberResultDropsTheDecimalPoint() {
        assertEquals("40", NumberFormatting.roundDropTrailingZero(40.0));
        assertEquals("45", NumberFormatting.roundDropTrailingZero(45.0));
    }

    @Test
    void nonWholeResultRoundsToOneDecimalPlace() {
        assertEquals("21.3", NumberFormatting.roundDropTrailingZero(21.25));
        assertEquals("1.7", NumberFormatting.roundDropTrailingZero(1.6666667));
    }

    @Test
    void stdDevAlwaysKeepsOneDecimalDigitEvenWhenWhole() {
        assertEquals("5.0", NumberFormatting.roundKeepOneDecimal(5.0));
        assertEquals("2.7", NumberFormatting.roundKeepOneDecimal(2.6501));
    }
}
