package it.alerinaldi.letteretv.core;

import java.util.EnumMap;

public final class AppSettings {
    public enum Kind { NUMBER, TOGGLE, COLOR }

    public enum Option {
        ANIMATE("Animazione", true),
        HOLD("Attesa prima di salire", 1200, 0, 5000, 50, " ms"),
        FLIGHT("Durata del movimento", 380, 0, 2000, 10, " ms"),
        QUICK("Movimento quando digiti subito", 140, 0, 800, 10, " ms"),
        KEEP_LARGE("Mostra il carattere grande dopo il movimento", false),
        WORD_SIZE("Dimensione della riga", 12, 5, 20, 1, "%"),
        LARGE_SIZE("Dimensione del carattere grande", 64, 30, 80, 1, "%"),
        FULL_SIZE("Dimensione a schermo intero", 88, 40, 100, 1, "%"),
        TEXT_COLOR("Colore del testo", 0xFFFFFF),
        BACKGROUND_COLOR("Colore dello sfondo", 0x000000),
        BRIGHTNESS("Luminosità del testo", 255, 35, 255, 1, ""),
        BRIGHTNESS_STEP("Passo di luminosità", 22, 1, 100, 1, ""),
        HIDE_POINTER("Nascondi il puntatore durante la scrittura", true),
        ALLOW_LOWERCASE("Permetti lettere minuscole", false),
        REPEAT("Ripeti il carattere tenendo premuto il tasto", false);

        public final String label;
        public final Kind kind;
        public final int initial, min, max, step;
        public final String unit;

        Option(String label, boolean initial) {
            this(label, Kind.TOGGLE, initial ? 1 : 0, 0, 1, 1, "");
        }

        Option(String label, int initial) {
            this(label, Kind.COLOR, initial, 0, 0xFFFFFF, 1, "");
        }

        Option(String label, int initial, int min, int max, int step, String unit) {
            this(label, Kind.NUMBER, initial, min, max, step, unit);
        }

        Option(String label, Kind kind, int initial, int min, int max, int step, String unit) {
            this.label = label;
            this.kind = kind;
            this.initial = initial;
            this.min = min;
            this.max = max;
            this.step = step;
            this.unit = unit;
        }
    }

    public enum Section {
        ANIMATION("Animazione", Option.ANIMATE, Option.HOLD, Option.FLIGHT, Option.QUICK, Option.KEEP_LARGE),
        APPEARANCE("Aspetto", Option.WORD_SIZE, Option.LARGE_SIZE, Option.FULL_SIZE,
                Option.TEXT_COLOR, Option.BACKGROUND_COLOR, Option.BRIGHTNESS, Option.BRIGHTNESS_STEP),
        INPUT("Tastiera e mouse", Option.ALLOW_LOWERCASE, Option.REPEAT, Option.HIDE_POINTER);

        public final String label;
        private final Option[] options;

        Section(String label, Option... options) {
            this.label = label;
            this.options = options;
        }

        public Option[] options() {
            return options.clone();
        }
    }

    public enum Key {
        BACKSPACE("Cancella l’ultimo carattere", "Backspace"),
        CLEAR("Svuota la riga", "Enter"),
        TOGGLE_MODE("Cambia modalità", "F1"),
        BRIGHTER("Schiarisci", "ArrowUp"),
        DARKER("Scurisci", "ArrowDown");

        public final String label;
        public final String initial;

        Key(String label, String initial) {
            this.label = label;
            this.initial = initial;
        }
    }

    private static final String[] BINDABLE = {
        "Backspace", "Delete", "Enter", "ArrowUp", "ArrowDown", "ArrowLeft", "ArrowRight",
        "PageUp", "PageDown", "Home", "End", "Insert", "F1", "F2", "F4", "F8", "F9"
    };

    private final EnumMap<Option, Integer> values = new EnumMap<>(Option.class);
    private final EnumMap<Key, String> bindings = new EnumMap<>(Key.class);
    private int revision;

    public AppSettings(int previousBrightness, String stored) {
        reset();
        set(Option.BRIGHTNESS, previousBrightness);
        for (String item : stored.split(";")) {
            int separator = item.indexOf('=');
            if (separator <= 0) continue;
            String name = item.substring(0, separator);
            String value = item.substring(separator + 1);
            for (Option option : Option.values()) {
                if (option.name().equals(name)) {
                    try {
                        set(option, Integer.parseInt(value));
                    } catch (NumberFormatException ignored) {
                        // Keep the default for an invalid saved value.
                    }
                }
            }
            for (Key key : Key.values()) {
                if (key.name().equals(name)) bind(key, value);
            }
        }
    }

    public void reset() {
        for (Option option : Option.values()) values.put(option, option.initial);
        for (Key key : Key.values()) bindings.put(key, key.initial);
        revision++;
    }

    public int get(Option option) {
        return values.get(option);
    }

    public boolean enabled(Option option) {
        return get(option) != 0;
    }

    public void set(Option option, int value) {
        int adjusted = Math.max(option.min, Math.min(option.max, value));
        if (option.step > 1) {
            adjusted = option.min + Math.round((float) (adjusted - option.min) / option.step) * option.step;
        }
        if (get(option) != adjusted) {
            values.put(option, adjusted);
            revision++;
        }
    }

    public int revision() {
        return revision;
    }

    public String binding(Key key) {
        return bindings.get(key);
    }

    public Key action(String name) {
        for (Key key : Key.values()) {
            if (binding(key).equals(name)) return key;
        }
        return null;
    }

    public void bind(Key key, String name) {
        for (String allowed : BINDABLE) {
            if (allowed.equals(name)) {
                Key existing = action(name);
                if (existing != null) bindings.put(existing, binding(key));
                bindings.put(key, name);
                return;
            }
        }
    }

    public static String[] bindableKeys() {
        return BINDABLE.clone();
    }

    public static String keyLabel(String name) {
        return switch (name) {
            case "Enter" -> "Invio";
            case "ArrowUp" -> "↑";
            case "ArrowDown" -> "↓";
            case "ArrowLeft" -> "←";
            case "ArrowRight" -> "→";
            default -> name;
        };
    }

    public int foreground() {
        int rgb = get(Option.TEXT_COLOR);
        int brightness = get(Option.BRIGHTNESS);
        int red = ((rgb >> 16) & 255) * brightness / 255;
        int green = ((rgb >> 8) & 255) * brightness / 255;
        int blue = (rgb & 255) * brightness / 255;
        return (red << 16) | (green << 8) | blue;
    }

    public String encode() {
        StringBuilder saved = new StringBuilder();
        for (Option option : Option.values()) {
            saved.append(option.name()).append('=').append(get(option)).append(';');
        }
        for (Key key : Key.values()) {
            saved.append(key.name()).append('=').append(binding(key)).append(';');
        }
        return saved.toString();
    }
}
