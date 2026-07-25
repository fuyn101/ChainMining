package github.starfall063.chainmining.util;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ChainMiningHooksTest {
    @Test
    void wildcardMatchesRegistryIds() {
        assertTrue(WildcardMatcher.matches("minecraft:*_ore", "minecraft:diamond_ore"));
        assertTrue(WildcardMatcher.matches("*:stone", "minecraft:stone"));
        assertFalse(WildcardMatcher.matches("minecraft:*_ore", "minecraft:stone"));
    }
}
