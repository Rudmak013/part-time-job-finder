package com.jobfinder.text;

import static org.junit.jupiter.api.Assertions.*;

import java.util.List;

import org.junit.jupiter.api.Test;

import com.jobfinder.regex.PatternFinder;
import com.jobfinder.regex.RegexValidators;
import com.jobfinder.regex.TextExtractor;

class TextAndRegexTest {

    @Test
    void locationNormalizerFixesTypoAndSplitsCity() {
        LocationNormalizer.Location l = LocationNormalizer.normalize("Amhertsburg, ON");
        assertEquals("Amherstburg", l.city());
        LocationNormalizer.Location w = LocationNormalizer.normalize("3100 Howard Avenue, Windsor, Ontario, Canada");
        assertEquals("Windsor", w.city());
    }

    @Test
    void tokenizerLowercasesAndDropsStopWords() {
        List<String> all = TextNormalizer.tokenizeAll("The Barista's SHIFT, in Windsor!");
        assertTrue(all.contains("baristas"));
        assertTrue(all.contains("the"));
        assertFalse(TextNormalizer.tokenize("The barista in Windsor").contains("the"));
        assertTrue(TextNormalizer.isMissing("Not specified"));
    }

    @Test
    void validators() {
        assertTrue(RegexValidators.isValidEmail("student@uwindsor.ca"));
        assertFalse(RegexValidators.isValidEmail("student@@uwindsor"));
        assertFalse(RegexValidators.isValidEmail(".student@uwindsor.ca"));
        assertFalse(RegexValidators.isValidEmail("stu..dent@uwindsor.ca"));
        assertFalse(RegexValidators.isValidEmail("student@-uwindsor.ca"));
        assertTrue(RegexValidators.isValidEmail("first.last+jobs@mail.uwindsor.ca"));
        // Only standard domain endings
        assertTrue(RegexValidators.isValidEmail("rudra@gmail.com"));
        assertTrue(RegexValidators.isValidEmail("someone@hotmail.co.uk"));
        assertFalse(RegexValidators.isValidEmail("someone@mail.india"));
        assertFalse(RegexValidators.isValidEmail("someone@site.cam"));
        assertFalse(RegexValidators.isValidEmail("someone@abc.xyz"));
        assertTrue(RegexValidators.isValidPassword("Passw0rd!x"));
        assertFalse(RegexValidators.isValidPassword("password"));
        assertFalse(RegexValidators.passwordProblems("short").isEmpty());
        assertTrue(RegexValidators.isValidPhone("(519) 555-1234"));
        assertTrue(RegexValidators.isValidPostalCode("N9B 3P4"));
        assertFalse(RegexValidators.isValidPostalCode("D9B 3P4"));   // D is never used in Canadian codes
        assertTrue(RegexValidators.validate("date", "2024-02-29"));
        assertFalse(RegexValidators.validate("date", "2026-02-30"));
        assertThrows(IllegalArgumentException.class, () -> RegexValidators.validate("nope", "x"));
    }

    @Test
    void patternFinderReadsWagesAndJobTypes() {
        String text = "Part-time crew member, $17.60/hour, evening shifts. Posted 3 days ago. Store N9A 1B2";
        assertEquals(17.60, PatternFinder.lowestHourlyWage(text), 0.001);
        assertFalse(PatternFinder.findJobTypes(text).isEmpty());
        assertEquals("Part-time", PatternFinder.normalizeJobType("part time"));
        assertFalse(PatternFinder.findAll(text).get("postalCodes").isEmpty());
    }

    @Test
    void textExtractorFromAssignment4() {
        String t = "Email hr@store.ca or call 519-555-0199 before 2026-12-01, see https://example.com/jobs. Pay $16.55";
        assertEquals(List.of("hr@store.ca"), TextExtractor.findEmails(t));
        assertEquals(List.of("519-555-0199"), TextExtractor.findPhoneNumbers(t));
        assertEquals(List.of("2026-12-01"), TextExtractor.findDates(t));
        assertEquals(List.of("https://example.com/jobs"), TextExtractor.findUrls(t));
        assertEquals(List.of("$16.55"), TextExtractor.findPrices(t));
    }
}
