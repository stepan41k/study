package com.example.lab7;

import java.io.IOException;
import java.io.Writer;
import java.text.SimpleDateFormat;
import java.util.Locale;

final class TrainingExport {
    static void chat(TrainingStore.Data data, Writer output) throws IOException {
        output.write("Темп — история диалога\n");
        for (var pair : data.exportChat()) {
            output.write("\nВы\n");
            output.write(pair.question);
            output.write("\n\nИИ-тренер\n");
            output.write(pair.answer);
            output.write("\n");
            if (pair.nextTitle != null && pair.nextMinutes > 0)
                output.write("Предложенный план: " + pair.nextTitle + " · " + pair.nextMinutes + " мин\n");
            output.write("\n");
        }
    }

    static void workouts(TrainingStore.Data data, Writer output) throws IOException {
        var date = new SimpleDateFormat("yyyy-MM-dd", Locale.ROOT);
        output.write("\uFEFFДата,Тренировка,Упражнение,Подходы,Повторения,Вес (кг),Длительность (мин),Описание,Заметки\r\n");
        for (var row : data.exportWorkouts()) {
            output.write(date.format(row.date) + "," + csv(row.title) + ",");
            if (row.name == null) output.write(",,,");
            else {
                output.write(csv(row.name) + "," + row.sets + "," + row.reps + ","
                        + java.math.BigDecimal.valueOf(row.grams, 3).stripTrailingZeros().toPlainString());
            }
            output.write("," + row.durationMinutes + "," + csv(row.description) + "," + csv(row.notes) + "\r\n");
        }
    }

    private static String csv(String value) {
        String leadingText = value.trim();
        if ((!leadingText.isEmpty() && "=+-@".indexOf(leadingText.charAt(0)) >= 0)
                || (!value.isEmpty() && "\t\r\n".indexOf(value.charAt(0)) >= 0)) {
            value = "'" + value;
        }
        return "\"" + value.replace("\"", "\"\"") + "\"";
    }

    private TrainingExport() {}
}
