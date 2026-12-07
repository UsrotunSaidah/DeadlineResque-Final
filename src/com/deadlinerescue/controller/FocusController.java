package com.deadlinerescue.controller;

import com.deadlinerescue.model.FocusSession;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

public class FocusController {
    private final List<FocusSession> sessions = new ArrayList<>();
    private FocusSession activeSession;
    private int nextId = 1;

    public FocusSession startSession(int taskId, int durationMinutes) {
        if (activeSession != null) {
            throw new IllegalStateException("A focus session is already active.");
        }
        if (durationMinutes <= 0) {
            throw new IllegalArgumentException("Duration must be greater than zero.");
        }
        activeSession = new FocusSession(nextId++, taskId, LocalDateTime.now(), durationMinutes);
        sessions.add(activeSession);
        return activeSession;
    }

    public FocusSession finishSession() {
        if (activeSession == null) {
            throw new IllegalStateException("No active focus session.");
        }
        activeSession.setEndTime(LocalDateTime.now());
        FocusSession finished = activeSession;
        activeSession = null;
        return finished;
    }

    public void cancelSession() {
        if (activeSession != null) {
            sessions.remove(activeSession);
            activeSession = null;
        }
    }

    public FocusSession getActiveSession() {
        return activeSession;
    }

    public List<FocusSession> getSessions() {
        return new ArrayList<>(sessions);
    }

    public void restoreSessions(List<FocusSession> restoredSessions) {
        if (!sessions.isEmpty() || activeSession != null) {
            throw new IllegalStateException("Focus history can only be restored before sessions are created.");
        }
        for (FocusSession session : restoredSessions) {
            if (session.getEndTime() != null) {
                sessions.add(session);
                nextId = Math.max(nextId, session.getId() + 1);
            }
        }
    }
}
