package com.deadlinerescue.controller;

import com.deadlinerescue.model.FocusSession;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Base64;
import java.util.Comparator;
import java.util.List;
import java.util.Properties;

/** Persistent completed-session history. */
public final class FocusHistory {
    private final Path file;
    private final List<FocusSession> sessions = new ArrayList<>();

    public FocusHistory(Path file) throws IOException {
        this.file = file;
        load();
    }

    public synchronized List<FocusSession> getSessions() {
        List<FocusSession> result = new ArrayList<>(sessions);
        result.sort(Comparator.comparing(FocusSession::getEndTime,
                Comparator.nullsLast(Comparator.reverseOrder())));
        return result;
    }

    public synchronized void add(FocusSession session) throws IOException {
        if (session == null || session.getEndTime() == null) {
            throw new IllegalArgumentException("Only completed focus sessions can be stored.");
        }
        List<FocusSession> updated = new ArrayList<>(sessions);
        updated.add(session);
        save(updated);
        sessions.add(session);
    }

    private void load() throws IOException {
        Properties properties = PomodoroStorage.load(file);
        int count;
        try {
            count = Integer.parseInt(properties.getProperty("count", "0"));
            if (count < 0) {
                throw new NumberFormatException("negative count");
            }
            for (int i = 0; i < count; i++) {
                String prefix = "session." + i + ".";
                int id = Integer.parseInt(required(properties, prefix + "id"));
                int taskId = Integer.parseInt(required(properties, prefix + "taskId"));
                String title = new String(Base64.getDecoder().decode(required(properties, prefix + "title")),
                        StandardCharsets.UTF_8);
                LocalDateTime start = LocalDateTime.parse(required(properties, prefix + "start"));
                LocalDateTime end = LocalDateTime.parse(required(properties, prefix + "end"));
                int duration = Integer.parseInt(required(properties, prefix + "duration"));
                FocusSession session = new FocusSession(id, taskId, start, duration);
                session.setEndTime(end);
                session.setTaskTitle(title);
                session.setStatus(FocusSession.Status.COMPLETED);
                sessions.add(session);
            }
        } catch (IllegalArgumentException exception) {
            throw new IOException("Pomodoro history file is invalid: " + file, exception);
        }
    }

    private void save(List<FocusSession> values) throws IOException {
        Properties properties = new Properties();
        properties.setProperty("count", Integer.toString(values.size()));
        for (int i = 0; i < values.size(); i++) {
            FocusSession session = values.get(i);
            String prefix = "session." + i + ".";
            properties.setProperty(prefix + "id", Integer.toString(session.getId()));
            properties.setProperty(prefix + "taskId", Integer.toString(session.getTaskId()));
            properties.setProperty(prefix + "title", Base64.getEncoder().encodeToString(
                    session.getTaskTitle().getBytes(StandardCharsets.UTF_8)));
            properties.setProperty(prefix + "start", session.getStartTime().toString());
            properties.setProperty(prefix + "end", session.getEndTime().toString());
            properties.setProperty(prefix + "duration", Integer.toString(session.getDurationMinutes()));
            properties.setProperty(prefix + "status", session.getStatus().name());
        }
        PomodoroStorage.save(file, properties);
    }

    private static String required(Properties properties, String key) {
        String value = properties.getProperty(key);
        if (value == null) {
            throw new IllegalArgumentException("Missing property " + key);
        }
        return value;
    }
}
