package com.example.studyplanner.viewmodel;

import android.app.Application;
import androidx.annotation.NonNull;
import androidx.lifecycle.AndroidViewModel;
import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;

import com.example.studyplanner.BuildConfig;
import com.example.studyplanner.database.AppDatabase;
import com.example.studyplanner.model.Assignment;
import com.example.studyplanner.model.ChatMessageEntity;
import com.example.studyplanner.network.ApiClient;
import com.example.studyplanner.network.dto.ChatRequest;
import com.example.studyplanner.network.dto.ChatResponse;

import java.io.IOException;
import java.net.SocketTimeoutException;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Locale;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

public class MainViewModel extends AndroidViewModel {
    private final AppDatabase db;
    private final ExecutorService executor = Executors.newSingleThreadExecutor();

    private final MutableLiveData<UiState> aiUiState = new MutableLiveData<>(UiState.idle());
    private final LiveData<List<Assignment>> assignmentsLive;
    private final LiveData<List<ChatMessageEntity>> chatHistoryLive;

    private String lastUserQuery = "";

    public MainViewModel(@NonNull Application application) {
        super(application);
        db = AppDatabase.getInstance(application);
        assignmentsLive = db.appDao().getAllAssignmentsLive();
        chatHistoryLive = db.appDao().getChatHistoryLive();
    }

    public LiveData<UiState> getAiUiState() { return aiUiState; }
    public LiveData<List<Assignment>> getAssignmentsLive() { return assignmentsLive; }
    public LiveData<List<ChatMessageEntity>> getChatHistoryLive() { return chatHistoryLive; }

    public void addAssignment(String subject, String title, long deadlineTimestamp) {
        executor.execute(() -> {
            Assignment a = new Assignment(subject, title, deadlineTimestamp, false);
            db.appDao().insertAssignment(a);
        });
    }

    public void retryLastRequest() {
        if (!lastUserQuery.isEmpty()) {
            sendAiRequest(lastUserQuery);
        }
    }

    public void generateWeeklyPlan() {
        executor.execute(() -> {
            List<Assignment> pending = db.appDao().getPendingAssignmentsSync();
            if (pending.isEmpty()) {
                aiUiState.postValue(UiState.error("Список дедлайнов пуст. Добавьте задания для анализа!"));
                return;
            }
            StringBuilder sb = new StringBuilder("Проанализируй мои дедлайны и составь план подготовки на неделю с оценкой рисков:\n");
            SimpleDateFormat sdf = new SimpleDateFormat("dd.MM.yyyy HH:mm", Locale.getDefault());
            for (Assignment a : pending) {
                sb.append("• ").append(a.getSubject()).append(": ").append(a.getTitle())
                        .append(" (Срок: ").append(sdf.format(new Date(a.getDeadlineTimestamp()))).append(")\n");
            }
            sendAiRequest(sb.toString());
        });
    }

    public void sendAiRequest(String userPrompt) {
        this.lastUserQuery = userPrompt;
        aiUiState.setValue(UiState.loading());

        executor.execute(() -> {
            // Сохраняем пользовательский запрос локально
            db.appDao().insertMessage(new ChatMessageEntity("user", userPrompt, System.currentTimeMillis()));

            // Формируем историю сообщений
            List<ChatRequest.Message> messages = new ArrayList<>();
            messages.add(new ChatRequest.Message("system",
                    "Ты персональный ИИ-тьютор и планировщик учебной нагрузки. " +
                            "Твоя цель: анализировать учебные дедлайны студента, формировать структурированный " +
                            "и реалистичный план подготовки по дням, оценивать риски срыва сроков. " +
                            "Формат ответа: краткий, строго по делу, на русском языке, в виде четких маркированных пунктов. " +
                            "Запрещено отвечать на посторонние темы, не связанные с учебой и тайм-менеджментом."));

            List<ChatMessageEntity> history = db.appDao().getChatHistorySync();
            for (ChatMessageEntity msg : history) {
                messages.add(new ChatRequest.Message(msg.getRole(), msg.getContent()));
            }

            ChatRequest request = new ChatRequest(BuildConfig.AI_MODEL, messages);

            ApiClient.getService().createChatCompletion(request).enqueue(new Callback<ChatResponse>() {
                @Override
                public void onResponse(@NonNull Call<ChatResponse> call, @NonNull Response<ChatResponse> response) {
                    if (response.isSuccessful() && response.body() != null) {
                        String reply = response.body().getFirstMessageContent();
                        if (reply != null && !reply.trim().isEmpty()) {
                            executor.execute(() -> db.appDao().insertMessage(
                                    new ChatMessageEntity("assistant", reply, System.currentTimeMillis())));
                            aiUiState.postValue(UiState.success(reply));
                        } else {
                            aiUiState.postValue(UiState.error("Сервис вернул пустой ответ. Попробуйте еще раз."));
                        }
                    } else {
                        String userMsg;
                        int code = response.code();
                        if (code == 401) {
                            userMsg = "Ошибка авторизации: неверный API-ключ в local.properties.";
                        } else if (code == 429) {
                            userMsg = "Превышен лимит запросов к ИИ. Подождите 1 минуту.";
                        } else if (code >= 500) {
                            userMsg = "Сервер нейросети временно перегружен (Код " + code + ").";
                        } else {
                            userMsg = "Не удалось обработать ответ сервера (Код " + code + ").";
                        }
                        aiUiState.postValue(UiState.error(userMsg));
                    }
                }

                @Override
                public void onFailure(@NonNull Call<ChatResponse> call, @NonNull Throwable t) {
                    String userMsg;
                    if (t instanceof SocketTimeoutException) {
                        userMsg = "Время ожидания ответа от нейросети истекло. Повторите запрос.";
                    } else if (t instanceof IOException) {
                        userMsg = "Отсутствует подключение к сети. Проверьте интернет или Wi-Fi.";
                    } else {
                        userMsg = "Непредвиденная ошибка сети: " + t.getLocalizedMessage();
                    }
                    aiUiState.postValue(UiState.error(userMsg));
                }
            });
        });
    }

    public void clearHistory() {
        executor.execute(() -> {
            db.appDao().clearChatHistory();
            aiUiState.postValue(UiState.idle());
        });
    }
}