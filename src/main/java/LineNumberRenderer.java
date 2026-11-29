import io.github.humbleui.skija.Canvas;
import io.github.humbleui.skija.Font;
import io.github.humbleui.skija.FontMgr;
import io.github.humbleui.skija.FontStyle;
import io.github.humbleui.skija.Paint;
import io.github.humbleui.skija.Typeface;
import io.github.humbleui.skija.paragraph.FontCollection;
import io.github.humbleui.skija.paragraph.LineMetrics;
import io.github.humbleui.skija.paragraph.Paragraph;

public class LineNumberRenderer {
    private Typeface typeface;
    private Font font;
    private Paint paint;

    private float fontSize = 15f;
    private float leftPadding = 10f;
    private float rightPadding = 14f;

    public void init(FontCollection fontCollection) {
        FontMgr fontMgr = FontMgr.getDefault();
        typeface = fontMgr.matchFamiliesStyle(
            new String[] {"Consolas", "Segoe UI", "Arial"},
            FontStyle.NORMAL
        );
        if (typeface == null) {
            typeface = fontMgr.matchFamilyStyle(null, FontStyle.NORMAL);
        }
        if (typeface == null && fontCollection != null) {
            typeface = fontCollection.defaultFallback();
        }

        font = typeface != null ? new Font(typeface, fontSize) : new Font().setSize(fontSize);
        paint = new Paint().setColor(0xFFE0E0E0);
    }

    public float getGutterWidth(line lineTracker) {
        if (font == null) {
            return 44f;
        }
        String sample = String.valueOf(Math.max(10, lineTracker.getLineCount()));
        return leftPadding + font.measureTextWidth(sample) + rightPadding;
    }

    public void draw(
        Canvas canvas,
        Paragraph paragraph,
        line lineTracker,
        float gutterWidth,
        float marginY,
        float editorFontSize
    ) {
        if (paragraph == null || font == null || paint == null) {
            return;
        }

        LineMetrics[] metrics = paragraph.getLineMetrics();
        int totalLines = lineTracker.getLineCount();

        if (metrics.length == 0) {
            drawNumber(canvas, 1, gutterWidth, marginY + editorFontSize * 0.85f);
            return;
        }

        int logicalLine = 0;
        for (int i = 0; i < metrics.length && logicalLine < totalLines; i++) {
            // Skia sets isHardBreak() on lines ending in '\n'; wrapped continuations follow false.
            boolean isLogicalLineStart = (i == 0) || metrics[i - 1].isHardBreak();
            if (isLogicalLineStart) {
                float baselineY = marginY + (float) metrics[i].getBaseline();
                drawNumber(canvas, logicalLine + 1, gutterWidth, baselineY);
                logicalLine++;
            }
        }
    }

    private void drawNumber(Canvas canvas, int lineNumber, float gutterWidth, float baselineY) {
        String label = String.valueOf(lineNumber);
        float textWidth = font.measureTextWidth(label);
        float x = Math.max(leftPadding, gutterWidth - rightPadding - textWidth);
        canvas.drawString(label, x, baselineY, font, paint);
    }

    public void close() {
        if (font != null) font.close();
        if (typeface != null) typeface.close();
        if (paint != null) paint.close();
    }
}

