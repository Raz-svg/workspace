import io.github.humbleui.skija.*;
import io.github.humbleui.skija.paragraph.*;
import org.lwjgl.glfw.GLFWErrorCallback;
import org.lwjgl.opengl.GL;
import org.lwjgl.opengl.GL11;

import static org.lwjgl.glfw.GLFW.*;
import static org.lwjgl.system.MemoryUtil.NULL;

/**
 * Main GLFW + Skia application window for the Collaborative Editor.
 * Manages the window lifecycle, input callbacks, text layout, and rendering loop.
 */
public class EditorApp {
    private long window;
    private int width = 1280;
    private int height = 720;

    private DirectContext skiaContext;
    private BackendRenderTarget renderTarget;
    private Surface surface;
    private Canvas canvas;
    private Paragraph paragraph;
    private FontCollection fontCollection;
    private ParagraphStyle paragraphStyle;
    private TextStyle textStyle;
    private GapBuffer gapBuffer = new GapBuffer();
    private line lineTracker = new line(gapBuffer);
    private Cursor cursor = new Cursor();

    private float margin_x = 0f;
    private float margin_y = 0f;
    private float fontSize = 24f;

    private boolean dirty;

    /**
     * Rebuilds and lays out the Skia {@link Paragraph} from the current contents of {@link GapBuffer}.
     */
    private void rebuildParagraph() {
        if (paragraph != null) {
            paragraph.close();
        }

        try (ParagraphBuilder builder = new ParagraphBuilder(paragraphStyle, fontCollection)) {
            builder.pushStyle(textStyle);
            builder.addText(gapBuffer.getText());
            paragraph = builder.build();
        }

        paragraph.layout(Math.max(1f, width - margin_x * 2)); // Adjust for margins
        dirty = false;
    }

    /**
     * Initializes the window and Skia context, runs the render loop, and cleans up resources on exit.
     */
    public void run() {
        initWindow();
        initSkia();
        loop();
        cleanup();
    }

    /**
     * Creates the GLFW window, binds the OpenGL context, and registers input/resize callbacks.
     */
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

        glfwSetCharCallback(window, this::onCharInput);
        glfwSetKeyCallback(window, this::onKeyInput);
        glfwSetMouseButtonCallback(window, this::onMouseButton);

        GL.createCapabilities();
    }

    /**
     * GLFW framebuffer resize callback; recreates the Skia render surface and marks layout dirty.
     *
     * @param win  GLFW window handle
     * @param newW new framebuffer width in pixels
     * @param newH new framebuffer height in pixels
     */
    private void onFramebufferResize(long win, int newW, int newH) {
        if (newW > 0 && newH > 0) {
            width = newW;
            height = newH;
            createSkiaSurface();
            dirty = true;
        }
    }

    /**
     * GLFW character input callback; inserts printable Unicode characters into the buffer.
     *
     * @param win       GLFW window handle
     * @param codepoint Unicode code point of the typed character
     */
    private void onCharInput(long win, int codepoint) {
        gapBuffer.insert((char) codepoint);
        dirty = true;
    }

    /**
     * GLFW key callback; handles editing keys (Backspace, Delete, Enter) and cursor navigation.
     *
     * @param win      GLFW window handle
     * @param key      GLFW key token
     * @param scancode platform-specific scancode
     * @param action   key action ({@code GLFW_PRESS}, {@code GLFW_REPEAT}, or {@code GLFW_RELEASE})
     * @param mods     modifier key bitfield
     */
    private void onKeyInput(long win, int key, int scancode, int action, int mods) {
        if (action != GLFW_PRESS && action != GLFW_REPEAT) {
            return;
        }

        switch (key) {
            case GLFW_KEY_BACKSPACE:
                gapBuffer.delete();
                dirty = true;
                break;
            case GLFW_KEY_DELETE:
                gapBuffer.deleteForward();
                dirty = true;
                break;
            case GLFW_KEY_ENTER:
                gapBuffer.insert('\n');
                dirty = true;
                break;
            case GLFW_KEY_LEFT:
                gapBuffer.left();
                dirty = true;
                break;
            case GLFW_KEY_RIGHT:
                gapBuffer.right();
                dirty = true;
                break;
            case GLFW_KEY_UP:
                cursor.moveUp(paragraph, gapBuffer);
                break;
            case GLFW_KEY_DOWN:
                cursor.moveDown(paragraph, gapBuffer);
                break;
            default:
                break;
        }
    }

    /**
     * GLFW mouse button callback; moves the cursor to the clicked text position on left-click.
     *
     * @param win    GLFW window handle
     * @param button mouse button token
     * @param action button action ({@code GLFW_PRESS} or {@code GLFW_RELEASE})
     * @param mods   modifier key bitfield
     */
    private void onMouseButton(long win, int button, int action, int mods) {
        if (button != GLFW_MOUSE_BUTTON_LEFT || action != GLFW_PRESS || paragraph == null) {
            return;
        }

        double[] mx = new double[1];
        double[] my = new double[1];
        glfwGetCursorPos(win, mx, my);

        float localX = (float) mx[0] - margin_x;
        float localY = (float) my[0] - margin_y;

        cursor.moveToCoordinate(paragraph, gapBuffer, localX, localY);
    }

    /**
     * Initializes the Skia OpenGL context, render surface, font styles, and cursor paint.
     */
    private void initSkia() {
        skiaContext = DirectContext.makeGL();
        createSkiaSurface();

        fontCollection = new FontCollection().setDefaultFontManager(FontMgr.getDefault());
        paragraphStyle = new ParagraphStyle();
        textStyle = new TextStyle().setFontSize(fontSize).setColor(0xFFFFFFFF);
        cursor.init();

        dirty = true;
    }

    /**
     * Wraps the active OpenGL default framebuffer in a Skia {@link Surface} and updates {@code canvas}.
     */
    private void createSkiaSurface() {
        if (surface != null) surface.close();
        if (renderTarget != null) renderTarget.close();

        int fbId = GL11.glGetInteger(0x8CA6);

        renderTarget = BackendRenderTarget.makeGL(
            width,
            height,
            0,
            8,
            fbId,
            FramebufferFormat.GR_GL_RGBA8
        );

        surface = Surface.wrapBackendRenderTarget(
            skiaContext,
            renderTarget,
            SurfaceOrigin.BOTTOM_LEFT,
            ColorType.RGBA_8888,
            ColorSpace.getSRGB()
        );

        canvas = surface.getCanvas();
    }

    /**
     * Runs the event-driven render loop until the window is closed.
     */
    private void loop() {
        while (!glfwWindowShouldClose(window)) {
            render();
            glfwSwapBuffers(window);
            glfwWaitEvents();
        }
    }

    /**
     * Clears the canvas, rebuilds the paragraph layout if dirty, paints text and cursor, and flushes Skia.
     */
    private void render() {
        canvas.clear(0xFF181818);
        if (dirty) {
            rebuildParagraph();
        }
        paragraph.paint(canvas, margin_x, margin_y);
        cursor.draw(canvas, paragraph, gapBuffer, margin_x, margin_y, fontSize);
        skiaContext.flush();
    }

    /**
     * Releases all Skia native objects and destroys the GLFW window.
     */
    private void cleanup() {
        if (paragraph != null) paragraph.close();
        cursor.close();
        if (textStyle != null) textStyle.close();
        if (paragraphStyle != null) paragraphStyle.close();
        if (fontCollection != null) fontCollection.close();
        if (surface != null) surface.close();
        if (renderTarget != null) renderTarget.close();
        if (skiaContext != null) skiaContext.close();

        glfwDestroyWindow(window);
        glfwTerminate();
    }

    /**
     * Returns the current framebuffer width in pixels.
     *
     * @return window width
     */
    int getWidth() {
        return width;
    }

    /**
     * Returns the current framebuffer height in pixels.
     *
     * @return window height
     */
    int getHeight() {
        return height;
    }

    /**
     * Application entry point.
     *
     * @param args command-line arguments
     */
    public static void main(String[] args) {
        new EditorApp().run();
    }
}
