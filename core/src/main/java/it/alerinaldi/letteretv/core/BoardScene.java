package it.alerinaldi.letteretv.core;

import java.util.ArrayDeque;

import it.alerinaldi.letteretv.core.AppSettings.Option;

public final class BoardScene {
    private static final float SAFE_AREA = 0.88f;
    private static final float BASE_TEXT_SIZE = 128f;
    public static final int IDLE = -1;

    public interface Surface {
        void setTextSize(float size);
        float textCenter();
        float measure(String text);
        void bounds(String text, Bounds target);
        void draw(String text, int end, float left, float baseline, float scale);
    }

    public static final class Bounds {
        public float left;
        public float top;
        public float right;
        public float bottom;
    }

    private final AppSettings settings;
    private final ArrayDeque<Frame> pending = new ArrayDeque<>();
    private final Line wordLine = new Line();
    private final Line characterLine = new Line();
    private final Bounds characterBounds = new Bounds();
    private Frame frame = new Frame("", "");
    private Frame laidOutFrame;
    private float layoutWidth;
    private float layoutHeight;
    private boolean wordVisible = true;
    private long flightStart = IDLE;
    private long flightDuration;
    private boolean accelerated;
    private int layoutRevision = -1;
    private float progressAtStart;

    BoardScene(AppSettings settings) {
        this.settings = settings;
    }

    public void settle() {
        if (!pending.isEmpty()) {
            frame = pending.getLast();
            pending.clear();
        }
        flightStart = IDLE;
    }

    void show(String word, String character, boolean wordVisible, boolean animate, long now) {
        this.wordVisible = wordVisible;
        Frame next = new Frame(word, character);
        if (!wordVisible || !animate || !settings.enabled(Option.ANIMATE)) {
            pending.clear();
            flightStart = IDLE;
            frame = next;
            return;
        }

        pending.addLast(next);
        advance(now);
        if (!pending.isEmpty() && !accelerated) {
            progressAtStart = flightProgress(now);
            flightStart = now;
            flightDuration = settings.get(Option.QUICK);
            accelerated = true;
        }
    }

    public String displayedText() {
        return wordVisible ? frame.word : frame.character;
    }

    // Returns the delay before the next frame, zero for the next refresh, or IDLE.
    public int render(Surface surface, float width, float height, long now) {
        if (!wordVisible) {
            drawFullScreen(surface, width, height);
            return IDLE;
        }

        advance(now);
        surface.setTextSize(BASE_TEXT_SIZE);
        if (frame != laidOutFrame || width != layoutWidth || height != layoutHeight
                || layoutRevision != settings.revision()) {
            float textCenter = surface.textCenter();
            wordLine.fit(surface.measure(frame.word), width, height * 0.16f, height * settings.get(Option.WORD_SIZE) / 100f, textCenter);
            characterLine.fit(surface.measure(frame.character), width, height * 0.58f, height * settings.get(Option.LARGE_SIZE) / 100f, textCenter);
            laidOutFrame = frame;
            layoutRevision = settings.revision();
            layoutWidth = width;
            layoutHeight = height;
        }

        int prefixEnd = frame.word.length();
        if (flightStart != IDLE) {
            prefixEnd -= frame.character.length();
        }
        if (prefixEnd > 0) {
            surface.draw(frame.word, prefixEnd, wordLine.left, wordLine.baseline, wordLine.scale);
        }
        if (flightStart == IDLE) {
            if (settings.enabled(Option.KEEP_LARGE) && !frame.character.isEmpty()) {
                surface.draw(frame.character, frame.character.length(), characterLine.left,
                        characterLine.baseline, characterLine.scale);
            }
            return IDLE;
        }

        float progress = flightProgress(now);
        float targetLeft = wordLine.left + (wordLine.advance - characterLine.advance) * wordLine.scale;
        surface.draw(frame.character, frame.character.length(),
                interpolate(characterLine.left, targetLeft, progress),
                interpolate(characterLine.baseline, wordLine.baseline, progress),
                interpolate(characterLine.scale, wordLine.scale, progress));
        return (int) Math.max(0, flightStart - now);
    }

    private void advance(long now) {
        if (flightStart != IDLE && now >= flightStart + flightDuration) {
            flightStart = IDLE;
        }
        while (flightStart == IDLE && !pending.isEmpty()) {
            frame = pending.removeFirst();
            if (!Character.isSpaceChar(frame.character.codePointAt(0))) {
                boolean nextAlreadyTyped = !pending.isEmpty();
                flightStart = nextAlreadyTyped ? now : now + settings.get(Option.HOLD);
                flightDuration = settings.get(nextAlreadyTyped ? Option.QUICK : Option.FLIGHT);
                accelerated = nextAlreadyTyped;
                progressAtStart = 0f;
            }
        }
    }

    private float flightProgress(long now) {
        if (now < flightStart) return 0f;
        if (flightDuration == 0) return 1f;
        double elapsed = Math.min(1, Math.max(0, (double) (now - flightStart) / flightDuration));
        float eased = (float) ((1 - Math.cos(Math.PI * elapsed)) / 2);
        return interpolate(progressAtStart, 1, eased);
    }

    private void drawFullScreen(Surface surface, float width, float height) {
        if (frame.character.isEmpty() || width <= 0 || height <= 0) {
            return;
        }
        surface.setTextSize(height);
        surface.bounds(frame.character, characterBounds);
        float glyphWidth = characterBounds.right - characterBounds.left;
        float glyphHeight = characterBounds.bottom - characterBounds.top;
        if (glyphWidth <= 0 || glyphHeight <= 0) {
            return;
        }

        float scale = Math.min(width / glyphWidth, height / glyphHeight) * settings.get(Option.FULL_SIZE) / 100f;
        float left = (width - (characterBounds.left + characterBounds.right) * scale) / 2f;
        float baseline = (height - (characterBounds.top + characterBounds.bottom) * scale) / 2f;
        surface.draw(frame.character, frame.character.length(), left, baseline, scale);
    }

    private static float interpolate(float start, float end, float progress) {
        return start + (end - start) * progress;
    }

    private static final class Frame {
        final String word;
        final String character;

        Frame(String word, String character) {
            this.word = word;
            this.character = character;
        }
    }

    private static final class Line {
        float advance;
        float left;
        float baseline;
        float scale;

        void fit(float advance, float width, float centerY, float maxTextSize, float textCenter) {
            this.advance = advance;
            scale = maxTextSize / BASE_TEXT_SIZE;
            if (advance * scale > width * SAFE_AREA) {
                scale = width * SAFE_AREA / advance;
            }
            left = (width - advance * scale) / 2f;
            baseline = centerY - textCenter * scale;
        }
    }
}
