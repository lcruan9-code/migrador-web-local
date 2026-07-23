package br.com.lcsistemas.syspdv.gfil.step;

import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class GfilStepBaseTest {

    // ── padNcm ─────────────────────────────────────────────────────────────

    @Test
    void padNcm_6chars_prependsTwoZeros() {
        assertEquals("00123456", GfilStepBase.padNcm("123456"));
    }

    @Test
    void padNcm_7chars_prependsOneZero() {
        assertEquals("01234567", GfilStepBase.padNcm("1234567"));
    }

    @Test
    void padNcm_8chars_unchanged() {
        assertEquals("12345678", GfilStepBase.padNcm("12345678"));
    }

    @Test
    void padNcm_null_returnsEmpty() {
        assertEquals("", GfilStepBase.padNcm(null));
    }

    @Test
    void padNcm_withLeadingTrailingSpaces_trimsThenPads() {
        assertEquals("00123456", GfilStepBase.padNcm("  123456  "));
    }

    @Test
    void padNcm_empty_returnsEmpty() {
        assertEquals("", GfilStepBase.padNcm(""));
    }

    // ── padCest ────────────────────────────────────────────────────────────

    @Test
    void padCest_6chars_prependsOneZero() {
        assertEquals("0123456", GfilStepBase.padCest("123456"));
    }

    @Test
    void padCest_7chars_unchanged() {
        assertEquals("1234567", GfilStepBase.padCest("1234567"));
    }

    @Test
    void padCest_null_returnsEmpty() {
        assertEquals("", GfilStepBase.padCest(null));
    }

    @Test
    void padCest_5chars_unchanged() {
        assertEquals("12345", GfilStepBase.padCest("12345"));
    }

    // ── digits ─────────────────────────────────────────────────────────────

    @Test
    void digits_removesDotsAndDashes() {
        assertEquals("12345678901", GfilStepBase.digits("123.456.789-01"));
    }

    @Test
    void digits_removesSlashes() {
        assertEquals("12345678000195", GfilStepBase.digits("12.345.678/0001-95"));
    }

    @Test
    void digits_null_returnsEmpty() {
        assertEquals("", GfilStepBase.digits(null));
    }

    @Test
    void digits_allDigits_unchanged() {
        assertEquals("123", GfilStepBase.digits("123"));
    }

    @Test
    void digits_noDigits_returnsEmpty() {
        assertEquals("", GfilStepBase.digits("abc"));
    }

    // ── numVal ─────────────────────────────────────────────────────────────

    @Test
    void numVal_validInteger_parsesCorrectly() {
        assertEquals(100, GfilStepBase.numVal("100"));
    }

    @Test
    void numVal_empty_returnsZero() {
        assertEquals(0, GfilStepBase.numVal(""));
    }

    @Test
    void numVal_null_returnsZero() {
        assertEquals(0, GfilStepBase.numVal(null));
    }

    @Test
    void numVal_alpha_returnsZero() {
        assertEquals(0, GfilStepBase.numVal("abc"));
    }

    @Test
    void numVal_withPunctuation_extractsDigits() {
        assertEquals(123, GfilStepBase.numVal("1.2.3"));
    }

    // ── clampD ─────────────────────────────────────────────────────────────

    @Test
    void clampD_nan_returnsZero() {
        assertEquals(0.0, GfilStepBase.clampD(Double.NaN));
    }

    @Test
    void clampD_positiveInfinity_returnsZero() {
        assertEquals(0.0, GfilStepBase.clampD(Double.POSITIVE_INFINITY));
    }

    @Test
    void clampD_negativeInfinity_returnsZero() {
        assertEquals(0.0, GfilStepBase.clampD(Double.NEGATIVE_INFINITY));
    }

    @Test
    void clampD_overflow_returnsZero() {
        assertEquals(0.0, GfilStepBase.clampD(1_000_000_000.0));
    }

    @Test
    void clampD_negativeOverflow_returnsZero() {
        assertEquals(0.0, GfilStepBase.clampD(-1_000_000_000.0));
    }

    @Test
    void clampD_normalValue_returnsValue() {
        assertEquals(99.99, GfilStepBase.clampD(99.99), 0.0001);
    }

    @Test
    void clampD_zero_returnsZero() {
        assertEquals(0.0, GfilStepBase.clampD(0.0));
    }

    @Test
    void clampD_borderPositive_returnsValue() {
        assertEquals(999999999.998, GfilStepBase.clampD(999999999.998), 0.001);
    }

    // ── s ──────────────────────────────────────────────────────────────────

    @Test
    void s_null_returnsEmpty() {
        assertEquals("", GfilStepBase.s(null));
    }

    @Test
    void s_withSpaces_trims() {
        assertEquals("hello", GfilStepBase.s("  hello  "));
    }

    @Test
    void s_alreadyTrimmed_unchanged() {
        assertEquals("ok", GfilStepBase.s("ok"));
    }

    @Test
    void s_empty_returnsEmpty() {
        assertEquals("", GfilStepBase.s(""));
    }
}
