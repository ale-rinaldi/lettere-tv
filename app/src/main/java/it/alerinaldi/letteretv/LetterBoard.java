package it.alerinaldi.letteretv;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.Rect;
import android.graphics.Typeface;
import android.os.Build;
import android.os.SystemClock;
import android.view.PointerIcon;
import android.view.View;

import it.alerinaldi.letteretv.core.AppSettings;
import it.alerinaldi.letteretv.core.AppSettings.Option;
import it.alerinaldi.letteretv.core.BoardScene;
import it.alerinaldi.letteretv.core.TypingSession;

final class LetterBoard extends View implements BoardScene.Surface {
    private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG | Paint.SUBPIXEL_TEXT_FLAG);
    private final Rect bounds = new Rect();
    private final TypingSession session;
    private final AppSettings settings;
    private Canvas canvas;

    LetterBoard(Context context, TypingSession session, AppSettings settings) {
        super(context);
        this.session = session;
        this.settings = settings;
        setBackgroundColor(Color.BLACK | settings.get(Option.BACKGROUND_COLOR));
        setImportantForAccessibility(IMPORTANT_FOR_ACCESSIBILITY_YES);
        paint.setTypeface(Typeface.create("sans-serif-medium", Typeface.NORMAL));
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N && settings.enabled(Option.HIDE_POINTER)) {
            setPointerIcon(PointerIcon.getSystemIcon(context, PointerIcon.TYPE_NULL));
        }
    }

    @Override
    protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);
        paint.setColor(Color.BLACK | settings.foreground());
        this.canvas = canvas;
        int delay = session.scene().render(this, getWidth(), getHeight(), SystemClock.uptimeMillis());
        this.canvas = null;
        String text = session.scene().displayedText();
        if (!text.contentEquals(getContentDescription() == null ? "" : getContentDescription())) {
            setContentDescription(text);
        }
        if (delay == 0) {
            postInvalidateOnAnimation();
        } else if (delay > 0) {
            postInvalidateDelayed(delay);
        }
    }

    @Override
    public void setTextSize(float size) {
        paint.setTextSize(size);
    }

    @Override
    public float textCenter() {
        return (paint.ascent() + paint.descent()) / 2f;
    }

    @Override
    public float measure(String text) {
        return paint.measureText(text);
    }

    @Override
    public void bounds(String text, BoardScene.Bounds target) {
        paint.getTextBounds(text, 0, text.length(), bounds);
        target.left = bounds.left;
        target.top = bounds.top;
        target.right = bounds.right;
        target.bottom = bounds.bottom;
    }

    @Override
    public void draw(String text, int end, float left, float baseline, float scale) {
        int saved = canvas.save();
        canvas.translate(left, baseline);
        canvas.scale(scale, scale);
        canvas.drawText(text, 0, end, 0f, 0f, paint);
        canvas.restoreToCount(saved);
    }
}
