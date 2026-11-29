import java.io.*;
import java.net.*;
import java.util.concurrent.atomic.*;
import org.lwjgl.glfw.GLFW;

public class Net {
    private static DataOutputStream out;
    private static final AtomicReference<String> latest = new AtomicReference<>(null);
    private static final AtomicInteger pending = new AtomicInteger(0);

    public static void connect(String host, int port) throws IOException {
        Socket s = new Socket(host, port);
        s.setTcpNoDelay(true);
        DataInputStream in = new DataInputStream(new BufferedInputStream(s.getInputStream()));
        out = new DataOutputStream(new BufferedOutputStream(s.getOutputStream()));

        Thread t = new Thread(() -> {
            try {
                while (true) {
                    String doc = in.readUTF();
                    if (pending.updateAndGet(p -> p > 0 ? p - 1 : 0) == 0) {
                        latest.set(doc);
                        GLFW.glfwPostEmptyEvent(); // Wakes up glfwWaitEvents() immediately
                    }
                }
            } catch (IOException ignored) {}
        });
        t.setDaemon(true);
        t.start();
    }

    public static void send(int pos, String delta) {
        if (out == null || delta.isEmpty()) return;
        try {
            pending.incrementAndGet();
            out.writeInt(pos);
            out.writeUTF(delta);
            out.flush();
        } catch (IOException ignored) {}
    }

    public static String poll() {
        return latest.getAndSet(null);
    }
}