package com.example.studyplanner.model;

import androidx.room.Entity;
import androidx.room.PrimaryKey;

@Entity(tableName = "assignments")
public class Assignment {
    @PrimaryKey(autoGenerate = true)
    private long id;
    private String subject;
    private String title;
    private long deadlineTimestamp;
    private boolean completed;

    public Assignment(String subject, String title, long deadlineTimestamp, boolean completed) {
        this.subject = subject;
        this.title = title;
        this.deadlineTimestamp = deadlineTimestamp;
        this.completed = completed;
    }

    public long getId() { return id; }
    public void setId(long id) { this.id = id; }
    public String getSubject() { return subject; }
    public String getTitle() { return title; }
    public long getDeadlineTimestamp() { return deadlineTimestamp; }
    public boolean isCompleted() { return completed; }
    public void setCompleted(boolean completed) { this.completed = completed; }
}