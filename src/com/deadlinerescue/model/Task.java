package com.deadlinerescue.model;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

public class Task {
    private int id;
    private String title;
    private String description;
    private LocalDateTime dueDate;
    private LocalDateTime completedAt;
    private Priority priority;
    private boolean completed;

    // Extra detail used by Task Detail and Priority Center.
    private Status status = Status.NOT_STARTED;
    private String project = "";
    private String notes = "";
    private int importance = 3;          // 1 (rendah) .. 5 (sangat penting)
    private int difficulty = 3;          // 1 (mudah) .. 5 (sulit)
    private double estimatedHours = 2.0; // estimasi total waktu pengerjaan
    private long trackedSeconds;         // total waktu yang sudah dicatat
    private final List<Subtask> subtasks = new ArrayList<>();

    public enum Priority {
        LOW,
        MEDIUM,
        HIGH
    }

    public enum Status {
        NOT_STARTED("Not Started"),
        IN_PROGRESS("In Progress"),
        ON_HOLD("On Hold"),
        COMPLETED("Completed"),
        OVERDUE("Overdue");

        private final String label;

        Status(String label) {
            this.label = label;
        }

        public String getLabel() {
            return label;
        }

        @Override
        public String toString() {
            return label;
        }
    }

    public Task() {
        this.priority = Priority.MEDIUM;
    }

    public Task(int id, String title, String description, LocalDateTime dueDate, Priority priority) {
        this.id = id;
        this.title = title;
        this.description = description;
        this.dueDate = dueDate;
        this.priority = priority == null ? Priority.MEDIUM : priority;
        this.importance = importanceFor(this.priority);
        this.completed = false;
    }

    private static int importanceFor(Priority priority) {
        switch (priority) {
            case HIGH:
                return 4;
            case LOW:
                return 2;
            default:
                return 3;
        }
    }

    public int getId() {
        return id;
    }

    public void setId(int id) {
        this.id = id;
    }

    public String getTitle() {
        return title;
    }

    public void setTitle(String title) {
        this.title = title;
    }

    public String getDescription() {
        return description;
    }

    public void setDescription(String description) {
        this.description = description;
    }

    public LocalDateTime getDueDate() {
        return dueDate;
    }

    public void setDueDate(LocalDateTime dueDate) {
        this.dueDate = dueDate;
    }

    public Priority getPriority() {
        return priority;
    }

    public void setPriority(Priority priority) {
        this.priority = priority == null ? Priority.MEDIUM : priority;
    }

    public boolean isCompleted() {
        return completed;
    }

    public LocalDateTime getCompletedAt() {
        return completedAt;
    }

    public void setCompletedAt(LocalDateTime completedAt) {
        this.completedAt = completedAt;
    }

    public void setCompleted(boolean completed) {
        this.completed = completed;
        if (completed) {
            this.status = Status.COMPLETED;
            if (completedAt == null) {
                completedAt = LocalDateTime.now();
            }
        } else if (this.status == Status.COMPLETED) {
            this.status = getCompletedSubtaskCount() > 0 ? Status.IN_PROGRESS : Status.NOT_STARTED;
            completedAt = null;
        } else {
            completedAt = null;
        }
    }

    public Status getStatus() {
        return status;
    }

    /** Changing the status to or from COMPLETED keeps {@link #isCompleted()} in sync. */
    public void setStatus(Status status) {
        this.status = status == null ? Status.NOT_STARTED : status;
        this.completed = this.status == Status.COMPLETED;
        if (completed) {
            if (completedAt == null) {
                completedAt = LocalDateTime.now();
            }
        } else {
            completedAt = null;
        }
    }

    public String getProject() {
        return project;
    }

    public void setProject(String project) {
        this.project = project == null ? "" : project;
    }

    public String getNotes() {
        return notes;
    }

    public void setNotes(String notes) {
        this.notes = notes == null ? "" : notes;
    }

    public int getImportance() {
        return importance;
    }

    /** Also keeps the coarse {@link Priority} label consistent with the 1-5 importance. */
    public void setImportance(int importance) {
        this.importance = clamp(importance);
        this.priority = this.importance >= 4 ? Priority.HIGH
                : this.importance == 3 ? Priority.MEDIUM : Priority.LOW;
    }

    public int getDifficulty() {
        return difficulty;
    }

    public void setDifficulty(int difficulty) {
        this.difficulty = clamp(difficulty);
    }

    public double getEstimatedHours() {
        return estimatedHours;
    }

    public void setEstimatedHours(double estimatedHours) {
        this.estimatedHours = Math.max(0.5, estimatedHours);
    }

    public long getTrackedSeconds() {
        return trackedSeconds;
    }

    public void setTrackedSeconds(long trackedSeconds) {
        this.trackedSeconds = Math.max(0, trackedSeconds);
    }

    public void addTrackedSeconds(long seconds) {
        if (seconds > 0) {
            this.trackedSeconds += seconds;
        }
    }

    /** Live list: callers may toggle {@link Subtask#setDone(boolean)} directly. */
    public List<Subtask> getSubtasks() {
        return subtasks;
    }

    public Subtask addSubtask(String title) {
        Subtask subtask = new Subtask(title);
        subtasks.add(subtask);
        return subtask;
    }

    public int getCompletedSubtaskCount() {
        return (int) subtasks.stream().filter(Subtask::isDone).count();
    }

    /** Progress 0-100 based on finished subtasks (or the completed flag when there are none). */
    public int getProgressPercent() {
        if (subtasks.isEmpty()) {
            return completed ? 100 : 0;
        }
        return (int) Math.round(getCompletedSubtaskCount() * 100.0 / subtasks.size());
    }

    private static int clamp(int value) {
        return Math.max(1, Math.min(5, value));
    }
}
