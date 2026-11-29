import io.github.humbleui.skija.Canvas;
import io.github.humbleui.skija.FontMgr;
import io.github.humbleui.skija.paragraph.FontCollection;
import io.github.humbleui.skija.paragraph.Paragraph;
import io.github.humbleui.skija.paragraph.ParagraphBuilder;
import io.github.humbleui.skija.paragraph.ParagraphStyle;
import io.github.humbleui.skija.paragraph.TextStyle;

public class TextRenderer {
    private Paragraph paragraph;
    private FontCollection fontCollection;
    private ParagraphStyle paragraphStyle;
    private TextStyle textStyle;
    private final LineNumberRenderer lineNumberRenderer = new LineNumberRenderer();

    private float marginX = 44f;
    private float marginY = 0f;
    private float rightMargin = 16f;
    private float fontSize = 24f;
    private boolean dirty = true;

    public void init() {
        fontCollection = new FontCollection().setDefaultFontManager(FontMgr.getDefault());
        paragraphStyle = new ParagraphStyle();
        textStyle = new TextStyle().setFontSize(fontSize).setColor(0xFFFFFFFF);
        lineNumberRenderer.init(fontCollection);
        dirty = true;
    }

    public void markDirty() {
        dirty = true;
    }

    public void render(Canvas canvas, GapBuffer gapBuffer, line lineTracker, Cursor cursor, int viewportWidth) {
        float gutterWidth = lineNumberRenderer.getGutterWidth(lineTracker);
        if (gutterWidth != marginX) {
            marginX = gutterWidth;
            dirty = true;
        }

        if (dirty) {
            rebuildParagraph(gapBuffer, viewportWidth);
        }

        lineNumberRenderer.draw(canvas, paragraph, lineTracker, marginX, marginY, fontSize);
        paragraph.paint(canvas, marginX, marginY);
        cursor.draw(canvas, paragraph, gapBuffer, marginX, marginY, fontSize);
    }

    private void rebuildParagraph(GapBuffer gapBuffer, int viewportWidth) {
        if (paragraph != null) {
            paragraph.close();
        }

        try (ParagraphBuilder builder = new ParagraphBuilder(paragraphStyle, fontCollection)) {
            builder.pushStyle(textStyle);
            builder.addText(gapBuffer.getText());
            paragraph = builder.build();
        }

        paragraph.layout(Math.max(1f, viewportWidth - marginX - rightMargin));
        dirty = false;
    }

    public Paragraph getParagraph() {
        return paragraph;
    }

    public float getMarginX() {
        return marginX;
    }

    public float getMarginY() {
        return marginY;
    }

    public void close() {
        lineNumberRenderer.close();
        if (paragraph != null) paragraph.close();
        if (textStyle != null) textStyle.close();
        if (paragraphStyle != null) paragraphStyle.close();
        if (fontCollection != null) fontCollection.close();
    }
}
