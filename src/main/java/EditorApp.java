import io.github.humbleui.skija.Canvas;
import org.lwjgl.glfw.GLFWErrorCallback;
import org.lwjgl.opengl.GL;

import static org.lwjgl.glfw.GLFW.*;
import static org.lwjgl.system.MemoryUtil.NULL;

public class EditorApp {
    private long window;
    private int width = 1280;
    private int height = 720;

    private final GapBuffer gapBuffer = new GapBuffer();
    private final line lineTracker = new line(gapBuffer);
    private final Cursor cursor = new Cursor();
    private final SkiaRenderer skiaRenderer = new SkiaRenderer();
    private final TextRenderer textRenderer = new TextRenderer();
    private final InputHandler inputHandler = new InputHandler(gapBuffer, cursor, textRenderer);

    public void run() {
        initWindow();
        initGraphics();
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
            render();
            glfwSwapBuffers(window);
            glfwWaitEvents();
        }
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

    public static void main(String[] args) {
        new EditorApp().run();
    }
}
