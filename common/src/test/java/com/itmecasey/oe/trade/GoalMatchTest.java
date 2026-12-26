package com.itmecasey.oe.trade;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import org.junit.jupiter.api.Test;

class GoalMatchTest {
    @Test
    void placeMatchesItemWithOptionalSpotAndMap() {
        assertTrue(GoalMatch.place("oe:marker", "", "", "oe:marker", "roof", "yard"));
        assertTrue(GoalMatch.place("oe:marker", "Radio Tower", "yard", "oe:marker", "radio tower", "yard"));
        assertFalse(GoalMatch.place("oe:marker", "", "", "oe:other", "", ""));
        assertFalse(GoalMatch.place("oe:marker", "Radio Tower", "", "oe:marker", "bunker", ""));
        assertFalse(GoalMatch.place("oe:marker", "", "yard", "oe:marker", "", "port"));
        assertFalse(GoalMatch.place("", "", "", "oe:marker", "", ""));
    }

    @Test
    void reachMatchesNamedSpotAndOptionalMap() {
        assertTrue(GoalMatch.reach("North Bunker", "", "north bunker", "yard"));
        assertTrue(GoalMatch.reach("Dock 3", "port", "dock 3", "PORT"));
        assertFalse(GoalMatch.reach("North Bunker", "", "South Bunker", "yard"));
        assertFalse(GoalMatch.reach("Dock 3", "port", "Dock 3", "yard"));
        assertTrue(GoalMatch.reach("", "port", "anywhere", "port"));
        assertFalse(GoalMatch.reach("", "", "anywhere", "port"));
    }

    @Test
    void headshotFiltersTargetWeaponAndNight() {
        assertTrue(GoalMatch.headshot("", "any", List.of(), false, true, "ot:stray", "strays", "oa:pistol", false));
        assertTrue(GoalMatch.headshot("", "strays", List.of("oa:rifle"), false, true, "ot:stray", "strays", "oa:rifle", false));
        assertFalse(GoalMatch.headshot("", "strays", List.of("oa:rifle"), false, true, "ot:stray", "strays", "oa:pistol", false));
        assertFalse(GoalMatch.headshot("", "wardens", List.of(), false, true, "ot:stray", "strays", "oa:rifle", false));
        assertTrue(GoalMatch.headshot("minecraft:zombie", "strays", List.of(), false, true, "minecraft:zombie", "", "oa:rifle", false));
        assertFalse(GoalMatch.headshot("minecraft:zombie", "strays", List.of(), false, true, "minecraft:skeleton", "strays", "oa:rifle", false));
        assertFalse(GoalMatch.headshot("", "any", List.of(), true, true, "ot:stray", "strays", "oa:rifle", false));
        assertTrue(GoalMatch.headshot("", "any", List.of(), true, true, "ot:stray", "strays", "oa:rifle", true));
        assertTrue(GoalMatch.headshot("", "any", List.of(), true, false, "ot:stray", "strays", "oa:rifle", false));
    }

    @Test
    void rangeChecksDistanceTargetWeaponAndNight() {
        assertTrue(GoalMatch.range("", "any", List.of(), 50.0, false, true, "ot:stray", "strays", "oa:sniper", 50.0, false));
        assertTrue(GoalMatch.range("", "crows", List.of("oa:sniper"), 100.0, false, true, "ot:crow", "crows", "oa:sniper", 125.4, false));
        assertFalse(GoalMatch.range("", "crows", List.of("oa:sniper"), 100.0, false, true, "ot:crow", "crows", "oa:sniper", 99.9, false));
        assertFalse(GoalMatch.range("", "crows", List.of("oa:sniper"), 100.0, false, true, "ot:crow", "crows", "oa:pistol", 150.0, false));
        assertFalse(GoalMatch.range("", "boss", List.of(), 40.0, false, true, "ot:stray", "strays", "oa:sniper", 80.0, false));
        assertFalse(GoalMatch.range("", "any", List.of(), 25.0, true, true, "ot:stray", "strays", "oa:sniper", 60.0, false));
        assertTrue(GoalMatch.range("", "any", List.of(), 25.0, true, true, "ot:stray", "strays", "oa:sniper", 60.0, true));
    }

    @Test
    void exitChecksMapExtractKillsAndNight() {
        assertTrue(GoalMatch.exit("yard", "Old Gate", 0, false, true, "yard", "old gate", 0, false));
        assertFalse(GoalMatch.exit("yard", "Old Gate", 0, false, true, "yard", "North Fence", 0, false));
        assertFalse(GoalMatch.exit("yard", "Old Gate", 0, false, true, "port", "Old Gate", 0, false));
        assertTrue(GoalMatch.exit("", "Helicopter", 3, false, true, "port", "helicopter", 4, false));
        assertFalse(GoalMatch.exit("", "Helicopter", 3, false, true, "port", "helicopter", 2, false));
        assertFalse(GoalMatch.exit("yard", "Old Gate", 0, true, true, "yard", "Old Gate", 0, false));
        assertTrue(GoalMatch.exit("yard", "Old Gate", 0, true, true, "yard", "Old Gate", 0, true));
        assertTrue(GoalMatch.exit("yard", "Old Gate", 0, true, false, "yard", "Old Gate", 0, false));
    }
}
