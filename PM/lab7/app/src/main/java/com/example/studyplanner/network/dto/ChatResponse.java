package com.example.studyplanner.network.dto;

import com.google.gson.annotations.SerializedName;
import java.util.List;

public class ChatResponse {
    @SerializedName("choices")
    private List<Choice> choices;

    public static class Choice {
        @SerializedName("message")
        private ChatRequest.Message message;

        public ChatRequest.Message getMessage() { return message; }
    }

    public String getFirstMessageContent() {
        if (choices != null && !choices.isEmpty() && choices.get(0).getMessage() != null) {
            return choices.get(0).getMessage().getContent();
        }
        return null;
    }
}