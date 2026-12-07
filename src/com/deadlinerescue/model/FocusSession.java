package com.deadlinerescue.model;

import java.time.LocalDateTime;

public class FocusSession {
    public enum Status {
        IN_PROGRESS,
        COMPLETED,
        CANCELLED
    }

    private int id;
    private int taskId;
    private LocalDateTime startTime;
    private LocalDateTime endTime;
    private int durationMinutes;
    private String taskTitle = "";
    private Status status = Status.IN_PROGRESS;

    public FocusSession() {
    }

    public FocusSession(int id, int taskId, LocalDateTime startTime, int durationMinutes) {
        this.id = id;
        this.taskId = taskId;
        this.startTime = startTime;
        this.durationMinutes = durationMinutes;
    }

    public int getId() {
        return id;
    }

    public void setId(int id) {
        this.id = id;
    }

    public int getTaskId() {
        return taskId;
    }

    public void setTaskId(int taskId) {
        this.taskId = taskId;
    }

    public LocalDateTime getStartTime() {
        return startTime;
    }

    public void setStartTime(LocalDateTime startTime) {
        this.startTime = startTime;
    }

    public LocalDateTime getEndTime() {
        return endTime;
    }

    public void setEndTime(LocalDateTime endTime) {
        this.endTime = endTime;
    }

    public int getDurationMinutes() {
        return durationMinutes;
    }

    public void setDurationMinutes(int durationMinutes) {
        this.durationMinutes = durationMinutes;
    }

    public String getTaskTitle() {
        return taskTitle;
    }

    public void setTaskTitle(String taskTitle) {
        this.taskTitle = taskTitle == null ? "" : taskTitle;
    }

    public Status getStatus() {
        return status;
    }

    public void setStatus(Status status) {
        this.status = status == null ? Status.IN_PROGRESS : status;
    }
}
