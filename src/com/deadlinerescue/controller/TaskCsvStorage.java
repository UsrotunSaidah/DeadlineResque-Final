package com.deadlinerescue.controller;

import com.deadlinerescue.model.Task;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.time.LocalDateTime;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

final class TaskCsvStorage {
    private static final String[] HEADERS = {
        "id", "title", "description", "dueDate", "completedAt", "priority", "completed",
        "status", "project", "notes", "importance", "difficulty", "estimatedHours",
        "trackedSeconds"
    };

    private final Path file;

    TaskCsvStorage(Path file) {
        this.file = file;
    }

    List<Task> load() throws IOException {
        if (!Files.exists(file)) {
            return null;
        }

        List<List<String>> rows;
        try {
            rows = parseCsv(Files.readString(file, StandardCharsets.UTF_8));
        } catch (DateTimeParseException | IllegalArgumentException exception) {
            throw new IOException("Task CSV file is invalid: " + file, exception);
        }
        if (rows.isEmpty()) {
            throw new IOException("Task CSV file is empty: " + file);
        }

        Map<String, Integer> columns = new LinkedHashMap<>();
        List<String> header = rows.get(0);
        for (int i = 0; i < header.size(); i++) {
            columns.put(header.get(i), i);
        }
        for (String requiredHeader : HEADERS) {
            if (!columns.containsKey(requiredHeader)) {
                throw new IOException("Task CSV file is missing column '" + requiredHeader + "': " + file);
            }
        }

        List<Task> tasks = new ArrayList<>();
        try {
            for (int i = 1; i < rows.size(); i++) {
                List<String> row = rows.get(i);
                if (row.stream().allMatch(String::isEmpty)) {
                    continue;
                }

                Task task = new Task(
                    integer(row, columns, "id"),
                    text(row, columns, "title"),
                    text(row, columns, "description"),
                    date(row, columns, "dueDate"),
                    Task.Priority.valueOf(required(row, columns, "priority")));
                task.setCompletedAt(date(row, columns, "completedAt"));
                task.setCompleted(booleanValue(row, columns, "completed"));
                task.setStatus(Task.Status.valueOf(required(row, columns, "status")));
                task.setCompletedAt(date(row, columns, "completedAt"));
                task.setProject(text(row, columns, "project"));
                task.setNotes(text(row, columns, "notes"));
                task.setImportance(integer(row, columns, "importance"));
                task.setDifficulty(integer(row, columns, "difficulty"));
                task.setEstimatedHours(Double.parseDouble(required(row, columns, "estimatedHours")));
                task.setTrackedSeconds(Long.parseLong(required(row, columns, "trackedSeconds")));
                tasks.add(task);
            }
        } catch (IllegalArgumentException | DateTimeParseException | IndexOutOfBoundsException exception) {
            throw new IOException("Task CSV file is invalid: " + file, exception);
        }
        return tasks;
    }

    void save(List<Task> tasks) throws IOException {
        Path parent = file.getParent();
        if (parent != null) {
            Files.createDirectories(parent);
        }

        StringBuilder csv = new StringBuilder();
        appendRow(csv, List.of(HEADERS));
        for (Task task : tasks) {
            List<String> row = List.of(
                Integer.toString(task.getId()),
                text(task.getTitle()),
                text(task.getDescription()),
                date(task.getDueDate()),
                date(task.getCompletedAt()),
                task.getPriority().name(),
                Boolean.toString(task.isCompleted()),
                task.getStatus().name(),
                text(task.getProject()),
                text(task.getNotes()),
                Integer.toString(task.getImportance()),
                Integer.toString(task.getDifficulty()),
                Double.toString(task.getEstimatedHours()),
                Long.toString(task.getTrackedSeconds()));
            appendRow(csv, row);
        }

        Path temporary = file.resolveSibling(file.getFileName() + ".tmp");
        try {
            Files.writeString(temporary, csv, StandardCharsets.UTF_8);
            try {
                Files.move(temporary, file, StandardCopyOption.REPLACE_EXISTING,
                    StandardCopyOption.ATOMIC_MOVE);
            } catch (AtomicMoveNotSupportedException exception) {
                Files.move(temporary, file, StandardCopyOption.REPLACE_EXISTING);
            }
        } finally {
            Files.deleteIfExists(temporary);
        }
    }

    private static void appendRow(StringBuilder csv, List<String> values) {
        for (int i = 0; i < values.size(); i++) {
            if (i > 0) {
                csv.append(',');
            }
            csv.append(escapeCsv(values.get(i)));
        }
        csv.append(System.lineSeparator());
    }

    private static String escapeCsv(String value) {
        String safe = value == null ? "" : value;
        if (safe.indexOf(',') >= 0 || safe.indexOf('"') >= 0
                || safe.indexOf('\n') >= 0 || safe.indexOf('\r') >= 0) {
            return '"' + safe.replace("\"", "\"\"") + '"';
        }
        return safe;
    }

    private static List<List<String>> parseCsv(String csv) {
        List<List<String>> rows = new ArrayList<>();
        List<String> row = new ArrayList<>();
        StringBuilder field = new StringBuilder();
        boolean quoted = false;

        for (int i = 0; i < csv.length(); i++) {
            char ch = csv.charAt(i);
            if (quoted) {
                if (ch == '"' && i + 1 < csv.length() && csv.charAt(i + 1) == '"') {
                    field.append('"');
                    i++;
                } else if (ch == '"') {
                    quoted = false;
                } else {
                    field.append(ch);
                }
            } else if (ch == '"') {
                quoted = true;
            } else if (ch == ',') {
                row.add(field.toString());
                field.setLength(0);
            } else if (ch == '\n' || ch == '\r') {
                if (ch == '\r' && i + 1 < csv.length() && csv.charAt(i + 1) == '\n') {
                    i++;
                }
                row.add(field.toString());
                field.setLength(0);
                rows.add(row);
                row = new ArrayList<>();
            } else {
                field.append(ch);
            }
        }
        if (quoted) {
            throw new IllegalArgumentException("Unclosed quoted CSV field.");
        }
        if (field.length() > 0 || !row.isEmpty()) {
            row.add(field.toString());
            rows.add(row);
        }
        return rows;
    }

    private static String text(List<String> row, Map<String, Integer> columns, String name) {
        return required(row, columns, name);
    }

    private static String text(String value) {
        return value == null ? "" : value;
    }

    private static String date(LocalDateTime value) {
        return value == null ? "" : value.toString();
    }

    private static LocalDateTime date(List<String> row, Map<String, Integer> columns, String name) {
        String value = required(row, columns, name);
        return value.isEmpty() ? null : LocalDateTime.parse(value);
    }

    private static int integer(List<String> row, Map<String, Integer> columns, String name) {
        return Integer.parseInt(required(row, columns, name));
    }

    private static boolean booleanValue(List<String> row, Map<String, Integer> columns, String name) {
        String value = required(row, columns, name);
        if (!"true".equalsIgnoreCase(value) && !"false".equalsIgnoreCase(value)) {
            throw new IllegalArgumentException("Invalid boolean value for " + name);
        }
        return Boolean.parseBoolean(value);
    }

    private static String required(List<String> row, Map<String, Integer> columns, String name) {
        Integer index = columns.get(name);
        if (index == null || index >= row.size()) {
            throw new IllegalArgumentException("Missing CSV value for " + name);
        }
        return row.get(index);
    }
}
