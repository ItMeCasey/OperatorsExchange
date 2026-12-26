package com.itmecasey.oe.trade;

import java.util.List;
import java.util.Locale;

/** Pure matching rules for trader task objectives that count as events happen. */
public final class GoalMatch {
    private GoalMatch() {
    }

    /** True when {@code goalWeapons} is empty or contains {@code weapon}. */
    public static boolean matchesWeapon(List<String> goalWeapons, String weapon) {
        if (goalWeapons.isEmpty()) {
            return true;
        }
        return weapon != null && !weapon.isEmpty() && goalWeapons.contains(weapon);
    }

    /** True when {@code goalEntity} (if non-empty) matches {@code victimEntity}, else {@code victimGroup} matches {@code goalGroup} (or {@code any}). */
    public static boolean matchesTarget(String goalEntity, String goalGroup, String victimEntity, String victimGroup) {
        if (goalEntity != null && !goalEntity.isEmpty()) {
            return goalEntity.equals(victimEntity);
        }
        if (victimGroup == null || victimGroup.isEmpty()) {
            return false;
        }
        String needed = goalGroup == null || goalGroup.isEmpty() ? "any" : goalGroup;
        return needed.equals("any") || needed.equals(victimGroup);
    }

    private static boolean matchesName(String expected, String actual) {
        if (expected == null || expected.isEmpty()) {
            return true;
        }
        if (actual == null || actual.isEmpty()) {
            return false;
        }
        return expected.trim().toLowerCase(Locale.ROOT).equals(actual.trim().toLowerCase(Locale.ROOT));
    }

    private static boolean matchesTime(boolean goalNight, boolean isNight, boolean nightGoalsEnabled) {
        return !goalNight || isNight || !nightGoalsEnabled;
    }

    /** Matches a {@code place} objective: item must match; spot and map match when the goal specifies them. */
    public static boolean place(String goalItem, String goalSpot, String goalMap, String placedItem, String placedSpot, String placedMap) {
        if (goalItem == null || goalItem.isEmpty() || placedItem == null || !goalItem.equals(placedItem)) {
            return false;
        }
        return matchesName(goalSpot, placedSpot) && matchesName(goalMap, placedMap);
    }

    /** Matches a {@code reach} objective: spot must match (case-insensitive), and map matches when the goal specifies it. */
    public static boolean reach(String goalSpot, String goalMap, String reachedSpot, String reachedMap) {
        if (goalSpot != null && !goalSpot.isEmpty() && !matchesName(goalSpot, reachedSpot)) {
            return false;
        }
        if ((goalSpot == null || goalSpot.isEmpty()) && (goalMap == null || goalMap.isEmpty())) {
            return false;
        }
        return matchesName(goalMap, reachedMap);
    }

    /** Matches a {@code headshot} objective: target, optional weapon filter, and optional night restriction. */
    public static boolean headshot(String goalEntity, String goalGroup, List<String> goalWeapons, boolean goalNight, boolean nightGoalsEnabled,
            String victimEntity, String victimGroup, String weapon, boolean isNight) {
        return matchesTime(goalNight, isNight, nightGoalsEnabled)
            && matchesWeapon(goalWeapons, weapon)
            && matchesTarget(goalEntity, goalGroup, victimEntity, victimGroup);
    }

    /** Matches a {@code range} objective: distance at least {@code goalDistance} meters, target, optional weapon filter, and optional night restriction. */
    public static boolean range(String goalEntity, String goalGroup, List<String> goalWeapons, double goalDistance, boolean goalNight, boolean nightGoalsEnabled,
            String victimEntity, String victimGroup, String weapon, double meters, boolean isNight) {
        return meters >= goalDistance
            && matchesTime(goalNight, isNight, nightGoalsEnabled)
            && matchesWeapon(goalWeapons, weapon)
            && matchesTarget(goalEntity, goalGroup, victimEntity, victimGroup);
    }

    /** Matches an {@code exit} objective: optional map, named extract (case-insensitive), optional minimum kills in group, and optional night restriction. */
    public static boolean exit(String goalMap, String goalExtract, int goalKills, boolean goalNight, boolean nightGoalsEnabled,
            String map, String extract, int killsInGroup, boolean isNight) {
        return matchesTime(goalNight, isNight, nightGoalsEnabled)
            && matchesName(goalMap, map)
            && matchesName(goalExtract, extract)
            && killsInGroup >= goalKills;
    }
}
