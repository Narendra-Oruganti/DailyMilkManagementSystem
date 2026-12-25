package com.milkapp.listener;

import javax.servlet.annotation.WebListener;
import javax.servlet.http.HttpSession;
import javax.servlet.http.HttpSessionAttributeListener;
import javax.servlet.http.HttpSessionBindingEvent;
import javax.servlet.http.HttpSessionEvent;
import javax.servlet.http.HttpSessionListener;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Tracks authenticated sessions so an administrator password reset can revoke
 * sessions belonging to the affected customer in this application instance.
 */
@WebListener
public class ActiveSessionRegistry implements HttpSessionListener, HttpSessionAttributeListener {
    private static final ConcurrentHashMap<Integer, Set<HttpSession>> SESSIONS = new ConcurrentHashMap<>();

    @Override
    public void attributeAdded(HttpSessionBindingEvent event) {
        if ("userId".equals(event.getName()) && event.getValue() instanceof Integer) {
            Integer userId = (Integer) event.getValue();
            SESSIONS.computeIfAbsent(userId, key -> ConcurrentHashMap.newKeySet()).add(event.getSession());
        }
    }

    @Override
    public void attributeRemoved(HttpSessionBindingEvent event) {
        if ("userId".equals(event.getName()) && event.getValue() instanceof Integer) {
            remove((Integer) event.getValue(), event.getSession());
        }
    }

    @Override
    public void attributeReplaced(HttpSessionBindingEvent event) {
        if ("userId".equals(event.getName())) {
            Object oldValue = event.getValue();
            if (oldValue instanceof Integer) remove((Integer) oldValue, event.getSession());
            Object newValue = event.getSession().getAttribute("userId");
            if (newValue instanceof Integer) {
                Integer userId = (Integer) newValue;
                SESSIONS.computeIfAbsent(userId, key -> ConcurrentHashMap.newKeySet()).add(event.getSession());
            }
        }
    }

    @Override
    public void sessionDestroyed(HttpSessionEvent event) {
        HttpSession session = event.getSession();
        Object userId = session.getAttribute("userId");
        if (userId instanceof Integer) remove((Integer) userId, session);
    }

    public static void invalidateUserSessions(int userId) {
        Set<HttpSession> sessions = SESSIONS.remove(userId);
        if (sessions == null) return;
        for (HttpSession session : sessions) {
            try { session.invalidate(); }
            catch (IllegalStateException ignored) { /* Session already expired. */ }
        }
    }

    private static void remove(int userId, HttpSession session) {
        Set<HttpSession> sessions = SESSIONS.get(userId);
        if (sessions != null) {
            sessions.remove(session);
            if (sessions.isEmpty()) SESSIONS.remove(userId, sessions);
        }
    }
}