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
        Net.connect(host, port);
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
        String doc = Net.poll();
        if (doc == null) {
            return;
        }

        String current = gapBuffer.getText();
        if (doc.equals(current)) {
            return;
        }

        int diff = 0;
        int minLen = Math.min(current.length(), doc.length());
        while (diff < minLen && current.charAt(diff) == doc.charAt(diff)) {
            diff++;
        }

        int cur = gapBuffer.getCursorPosition();
        if (cur >= diff) {
            cur += (doc.length() - current.length());
        }
        cur = Math.max(0, Math.min(cur, doc.length()));

        gapBuffer.setText(doc, cur);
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

    static String host = "cmnvh-157-48-23-178.run.pinggy-free.link"; // tcp://cmnvh-157-48-23-178.run.pinggy-free.link:43797
    static int port = 43797;

    public static void main(String[] args) throws Exception{
        new EditorApp().run();
    }
}
