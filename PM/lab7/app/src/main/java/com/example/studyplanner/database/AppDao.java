package com.example.studyplanner.database;

import androidx.lifecycle.LiveData;
import androidx.room.Dao;
import androidx.room.Database;
import androidx.room.Insert;
import androidx.room.Query;
import androidx.room.Room;
import androidx.room.RoomDatabase;
import android.content.Context;

import com.example.studyplanner.model.Assignment;
import com.example.studyplanner.model.ChatMessageEntity;

import java.util.List;

@Dao
public interface AppDao {
    @Query("SELECT * FROM assignments ORDER BY deadlineTimestamp ASC")
    LiveData<List<Assignment>> getAllAssignmentsLive();

    @Query("SELECT * FROM assignments WHERE completed = 0 ORDER BY deadlineTimestamp ASC")
    List<Assignment> getPendingAssignmentsSync();

    @Insert
    long insertAssignment(Assignment assignment);

    @Query("SELECT * FROM chat_messages ORDER BY timestamp ASC")
    LiveData<List<ChatMessageEntity>> getChatHistoryLive();

    @Query("SELECT * FROM chat_messages ORDER BY timestamp ASC")
    List<ChatMessageEntity> getChatHistorySync();

    @Insert
    void insertMessage(ChatMessageEntity msg);

    @Query("DELETE FROM chat_messages")
    void clearChatHistory();
}