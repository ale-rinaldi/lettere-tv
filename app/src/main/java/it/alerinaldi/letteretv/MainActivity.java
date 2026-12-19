package it.alerinaldi.letteretv;

import android.animation.ValueAnimator;
import android.app.Activity;
import android.os.Build;
import android.os.Bundle;
import android.os.SystemClock;
import android.view.KeyCharacterMap;
import android.view.KeyEvent;
import android.view.View;
import android.view.WindowInsets;
import android.window.OnBackInvokedCallback;
import android.window.OnBackInvokedDispatcher;

import java.util.ArrayList;
import java.util.Collections;

import it.alerinaldi.letteretv.core.TypingSession;
import it.alerinaldi.letteretv.core.AppSettings;
import it.alerinaldi.letteretv.core.AppSettings.Key;
import it.alerinaldi.letteretv.core.AppSettings.Option;

public final class MainActivity extends Activity {
    private static final String LETTERS_KEY = "letters";
    private static final String BRIGHTNESS_KEY = "brightness";
    private static final String WORD_VISIBLE_KEY = "wordVisible";
    private static final String SETTINGS_KEY = "settings";
    private enum Screen { HOME, EXERCISE, SETTINGS }

    private TypingSession session;
    private AppSettings settings;
    private KeyCallbacks callbacks;
    private Screen screen;
    private boolean started;
    private OnBackInvokedCallback backCallback;
    private LetterBoard board;
    private int pendingAccent;

    @Override
    protected void onCreate(Bundle savedState) {
        super.onCreate(savedState);

        int brightness = getPreferences(MODE_PRIVATE).getInt(BRIGHTNESS_KEY, Option.BRIGHTNESS.initial);
        String saved = getPreferences(MODE_PRIVATE).getString(SETTINGS_KEY, "");
        settings = new AppSettings(brightness, saved);
        session = new TypingSession(settings);
        callbacks = new KeyCallbacks(this);
        if (savedState != null) {
            ArrayList<String> savedCharacters = savedState.getStringArrayList(LETTERS_KEY);
            session.restore(savedCharacters == null ? Collections.emptyList() : savedCharacters,
                    savedState.getBoolean(WORD_VISIBLE_KEY, true));
        }

        if (savedState != null && savedState.getBoolean("exerciseOpen")) {
            openExercise();
        } else {
            started = savedState != null && savedState.getBoolean("started");
            openHome();
        }
        hideSystemBars();
    }

    @Override
    protected void onSaveInstanceState(Bundle outState) {
        outState.putStringArrayList(LETTERS_KEY, session.characters());
        outState.putBoolean(WORD_VISIBLE_KEY, session.wordVisible());
        outState.putBoolean("exerciseOpen", screen == Screen.EXERCISE);
        outState.putBoolean("started", started);
        super.onSaveInstanceState(outState);
    }

    @Override
    public void onWindowFocusChanged(boolean hasFocus) {
        super.onWindowFocusChanged(hasFocus);
        if (hasFocus) {
            hideSystemBars();
        } else {
            pendingAccent = 0;
        }
    }

    void openHome() {
        pendingAccent = 0;
        session.scene().settle();
        screen = Screen.HOME;
        setContentView(new HomeScreens(this, settings, callbacks).home(started));
        updateBackCallback();
    }

    void openSettings() {
        screen = Screen.SETTINGS;
        setContentView(new HomeScreens(this, settings, callbacks).preferences());
        updateBackCallback();
    }

    void openExercise() {
        started = true;
        screen = Screen.EXERCISE;
        board = new LetterBoard(this, session, settings);
        setContentView(board);
        updateBackCallback();
    }

    void saveSettings() {
        getPreferences(MODE_PRIVATE).edit().putString(SETTINGS_KEY, settings.encode()).apply();
    }

    private void updateBackCallback() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            if (screen != Screen.HOME && backCallback == null) {
                backCallback = this::openHome;
                getOnBackInvokedDispatcher().registerOnBackInvokedCallback(
                        OnBackInvokedDispatcher.PRIORITY_DEFAULT, backCallback);
            } else if (screen == Screen.HOME && backCallback != null) {
                getOnBackInvokedDispatcher().unregisterOnBackInvokedCallback(backCallback);
                backCallback = null;
            }
        }
    }

    @Override
    public boolean dispatchKeyEvent(KeyEvent event) {
        int keyCode = event.getKeyCode();
        boolean down = event.getAction() == KeyEvent.ACTION_DOWN;
        boolean repeat = event.getRepeatCount() != 0;
        if (screen == Screen.EXERCISE && down && !repeat && event.hasNoModifiers()) {
            callbacks.trigger(keyCode);
        }
        if (keyCode == KeyEvent.KEYCODE_ESCAPE && screen != Screen.HOME) {
            if (down && !repeat) openHome();
            return true;
        }
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU &&
                keyCode == KeyEvent.KEYCODE_BACK && screen != Screen.HOME) {
            if (event.getAction() == KeyEvent.ACTION_UP && !event.isCanceled()) openHome();
            return true;
        }
        if (screen == Screen.SETTINGS) return super.dispatchKeyEvent(event);

        int digit = digitFallback(keyCode);
        if (screen == Screen.EXERCISE) {
            if (down && !event.isCtrlPressed() && !event.isMetaPressed()) {
                Key action = settings.action(keyName(keyCode));
                if (action == null) {
                    addCharacter(event, digit);
                } else if (!repeat && event.hasNoModifiers()) {
                    press(action);
                }
            }
            // Keep unhandled keys, including numeric keys, out of the platform fallback.
            return true;
        }
        if (down && digit != 0 && addCharacter(event, digit)) {
            return true;
        }
        return super.dispatchKeyEvent(event);
    }

    private static int digitFallback(int keyCode) {
        if (keyCode >= KeyEvent.KEYCODE_0 && keyCode <= KeyEvent.KEYCODE_9) {
            return '0' + keyCode - KeyEvent.KEYCODE_0;
        }
        if (keyCode >= KeyEvent.KEYCODE_NUMPAD_0 && keyCode <= KeyEvent.KEYCODE_NUMPAD_9) {
            return '0' + keyCode - KeyEvent.KEYCODE_NUMPAD_0;
        }
        return 0;
    }

    @Override
    public boolean onKeyDown(int keyCode, KeyEvent event) {
        return (screen != Screen.SETTINGS && addCharacter(event, 0)) || super.onKeyDown(keyCode, event);
    }

    private void press(Key key) {
        if (key == Key.BACKSPACE && pendingAccent != 0) {
            pendingAccent = 0;
            return;
        }
        if (key == Key.CLEAR || key == Key.TOGGLE_MODE) pendingAccent = 0;
        int previous = settings.get(Option.BRIGHTNESS);
        session.press(key, false);
        if (previous != settings.get(Option.BRIGHTNESS)) saveSettings();
        board.invalidate();
    }

    private static String keyName(int code) {
        return switch (code) {
            case KeyEvent.KEYCODE_DEL -> "Backspace";
            case KeyEvent.KEYCODE_FORWARD_DEL -> "Delete";
            case KeyEvent.KEYCODE_ENTER, KeyEvent.KEYCODE_NUMPAD_ENTER -> "Enter";
            case KeyEvent.KEYCODE_DPAD_UP -> "ArrowUp";
            case KeyEvent.KEYCODE_DPAD_DOWN -> "ArrowDown";
            case KeyEvent.KEYCODE_DPAD_LEFT -> "ArrowLeft";
            case KeyEvent.KEYCODE_DPAD_RIGHT -> "ArrowRight";
            case KeyEvent.KEYCODE_PAGE_UP -> "PageUp";
            case KeyEvent.KEYCODE_PAGE_DOWN -> "PageDown";
            case KeyEvent.KEYCODE_MOVE_HOME -> "Home";
            case KeyEvent.KEYCODE_MOVE_END -> "End";
            case KeyEvent.KEYCODE_INSERT -> "Insert";
            case KeyEvent.KEYCODE_F1 -> "F1";
            case KeyEvent.KEYCODE_F2 -> "F2";
            case KeyEvent.KEYCODE_F4 -> "F4";
            case KeyEvent.KEYCODE_F8 -> "F8";
            case KeyEvent.KEYCODE_F9 -> "F9";
            default -> "";
        };
    }

    private boolean addCharacter(KeyEvent event, int fallbackCharacter) {
        if (event.isCtrlPressed() || event.isMetaPressed()) {
            return false;
        }

        int character = event.getUnicodeChar();
        if (character == 0) {
            character = fallbackCharacter;
        }
        boolean deadKey = (character & KeyCharacterMap.COMBINING_ACCENT) != 0;
        boolean repeat = event.getRepeatCount() != 0;
        if (repeat && (deadKey || !settings.enabled(Option.REPEAT))) {
            return deadKey || TypingSession.isTypingCharacter(character);
        }
        if (deadKey) {
            pendingAccent = character & KeyCharacterMap.COMBINING_ACCENT_MASK;
            return true;
        }

        if (pendingAccent != 0 && character != 0) {
            int accented = KeyCharacterMap.getDeadChar(pendingAccent, character);
            if (accented != 0) {
                character = accented;
            }
            pendingAccent = 0;
        }

        boolean animate = Build.VERSION.SDK_INT < Build.VERSION_CODES.O
                || ValueAnimator.areAnimatorsEnabled();
        boolean handled = session.type(character, repeat, animate, SystemClock.uptimeMillis());
        if (handled) {
            if (screen == Screen.HOME) {
                openExercise();
                if (!repeat && event.hasNoModifiers()) callbacks.trigger(event.getKeyCode());
            }
            board.invalidate();
        }
        return handled;
    }

    @SuppressWarnings("deprecation")
    private void hideSystemBars() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R && getWindow().getInsetsController() != null) {
            getWindow().getInsetsController().hide(WindowInsets.Type.systemBars());
        } else {
            getWindow().getDecorView().setSystemUiVisibility(
                    View.SYSTEM_UI_FLAG_FULLSCREEN
                            | View.SYSTEM_UI_FLAG_HIDE_NAVIGATION
                            | View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY);
        }
    }
}
