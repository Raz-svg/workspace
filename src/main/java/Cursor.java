import io.github.humbleui.skija.Canvas;
import io.github.humbleui.skija.Paint;
import io.github.humbleui.skija.paragraph.Paragraph;
import io.github.humbleui.skija.paragraph.RectHeightMode;
import io.github.humbleui.skija.paragraph.RectWidthMode;
import io.github.humbleui.skija.paragraph.TextBox;
import io.github.humbleui.types.Rect;

public class Cursor {
    private Paint cursorPaint;

    public void init() {
        cursorPaint = new Paint().setColor(0xFFFFFFFF).setStrokeWidth(2f);
    }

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

    public void moveUp(Paragraph paragraph, GapBuffer gapBuffer) {
        // TODO: implement vertical cursor movement to previous line
    }

    public void moveDown(Paragraph paragraph, GapBuffer gapBuffer) {
        // TODO: implement vertical cursor movement to next line
    }

    public void close() {
        if (cursorPaint != null) cursorPaint.close();
    }
}
