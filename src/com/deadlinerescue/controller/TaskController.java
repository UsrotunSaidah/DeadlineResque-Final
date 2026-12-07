package com.deadlinerescue.controller;

import com.deadlinerescue.model.Task;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

public class TaskController {
    private final List<Task> tasks = new ArrayList<>();
    private int nextId = 1;
    private Runnable changeListener = () -> { };

    public Task addTask(String title, String description, java.time.LocalDateTime dueDate, Task.Priority priority) {
        Task task = new Task(nextId++, title, description, dueDate, priority);
        tasks.add(task);
        changeListener.run();
        return task;
    }

    /** Registers a fully configured task (subtasks, notes, etc.) and assigns its id. */
    public Task addTask(Task task) {
        task.setId(nextId++);
        tasks.add(task);
        changeListener.run();
        return task;
    }

    public boolean updateTask(Task task) {
        Optional<Task> existing = findTaskById(task.getId());
        if (existing.isEmpty()) {
            return false;
        }
        int index = tasks.indexOf(existing.get());
        tasks.set(index, task);
        changeListener.run();
        return true;
    }

    public boolean deleteTask(int id) {
        boolean removed = tasks.removeIf(task -> task.getId() == id);
        if (removed) {
            changeListener.run();
        }
        return removed;
    }

    public Optional<Task> findTaskById(int id) {
        return tasks.stream().filter(task -> task.getId() == id).findFirst();
    }

    public void markCompleted(int id, boolean completed) {
        findTaskById(id).ifPresent(task -> {
            if (completed) {
                task.getSubtasks().forEach(subtask -> subtask.setDone(true));
            }
            task.setCompleted(completed);
            changeListener.run();
        });
    }

    public List<Task> getTasks() {
        return new ArrayList<>(tasks);
    }

    public List<Task> getPendingTasks() {
        return tasks.stream().filter(task -> !task.isCompleted()).toList();
    }

    void restoreTasks(List<Task> restoredTasks) {
        if (!tasks.isEmpty()) {
            throw new IllegalStateException("Tasks can only be restored before tasks are added.");
        }
        tasks.addAll(restoredTasks);
        nextId = restoredTasks.stream().mapToInt(Task::getId).max().orElse(0) + 1;
    }

    void setChangeListener(Runnable changeListener) {
        this.changeListener = changeListener == null ? () -> { } : changeListener;
    }
}
