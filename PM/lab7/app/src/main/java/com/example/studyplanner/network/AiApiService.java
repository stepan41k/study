package com.example.studyplanner.network;

import com.example.studyplanner.network.dto.ChatRequest;
import com.example.studyplanner.network.dto.ChatResponse;
import retrofit2.Call;
import retrofit2.http.Body;
import retrofit2.http.POST;

public interface AiApiService {
    @POST("chat/completions")
    Call<ChatResponse> createChatCompletion(@Body ChatRequest request);
}