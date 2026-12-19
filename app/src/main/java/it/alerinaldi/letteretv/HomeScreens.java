package it.alerinaldi.letteretv;

import android.app.AlertDialog;
import android.content.res.ColorStateList;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.graphics.drawable.StateListDrawable;
import android.text.InputFilter;
import android.text.InputType;
import android.view.Gravity;
import android.view.KeyEvent;
import android.view.View;
import android.view.ViewGroup;
import android.widget.AdapterView;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.CheckBox;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.SeekBar;
import android.widget.Spinner;
import android.widget.TextView;

import java.io.IOException;
import java.net.URISyntaxException;
import java.util.ArrayList;
import java.util.List;

import it.alerinaldi.letteretv.core.AppSettings;
import it.alerinaldi.letteretv.core.AppSettings.Key;
import it.alerinaldi.letteretv.core.AppSettings.Option;
import it.alerinaldi.letteretv.core.AppSettings.Section;

final class HomeScreens {
    private static final int PANEL = 0xff142234;
    private static final int FIELD = 0xff243750;
    private static final int TEXT = 0xfff6f4ef;
    private static final int MUTED = 0xffbfcbd9;
    private static final int GOLD = 0xffffde99;
    private static final int MINT = 0xff83e0bd;

    private final MainActivity activity;
    private final AppSettings settings;
    private final KeyCallbacks callbacks;
    private final String[] bindingNames = AppSettings.bindableKeys();
    private final Spinner[] bindingControls = new Spinner[Key.values().length];

    HomeScreens(MainActivity activity, AppSettings settings, KeyCallbacks callbacks) {
        this.activity = activity;
        this.settings = settings;
        this.callbacks = callbacks;
    }

    View home(boolean started) {
        FrameLayout root = new FrameLayout(activity);
        root.setBackgroundColor(Color.BLACK);
        root.setPadding(dp(20), dp(12), dp(20), dp(12));
        LinearLayout card = column();
        card.setGravity(Gravity.CENTER_HORIZONTAL);
        card.setPadding(dp(30), dp(26), dp(30), dp(24));
        card.setBackground(shape(PANEL, 0xff29374a, 24));
        ScrollView scroll = new ScrollView(activity);
        scroll.setFillViewport(false);
        scroll.setVerticalScrollBarEnabled(false);
        scroll.addView(card);
        FrameLayout.LayoutParams center = new FrameLayout.LayoutParams(width(480), -2, Gravity.CENTER);
        root.addView(scroll, center);

        TextView mark = text("A", 26, GOLD, true);
        mark.setGravity(Gravity.CENTER);
        mark.setBackground(shape(0xff304d70, 0xff527495, 12));
        card.addView(mark, new LinearLayout.LayoutParams(dp(48), dp(48)));
        TextView title = text("Lettere TV", 34, TEXT, true);
        title.setGravity(Gravity.CENTER);
        add(card, title, 10);
        TextView introduction = text("Digita sulla tastiera per cominciare.", 15, MUTED, false);
        introduction.setGravity(Gravity.CENTER);
        add(card, introduction, 6);
        LinearLayout actions = new LinearLayout(activity);
        actions.setGravity(Gravity.CENTER);
        Button start = button(started ? "Riprendi" : "Inizia", true, activity::openExercise);
        Button preferences = button("Impostazioni", false, activity::openSettings);
        actions.addView(start);
        LinearLayout.LayoutParams second = new LinearLayout.LayoutParams(-2, -2);
        second.leftMargin = dp(8);
        actions.addView(preferences, second);
        add(card, actions, 18);
        String shortcuts = AppSettings.keyLabel(settings.binding(Key.TOGGLE_MODE)) + "  carattere singolo     "
                + AppSettings.keyLabel(settings.binding(Key.CLEAR)) + "  svuota     Esc  Home";
        TextView hint = text(shortcuts, 13, MUTED, false);
        hint.setGravity(Gravity.CENTER);
        add(card, hint, 13);
        start.requestFocus();
        return root;
    }

    View preferences() {
        FrameLayout root = new FrameLayout(activity);
        root.setBackgroundColor(Color.BLACK);
        root.setPadding(dp(20), dp(16), dp(20), dp(16));
        LinearLayout card = column();
        card.setPadding(dp(24), dp(16), dp(24), dp(16));
        card.setBackground(shape(PANEL, 0xff29374a, 24));
        root.addView(card, new FrameLayout.LayoutParams(width(640), -1, Gravity.CENTER));
        LinearLayout header = new LinearLayout(activity);
        header.setGravity(Gravity.CENTER_VERTICAL);
        Button back = button("Home", false, activity::openHome);
        header.addView(back);
        TextView title = text("Impostazioni", 25, TEXT, true);
        LinearLayout.LayoutParams titleSize = new LinearLayout.LayoutParams(0, -2, 1);
        titleSize.leftMargin = dp(14);
        header.addView(title, titleSize);
        header.addView(button("Avanzate", false, this::showKeyCallbacks));
        card.addView(header, new LinearLayout.LayoutParams(-1, -2));

        ScrollView scroll = new ScrollView(activity);
        scroll.setFillViewport(true);
        scroll.setClipToPadding(false);
        scroll.setPadding(dp(4), 0, dp(9), 0);
        card.addView(scroll, new LinearLayout.LayoutParams(-1, 0, 1));
        LinearLayout content = column();
        scroll.addView(content);
        for (Section section : Section.values()) {
            section(content, section.label, section.options());
        }
        add(content, text("Scorciatoie", 19, GOLD, true), 15);
        for (Key key : Key.values()) {
            addBinding(content, key);
        }
        add(content, text("Esc torna sempre alla Home.", 13, MUTED, false), 8);
        add(content, button("Ripristina i valori predefiniti", false, () ->
                new AlertDialog.Builder(activity)
                        .setMessage("Ripristinare tutte le impostazioni?")
                        .setNegativeButton("Annulla", null)
                        .setPositiveButton("Ripristina", (dialog, which) -> {
                            settings.reset();
                            callbacks.clear();
                            activity.saveSettings();
                            activity.openSettings();
                        }).show()), 12);
        back.requestFocus();
        return root;
    }

    private void showKeyCallbacks() {
        List<Integer> keys = new ArrayList<>();
        List<String> rows = new ArrayList<>();
        for (int key : callbacks.keys()) {
            KeyCallbacks.Callback callback = callbacks.get(key);
            if (callback != null) {
                keys.add(key);
                rows.add(KeyCallbacks.label(key) + " · " + callback.method.name());
            }
        }
        rows.add("Aggiungi azione HTTP");
        new AlertDialog.Builder(activity)
                .setTitle("Avanzate · Azioni HTTP")
                .setItems(rows.toArray(new String[0]), (dialog, index) ->
                        editCallback(index == keys.size() ? KeyEvent.KEYCODE_UNKNOWN : keys.get(index)))
                .setNegativeButton("Chiudi", null)
                .show();
    }

    private void editCallback(int previousKey) {
        KeyCallbacks.Callback previous = callbacks.get(previousKey);
        int[] key = {previousKey};
        boolean[] listening = {false};
        int[] captured = {KeyEvent.KEYCODE_UNKNOWN};
        LinearLayout body = column();
        body.setPadding(dp(20), dp(6), dp(20), dp(6));
        Button capture = button(callbackKeyLabel(previousKey), false, () -> {});
        capture.setOnClickListener(view -> {
            listening[0] = true;
            capture.setText("Premi il tasto da associare");
        });
        add(body, capture, 4);

        Spinner method = new Spinner(activity);
        KeyCallbacks.Method[] methods = KeyCallbacks.Method.values();
        ArrayAdapter<KeyCallbacks.Method> choices =
                new ArrayAdapter<>(activity, android.R.layout.simple_spinner_item, methods);
        choices.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        method.setAdapter(choices);
        method.setContentDescription("Metodo HTTP");
        if (previous != null) method.setSelection(previous.method.ordinal());
        add(body, method, 8);

        EditText url = new EditText(activity);
        url.setSingleLine(true);
        url.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_VARIATION_URI);
        url.setHint("Indirizzo HTTP o HTTPS");
        if (previous != null) url.setText(previous.url.toExternalForm());
        add(body, url, 6);

        AlertDialog.Builder builder = new AlertDialog.Builder(activity)
                .setTitle("Azione HTTP durante la scrittura")
                .setView(body)
                .setNegativeButton("Annulla", (dialog, which) -> showKeyCallbacks())
                .setPositiveButton("Salva", null);
        if (previous != null) {
            builder.setNeutralButton("Rimuovi", (dialog, which) -> {
                callbacks.remove(previousKey);
                showKeyCallbacks();
            });
        }
        AlertDialog dialog = builder.create();
        dialog.setOnKeyListener((window, code, event) -> {
            if (captured[0] != KeyEvent.KEYCODE_UNKNOWN && captured[0] == code) {
                if (event.getAction() == KeyEvent.ACTION_UP) {
                    captured[0] = KeyEvent.KEYCODE_UNKNOWN;
                }
                return true;
            }
            if (!listening[0] || code == KeyEvent.KEYCODE_UNKNOWN || code == KeyEvent.KEYCODE_BACK) return false;
            if (event.getAction() == KeyEvent.ACTION_DOWN && event.getRepeatCount() == 0) {
                key[0] = code;
                captured[0] = code;
                listening[0] = false;
                capture.setText(callbackKeyLabel(code));
            }
            return true;
        });
        dialog.setOnShowListener(ignored -> dialog.getButton(AlertDialog.BUTTON_POSITIVE)
                .setOnClickListener(save -> {
                    if (key[0] == KeyEvent.KEYCODE_UNKNOWN || listening[0]) {
                        capture.setText("Premi il tasto da associare");
                        listening[0] = true;
                        capture.requestFocus();
                        return;
                    }
                    KeyCallbacks.Callback callback;
                    try {
                        callback = new KeyCallbacks.Callback(methods[method.getSelectedItemPosition()],
                                url.getText().toString().trim());
                    } catch (IOException | URISyntaxException invalid) {
                        url.setError("Inserisci un indirizzo HTTP o HTTPS valido");
                        return;
                    }
                    if (key[0] != previousKey && callbacks.get(key[0]) != null) {
                        new AlertDialog.Builder(activity)
                                .setMessage("Sostituire l’azione già associata a " + KeyCallbacks.label(key[0]) + "?")
                                .setNegativeButton("Annulla", null)
                                .setPositiveButton("Sostituisci", (confirmation, which) ->
                                        saveCallback(dialog, previousKey, key[0], callback))
                                .show();
                    } else {
                        saveCallback(dialog, previousKey, key[0], callback);
                    }
                }));
        dialog.show();
        capture.requestFocus();
    }

    private void saveCallback(AlertDialog dialog, int previousKey, int key, KeyCallbacks.Callback callback) {
        callbacks.save(previousKey, key, callback);
        dialog.dismiss();
        showKeyCallbacks();
    }

    private static String callbackKeyLabel(int key) {
        return key == KeyEvent.KEYCODE_UNKNOWN ? "Scegli un tasto" : "Tasto · " + KeyCallbacks.label(key);
    }

    private void section(LinearLayout content, String label, Option... options) {
        add(content, text(label, 19, GOLD, true), 15);
        for (Option option : options) {
            switch (option.kind) {
                case TOGGLE -> addToggle(content, option);
                case COLOR -> addColor(content, option);
                case NUMBER -> addSlider(content, option);
            }
        }
    }

    private void addToggle(LinearLayout content, Option option) {
        CheckBox toggle = new CheckBox(activity);
        toggle.setText(option.label);
        toggle.setTextColor(TEXT);
        toggle.setButtonTintList(ColorStateList.valueOf(MINT));
        toggle.setMinHeight(dp(42));
        toggle.setBackground(control(false));
        toggle.setChecked(settings.enabled(option));
        toggle.setOnCheckedChangeListener((view, checked) -> {
            settings.set(option, checked ? 1 : 0);
            activity.saveSettings();
        });
        add(content, toggle, 5);
    }

    private void addSlider(LinearLayout content, Option option) {
        TextView label = text(valueLabel(option), 15, TEXT, false);
        add(content, label, 8);
        SeekBar slider = new SeekBar(activity);
        slider.setMax((option.max - option.min) / option.step);
        slider.setKeyProgressIncrement(1);
        slider.setProgress((settings.get(option) - option.min) / option.step);
        slider.setContentDescription(option.label);
        slider.setMinimumHeight(dp(31));
        slider.setProgressTintList(ColorStateList.valueOf(MINT));
        slider.setThumbTintList(ColorStateList.valueOf(GOLD));
        slider.setBackground(control(false));
        slider.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
            @Override
            public void onProgressChanged(SeekBar bar, int progress, boolean fromUser) {
                if (fromUser) {
                    settings.set(option, option.min + progress * option.step);
                    label.setText(valueLabel(option));
                    activity.saveSettings();
                }
            }

            @Override public void onStartTrackingTouch(SeekBar bar) {}
            @Override public void onStopTrackingTouch(SeekBar bar) {}
        });
        add(content, slider, 2);
    }

    private String valueLabel(Option option) {
        return option.label + " · " + settings.get(option) + option.unit;
    }

    private void addColor(LinearLayout content, Option option) {
        Button color = button(colorLabel(option), false, () -> {});
        color.setOnClickListener(view -> {
            EditText input = new EditText(activity);
            input.setSingleLine(true);
            input.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_NO_SUGGESTIONS);
            input.setFilters(new InputFilter[] { new InputFilter.LengthFilter(7) });
            input.setText(rgb(settings.get(option)));
            input.selectAll();
            LinearLayout body = column();
            body.setPadding(dp(20), 0, dp(20), 0);
            body.addView(input);
            int[] presets = {0xFFFFFF, 0x000000, 0xFFDE99, 0x83E0BD, 0xBCDFFF, 0x152842};
            String[] names = {"Bianco", "Nero", "Crema", "Menta", "Azzurro", "Blu notte"};
            for (int index = 0; index < presets.length; index += 2) {
                LinearLayout row = new LinearLayout(activity);
                for (int offset = 0; offset < 2; offset++) {
                    int preset = presets[index + offset];
                    Button choice = button(names[index + offset], false, () -> {
                        input.setText(rgb(preset));
                        input.selectAll();
                    });
                    row.addView(choice, new LinearLayout.LayoutParams(0, -2, 1));
                }
                add(body, row, 3);
            }
            AlertDialog dialog = new AlertDialog.Builder(activity).setTitle(option.label).setView(body)
                    .setNegativeButton("Annulla", null).setPositiveButton("Salva", null).create();
            dialog.setOnShowListener(ignored -> dialog.getButton(AlertDialog.BUTTON_POSITIVE)
                    .setOnClickListener(save -> {
                        String value = input.getText().toString().trim();
                        if (!value.matches("#?[0-9a-fA-F]{6}")) {
                            input.setError("Inserisci sei cifre esadecimali, ad esempio #FFDE99");
                            return;
                        }
                        settings.set(option, Integer.parseInt(value.replace("#", ""), 16));
                        activity.saveSettings();
                        color.setText(colorLabel(option));
                        dialog.dismiss();
                    }));
            dialog.show();
            input.requestFocus();
        });
        add(content, color, 5);
    }

    private String colorLabel(Option option) {
        return option.label + " · " + rgb(settings.get(option));
    }

    private static String rgb(int color) {
        String encoded = Integer.toHexString(color).toUpperCase(java.util.Locale.ROOT);
        return "#" + "000000".substring(encoded.length()) + encoded;
    }

    private void addBinding(LinearLayout content, Key key) {
        add(content, text(key.label, 15, TEXT, false), 8);
        Spinner select = new Spinner(activity, Spinner.MODE_DROPDOWN);
        select.setContentDescription(key.label);
        select.setBackground(control(false));
        select.setPadding(dp(12), 0, dp(12), 0);
        String[] labels = new String[bindingNames.length];
        for (int i = 0; i < labels.length; i++) labels[i] = AppSettings.keyLabel(bindingNames[i]);
        ArrayAdapter<String> adapter = new ArrayAdapter<>(activity, android.R.layout.simple_spinner_item, labels);
        adapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        select.setAdapter(adapter);
        select.setSelection(bindingIndex(key));
        bindingControls[key.ordinal()] = select;
        select.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener() {
            @Override
            public void onItemSelected(AdapterView<?> view, View row, int index, long id) {
                if (index != select.getSelectedItemPosition() || bindingIndex(key) == index) return;
                settings.bind(key, bindingNames[index]);
                activity.saveSettings();
                for (Key other : Key.values()) {
                    Spinner control = bindingControls[other.ordinal()];
                    if (control != null && control.getSelectedItemPosition() != bindingIndex(other)) {
                        control.setSelection(bindingIndex(other));
                    }
                }
            }

            @Override public void onNothingSelected(AdapterView<?> view) {}
        });
        add(content, select, 2);
    }

    private int bindingIndex(Key key) {
        for (int i = 0; i < bindingNames.length; i++) {
            if (bindingNames[i].equals(settings.binding(key))) return i;
        }
        return 0;
    }

    private Button button(String label, boolean primary, Runnable click) {
        Button result = new Button(activity);
        result.setAllCaps(false);
        result.setText(label);
        result.setTextSize(15);
        result.setTextColor(primary ? PANEL : TEXT);
        result.setMinHeight(dp(42));
        result.setPadding(dp(14), dp(8), dp(14), dp(8));
        result.setBackground(control(primary));
        result.setOnClickListener(view -> click.run());
        return result;
    }

    private TextView text(String value, int size, int color, boolean bold) {
        TextView view = new TextView(activity);
        view.setText(value);
        view.setTextColor(color);
        view.setTextSize(size);
        if (bold) view.setTypeface(Typeface.DEFAULT, Typeface.BOLD);
        return view;
    }

    private LinearLayout column() {
        LinearLayout view = new LinearLayout(activity);
        view.setOrientation(LinearLayout.VERTICAL);
        return view;
    }

    private void add(LinearLayout parent, View child, int margin) {
        LinearLayout.LayoutParams size = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, -2);
        size.topMargin = dp(margin);
        parent.addView(child, size);
    }

    private StateListDrawable control(boolean primary) {
        int base = primary ? GOLD : FIELD;
        StateListDrawable backgrounds = new StateListDrawable();
        backgrounds.addState(new int[] { android.R.attr.state_focused }, shape(base, MINT, 9));
        backgrounds.addState(new int[] { android.R.attr.state_hovered }, shape(base, GOLD, 9));
        backgrounds.addState(new int[] {}, shape(base, base, 9));
        return backgrounds;
    }

    private GradientDrawable shape(int color, int border, int radius) {
        GradientDrawable shape = new GradientDrawable();
        shape.setColor(color);
        shape.setStroke(dp(2), border);
        shape.setCornerRadius(dp(radius));
        return shape;
    }

    private int width(int desired) {
        return Math.min(dp(desired), activity.getResources().getDisplayMetrics().widthPixels - dp(40));
    }

    private int dp(int value) {
        return Math.round(value * activity.getResources().getDisplayMetrics().density);
    }
}
