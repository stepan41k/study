package com.example.lab7;

import android.app.Dialog;
import android.content.res.ColorStateList;
import android.content.res.Configuration;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.os.Bundle;
import android.text.InputFilter;
import android.view.Gravity;
import android.view.View;
import android.view.Window;
import android.view.WindowManager;
import android.widget.*;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowCompat;
import androidx.core.view.WindowInsetsCompat;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.snackbar.Snackbar;

abstract class Screen extends AppCompatActivity {
    LinearLayout root, body, navigation;
    private LinearLayout fixedHeader;
    ScrollView scroll;
    int ink, muted, paper, surface, accent, tint, onAccent, danger, onDanger;
    int tab;
    private final java.util.ArrayList<Dialog> activePanels = new java.util.ArrayList<>();
    abstract void open(int page);
    abstract String[] tabs();
    abstract int[] tabIcons();

    @Override protected void onCreate(Bundle state) {
        super.onCreate(state);
        boolean night = (getResources().getConfiguration().uiMode & Configuration.UI_MODE_NIGHT_MASK)
                == Configuration.UI_MODE_NIGHT_YES;
        ink = Color.parseColor(night ? "#E8ECFF" : "#1C2340");
        muted = Color.parseColor(night ? "#AEB6D6" : "#5A6382");
        paper = Color.parseColor(night ? "#0F1428" : "#F3F5FB");
        surface = Color.parseColor(night ? "#1A2140" : "#FFFFFF");
        accent = Color.parseColor(night ? "#AFC0FF" : "#3452C4");
        tint = Color.parseColor(night ? "#27305A" : "#E2E8FF");
        onAccent = night ? paper : Color.WHITE;
        danger = Color.parseColor(night ? "#FFB4AB" : "#B3261E");
        onDanger = night ? paper : Color.WHITE;
        WindowCompat.setDecorFitsSystemWindows(getWindow(), false);
        root = column();
        root.setBackgroundColor(paper);
        fixedHeader = column();
        fixedHeader.setPadding(dp(20),dp(12),dp(20),dp(12));
        fixedHeader.setVisibility(View.GONE);
        root.addView(fixedHeader);
        scroll = new ScrollView(this);
        scroll.setFillViewport(true);
        body = column();
        body.setPadding(dp(20),dp(18),dp(20),dp(20));
        scroll.addView(body);
        root.addView(scroll, new LinearLayout.LayoutParams(-1, 0, 1));
        navigation = new LinearLayout(this);
        navigation.setPadding(dp(5),dp(5),dp(5),dp(5));
        navigation.setBackground(round(surface, 24));
        var dock = new LinearLayout.LayoutParams(-1,-2);
        dock.setMargins(dp(16), dp(4), dp(16), dp(6));
        root.addView(navigation, dock);
        ViewCompat.setOnApplyWindowInsetsListener(root, (v, insets) -> {
            var safe = insets.getInsets(WindowInsetsCompat.Type.systemBars() | WindowInsetsCompat.Type.displayCutout());
            var ime = insets.getInsets(WindowInsetsCompat.Type.ime());
            v.setPadding(safe.left, safe.top, safe.right, Math.max(safe.bottom, ime.bottom));
            navigation.setVisibility(ime.bottom > safe.bottom ? View.GONE : View.VISIBLE);
            return insets;
        });
        setContentView(root);
    }

    void page(String title, String subtitle) {
        page(title, subtitle, false);
    }

    void page(String title, String subtitle, boolean pinned) {
        body.removeAllViews();
        navigation.removeAllViews();
        fixedHeader.removeAllViews();
        fixedHeader.setVisibility(pinned ? View.VISIBLE : View.GONE);
        var heading = pinned ? fixedHeader : body;
        label(heading, title, pinned ? 24 : 32, ink, true);
        space(heading, 6);
        label(heading, subtitle, pinned ? 13 : 15, muted, false);
        if (!pinned) space(body, 20);
        String[] labels = tabs();
        for (int i = 0; i < labels.length; i++) {
            int page = i;
            boolean active = i == tab;
            var item = column();
            item.setGravity(Gravity.CENTER);
            item.setMinimumHeight(dp(52));
            item.setPadding(dp(4),dp(6),dp(4),dp(6));
            item.setBackground(new android.graphics.drawable.RippleDrawable(
                    ColorStateList.valueOf(tint), round(active ? tint : surface, 19), null));
            item.setContentDescription(labels[i]);
            item.setSelected(active);
            item.setFocusable(true);
            item.setOnClickListener(v -> open(page));
            int color = active ? accent : muted;
            var symbol = new ImageView(this);
            symbol.setImageResource(tabIcons()[i]);
            symbol.setColorFilter(color);
            item.addView(symbol, new LinearLayout.LayoutParams(dp(20), dp(20)));
            space(item, 4);
            var caption = label(item, labels[i], 12, color, active);
            caption.setGravity(Gravity.CENTER);
            caption.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
            var params = new LinearLayout.LayoutParams(0,-2,1);
            params.setMargins(dp(3), 0, dp(3), 0);
            navigation.addView(item, params);
        }
        body.setPadding(dp(20),dp(pinned ? 4 : 18),dp(20),dp(pinned ? 8 : 20));
        scroll.scrollTo(0, 0);
    }

    int dp(float value) { return Math.round(value * getResources().getDisplayMetrics().density); }

    LinearLayout column() {
        LinearLayout layout = new LinearLayout(this);
        layout.setOrientation(LinearLayout.VERTICAL);
        return layout;
    }

    LinearLayout card(LinearLayout parent, boolean highlighted) {
        LinearLayout layout = column();
        layout.setBackground(round(highlighted ? tint : surface, 20));
        layout.setPadding(dp(16),dp(16),dp(16),dp(16));
        var params = new LinearLayout.LayoutParams(-1,-2);
        params.bottomMargin = dp(12);
        parent.addView(layout, params);
        return layout;
    }

    void section(LinearLayout parent, String title) {
        space(parent, 8);
        var heading = label(parent, title, 14, muted, true);
        ViewCompat.setAccessibilityHeading(heading, true);
        space(parent, 8);
    }

    LinearLayout group(LinearLayout parent) {
        var group = column();
        group.setBackground(round(surface, 20));
        group.setClipToOutline(true);
        var params = new LinearLayout.LayoutParams(-1, -2);
        params.bottomMargin = dp(12);
        parent.addView(group, params);
        return group;
    }

    LinearLayout row(LinearLayout parent, boolean separated) {
        if (separated) {
            var line = new View(this);
            line.setBackgroundColor(paper);
            var rule = new LinearLayout.LayoutParams(-1, dp(1));
            rule.setMarginStart(dp(16));
            rule.setMarginEnd(dp(16));
            parent.addView(line, rule);
        }
        var row = new LinearLayout(this);
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.setMinimumHeight(dp(60));
        row.setPadding(dp(14), dp(10), dp(10), dp(10));
        parent.addView(row, new LinearLayout.LayoutParams(-1,-2));
        return row;
    }

    LinearLayout rowCopy(LinearLayout row, int icon, String title, String subtitle) {
        var symbol = new ImageView(this);
        symbol.setImageResource(icon);
        symbol.setColorFilter(accent);
        symbol.setPadding(dp(8),dp(8),dp(8),dp(8));
        symbol.setBackground(round(tint, 12));
        var placement = new LinearLayout.LayoutParams(dp(36),dp(36));
        placement.setMarginEnd(dp(12));
        row.addView(symbol, placement);
        var copy = column();
        row.addView(copy, new LinearLayout.LayoutParams(0,-2,1));
        label(copy, title, 16, ink, true);
        if (subtitle != null) {
            space(copy, 4);
            label(copy, subtitle, 13, muted, false);
        }
        return copy;
    }

    MaterialButton rowIcon(LinearLayout row, int icon, String description, boolean filled, Runnable click) {
        var button = iconButton(button("", filled, click), icon);
        button.setContentDescription(description);
        button.setIconPadding(0);
        button.setIconGravity(MaterialButton.ICON_GRAVITY_TEXT_START);
        button.setPadding(0,0,0,0);
        button.setMinimumWidth(0);
        button.setMinWidth(0);
        var params = new LinearLayout.LayoutParams(dp(48), dp(48));
        params.setMarginStart(dp(4));
        row.addView(button, params);
        return button;
    }

    GradientDrawable round(int color, int radius) {
        GradientDrawable drawable = new GradientDrawable();
        drawable.setColor(color);
        drawable.setCornerRadius(dp(radius));
        return drawable;
    }

    TextView label(LinearLayout parent, String value, int size, int color, boolean bold) {
        TextView text = new TextView(this);
        text.setText(value);
        text.setTextSize(size);
        text.setIncludeFontPadding(false);
        text.setLineSpacing(dp(2), 1);
        text.setTextColor(color);
        if (bold) text.setTypeface(Typeface.DEFAULT, Typeface.BOLD);
        parent.addView(text, new LinearLayout.LayoutParams(-1,-2));
        return text;
    }

    void space(LinearLayout parent, int amount) {
        parent.addView(new View(this), new LinearLayout.LayoutParams(1, dp(amount)));
    }

    MaterialButton button(String text, boolean filled, Runnable action) {
        MaterialButton button = new MaterialButton(this, null,
                com.google.android.material.R.attr.borderlessButtonStyle);
        button.setText(text);
        button.setAllCaps(false);
        button.setLetterSpacing(0.01f);
        button.setMinHeight(dp(48));
        button.setMinimumHeight(dp(48));
        button.setCornerRadius(dp(14));
        button.setInsetTop(0);
        button.setInsetBottom(0);
        button.setPaddingRelative(dp(12), dp(10), dp(12), dp(10));
        int[][] states = {{-android.R.attr.state_enabled}, {}};
        button.setBackgroundTintList(new ColorStateList(states, new int[]{paper, filled ? accent : tint}));
        button.setTextColor(new ColorStateList(states, new int[]{muted, filled ? onAccent : accent}));
        button.setOnClickListener(v -> action.run());
        return button;
    }

    MaterialButton action(LinearLayout parent, String title, boolean filled, Runnable click) {
        MaterialButton button = button(title, filled, click);
        var params = new LinearLayout.LayoutParams(-1,-2);
        params.topMargin = dp(8);
        parent.addView(button, params);
        return button;
    }

    EditText field(LinearLayout parent, String hint, int maxLength, int type) {
        EditText input = new EditText(this);
        input.setHint(hint);
        input.setTextColor(ink);
        input.setHintTextColor(muted);
        input.setInputType(type);
        input.setFilters(new InputFilter[]{new InputFilter.LengthFilter(maxLength)});
        input.setBackground(round(surface, 12));
        input.setPadding(dp(13),dp(11),dp(13),dp(11));
        input.setMinHeight(dp(48));
        var params = new LinearLayout.LayoutParams(-1,-2);
        params.bottomMargin = dp(12);
        parent.addView(input,params);
        return input;
    }

    MaterialButton iconButton(MaterialButton button, int resource) {
        button.setIconResource(resource);
        button.setIconSize(dp(19));
        button.setIconGravity(MaterialButton.ICON_GRAVITY_TEXT_START);
        button.setIconTint(button.getTextColors());
        return button;
    }

    void fieldLabel(LinearLayout parent, String title) {
        label(parent, title, 14, ink, true);
        space(parent, 6);
    }

    void textAction(MaterialButton button) {
        button.setBackgroundTintList(ColorStateList.valueOf(Color.TRANSPARENT));
    }

    LinearLayout dialogBody() { return column(); }

    void insetField(EditText input) {
        var idle = round(paper, 13);
        var focused = round(paper, 13);
        focused.setStroke(dp(2), accent);
        var states = new android.graphics.drawable.StateListDrawable();
        states.addState(new int[]{android.R.attr.state_focused}, focused);
        states.addState(new int[]{}, idle);
        input.setBackground(states);
    }

    TextView detail(LinearLayout parent, int resource, String text, int color) {
        var caption = label(parent, text, 15, color, false);
        var icon = androidx.appcompat.content.res.AppCompatResources.getDrawable(this, resource);
        if (icon != null) {
            icon.mutate().setTint(color);
            icon.setBounds(0,0,dp(20),dp(20));
            caption.setCompoundDrawablesRelative(icon, null, null, null);
            caption.setCompoundDrawablePadding(dp(10));
        }
        return caption;
    }

    Dialog panel(int icon, String title, LinearLayout content, String secondary, String positive,
                 boolean destructive, java.util.function.BooleanSupplier save) {
        Dialog dialog = new Dialog(this);
        dialog.requestWindowFeature(Window.FEATURE_NO_TITLE);
        var wrapper = new ScrollView(this);
        wrapper.setBackground(round(surface, 24));
        wrapper.setClipToOutline(true);
        var inner = column();
        inner.setPadding(dp(20),dp(20),dp(20),dp(20));
        inner.setFocusableInTouchMode(true);
        wrapper.addView(inner);

        var header = new LinearLayout(this);
        header.setGravity(Gravity.CENTER_VERTICAL);
        inner.addView(header, new LinearLayout.LayoutParams(-1,-2));
        var badge = new ImageView(this);
        badge.setImageResource(icon);
        badge.setColorFilter(destructive ? danger : accent);
        badge.setPadding(dp(8), dp(8), dp(8), dp(8));
        badge.setBackground(round(paper, 12));
        var iconSpace = new LinearLayout.LayoutParams(dp(36), dp(36));
        iconSpace.setMarginEnd(dp(12));
        header.addView(badge, iconSpace);
        var heading = new TextView(this);
        heading.setText(title);
        heading.setTextSize(22);
        heading.setTextColor(ink);
        heading.setTypeface(Typeface.DEFAULT_BOLD);
        heading.setIncludeFontPadding(false);
        ViewCompat.setAccessibilityHeading(heading, true);
        header.addView(heading, new LinearLayout.LayoutParams(0,-2,1));
        space(inner, 20);
        inner.addView(content, new LinearLayout.LayoutParams(-1,-2));
        space(inner, 16);

        var footer = new LinearLayout(this);
        var config = getResources().getConfiguration();
        boolean stacked = config.screenWidthDp < 365 || config.fontScale > 1.25f;
        footer.setOrientation(stacked ? LinearLayout.VERTICAL : LinearLayout.HORIZONTAL);
        inner.addView(footer, new LinearLayout.LayoutParams(-1,-2));
        var primary = button(positive, true, () -> {
            if (save.getAsBoolean()) dialog.dismiss();
        });
        if (destructive) {
            primary.setBackgroundTintList(ColorStateList.valueOf(danger));
            primary.setTextColor(onDanger);
        }
        var cancel = button(secondary, false, dialog::dismiss);
        textAction(cancel);
        if (stacked) {
            footer.addView(primary, new LinearLayout.LayoutParams(-1,-2));
            space(footer, 8);
            footer.addView(cancel, new LinearLayout.LayoutParams(-1,-2));
        } else {
            var left = new LinearLayout.LayoutParams(0,-2,1);
            left.setMarginEnd(dp(12));
            footer.addView(cancel, left);
            footer.addView(primary, new LinearLayout.LayoutParams(0,-2,2));
        }
        ViewCompat.setAccessibilityPaneTitle(wrapper, title);
        dialog.setContentView(wrapper);
        dialog.setOnDismissListener(d -> activePanels.remove(dialog));
        dialog.show();
        activePanels.add(dialog);
        var window = dialog.getWindow();
        window.setBackgroundDrawableResource(android.R.color.transparent);
        window.addFlags(WindowManager.LayoutParams.FLAG_DIM_BEHIND);
        window.setDimAmount(0.48f);
        window.setGravity(Gravity.CENTER);
        window.setSoftInputMode(WindowManager.LayoutParams.SOFT_INPUT_ADJUST_RESIZE
                | WindowManager.LayoutParams.SOFT_INPUT_STATE_ALWAYS_HIDDEN);
        int width = Math.min(dp(480), getResources().getDisplayMetrics().widthPixels - dp(32));
        window.setLayout(width, WindowManager.LayoutParams.WRAP_CONTENT);
        inner.requestFocus();
        return dialog;
    }

    @Override protected void onDestroy() {
        for (Dialog panel : new java.util.ArrayList<>(activePanels)) panel.dismiss();
        if (feedback != null) feedback.dismiss();
        super.onDestroy();
    }

    private Snackbar feedback;

    void toast(String message) {
        if (feedback != null) feedback.dismiss();
        feedback = Snackbar.make(root, message, Snackbar.LENGTH_LONG);
        if (navigation.getVisibility() == View.VISIBLE) feedback.setAnchorView(navigation);
        feedback.setBackgroundTint(ink).setTextColor(paper).show();
    }
}
