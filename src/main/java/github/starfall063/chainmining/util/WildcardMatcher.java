package github.starfall063.chainmining.util;

import java.util.regex.Pattern;

final class WildcardMatcher {
    private WildcardMatcher() {
    }

    static boolean matches(String pattern, String text) {
        String[] parts = pattern.split("\\*", -1);
        StringBuilder regex = new StringBuilder();
        for (int i = 0; i < parts.length; i++) {
            if (i > 0) regex.append(".*");
            regex.append(Pattern.quote(parts[i]));
        }
        return text.matches(regex.toString());
    }
}
