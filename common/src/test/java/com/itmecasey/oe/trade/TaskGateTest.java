package com.itmecasey.oe.trade;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;
import java.util.stream.Stream;
import org.junit.jupiter.api.Test;

class TaskGateTest {
    private static final Path DATA_DIR = Path.of("..", "version-26.3", "src", "main", "resources", "data", "oe", "oe");

    @Test
    void unlockChecksPrereqsAndLoyaltyLevel() {
        TaskGate.Spec task = new TaskGate.Spec("oe:peddler", "peddler_5", List.of("peddler_4", "ghost_optional"), 2, "");
        Set<String> existing = Set.of("peddler_4", "peddler_5");

        assertFalse(TaskGate.isUnlocked(task, 1, Set.of(), existing));
        assertFalse(TaskGate.isUnlocked(task, 2, Set.of(), existing));
        assertFalse(TaskGate.isUnlocked(task, 1, Set.of("peddler_4"), existing));
        assertTrue(TaskGate.isUnlocked(task, 2, Set.of("peddler_4"), existing));

        assertEquals(List.of("peddler_4"), TaskGate.missingPrereqs(task, Set.of(), existing));
        assertEquals(List.of(), TaskGate.missingPrereqs(task, Set.of("peddler_4"), existing));
        assertEquals(2, TaskGate.missingLevel(task, 1));
        assertEquals(0, TaskGate.missingLevel(task, 2));
    }

    @Test
    void validateCatchesCyclesDanglingDuplicatesRotatingAndDeadlocks() {
        List<TaskGate.Spec> bad = List.of(
            new TaskGate.Spec("oe:t", "a", List.of("b"), 1, ""),
            new TaskGate.Spec("oe:t", "b", List.of("a"), 1, ""),
            new TaskGate.Spec("oe:t", "dup", List.of(), 1, ""),
            new TaskGate.Spec("oe:t", "dup", List.of("missing_id"), 1, ""),
            new TaskGate.Spec("oe:t", "daily_x", List.of(), 1, "daily"),
            new TaskGate.Spec("oe:t", "bad_rot", List.of("daily_x"), 1, ""),
            new TaskGate.Spec("oe:t", "unlock_l2", List.of(), 2, "")
        );
        List<String> problems = TaskGate.validate(bad, Map.of("unlock_l2", 2), true);
        assertTrue(problems.stream().anyMatch(p -> p.contains("Cycle detected")), () -> "Expected cycle: " + problems);
        assertTrue(problems.stream().anyMatch(p -> p.contains("Duplicate task id: dup")), () -> "Expected duplicate: " + problems);
        assertTrue(problems.stream().anyMatch(p -> p.contains("missing task missing_id")), () -> "Expected dangling: " + problems);
        assertTrue(problems.stream().anyMatch(p -> p.contains("rotating task daily_x")), () -> "Expected rotating ref: " + problems);
        assertTrue(problems.stream().anyMatch(p -> p.contains("Deadlock")), () -> "Expected deadlock: " + problems);
    }

    @Test
    void shippedTaskGraphIsValidAndProperlyGated() throws IOException {
        List<TaskGate.Spec> allTasks = new ArrayList<>();
        Map<String, Integer> levelNeeds = new HashMap<>();
        Map<String, TaskGate.Spec> byId = new HashMap<>();
        Set<String> nonRotating = new HashSet<>();

        try (Stream<Path> files = Files.list(DATA_DIR.resolve("trader"))) {
            for (Path file : files.filter(p -> p.toString().endsWith(".json")).sorted().toList()) {
                JsonObject obj = JsonParser.parseString(Files.readString(file)).getAsJsonObject();
                if (obj.has("level_needs")) {
                    for (Map.Entry<String, JsonElement> entry : obj.getAsJsonObject("level_needs").entrySet()) {
                        levelNeeds.put(entry.getValue().getAsString(), Integer.parseInt(entry.getKey()));
                    }
                }
            }
        }

        try (Stream<Path> files = Files.list(DATA_DIR.resolve("task"))) {
            for (Path file : files.filter(p -> p.toString().endsWith(".json")).sorted().toList()) {
                JsonObject obj = JsonParser.parseString(Files.readString(file)).getAsJsonObject();
                String trader = obj.get("trader").getAsString();
                for (JsonElement elem : obj.getAsJsonArray("tasks")) {
                    JsonObject task = elem.getAsJsonObject();
                    String id = task.get("id").getAsString();
                    List<String> after = new ArrayList<>();
                    if (task.has("after")) {
                        JsonArray arr = task.getAsJsonArray("after");
                        arr.forEach(e -> after.add(e.getAsString()));
                    }
                    int level = task.has("level") ? task.get("level").getAsInt() : 1;
                    String rotation = task.has("rotation") ? task.get("rotation").getAsString() : "";
                    TaskGate.Spec spec = new TaskGate.Spec(trader, id, after, level, rotation);
                    allTasks.add(spec);
                    byId.put(id, spec);
                    if (rotation.isEmpty()) {
                        nonRotating.add(id);
                    }
                }
            }
        }

        // Strict graph validation: no cycles, no dangling prereqs, no duplicates, no deadlocks.
        List<String> problems = TaskGate.validate(allTasks, levelNeeds, true);
        assertEquals(List.of(), problems, () -> "Shipped task graph has problems: " + problems);

        // Fresh save: only 1 starter task per answering trader (collector requires pawnbroker LL2 + pawnbroker_4).
        Set<String> freshUnlocked = allTasks.stream()
            .filter(t -> TaskGate.isUnlocked(t, 1, Set.of(), nonRotating))
            .map(TaskGate.Spec::id)
            .collect(Collectors.toSet());
        assertEquals(Set.of("peddler_1", "technician_1", "pawnbroker_1", "quartermaster_1", "importer_1", "medic_1"), freshUnlocked);

        // Mid/late/place/side tasks are strictly locked on a fresh save.
        for (String lockedId : List.of("peddler_2", "peddler_s1", "peddler_p1", "peddler_p4", "peddler_5", "technician_p4", "medic_p1", "collector_1")) {
            assertFalse(TaskGate.isUnlocked(byId.get(lockedId), 1, Set.of(), nonRotating), lockedId + " should be locked at start");
        }

        // Completing peddler_1 unlocks its immediate fan-out but not deeper chain or LL2 tasks.
        Set<String> afterIntro = Set.of("peddler_1");
        assertTrue(TaskGate.isUnlocked(byId.get("peddler_2"), 1, afterIntro, nonRotating));
        assertTrue(TaskGate.isUnlocked(byId.get("peddler_3"), 1, afterIntro, nonRotating));
        assertTrue(TaskGate.isUnlocked(byId.get("peddler_s1"), 1, afterIntro, nonRotating));
        assertTrue(TaskGate.isUnlocked(byId.get("peddler_p1"), 1, afterIntro, nonRotating));
        assertTrue(TaskGate.isUnlocked(byId.get("peddler_d1"), 1, afterIntro, nonRotating));
        assertFalse(TaskGate.isUnlocked(byId.get("peddler_4"), 1, afterIntro, nonRotating));
        assertFalse(TaskGate.isUnlocked(byId.get("peddler_p4"), 1, afterIntro, nonRotating));

        // LL2 gating: peddler_5 stays locked even after peddler_4 until trader reaches LL2.
        Set<String> afterTier1 = Set.of("peddler_1", "peddler_2", "peddler_3", "peddler_4");
        assertFalse(TaskGate.isUnlocked(byId.get("peddler_5"), 1, afterTier1, nonRotating));
        assertTrue(TaskGate.isUnlocked(byId.get("peddler_5"), 2, afterTier1, nonRotating));

        // Cross-trader gating: collector_1 unlocks after pawnbroker_4.
        assertFalse(TaskGate.isUnlocked(byId.get("collector_1"), 1, Set.of("pawnbroker_1"), nonRotating));
        assertTrue(TaskGate.isUnlocked(byId.get("collector_1"), 1, Set.of("pawnbroker_4"), nonRotating));

        // Reachability: simulating completing every unlocked task and advancing trader levels reaches 100% of tasks.
        Set<String> done = new HashSet<>();
        Map<String, Integer> levels = new HashMap<>();
        allTasks.forEach(t -> levels.put(t.trader(), 1));
        boolean progressed = true;
        while (progressed) {
            progressed = false;
            for (TaskGate.Spec task : allTasks) {
                if (!done.contains(task.id()) && TaskGate.isUnlocked(task, levels.get(task.trader()), done, nonRotating)) {
                    done.add(task.id());
                    progressed = true;
                    Integer unlocks = levelNeeds.get(task.id());
                    if (unlocks != null && unlocks > levels.get(task.trader())) {
                        levels.put(task.trader(), unlocks);
                    }
                }
            }
        }
        Set<String> unreachable = allTasks.stream().map(TaskGate.Spec::id).filter(id -> !done.contains(id)).collect(Collectors.toSet());
        assertEquals(Set.of(), unreachable, () -> "Unreachable tasks: " + unreachable);
    }
}
