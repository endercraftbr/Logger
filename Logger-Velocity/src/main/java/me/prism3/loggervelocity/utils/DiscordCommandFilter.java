package me.prism3.loggervelocity.utils;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.function.Consumer;
import java.util.regex.Pattern;
import java.util.regex.PatternSyntaxException;

public final class DiscordCommandFilter {

    private DiscordCommandFilter() {
    }

    public static List<Pattern> compile(List<String> expressions, Consumer<String> warningHandler) {
        if (expressions == null || expressions.isEmpty()) {
            return Collections.emptyList();
        }

        final List<Pattern> patterns = new ArrayList<>();

        for (String expression : expressions) {
            if (expression == null || expression.isEmpty()) {
                warningHandler.accept("Empty Discord command ignore regex was skipped.");
                continue;
            }

            try {
                patterns.add(Pattern.compile(expression));
            } catch (PatternSyntaxException exception) {
                warningHandler.accept("Invalid Discord command ignore regex was skipped: " + expression);
            }
        }

        return patterns;
    }

    public static boolean matchesAny(List<Pattern> patterns, String command) {
        if (patterns == null || command == null) {
            return false;
        }

        for (Pattern pattern : patterns) {
            if (pattern.matcher(command).find()) {
                return true;
            }
        }

        return false;
    }
}
