package com.spendly.util;

import com.spendly.model.User;
import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;

/**
 * Singleton holding the authenticated user session and Observer listeners for data changes.
 */
public final class SessionContext {
    private static final SessionContext INSTANCE = new SessionContext();
    private User currentUser;
    private final List<Runnable> dataChangeListeners = new CopyOnWriteArrayList<>();

    private SessionContext() {}

    public static SessionContext getInstance() {
        return INSTANCE;
    }

    public User getCurrentUser() {
        return currentUser;
    }

    public void setCurrentUser(User currentUser) {
        this.currentUser = currentUser;
    }

    public int getCurrentUserId() {
        if (currentUser == null) {
            throw new IllegalStateException("No user logged in");
        }
        return currentUser.getUserId();
    }

    public void logout() {
        currentUser = null;
        dataChangeListeners.clear();
    }

    public void addDataChangeListener(Runnable listener) {
        dataChangeListeners.add(listener);
    }

    public void notifyDataChanged() {
        for (Runnable listener : dataChangeListeners) {
            listener.run();
        }
    }
}
