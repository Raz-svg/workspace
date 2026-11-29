import io.github.humbleui.skija.Canvas;
import io.github.humbleui.skija.Paint;
import io.github.humbleui.skija.paragraph.Paragraph;
import io.github.humbleui.skija.paragraph.RectHeightMode;
import io.github.humbleui.skija.paragraph.RectWidthMode;
import io.github.humbleui.skija.paragraph.TextBox;
import io.github.humbleui.types.Rect;

/**
 * Handles cursor positioning, coordinate hit-testing, and caret rendering on a Skia {@link Canvas}.
 */
public class Cursor {
    private Paint cursorPaint;

    /**
     * Initializes the Skia {@link Paint} resources used to draw the cursor caret.
     */
    public void init() {
        cursorPaint = new Paint().setColor(0xFFFFFFFF).setStrokeWidth(2f);
    }

    /**
     * Draws the vertical cursor caret at the position corresponding to
     * {@link GapBuffer#getCursorPosition()}.
     *
     * @param canvas    the Skia canvas to draw onto
     * @param paragraph the laid-out paragraph for the current buffer text
     * @param gapBuffer the text buffer providing cursor position and length
     * @param marginX   horizontal rendering offset in pixels
     * @param marginY   vertical rendering offset in pixels
     * @param fontSize  fallback line height used when the buffer is empty or ends with a newline
     */
    public void draw(
        Canvas canvas,
        Paragraph paragraph,
        GapBuffer gapBuffer,
        float marginX,
        float marginY,
        float fontSize
    ) {
        if (paragraph == null || cursorPaint == null) {
            return;
        }

        float cursorX = marginX;
        float top = marginY;
        float bottom = marginY + Math.max(paragraph.getHeight(), fontSize);

        int cursorPos = gapBuffer.getCursorPosition();

        if (gapBuffer.length() > 0) {
            if (cursorPos > 0) {
                TextBox[] boxes = paragraph.getRectsForRange(
                    cursorPos - 1,
                    cursorPos,
                    RectHeightMode.TIGHT,
                    RectWidthMode.TIGHT
                );
                if (boxes.length > 0) {
                    Rect box = boxes[0].getRect();
                    if (gapBuffer.charAt(cursorPos - 1) == '\n') {
                        float lineHeight = Math.max(box.getBottom() - box.getTop(), fontSize);
                        cursorX = marginX;
                        top = marginY + box.getBottom();
                        bottom = top + lineHeight;
                    } else {
                        cursorX = marginX + box.getRight();
                        top = marginY + box.getTop();
                        bottom = marginY + box.getBottom();
                    }
                }
            } else {
                TextBox[] boxes = paragraph.getRectsForRange(
                    0,
                    1,
                    RectHeightMode.TIGHT,
                    RectWidthMode.TIGHT
                );
                if (boxes.length > 0) {
                    Rect box = boxes[0].getRect();
                    cursorX = marginX + box.getLeft();
                    top = marginY + box.getTop();
                    bottom = marginY + box.getBottom();
                }
            }
        }

        canvas.drawLine(cursorX, top, cursorX, bottom, cursorPaint);
    }

    /**
     * Moves the cursor in {@code gapBuffer} to the glyph closest to the local
     * {@code (localX, localY)} coordinates within {@code paragraph}.
     *
     * @param paragraph the laid-out paragraph for hit-testing
     * @param gapBuffer the buffer whose cursor should be moved
     * @param localX    x-coordinate relative to the paragraph's top-left origin
     * @param localY    y-coordinate relative to the paragraph's top-left origin
     */
    public void moveToCoordinate(Paragraph paragraph, GapBuffer gapBuffer, float localX, float localY) {
        if (paragraph == null) {
            return;
        }

        int clickedIndex = paragraph
            .getGlyphPositionAtCoordinate(localX, localY)
            .getPosition();

        int clampedIndex = Math.max(0, Math.min(clickedIndex, gapBuffer.length()));
        gapBuffer.moveCursor(clampedIndex);
    }

    /**
     * Moves the cursor up by one visual or logical line.
     *
     * @param paragraph the laid-out paragraph
     * @param gapBuffer the text buffer whose cursor should be moved
     */
    public void moveUp(Paragraph paragraph, GapBuffer gapBuffer) {
        // TODO: implement vertical cursor movement to previous line
    }

    /**
     * Moves the cursor down by one visual or logical line.
     *
     * @param paragraph the laid-out paragraph
     * @param gapBuffer the text buffer whose cursor should be moved
     */
    public void moveDown(Paragraph paragraph, GapBuffer gapBuffer) {
        // TODO: implement vertical cursor movement to next line
    }

    /**
     * Releases native Skia resources held by this cursor.
     */
    public void close() {
        if (cursorPaint != null) cursorPaint.close();
    }
}
