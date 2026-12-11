package com.example.lab7;

import java.util.Calendar;

final class JournalQuery {
    static Calendar startOfDay(Calendar date) {
        var start = (Calendar) date.clone();
        start.set(Calendar.HOUR_OF_DAY, 0);
        start.set(Calendar.MINUTE, 0);
        start.set(Calendar.SECOND, 0);
        start.set(Calendar.MILLISECOND, 0);
        return start;
    }

    static Calendar plusDays(Calendar date, int days) {
        var result = (Calendar) date.clone();
        result.add(Calendar.DAY_OF_MONTH, days);
        return days == 0 ? result : startOfDay(result);
    }

    static Calendar monday(Calendar day) {
        int sinceMonday = (day.get(Calendar.DAY_OF_WEEK) + 5) % 7;
        return plusDays(startOfDay(day), -sinceMonday);
    }

    static String pattern(String query) {
        String text = query.trim();
        if (text.isEmpty()) return "";
        var result = new StringBuilder("*");
        for (int pos = 0; pos < text.length();) {
            int letter = text.codePointAt(pos);
            pos += Character.charCount(letter);
            if (letter == '*') result.append("[*]");
            else if (letter == '?') result.append("[?]");
            else if (letter == '[') result.append("[[]");
            else {
                int lower = Character.toLowerCase(letter);
                int upper = Character.toUpperCase(letter);
                if (lower == 'е' || lower == 'ё') result.append("[еЕёЁ]");
                else if (lower != upper) result.append('[').appendCodePoint(lower).appendCodePoint(upper).append(']');
                else result.appendCodePoint(letter);
            }
        }
        return result.append('*').toString();
    }

    private JournalQuery() {}
}
