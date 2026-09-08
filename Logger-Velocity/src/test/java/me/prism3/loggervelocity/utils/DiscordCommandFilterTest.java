package me.prism3.loggervelocity.utils;

import org.junit.Test;

import java.util.Arrays;
import java.util.List;
import java.util.regex.Pattern;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;
import static org.junit.Assert.assertEquals;

public class DiscordCommandFilterTest {

    @Test
    public void matchesAConfiguredRegexAgainstTheCompleteCommand() {
        final List<Pattern> patterns = DiscordCommandFilter.compile(
                Arrays.asList("(?i)^msg(?:\\s|$)"),
                message -> { }
        );

        assertTrue(DiscordCommandFilter.matchesAny(patterns, "msg Player hello"));
        assertFalse(DiscordCommandFilter.matchesAny(patterns, "message Player hello"));
    }

    @Test
    public void ignoresInvalidRegexAndKeepsValidPatterns() {
        final List<String> warnings = new java.util.ArrayList<>();
        final List<Pattern> patterns = DiscordCommandFilter.compile(
                Arrays.asList("[invalid", "^server(?:\\s|$)"),
                warnings::add
        );

        assertTrue(DiscordCommandFilter.matchesAny(patterns, "server lobby"));
        assertFalse(DiscordCommandFilter.matchesAny(patterns, "msg hello"));
        assertEquals(1, warnings.size());
    }
}
