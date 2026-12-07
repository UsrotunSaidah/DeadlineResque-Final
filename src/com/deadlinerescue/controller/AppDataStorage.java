package com.deadlinerescue.controller;

import com.deadlinerescue.model.Subtask;
import com.deadlinerescue.model.Task;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDateTime;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.Base64;
import java.util.List;
import java.util.Properties;

final class AppDataStorage {
    private static final String VERSION = "1";
    private static final int MAX_ITEMS = 100_000;

    private final Path legacyFile;
    private final TaskCsvStorage taskCsvStorage;
    private final SubtaskCsvStorage subtaskCsvStorage;


    AppDataStorage(Path file) {
        this.legacyFile = file;
        Path directory = file.getParent();
        this.taskCsvStorage = new TaskCsvStorage(directory.resolve("tasks.csv"));
        this.subtaskCsvStorage = new SubtaskCsvStorage(directory.resolve("subtasks.csv"));
    }

    Data load() throws IOException {
        List<Task> tasks = taskCsvStorage.load();

        
        if (tasks != null) {
            subtaskCsvStorage.load(tasks);
            return new Data(tasks);
        }

        if (Files.exists(legacyFile)) {
            Properties properties = PomodoroStorage.load(legacyFile);
            try {
                if (!VERSION.equals(required(properties, "version"))) {
                    throw new IllegalArgumentException("Unsupported application data version.");
                }
                tasks = loadLegacyTasks(properties);
                save(tasks);
                Files.deleteIfExists(legacyFile);
                return new Data(tasks);
            } catch (IllegalArgumentException | DateTimeParseException | NullPointerException exception) {
                throw new IOException("Legacy application data file is invalid: " + legacyFile, exception);
            }
        }

        return null;
    }

    void save(List<Task> tasks) throws IOException {
        taskCsvStorage.save(tasks);
        subtaskCsvStorage.save(tasks);
    
    }

    private static List<Task> loadLegacyTasks(Properties properties) {
        List<Task> tasks = new ArrayList<>();
        int taskCount = count(properties, "tasks.count");
        for (int i = 0; i < taskCount; i++) {
            String prefix = "tasks." + i + ".";
            Task task = new Task(integer(properties, prefix + "id"),
                    text(properties, prefix + "title"),
                    text(properties, prefix + "description"),
                    date(properties, prefix + "dueDate"),
                    Task.Priority.valueOf(required(properties, prefix + "priority")));
            task.setCompleted(booleanValue(properties, prefix + "completed"));
            task.setStatus(Task.Status.valueOf(required(properties, prefix + "status")));
            task.setCompletedAt(date(properties, prefix + "completedAt"));
            task.setProject(text(properties, prefix + "project"));
            task.setNotes(text(properties, prefix + "notes"));
            task.setImportance(integer(properties, prefix + "importance"));
            task.setDifficulty(integer(properties, prefix + "difficulty"));
            task.setEstimatedHours(Double.parseDouble(required(properties, prefix + "estimatedHours")));
            task.setTrackedSeconds(Long.parseLong(required(properties, prefix + "trackedSeconds")));

            int subtaskCount = count(properties, prefix + "subtasks.count");
            for (int j = 0; j < subtaskCount; j++) {
                String subtaskPrefix = prefix + "subtasks." + j + ".";
                task.getSubtasks().add(new Subtask(
                        text(properties, subtaskPrefix + "title"),
                        booleanValue(properties, subtaskPrefix + "done")));
            }
            tasks.add(task);
        }
        return tasks;
    }

   

    

    private static int count(Properties properties, String key) {
        int value = integer(properties, key);
        if (value < 0 || value > MAX_ITEMS) {
            throw new IllegalArgumentException("Invalid item count for " + key);
        }
        return value;
    }

    private static int integer(Properties properties, String key) {
        return Integer.parseInt(required(properties, key));
    }

    private static boolean booleanValue(Properties properties, String key) {
        String value = required(properties, key);
        if (!"true".equalsIgnoreCase(value) && !"false".equalsIgnoreCase(value)) {
            throw new IllegalArgumentException("Invalid boolean value for " + key);
        }
        return Boolean.parseBoolean(value);
    }

    private static LocalDateTime date(Properties properties, String key) {
        String value = required(properties, key);
        return value.isEmpty() ? null : LocalDateTime.parse(value);
    }

    private static String text(Properties properties, String key) {
        return new String(Base64.getDecoder().decode(required(properties, key)), StandardCharsets.UTF_8);
    }

    private static String required(Properties properties, String key) {
        String value = properties.getProperty(key);
        if (value == null) {
            throw new IllegalArgumentException("Missing property " + key);
        }
        return value;
    }

    static final class Data {
        final List<Task> tasks;

        Data(List<Task> tasks) {
            this.tasks = tasks;
           
        }
    }
}
