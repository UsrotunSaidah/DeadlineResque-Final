package com.deadlinerescue.controller;

import com.deadlinerescue.model.Task;
import java.time.Duration;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;


public class PriorityController {
    public enum Level {
        HIGH("High Priority", "Kerjakan sekarang"),
        IMPORTANT("Important", "Prioritas tinggi"),
        NEXT("Next", "Kerjakan berikutnya"),
        LATER("Later", "Bisa dijadwalkan nanti");

        private final String label;
        private final String recommendation;

        Level(String label, String recommendation) {
            this.label = label;
            this.recommendation = recommendation;
        }

        public String getLabel() {
            return label;
        }

        public String getRecommendation() {
            return recommendation;
        }
    }

    
    public record Ranked(int rank, Task task, int score, Level level, String reason) {
    }

    private static final double URGENCY_HORIZON_HOURS = 7 * 24.0;
    private static final double LONG_TASK_HOURS = 20.0;
    private static final int URGENT_WITHIN_HOURS = 48;

    private final TaskController taskController;

    public PriorityController(TaskController taskController) {
        this.taskController = taskController;
    }

    public int calculateScore(Task task) {
        return calculateScore(task, LocalDateTime.now());
    }

    public int calculateScore(Task task, LocalDateTime now) {
        double progress = task.getProgressPercent() / 100.0;
        double remainingWork = 1.0 - progress;

        double deadline;
        if (task.getDueDate() == null) {
            deadline = 0.15;
        } else {
            double hoursLeft = hoursLeft(task, now);
            if (hoursLeft <= 0) {
                deadline = 1.0;
            } else {
                double urgency = clamp01(1.0 - hoursLeft / URGENCY_HORIZON_HOURS);
                double pressure = clamp01(task.getEstimatedHours() * remainingWork / hoursLeft);
                deadline = 0.7 * urgency + 0.3 * pressure;
            }
        }
        double importance = (task.getImportance() - 1) / 4.0;
        double difficulty = (task.getDifficulty() - 1) / 4.0;
        double duration = clamp01(task.getEstimatedHours() / LONG_TASK_HOURS);

        double score = 0.40 * deadline + 0.25 * importance + 0.15 * remainingWork
                + 0.10 * difficulty + 0.10 * duration;
        return (int) Math.round(score * 100);
    }

    public Level levelFor(int score) {
        if (score >= 80) {
            return Level.HIGH;
        }
        if (score >= 60) {
            return Level.IMPORTANT;
        }
        return score >= 40 ? Level.NEXT : Level.LATER;
    }

    public List<Ranked> getRanking(LocalDateTime now) {
        List<Task> pending = new ArrayList<>(taskController.getPendingTasks());
        List<int[]> scored = new ArrayList<>();
        for (int i = 0; i < pending.size(); i++) {
            scored.add(new int[] {i, calculateScore(pending.get(i), now)});
        }
        scored.sort(Comparator.<int[]>comparingInt(entry -> -entry[1])
                .thenComparing(entry -> pending.get(entry[0]).getDueDate(),
                        Comparator.nullsLast(Comparator.naturalOrder())));
        List<Ranked> ranking = new ArrayList<>();
        for (int[] entry : scored) {
            Task task = pending.get(entry[0]);
            ranking.add(new Ranked(ranking.size() + 1, task, entry[1], levelFor(entry[1]),
                    reasonFor(task, now)));
        }
        return ranking;
    }

    public List<Ranked> getRanking() {
        return getRanking(LocalDateTime.now());
    }

    
    public List<Task> getUrgentTasks(LocalDateTime now) {
        return taskController.getPendingTasks().stream()
                .filter(task -> task.getDueDate() != null)
                .filter(task -> hoursLeft(task, now) <= URGENT_WITHIN_HOURS)
                .sorted(Comparator.comparing(Task::getDueDate))
                .toList();
    }

    public static double hoursLeft(Task task, LocalDateTime now) {
        if (task.getDueDate() == null) {
            return Double.POSITIVE_INFINITY;
        }
        return Duration.between(now, task.getDueDate()).toMinutes() / 60.0;
    }

   
    public static String dueLabel(Task task, LocalDateTime now) {
        if (task.getDueDate() == null) {
            return "No deadline";
        }
        double hours = hoursLeft(task, now);
        if (hours <= 0) {
            double late = -hours;
            return late < 24 ? "Overdue " + Math.max(1, (int) late) + " hours"
                    : "Overdue " + (int) (late / 24) + " days";
        }
        if (hours < 1) {
            return "Due in " + Math.max(1, (int) Math.round(hours * 60)) + " min!";
        }
        if (hours < 12) {
            int whole = (int) Math.round(hours);
            return "Due in " + whole + (whole == 1 ? " hour!" : " hours!");
        }
        if (task.getDueDate().toLocalDate().equals(now.toLocalDate().plusDays(1))) {
            return "Due tomorrow";
        }
        if (hours < 24) {
            return "Due in " + (int) Math.round(hours) + " hours";
        }
        return "Due in " + (int) (hours / 24) + " days";
    }

   
    public String reasonFor(Task task, LocalDateTime now) {
        String lead;
        if (task.getDueDate() == null) {
            lead = "Belum ada deadline";
        } else {
            double hours = hoursLeft(task, now);
            if (hours <= 0) {
                lead = "Deadline sudah lewat";
            } else if (hours < 24) {
                lead = "Deadline sangat dekat (" + timeLeftText(hours) + ")";
            } else if (hours < 72) {
                lead = "Deadline dekat (" + timeLeftText(hours) + ")";
            } else {
                lead = "Deadline masih " + timeLeftText(hours);
            }
        }
        List<String> extras = new ArrayList<>();
        if (task.getImportance() >= 4) {
            extras.add("bobot nilai tinggi");
        }
        if (task.getDifficulty() >= 4) {
            extras.add("tingkat kesulitan tinggi");
        }
        if (task.getProgressPercent() < 50 && task.getEstimatedHours() >= 8) {
            extras.add("sisa pengerjaan masih banyak");
        }
        if (extras.isEmpty()) {
            return lead + ".";
        }
        String joined = extras.size() == 1 ? extras.get(0)
                : String.join(", ", extras.subList(0, extras.size() - 1))
                        + " dan " + extras.get(extras.size() - 1);
        return lead + " dan " + joined + ".";
    }

    private static String timeLeftText(double hours) {
        if (hours < 1) {
            return Math.max(1, (int) Math.round(hours * 60)) + " menit lagi";
        }
        if (hours < 24) {
            return (int) Math.round(hours) + " jam lagi";
        }
        return (int) (hours / 24) + " hari lagi";
    }

    private static double clamp01(double value) {
        return Math.max(0.0, Math.min(1.0, value));
    }
}
