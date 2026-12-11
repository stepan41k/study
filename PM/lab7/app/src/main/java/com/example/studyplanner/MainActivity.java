package com.example.studyplanner;

import android.content.Intent;
import android.os.Bundle;
import android.provider.CalendarContract;
import android.view.View;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.Toast;

import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.lifecycle.ViewModelProvider;
import androidx.recyclerview.widget.LinearLayoutManager;

import com.example.studyplanner.adapter.AssignmentAdapter;
import com.example.studyplanner.adapter.ChatAdapter;
import com.example.studyplanner.databinding.ActivityMainBinding;
import com.example.studyplanner.model.Assignment;
import com.example.studyplanner.viewmodel.MainViewModel;
import com.example.studyplanner.viewmodel.UiState;
import com.google.android.material.snackbar.Snackbar;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;

public class MainActivity extends AppCompatActivity {
    private ActivityMainBinding binding;
    private MainViewModel viewModel;
    private AssignmentAdapter assignmentAdapter;
    private ChatAdapter chatAdapter;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        binding = ActivityMainBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        viewModel = new ViewModelProvider(this).get(MainViewModel.class);

        setupToolbar();
        setupRecyclerViews();
        setupObservers();
        setupActions();
    }

    private void setupToolbar() {
        binding.topAppBar.setOnMenuItemClickListener(item -> {
            if (item.getItemId() == R.id.action_clear_chat) {
                viewModel.clearHistory();
                return true;
            }
            return false;
        });
    }

    private void setupRecyclerViews() {
        assignmentAdapter = new AssignmentAdapter(this::confirmAndExportToCalendar);
        binding.rvAssignments.setLayoutManager(new LinearLayoutManager(this));
        binding.rvAssignments.setAdapter(assignmentAdapter);

        chatAdapter = new ChatAdapter();
        binding.rvChatHistory.setLayoutManager(new LinearLayoutManager(this));
        binding.rvChatHistory.setAdapter(chatAdapter);
    }

    private void setupObservers() {
        // Подписка на локальные данные Room
        viewModel.getAssignmentsLive().observe(this, assignments -> {
            if (assignments != null) {
                assignmentAdapter.setItems(assignments);
            }
        });

        // Подписка на историю диалога
        viewModel.getChatHistoryLive().observe(this, chat -> {
            if (chat != null) {
                chatAdapter.setItems(chat);
                if (!chat.isEmpty()) {
                    binding.rvChatHistory.smoothScrollToPosition(chat.size() - 1);
                }
            }
        });

        // Подписка на 3 состояния сетевого слоя: Загрузка / Успех / Ошибка
        viewModel.getAiUiState().observe(this, state -> {
            if (state == null) return;

            switch (state.getStatus()) {
                case LOADING:
                    binding.layoutLoading.setVisibility(View.VISIBLE);
                    binding.cardError.setVisibility(View.GONE);
                    // Блокировка кнопок во избежание дублирующих запросов и гонок
                    binding.btnGeneratePlan.setEnabled(false);
                    binding.btnSendQuery.setEnabled(false);
                    break;

                case SUCCESS:
                    binding.layoutLoading.setVisibility(View.GONE);
                    binding.cardError.setVisibility(View.GONE);
                    binding.btnGeneratePlan.setEnabled(true);
                    binding.btnSendQuery.setEnabled(true);
                    if (state.getData() != null) {
                        binding.cardAiResult.setVisibility(View.VISIBLE);
                        binding.tvAiResponse.setText(state.getData());
                    }
                    break;

                case ERROR:
                    binding.layoutLoading.setVisibility(View.GONE);
                    binding.cardError.setVisibility(View.VISIBLE);
                    binding.tvErrorMessage.setText(state.getErrorMessage());
                    binding.btnGeneratePlan.setEnabled(true);
                    binding.btnSendQuery.setEnabled(true);
                    break;

                case IDLE:
                    binding.layoutLoading.setVisibility(View.GONE);
                    binding.cardError.setVisibility(View.GONE);
                    binding.cardAiResult.setVisibility(View.GONE);
                    binding.btnGeneratePlan.setEnabled(true);
                    binding.btnSendQuery.setEnabled(true);
                    break;
            }
        });
    }

    private void setupActions() {
        binding.btnAddAssignment.setOnClickListener(v -> showAddAssignmentDialog());
        binding.btnGeneratePlan.setOnClickListener(v -> viewModel.generateWeeklyPlan());
        binding.btnRetry.setOnClickListener(v -> viewModel.retryLastRequest());

        binding.btnSendQuery.setOnClickListener(v -> {
            String query = binding.etUserQuery.getText().toString().trim();
            if (!query.isEmpty()) {
                viewModel.sendAiRequest(query);
                binding.etUserQuery.setText("");
            }
        });

        binding.btnScheduleSessions.setOnClickListener(v -> {
            // Создание общего блока подготовки по выработанному плану
            String planSummary = binding.tvAiResponse.getText().toString();
            long tomorrow = System.currentTimeMillis() + 86400000L;
            confirmScheduleStudySession("Подготовка по плану ИИ", planSummary, tomorrow, tomorrow + 7200000L);
        });
    }

    private void showAddAssignmentDialog() {
        AlertDialog.Builder builder = new AlertDialog.Builder(this);
        builder.setTitle("Новое задание");

        LinearLayout layout = new LinearLayout(this);
        layout.setOrientation(LinearLayout.VERTICAL);
        layout.setPadding(48, 24, 48, 24);

        final EditText etSubject = new EditText(this);
        etSubject.setHint("Дисциплина (напр. Сети и ОС)");
        layout.addView(etSubject);

        final EditText etTitle = new EditText(this);
        etTitle.setHint("Название задания (напр. Лаб. №7)");
        layout.addView(etTitle);

        builder.setView(layout);
        builder.setPositiveButton("Добавить", (d, w) -> {
            String subject = etSubject.getText().toString().trim();
            String title = etTitle.getText().toString().trim();
            if (!subject.isEmpty() && !title.isEmpty()) {
                // По умолчанию ставим дедлайн через 3 дня
                long deadline = System.currentTimeMillis() + (3L * 86400000L);
                viewModel.addAssignment(subject, title, deadline);
            }
        });
        builder.setNegativeButton("Отмена", null);
        builder.show();
    }

    /**
     * Показ диалога подтверждения перед созданием события дедлайна в системном календаре
     */
    private void confirmAndExportToCalendar(Assignment assignment) {
        SimpleDateFormat sdf = new SimpleDateFormat("dd.MM.yyyy HH:mm", Locale.getDefault());
        String dateStr = sdf.format(new Date(assignment.getDeadlineTimestamp()));

        new AlertDialog.Builder(this)
                .setTitle("Запланировать в календаре?")
                .setMessage("Событие: Сдача дедлайна\n" +
                        "Предмет: " + assignment.getSubject() + "\n" +
                        "Задание: " + assignment.getTitle() + "\n" +
                        "Срок: " + dateStr)
                .setPositiveButton("Создать", (dialog, which) -> {
                    exportToCalendarIntent(
                            "Дедлайн: " + assignment.getSubject() + " - " + assignment.getTitle(),
                            "Срок сдачи лабораторной работы по предмету " + assignment.getSubject(),
                            assignment.getDeadlineTimestamp(),
                            assignment.getDeadlineTimestamp() + 3600000L
                    );
                })
                .setNegativeButton("Отмена", null)
                .show();
    }

    /**
     * Показ диалога подтверждения перед созданием события учебной сессии
     */
    private void confirmScheduleStudySession(String title, String desc, long startMs, long endMs) {
        new AlertDialog.Builder(this)
                .setTitle("Добавить занятие в календарь?")
                .setMessage("Заголовок: " + title + "\n" +
                        "Время: ближайший свободный день (2 часа)\n" +
                        "Содержание: рекомендации ИИ-тьютора будут добавлены в описание.")
                .setPositiveButton("Продолжить", (dialog, which) -> {
                    exportToCalendarIntent(title, desc, startMs, endMs);
                })
                .setNegativeButton("Отмена", null)
                .show();
    }

    /**
     * Экспорт через безопасный Intent.ACTION_INSERT (CalendarContract)
     */
    private void exportToCalendarIntent(String title, String description, long beginMs, long endMs) {
        Intent intent = new Intent(Intent.ACTION_INSERT)
                .setData(CalendarContract.Events.CONTENT_URI)
                .putExtra(CalendarContract.Events.TITLE, title)
                .putExtra(CalendarContract.Events.DESCRIPTION, description)
                .putExtra(CalendarContract.EXTRA_EVENT_BEGIN_TIME, beginMs)
                .putExtra(CalendarContract.EXTRA_EVENT_END_TIME, endMs)
                .putExtra(CalendarContract.Events.HAS_ALARM, 1);

        if (intent.resolveActivity(getPackageManager()) != null) {
            startActivity(intent);
        } else {
            Snackbar.make(binding.getRoot(), "Приложение системного календаря не найдено", Snackbar.LENGTH_LONG).show();
        }
    }
}