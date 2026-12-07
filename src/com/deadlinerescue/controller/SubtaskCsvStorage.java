package com.deadlinerescue.controller;

import com.deadlinerescue.model.Subtask;
import com.deadlinerescue.model.Task;
import java.io.IOException;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

final class SubtaskCsvStorage {
    private static final String[] HEADERS = {"taskId", "title", "done", "order"};
    private final Path file;

    SubtaskCsvStorage(Path file) {
        this.file = file;
    }

    void load(List<Task> tasks) throws IOException {
        List<List<String>> rows = CsvStorage.read(file);
        if (rows == null) {
            return;
        }
        if (rows.isEmpty()) {
            throw new IOException("Subtask CSV file is empty: " + file);
        }

        Map<String, Integer> columns = new LinkedHashMap<>();
        for (int i = 0; i < rows.get(0).size(); i++) {
            columns.put(rows.get(0).get(i), i);
        }
        for (String header : HEADERS) {
            if (!columns.containsKey(header)) {
                throw new IOException("Subtask CSV file is missing column '" + header + "': " + file);
            }
        }

        Map<Integer, Task> tasksById = new LinkedHashMap<>();
        tasks.forEach(task -> tasksById.put(task.getId(), task));
        try {
            for (int i = 1; i < rows.size(); i++) {
                List<String> row = rows.get(i);
                if (row.stream().allMatch(String::isEmpty)) {
                    continue;
                }
                int taskId = Integer.parseInt(CsvStorage.required(row, columns, "taskId"));
                Task task = tasksById.get(taskId);
                if (task != null) {
                    String doneValue = CsvStorage.required(row, columns, "done");
                    if (!"true".equalsIgnoreCase(doneValue) && !"false".equalsIgnoreCase(doneValue)) {
                        throw new IllegalArgumentException("Invalid subtask boolean value.");
                    }
                    task.getSubtasks().add(new Subtask(
                            CsvStorage.required(row, columns, "title"),
                            Boolean.parseBoolean(doneValue)));
                }
            }
        } catch (IllegalArgumentException | IndexOutOfBoundsException exception) {
            throw new IOException("Subtask CSV file is invalid: " + file, exception);
        }
    }

    void save(List<Task> tasks) throws IOException {
        List<List<String>> rows = new ArrayList<>();
        for (Task task : tasks) {
            int order = 0;
            for (Subtask subtask : task.getSubtasks()) {
                rows.add(List.of(
                        Integer.toString(task.getId()),
                        subtask.getTitle(),
                        Boolean.toString(subtask.isDone()),
                        Integer.toString(order++)));
            }
        }
        CsvStorage.write(file, HEADERS, rows);
    }
}
