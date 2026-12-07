package com.deadlinerescue.controller;

import com.deadlinerescue.model.FocusSession;
import com.deadlinerescue.model.Task;
import java.time.LocalDateTime;
import java.util.List;

public class DashboardController {
    private final TaskController taskController;
    private final FocusController focusController;

    public DashboardController(TaskController taskController,
                               FocusController focusController) {
        this.taskController = taskController;
        this.focusController = focusController;
    }

    public int getPendingTaskCount() {
        return taskController.getPendingTasks().size();
    }

    public int getCompletedTaskCount() {
        return taskController.getTasks().stream()
                .filter(Task::isCompleted)
                .toList()
                .size();
    }

    public int getDueTaskCount(LocalDateTime now) {
        return taskController.getPendingTasks().stream()
                .filter(task -> task.getDueDate() != null)
                .filter(task -> task.getDueDate().isBefore(now))
                .toList()
                .size();
    }

    
    public int getCompletedFocusMinutes() {
        return focusController.getSessions().stream()
                .filter(session -> session.getEndTime() != null)
                .mapToInt(FocusSession::getDurationMinutes)
                .sum();
    }

    public List<Task> getPendingTasks() {
        return taskController.getPendingTasks();
    }
}
