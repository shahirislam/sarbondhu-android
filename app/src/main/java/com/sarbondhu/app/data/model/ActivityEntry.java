package com.sarbondhu.app.data.model;

/** One line of the admin activity log: what happened ({@code action} code from the server) and to what. */
public class ActivityEntry {

    private final String action;
    private final String targetName;
    private final long timestamp;

    public ActivityEntry(String action, String targetName, long timestamp) {
        this.action = action;
        this.targetName = targetName;
        this.timestamp = timestamp;
    }

    public String getAction() {
        return action;
    }

    public String getTargetName() {
        return targetName;
    }

    public long getTimestamp() {
        return timestamp;
    }
}
