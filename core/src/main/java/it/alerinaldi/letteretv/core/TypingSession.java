package it.alerinaldi.letteretv.core;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Locale;

import it.alerinaldi.letteretv.core.AppSettings.Key;
import it.alerinaldi.letteretv.core.AppSettings.Option;

public final class TypingSession {
    private final ArrayList<String> characters = new ArrayList<>();
    private final BoardScene scene;
    private final AppSettings settings;
    private boolean wordVisible = true;

    public TypingSession(AppSettings settings) {
        this.settings = settings;
        scene = new BoardScene(settings);
    }

    public BoardScene scene() {
        return scene;
    }

    public ArrayList<String> characters() {
        return new ArrayList<>(characters);
    }

    public boolean wordVisible() {
        return wordVisible;
    }

    public void restore(Collection<String> savedCharacters, boolean wordVisible) {
        characters.clear();
        characters.addAll(savedCharacters);
        this.wordVisible = wordVisible;
        refresh(false, 0);
    }

    public void press(Key key, boolean repeated) {
        if (repeated) {
            return;
        }
        switch (key) {
            case BRIGHTER:
                settings.set(Option.BRIGHTNESS, settings.get(Option.BRIGHTNESS) + settings.get(Option.BRIGHTNESS_STEP));
                return;
            case DARKER:
                settings.set(Option.BRIGHTNESS, settings.get(Option.BRIGHTNESS) - settings.get(Option.BRIGHTNESS_STEP));
                return;
            case BACKSPACE:
                if (!characters.isEmpty()) {
                    characters.remove(characters.size() - 1);
                    refresh(false, 0);
                }
                return;
            case CLEAR:
                characters.clear();
                break;
            case TOGGLE_MODE:
                wordVisible = !wordVisible;
                String last = lastCharacter();
                characters.clear();
                if (!wordVisible && !last.isEmpty()) {
                    characters.add(last);
                }
                break;
        }
        refresh(false, 0);
    }

    public boolean type(int character, boolean repeated, boolean animate, long now) {
        if (!isTypingCharacter(character)) {
            return false;
        }
        if (repeated && !settings.enabled(Option.REPEAT)) {
            return true;
        }

        String text = new String(Character.toChars(character));
        if (!settings.enabled(Option.ALLOW_LOWERCASE)) {
            text = character == 'ß' ? "ẞ" : text.toUpperCase(Locale.ITALIAN);
        }
        if (!wordVisible) {
            characters.clear();
        }
        characters.add(text);
        refresh(animate, now);
        return true;
    }

    public static boolean isTypingCharacter(int character) {
        if (Character.isLetterOrDigit(character)) {
            return true;
        }
        switch (Character.getType(character)) {
            case Character.SPACE_SEPARATOR:
            case Character.CONNECTOR_PUNCTUATION:
            case Character.DASH_PUNCTUATION:
            case Character.START_PUNCTUATION:
            case Character.END_PUNCTUATION:
            case Character.INITIAL_QUOTE_PUNCTUATION:
            case Character.FINAL_QUOTE_PUNCTUATION:
            case Character.OTHER_PUNCTUATION:
                return true;
            default:
                return false;
        }
    }

    private void refresh(boolean animate, long now) {
        StringBuilder word = new StringBuilder();
        for (String character : characters) {
            word.append(character);
        }
        scene.show(word.toString(), lastCharacter(), wordVisible, animate, now);
    }

    private String lastCharacter() {
        return characters.isEmpty() ? "" : characters.get(characters.size() - 1);
    }
}
