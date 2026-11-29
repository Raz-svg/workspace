import java.util.Collections;
import java.util.HashMap;
import java.util.Map;
import io.github.humbleui.skija.Canvas;
import io.github.humbleui.skija.Paint;
import io.github.humbleui.skija.paragraph.Paragraph;
import io.github.humbleui.skija.paragraph.RectHeightMode;
import io.github.humbleui.skija.paragraph.RectWidthMode;
import io.github.humbleui.skija.paragraph.TextBox;
import io.github.humbleui.types.Rect;

public class Cursor {
    private Paint cursorPaint;
    private float cursorX;
    private float cursorTop;
    private float cursorBottom;
    private final Map<String, CursorEntry> remoteCursors = new HashMap<>();

    public static class CursorEntry {
        public int offset;
        public int line;
        public int column;
        public String data;

        public CursorEntry(int offset, int line, int column, String data) {
            this.offset = offset;
            this.line = line;
            this.column = column;
            this.data = data;
        }
    }

    public void setRemoteCursor(String userId, int offset) {
        setRemoteCursor(userId, offset, 0, 0, null);
    }

    public void setRemoteCursor(String userId, int offset, String data) {
        setRemoteCursor(userId, offset, 0, 0, data);
    }

    public void setRemoteCursor(String userId, int offset, int line, int column, String data) {
        if (userId != null) {
            remoteCursors.put(userId, new CursorEntry(offset, line, column, data));
        }
    }

    public CursorEntry getRemoteCursor(String userId) {
        return remoteCursors.get(userId);
    }

    public Map<String, CursorEntry> getRemoteCursors() {
        return Collections.unmodifiableMap(remoteCursors);
    }

    public void removeRemoteCursor(String userId) {
        remoteCursors.remove(userId);
    }

    public float getCursorX() {
        return cursorX;
    }

    public float getCursorTop() {
        return cursorTop;
    }

    public float getCursorBottom() {
        return cursorBottom;
    }

    public void init() {
        cursorPaint = new Paint().setColor(0xFFFFFFFF).setStrokeWidth(2f);
    }

    public void draw(Canvas canvas, Paragraph paragraph, GapBuffer gapBuffer, float marginX, float marginY, float fontSize) {
        if (paragraph == null || cursorPaint == null) {
            return;
        }

        cursorX = marginX;
        cursorTop = marginY;
        cursorBottom = marginY + Math.max(paragraph.getHeight(), fontSize);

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
                        cursorTop = marginY + box.getBottom();
                        cursorBottom = cursorTop + lineHeight;
                    } else {
                        cursorX = marginX + box.getRight();
                        cursorTop = marginY + box.getTop();
                        cursorBottom = marginY + box.getBottom();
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
                    cursorTop = marginY + box.getTop();
                    cursorBottom = marginY + box.getBottom();
                }
            }
        }

        canvas.drawLine(cursorX, cursorTop, cursorX, cursorBottom, cursorPaint);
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
        remoteCursors.clear();
    }
}
