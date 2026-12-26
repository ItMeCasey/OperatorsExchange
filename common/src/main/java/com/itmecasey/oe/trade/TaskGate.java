package com.itmecasey.oe.trade;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Pure task-progression gating and graph validation helpers.
 * A task is unlocked when the player meets its minimum trader loyalty level
 * and has completed every prerequisite task that exists as a non-rotating task.
 */
public final class TaskGate {
    public record Spec(String trader, String id, List<String> after, int level, String rotation) {
        public Spec {
            after = after == null ? List.of() : List.copyOf(after);
            level = Math.max(1, level);
            rotation = rotation == null ? "" : rotation;
        }
    }

    private TaskGate() {
    }

    /** True when {@code task} can be worked on and turned in at {@code traderLevel} given {@code done}. */
    public static boolean isUnlocked(Spec task, int traderLevel, Set<String> done, Set<String> existingNonRotating) {
        return traderLevel >= task.level() && missingPrereqs(task, done, existingNonRotating).isEmpty();
    }

    /** Prerequisite task IDs that exist in {@code existingNonRotating} and are not yet in {@code done}. */
    public static List<String> missingPrereqs(Spec task, Set<String> done, Set<String> existingNonRotating) {
        List<String> missing = new ArrayList<>();
        for (String before : task.after()) {
            if (existingNonRotating.contains(before) && !done.contains(before)) {
                missing.add(before);
            }
        }
        return missing;
    }

    /** The required trader level if {@code traderLevel} is too low, or 0 if the level requirement is met. */
    public static int missingLevel(Spec task, int traderLevel) {
        return traderLevel < task.level() ? task.level() : 0;
    }

    /**
     * Validates a task graph. Returns a list of human-readable problem descriptions (empty when valid).
     * Checks for duplicate IDs, dangling prerequisite references, rotating tasks used as prerequisites,
     * prerequisite cycles, and level-needs deadlocks (where unlocking level L requires a task gated at level >= L).
     */
    public static List<String> validate(List<Spec> tasks, Map<String, Integer> levelNeeds, boolean checkDangling) {
        List<String> problems = new ArrayList<>();
        Map<String, Spec> byId = new HashMap<>();
        Set<String> nonRotating = new HashSet<>();
        for (Spec task : tasks) {
            if (byId.putIfAbsent(task.id(), task) != null) {
                problems.add("Duplicate task id: " + task.id());
            }
            if (task.rotation().isEmpty()) {
                nonRotating.add(task.id());
            }
        }
        for (Spec task : tasks) {
            for (String before : task.after()) {
                Spec target = byId.get(before);
                if (target == null) {
                    if (checkDangling) {
                        problems.add("Task " + task.id() + " requires missing task " + before);
                    }
                } else if (!target.rotation().isEmpty()) {
                    problems.add("Task " + task.id() + " requires rotating task " + before);
                }
            }
        }
        // Check level_needs deadlocks: a task required to reach trader level L must be unlockable below L.
        for (Map.Entry<String, Integer> entry : levelNeeds.entrySet()) {
            String taskId = entry.getKey();
            int unlocksLevel = entry.getValue();
            Spec task = byId.get(taskId);
            if (task == null) {
                if (checkDangling) {
                    problems.add("level_needs for level " + unlocksLevel + " references missing task " + taskId);
                }
                continue;
            }
            if (task.level() >= unlocksLevel) {
                problems.add("Deadlock: task " + taskId + " unlocks level " + unlocksLevel + " but requires level " + task.level());
            }
        }
        // 3-color DFS cycle detection across non-rotating prerequisite edges.
        Map<String, Integer> state = new HashMap<>(); // 0/absent=unvisited, 1=visiting, 2=done
        for (Spec task : tasks) {
            if (state.getOrDefault(task.id(), 0) == 0) {
                dfs(task.id(), byId, nonRotating, state, new ArrayList<>(), problems);
            }
        }
        return problems;
    }

    private static void dfs(String id, Map<String, Spec> byId, Set<String> nonRotating, Map<String, Integer> state, List<String> path, List<String> problems) {
        state.put(id, 1);
        path.add(id);
        Spec task = byId.get(id);
        if (task != null) {
            for (String before : task.after()) {
                if (!nonRotating.contains(before)) {
                    continue;
                }
                int nextState = state.getOrDefault(before, 0);
                if (nextState == 1) {
                    int start = path.indexOf(before);
                    List<String> cycle = new ArrayList<>(path.subList(start, path.size()));
                    cycle.add(before);
                    problems.add("Cycle detected: " + String.join(" -> ", cycle));
                } else if (nextState == 0) {
                    dfs(before, byId, nonRotating, state, path, problems);
                }
            }
        }
        path.removeLast();
        state.put(id, 2);
    }
}
