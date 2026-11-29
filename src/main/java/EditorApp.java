import io.github.humbleui.skija.Canvas;
import org.lwjgl.glfw.GLFWErrorCallback;
import org.lwjgl.opengl.GL;

import static org.lwjgl.glfw.GLFW.*;
import static org.lwjgl.system.MemoryUtil.NULL;

public class EditorApp {
    private long window;
    private int width = 1280;
    private int height = 720;

    GapBuffer gapBuffer = new GapBuffer();
    private final line lineTracker = new line(gapBuffer);
    private final Cursor cursor = new Cursor();
    private final SkiaRenderer skiaRenderer = new SkiaRenderer();
    private final TextRenderer textRenderer = new TextRenderer();
    private final InputHandler inputHandler = new InputHandler(gapBuffer, cursor, textRenderer);

    public void run() throws Exception {
        initWindow();
        initGraphics();
        String initialDoc = Net.connect(host, port);
        gapBuffer.setText(initialDoc, initialDoc.length());
        textRenderer.markDirty();
        loop();
        cleanup();
    }

    private void initWindow() {
        GLFWErrorCallback.createPrint(System.err).set();
        if (!glfwInit()) {
            throw new IllegalStateException("Unable to initialize GLFW");
        }

        glfwDefaultWindowHints();
        glfwWindowHint(GLFW_VISIBLE, GLFW_FALSE);
        glfwWindowHint(GLFW_RESIZABLE, GLFW_TRUE);

        window = glfwCreateWindow(width, height, "Collaborative Editor", NULL, NULL);
        if (window == NULL) {
            throw new RuntimeException("Failed to create GLFW window");
        }

        glfwSetFramebufferSizeCallback(window, this::onFramebufferResize);

        glfwMakeContextCurrent(window);
        glfwSwapInterval(1);
        glfwShowWindow(window);

        inputHandler.attach(window);
        GL.createCapabilities();
    }

    private void initGraphics() {
        skiaRenderer.init(width, height);
        textRenderer.init();
        cursor.init();
    }

    private void onFramebufferResize(long win, int newW, int newH) {
        if (newW > 0 && newH > 0) {
            width = newW;
            height = newH;
            skiaRenderer.createSurface(width, height);
            textRenderer.markDirty();
        }
    }

    private void loop() {
        while (!glfwWindowShouldClose(window)) {
            syncNetwork();
            render();
            glfwSwapBuffers(window);
            glfwWaitEvents();
        }
    }

    private void syncNetwork() {
        java.util.List<Net.Op> ops = Net.pollOps();
        if (ops.isEmpty()) {
            return;
        }

        int myCur = gapBuffer.getCursorPosition();
        for (Net.Op op : ops) {
            if (op.ch == '\b') {
                if (op.pos > 0 && op.pos <= gapBuffer.length()) {
                    gapBuffer.moveCursor(op.pos);
                    gapBuffer.delete();
                    if (myCur >= op.pos) myCur--;
                }
            } else {
                int pos = Math.max(0, Math.min(op.pos, gapBuffer.length()));
                gapBuffer.moveCursor(pos);
                gapBuffer.insert(op.ch);
                if (myCur >= pos) myCur++;
            }
        }
        gapBuffer.moveCursor(Math.max(0, Math.min(myCur, gapBuffer.length())));
        textRenderer.markDirty();
    }

    private void render() {
        Canvas canvas = skiaRenderer.getCanvas();
        canvas.clear(0xFF181818);
        textRenderer.render(canvas, gapBuffer, lineTracker, cursor, width);
        skiaRenderer.flush();
    }

    private void cleanup() {
        textRenderer.close();
        cursor.close();
        skiaRenderer.close();

        glfwDestroyWindow(window);
        glfwTerminate();
    }

    int getWidth() {
        return width;
    }

    int getHeight() {
        return height;
    }

    static String host = "oitnw-157-48-23-178.run.pinggy-free.link"; // tcp://oitnw-157-48-23-178.run.pinggy-free.link:37303
    static int port = 37303;
    public static void main(String[] args) throws Exception{
        new EditorApp().run();
    }
}
