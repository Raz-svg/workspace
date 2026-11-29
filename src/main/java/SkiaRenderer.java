import io.github.humbleui.skija.BackendRenderTarget;
import io.github.humbleui.skija.Canvas;
import io.github.humbleui.skija.ColorSpace;
import io.github.humbleui.skija.ColorType;
import io.github.humbleui.skija.DirectContext;
import io.github.humbleui.skija.FramebufferFormat;
import io.github.humbleui.skija.Surface;
import io.github.humbleui.skija.SurfaceOrigin;
import org.lwjgl.opengl.GL11;

public class SkiaRenderer {
    private DirectContext skiaContext;
    private BackendRenderTarget renderTarget;
    private Surface surface;
    private Canvas canvas;

    public void init(int width, int height) {
        skiaContext = DirectContext.makeGL();
        createSurface(width, height);
    }

    public void createSurface(int width, int height) {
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

    public Canvas getCanvas() {
        return canvas;
    }

    public void flush() {
        if (skiaContext != null) {
            skiaContext.flush();
        }
    }

    public void close() {
        if (surface != null) surface.close();
        if (renderTarget != null) renderTarget.close();
        if (skiaContext != null) skiaContext.close();
    }
}

