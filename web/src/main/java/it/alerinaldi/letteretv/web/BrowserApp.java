package it.alerinaldi.letteretv.web;

import org.teavm.jso.JSBody;
import org.teavm.jso.JSExport;
import org.teavm.jso.JSObject;
import org.teavm.jso.JSProperty;

import it.alerinaldi.letteretv.core.BoardScene;
import it.alerinaldi.letteretv.core.TypingSession;
import it.alerinaldi.letteretv.core.AppSettings;
import it.alerinaldi.letteretv.core.AppSettings.Key;
import it.alerinaldi.letteretv.core.AppSettings.Option;
import it.alerinaldi.letteretv.core.AppSettings.Section;

public final class BrowserApp {
    private static TypingSession session;
    private static AppSettings settings;
    private static final CanvasSurface surface = new CanvasSurface();

    private BrowserApp() {
    }

    public static void main(String[] args) {
    }

    @JSExport
    public static void startBoard(int brightness, String saved, JSObject context) {
        settings = new AppSettings(brightness < 0 ? Option.BRIGHTNESS.initial : brightness, saved);
        session = new TypingSession(settings);
        surface.context = context;
    }

    @JSExport
    public static boolean pressBoardKey(String name, boolean repeat) {
        Key key = settings.action(name);
        if (key == null) return false;
        session.press(key, repeat);
        return true;
    }

    @JSExport
    public static void settleBoard() {
        session.scene().settle();
    }

    @JSExport
    public static String storedSettings() {
        return settings.encode();
    }

    @JSExport
    public static void resetSettings() {
        settings.reset();
    }

    @JSExport
    public static void changeSetting(String name, int value) {
        settings.set(Option.valueOf(name), value);
    }

    @JSExport
    public static void changeBinding(String action, String name) {
        settings.bind(Key.valueOf(action), name);
    }

    @JSExport
    public static String settingsInfo() {
        StringBuilder json = new StringBuilder("{\"sections\":[");
        String separator = "";
        for (Section section : Section.values()) {
            json.append(separator).append("[");
            quote(json, section.label);
            for (Option option : section.options()) {
                json.append(",[");
                quote(json, option.name()).append(',');
                quote(json, option.label).append(',');
                quote(json, option.kind.name()).append(',');
                json.append(settings.get(option)).append(',').append(option.min).append(',')
                        .append(option.max).append(',').append(option.step).append(',');
                quote(json, option.unit).append(']');
            }
            json.append(']');
            separator = ",";
        }
        json.append("],\"bindings\":[");
        separator = "";
        for (Key key : Key.values()) {
            json.append(separator).append('[');
            quote(json, key.name()).append(',');
            quote(json, key.label).append(',');
            quote(json, settings.binding(key)).append(']');
            separator = ",";
        }
        json.append("],\"keys\":[");
        separator = "";
        for (String key : AppSettings.bindableKeys()) {
            json.append(separator).append('[');
            quote(json, key).append(',');
            quote(json, AppSettings.keyLabel(key)).append(']');
            separator = ",";
        }
        return json.append("]}").toString();
    }

    private static StringBuilder quote(StringBuilder json, String value) {
        return json.append('"').append(value.replace("\\", "\\\\").replace("\"", "\\\"")).append('"');
    }

    @JSExport
    public static boolean typeBoardText(String text, boolean repeat, boolean animate, double time) {
        boolean handled = false;
        for (int index = 0; index < text.length();) {
            int character = text.codePointAt(index);
            handled |= session.type(character, repeat, animate, (long) time);
            index += Character.charCount(character);
        }
        return handled;
    }

    @JSExport
    public static int drawBoard(float width, float height, double time) {
        return session.scene().render(surface, width, height, (long) time);
    }

    @JSExport
    public static String boardText() {
        return session.scene().displayedText();
    }

    @JSExport
    public static int boardBrightness() {
        return settings.get(Option.BRIGHTNESS);
    }

    @JSExport
    public static int boardForeground() {
        return settings.foreground();
    }

    @JSExport
    public static int boardBackground() {
        return settings.get(Option.BACKGROUND_COLOR);
    }

    @JSExport
    public static boolean hideBoardPointer() {
        return settings.enabled(Option.HIDE_POINTER);
    }

    @JSExport
    public static boolean repeatBoardCharacters() {
        return settings.enabled(Option.REPEAT);
    }

    private interface Metrics extends JSObject {
        @JSProperty float getWidth();
        @JSProperty float getActualBoundingBoxLeft();
        @JSProperty float getActualBoundingBoxRight();
        @JSProperty float getActualBoundingBoxAscent();
        @JSProperty float getActualBoundingBoxDescent();
    }

    private static final class CanvasSurface implements BoardScene.Surface {
        private JSObject context;

        @Override
        public void setTextSize(float size) {
            setFont(context, size);
        }

        @Override
        public float textCenter() {
            return center(context);
        }

        @Override
        public float measure(String text) {
            return metrics(context, text).getWidth();
        }

        @Override
        public void bounds(String text, BoardScene.Bounds target) {
            Metrics metrics = metrics(context, text);
            target.left = -metrics.getActualBoundingBoxLeft();
            target.right = metrics.getActualBoundingBoxRight();
            target.top = -metrics.getActualBoundingBoxAscent();
            target.bottom = metrics.getActualBoundingBoxDescent();
        }

        @Override
        public void draw(String text, int end, float left, float baseline, float scale) {
            drawText(context, text.substring(0, end), left, baseline, scale);
        }
    }

    @JSBody(params = {"context", "size"}, script = "context.font = '500 ' + size + 'px Roboto, Arial, sans-serif';")
    private static native void setFont(JSObject context, float size);

    @JSBody(params = {"context", "text"}, script = "return context.measureText(text);")
    private static native Metrics metrics(JSObject context, String text);

    @JSBody(params = "context", script = """
            var metrics = context.measureText('Égj');
            var ascent = typeof metrics.fontBoundingBoxAscent === 'number'
                ? metrics.fontBoundingBoxAscent : metrics.actualBoundingBoxAscent;
            var descent = typeof metrics.fontBoundingBoxDescent === 'number'
                ? metrics.fontBoundingBoxDescent : metrics.actualBoundingBoxDescent;
            return (descent - ascent) / 2;
            """)
    private static native float center(JSObject context);

    @JSBody(params = {"context", "text", "left", "baseline", "scale"}, script = """
            context.save();
            context.translate(left, baseline);
            context.scale(scale, scale);
            context.fillText(text, 0, 0);
            context.restore();
            """)
    private static native void drawText(JSObject context, String text, float left, float baseline, float scale);
}
