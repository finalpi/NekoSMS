package com.crossbowffs.nekosms.filters;

import com.crossbowffs.nekosms.data.SmsFilterAction;
import com.crossbowffs.nekosms.data.SmsFilterData;
import com.crossbowffs.nekosms.data.SmsFilterField;
import com.crossbowffs.nekosms.data.SmsFilterMode;
import com.crossbowffs.nekosms.data.SmsFilterPatternData;
import com.crossbowffs.nekosms.utils.StringUtils;

import org.junit.Test;

import java.text.Normalizer;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.Callable;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

public class FilterPatternTest {
    private static SmsFilterPatternData patternData(SmsFilterField field, SmsFilterMode mode, String pattern, boolean caseSensitive) {
        return new SmsFilterPatternData(field)
            .setMode(mode)
            .setPattern(pattern)
            .setCaseSensitive(caseSensitive);
    }

    @Test
    public void testStringFilterModes() {
        SmsFilterPattern contains = new StringFilterPattern(patternData(SmsFilterField.BODY, SmsFilterMode.CONTAINS, "promo", false));
        assertTrue(contains.match("10086", "Special PROMO today"));
        assertFalse(contains.match("10086", "Normal message"));

        SmsFilterPattern prefix = new StringFilterPattern(patternData(SmsFilterField.SENDER, SmsFilterMode.PREFIX, "1069", true));
        assertTrue(prefix.match("10690001", "hi"));
        assertFalse(prefix.match("01069001", "hi"));

        SmsFilterPattern suffix = new StringFilterPattern(patternData(SmsFilterField.SENDER, SmsFilterMode.SUFFIX, "9999", true));
        assertTrue(suffix.match("+8613800009999", "hi"));
        assertFalse(suffix.match("+8613800009998", "hi"));

        SmsFilterPattern equals = new StringFilterPattern(patternData(SmsFilterField.SENDER, SmsFilterMode.EQUALS, "Bank", true));
        assertTrue(equals.match("Bank", "hi"));
        assertFalse(equals.match("bank", "hi"));
    }

    @Test
    public void testUnicodeNfcNormalization() {
        // Decomposed "e" + combining acute accent vs precomposed "é"
        String decomposed = "cafe\u0301";
        String composed = Normalizer.normalize(decomposed, Normalizer.Form.NFC);

        SmsFilterPattern stringPattern = new StringFilterPattern(patternData(SmsFilterField.BODY, SmsFilterMode.CONTAINS, decomposed, false));
        assertTrue(stringPattern.match("123", "Welcome to " + composed));

        SmsFilterPattern regexPattern = new RegexFilterPattern(patternData(SmsFilterField.BODY, SmsFilterMode.REGEX, decomposed, false));
        assertTrue(regexPattern.match("123", "Welcome to " + composed));
    }

    @Test
    public void testWildcardConversionAndMatching() {
        assertEquals("^1069.*\\(ad\\)\\.$", RegexFilterPattern.wildcardToRegex("1069*(ad)."));

        SmsFilterPattern wildcard = new RegexFilterPattern(patternData(SmsFilterField.SENDER, SmsFilterMode.WILDCARD, "1069?0*", false));
        assertTrue(wildcard.match("106910234", ""));
        assertFalse(wildcard.match("106911234", ""));
        assertFalse(wildcard.match("prefix106910234", ""));
    }

    @Test
    public void testRegexFilterThreadSafety() throws Exception {
        final RegexFilterPattern pattern = new RegexFilterPattern(
            patternData(SmsFilterField.BODY, SmsFilterMode.REGEX, "code:\\s*\\d{6}", false));

        ExecutorService pool = Executors.newFixedThreadPool(8);
        try {
            List<Callable<Boolean>> tasks = new ArrayList<>();
            for (int i = 0; i < 64; i++) {
                final boolean shouldMatch = (i % 2 == 0);
                final int idx = i;
                tasks.add(() -> {
                    for (int j = 0; j < 200; j++) {
                        String body = shouldMatch
                            ? "Your CODE: " + String.format("%06d", idx * 100 + j)
                            : "No verification token here " + idx + "-" + j;
                        boolean matched = pattern.match("10086", body);
                        if (matched != shouldMatch) {
                            return false;
                        }
                    }
                    return true;
                });
            }
            for (Future<Boolean> future : pool.invokeAll(tasks)) {
                assertTrue("Concurrent regex matching failed", future.get());
            }
        } finally {
            pool.shutdownNow();
        }
    }

    @Test
    public void testSmsFilterCombinedRules() {
        SmsFilterData data = new SmsFilterData().setAction(SmsFilterAction.BLOCK);
        data.getSenderPattern().setMode(SmsFilterMode.PREFIX).setPattern("1069").setCaseSensitive(false);
        data.getBodyPattern().setMode(SmsFilterMode.CONTAINS).setPattern("退订").setCaseSensitive(false);

        SmsFilter filter = new SmsFilter(data);
        assertTrue(filter.match("106912345", "回复TD退订"));
        assertFalse(filter.match("106912345", "验证码 123456"));
        assertFalse(filter.match("10086", "回复TD退订"));
    }

    @Test
    public void testStringUtilsEscape() {
        assertEquals("\"hello\\n\\\"world\\\"\"", StringUtils.escape("hello\n\"world\""));
    }
}
