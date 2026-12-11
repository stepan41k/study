package com.example.lab7;

import android.content.res.ColorStateList;
import android.view.Gravity;
import android.widget.LinearLayout;
import android.widget.TextView;
import java.text.SimpleDateFormat;
import java.util.Calendar;
import java.util.Locale;

final class DayGrid extends LinearLayout {
    private static final Locale RUSSIAN = Locale.forLanguageTag("ru");
    private final Screen screen;
    private final Calendar earliest, latest, selected, month;
    private final String[] weekdays = {"Пн", "Вт", "Ср", "Чт", "Пт", "Сб", "Вс"};

    DayGrid(Screen screen, Calendar initial, Calendar min, Calendar max) {
        super(screen);
        this.screen = screen;
        earliest = min == null ? null : atNoon(min);
        latest = max == null ? null : atNoon(max);
        selected = atNoon(initial);
        month = (Calendar) selected.clone();
        month.set(Calendar.DAY_OF_MONTH, 1);
        setOrientation(VERTICAL);
        render();
    }

    Calendar selection() { return (Calendar) selected.clone(); }

    private void render() {
        removeAllViews();
        var header = new LinearLayout(screen);
        header.setGravity(Gravity.CENTER_VERTICAL);
        var prev = monthButton(R.drawable.ic_previous, "Предыдущий месяц", -1);
        header.addView(prev, new LayoutParams(screen.dp(48),-2));
        var caption = new TextView(screen);
        String value = format(month, "LLLL yyyy");
        caption.setText(value.substring(0, 1).toUpperCase(RUSSIAN) + value.substring(1));
        caption.setTextColor(screen.ink);
        caption.setTextSize(16);
        caption.setGravity(Gravity.CENTER);
        caption.setTypeface(android.graphics.Typeface.DEFAULT_BOLD);
        caption.setAccessibilityLiveRegion(ACCESSIBILITY_LIVE_REGION_POLITE);
        header.addView(caption, new LayoutParams(0,-2,1));
        var next = monthButton(R.drawable.ic_next, "Следующий месяц", 1);
        header.addView(next, new LayoutParams(screen.dp(48),-2));
        addView(header);

        var days = new LinearLayout(screen);
        for (String name : weekdays) {
            var weekday = new TextView(screen);
            weekday.setText(name);
            weekday.setTextColor(screen.muted);
            weekday.setGravity(Gravity.CENTER);
            days.addView(weekday, new LayoutParams(0,screen.dp(28),1));
        }
        days.setImportantForAccessibility(IMPORTANT_FOR_ACCESSIBILITY_NO_HIDE_DESCENDANTS);
        addView(days);
        int offset = (month.get(Calendar.DAY_OF_WEEK) + 5) % 7;
        int last = month.getActualMaximum(Calendar.DAY_OF_MONTH);
        for (int row = 0; row * 7 < offset + last; row++) {
            var week = new LinearLayout(screen);
            for (int col = 0; col < 7; col++) {
                int day = row * 7 + col - offset + 1;
                if (day < 1 || day > last) {
                    week.addView(new android.view.View(screen), new LayoutParams(0,screen.dp(47),1));
                } else {
                    week.addView(dayButton(day), new LayoutParams(0,-2,1));
                }
            }
            addView(week);
        }
    }

    private com.google.android.material.button.MaterialButton monthButton(int icon, String label, int delta) {
        var other = (Calendar) month.clone();
        other.add(Calendar.MONTH, delta);
        boolean valid = delta < 0 ? earliest == null || compareMonth(other, earliest) >= 0
                : latest == null || compareMonth(other, latest) <= 0;
        var arrow = screen.iconButton(screen.button("", false, () -> {
            month.add(Calendar.MONTH, delta);
            render();
        }), icon);
        arrow.setIconPadding(0);
        arrow.setPadding(0,0,0,0);
        arrow.setContentDescription(label);
        arrow.setEnabled(valid);
        return arrow;
    }

    private com.google.android.material.button.MaterialButton dayButton(int number) {
        var day = (Calendar) month.clone();
        day.set(Calendar.DAY_OF_MONTH, number);
        boolean available = (earliest == null || !day.before(earliest)) && (latest == null || !day.after(latest));
        boolean active = day.getTimeInMillis() == selected.getTimeInMillis();
        var button = screen.button(Integer.toString(number), active, () -> {
            selected.setTimeInMillis(day.getTimeInMillis());
            render();
        });
        button.setContentDescription(format(day, "EEEE, d MMMM yyyy"));
        button.setSelected(active);
        button.setEnabled(available);
        button.setMinimumWidth(0);
        button.setMinWidth(0);
        button.setPadding(0,0,0,0);
        button.setCornerRadius(screen.dp(14));
        if (!active) {
            button.setBackgroundTintList(ColorStateList.valueOf(screen.surface));
            button.setTextColor(available ? screen.ink : screen.muted);
            button.setAlpha(available ? 1f : .5f);
        }
        return button;
    }

    private String format(Calendar value, String pattern) {
        var format = new SimpleDateFormat(pattern, RUSSIAN);
        format.setTimeZone(value.getTimeZone());
        return format.format(value.getTime());
    }

    private int compareMonth(Calendar left, Calendar right) {
        int year = Integer.compare(left.get(Calendar.YEAR), right.get(Calendar.YEAR));
        return year == 0 ? Integer.compare(left.get(Calendar.MONTH), right.get(Calendar.MONTH)) : year;
    }

    private Calendar atNoon(Calendar source) {
        var date = (Calendar) source.clone();
        date.set(Calendar.HOUR_OF_DAY, 12);
        date.set(Calendar.MINUTE, 0);
        date.set(Calendar.SECOND, 0);
        date.set(Calendar.MILLISECOND, 0);
        return date;
    }
}
