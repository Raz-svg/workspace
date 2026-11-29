import static org.lwjgl.glfw.GLFW.*;

public class InputHandler {
    private final GapBuffer gapBuffer;
    private final Cursor cursor;
    private final TextRenderer textRenderer;

    public InputHandler(GapBuffer gapBuffer, Cursor cursor, TextRenderer textRenderer) {
        this.gapBuffer = gapBuffer;
        this.cursor = cursor;
        this.textRenderer = textRenderer;
    }

    public void attach(long window) {
        glfwSetCharCallback(window, this::onCharInput);
        glfwSetKeyCallback(window, this::onKeyInput);
        glfwSetMouseButtonCallback(window, this::onMouseButton);
    }

    private void onCharInput(long win, int codepoint) {
        int pos = gapBuffer.getCursorPosition();
        char c = (char) codepoint;
        gapBuffer.insert(c);
        textRenderer.markDirty();
        Net.send(pos, String.valueOf(c));
    }

    private void onKeyInput(long win, int key, int scancode, int action, int mods) {
        if (action != GLFW_PRESS && action != GLFW_REPEAT) {
            return;
        }

        int pos = gapBuffer.getCursorPosition();

        switch (key) {
            case GLFW_KEY_BACKSPACE:
                if (pos > 0) {
                    gapBuffer.delete();
                    textRenderer.markDirty();
                    Net.send(pos, "\b");
                }
                break;
            case GLFW_KEY_DELETE:
                if (pos < gapBuffer.length()) {
                    gapBuffer.deleteForward();
                    textRenderer.markDirty();
                    Net.send(pos + 1, "\b");
                }
                break;
            case GLFW_KEY_ENTER:
                gapBuffer.insert('\n');
                textRenderer.markDirty();
                Net.send(pos, "\n");
                break;
            case GLFW_KEY_LEFT:
                gapBuffer.left();
                break;
            case GLFW_KEY_RIGHT:
                gapBuffer.right();
                break;
            case GLFW_KEY_UP:
                cursor.moveUp(textRenderer.getParagraph(), gapBuffer);
                break;
            case GLFW_KEY_DOWN:
                cursor.moveDown(textRenderer.getParagraph(), gapBuffer);
                break;
            default:
                break;
        }
    }

    private void onMouseButton(long win, int button, int action, int mods) {
        if (button != GLFW_MOUSE_BUTTON_LEFT || action != GLFW_PRESS || textRenderer.getParagraph() == null) {
            return;
        }

        double[] mx = new double[1];
        double[] my = new double[1];
        glfwGetCursorPos(win, mx, my);

        float localX = (float) mx[0] - textRenderer.getMarginX();
        float localY = (float) my[0] - textRenderer.getMarginY();

        cursor.moveToCoordinate(textRenderer.getParagraph(), gapBuffer, localX, localY);
    }
}
