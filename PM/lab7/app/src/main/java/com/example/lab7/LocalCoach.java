package com.example.lab7;

import android.content.Context;
import android.net.Uri;
import android.util.AtomicFile;
import com.google.mediapipe.tasks.genai.llminference.LlmInference;
import java.io.File;
import java.io.IOException;
import java.util.List;

final class LocalCoach {
    static final String MODEL_FILE = "gemma3-270m-it-q8.task";
    private static final long MODEL_BYTES = 303_950_933L;
    private static final int MAX_TOKENS = 768;
    private static final int MAX_PROMPT_TOKENS = 520;

    private final Context app;
    private final AtomicFile model;
    private final File legacyModel;
    private final boolean bundled;

    LocalCoach(Context context) {
        app = context.getApplicationContext();
        model = new AtomicFile(new File(app.getFilesDir(), MODEL_FILE));
        legacyModel = new File(app.getFilesDir(), "Gemma3-1B-IT_multi-prefill-seq_q4_ekv2048.task");
        bundled = detectBundledModel();
    }

    boolean hasBundledModel() { return bundled; }

    private boolean detectBundledModel() {
        try (var asset = app.getAssets().openFd(MODEL_FILE)) {
            return asset.getLength() == MODEL_BYTES;
        } catch (IOException missing) {
            return false;
        }
    }

    boolean available() {
        return bundled || lightweightInstalled() || legacyModel.length() == 554_661_246L;
    }

    String status() {
        if (lightweightInstalled()) return "Gemma 3 270M готова к работе офлайн";
        if (bundled) return "Gemma 3 270M встроена. Запустится при первом офлайн-запросе.";
        if (legacyModel.length() == 554_661_246L)
            return "Gemma 3 1B уже установлена · можно импортировать более лёгкую 270M";
        return "Импортируйте файл Gemma 3 270M · около 304 МБ";
    }

    private boolean lightweightInstalled() {
        return model.getBaseFile().length() == MODEL_BYTES;
    }

    void importModel(Uri uri) throws IOException {
        try (var input = app.getContentResolver().openInputStream(uri)) {
            if (input == null) throw new IOException("Файл модели недоступен.");
            copyModel(input);
        }
    }

    private File modelPath() throws IOException {
        if (bundled && !lightweightInstalled()) {
            try (var input = app.getAssets().open(MODEL_FILE)) {
                copyModel(input);
            }
        }
        if (lightweightInstalled()) return model.getBaseFile();
        if (legacyModel.length() == 554_661_246L) return legacyModel;
        throw badModel();
    }

    private void copyModel(java.io.InputStream input) throws IOException {
        var output = model.startWrite();
        try {
            byte[] buffer = new byte[128 * 1024];
            long total = 0;
            for (int count; (count = input.read(buffer)) != -1;) {
                total += count;
                if (total > MODEL_BYTES) throw badModel();
                output.write(buffer, 0, count);
            }
            if (total != MODEL_BYTES) throw badModel();
            model.finishWrite(output);
        } catch (IOException | RuntimeException failure) {
            model.failWrite(output);
            throw failure;
        }
    }

    CoachApi.Suggestion ask(List<CoachApi.Message> messages, String question) throws CoachApi.Failure {
        File path;
        try { path = modelPath(); }
        catch (IOException failure) {
            throw new CoachApi.Failure("Не удалось подготовить Gemma. Проверьте запас места на телефоне.");
        }
        var options = LlmInference.LlmInferenceOptions.builder()
                .setModelPath(path.getAbsolutePath())
                .setMaxTokens(MAX_TOKENS)
                .setPreferredBackend(LlmInference.Backend.CPU)
                .build();
        try (var engine = LlmInference.createFromOptions(app, options)) {
            String instructions = "Ты помощник по тренировкам. Ответь кратко по-русски, только по технике "
                    + "или нагрузке. Не назначай лечение. При боли посоветуй остановиться и обратиться "
                    + "к специалисту. Не предлагай резко повышать нагрузку. Если данных мало, скажи об этом.\n\n";
            String full = messages.get(messages.size() - 1).content;
            String prompt = instructions + full;
            if (engine.sizeInTokens(prompt) > MAX_PROMPT_TOKENS) prompt = instructions + question;
            if (engine.sizeInTokens(prompt) > MAX_PROMPT_TOKENS)
                throw new CoachApi.Failure("Сократите вопрос для модели на телефоне.");
            return CoachApi.parse(engine.generateResponse(prompt));
        } catch (RuntimeException | LinkageError failure) {
            throw new CoachApi.Failure("Не удалось запустить Gemma на этом устройстве.");
        }
    }

    private static IOException badModel() {
        return new IOException("Выберите официальный файл " + MODEL_FILE + ".");
    }

}
