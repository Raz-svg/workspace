import java.io.*;
import java.net.*;
import java.util.*;
import java.util.concurrent.*;
import org.lwjgl.glfw.GLFW;

public class Net {
    public static class Op {
        public final int pos;
        public final char ch;
        public Op(int pos, char ch) { this.pos = pos; this.ch = ch; }
    }

    private static class Packet {
        final int rev;
        final int senderId;
        final List<Op> ops;
        Packet(int rev, int senderId, List<Op> ops) {
            this.rev = rev;
            this.senderId = senderId;
            this.ops = ops;
        }
    }

    private static DataOutputStream out;
    private static int myId;
    private static int serverRev;
    private static List<Op> inFlight = null;
    private static List<Op> outbox = new ArrayList<>();
    private static final ConcurrentLinkedQueue<Packet> rawPackets = new ConcurrentLinkedQueue<>();

    public static String connect(String host, int port) throws IOException {
        Socket s = new Socket(host, port);
        s.setTcpNoDelay(true);
        DataInputStream in = new DataInputStream(new BufferedInputStream(s.getInputStream()));
        out = new DataOutputStream(new BufferedOutputStream(s.getOutputStream()));

        myId = in.readInt();
        serverRev = in.readInt();
        String initialDoc = in.readUTF();

        Thread t = new Thread(() -> {
            try {
                while (true) {
                    int rev = in.readInt();
                    int senderId = in.readInt();
                    int count = in.readInt();
                    List<Op> ops = new ArrayList<>(count);
                    for (int i = 0; i < count; i++) {
                        ops.add(new Op(in.readInt(), in.readChar()));
                    }
                    rawPackets.add(new Packet(rev, senderId, ops));
                    GLFW.glfwPostEmptyEvent();
                }
            } catch (IOException ignored) {}
        });
        t.setDaemon(true);
        t.start();

        return initialDoc;
    }

    public static void send(int pos, String delta) {
        if (out == null || delta == null || delta.isEmpty()) return;
        for (char c : delta.toCharArray()) {
            outbox.add(new Op(pos, c));
            if (c == '\b') pos--;
            else pos++;
        }
        flushOutbox();
    }

    public static List<Op> pollOps() {
        List<Op> toApply = new ArrayList<>();
        Packet p;
        while ((p = rawPackets.poll()) != null) {
            serverRev = p.rev;
            if (p.senderId == myId) {
                inFlight = null;
                flushOutbox();
            } else {
                List<Op> remote = new ArrayList<>(p.ops);
                if (inFlight != null) {
                    transformBatches(remote, inFlight);
                }
                if (!outbox.isEmpty()) {
                    transformBatches(remote, outbox);
                }
                for (Op op : remote) {
                    if (op.ch != '\0') toApply.add(op);
                }
            }
        }
        return toApply;
    }

    private static void flushOutbox() {
        if (inFlight != null || outbox.isEmpty()) return;
        inFlight = outbox;
        outbox = new ArrayList<>();
        try {
            out.writeInt(serverRev);
            out.writeInt(inFlight.size());
            for (Op op : inFlight) {
                out.writeInt(op.pos);
                out.writeChar(op.ch);
            }
            out.flush();
        } catch (IOException ignored) {}
    }

    private static void transformBatches(List<Op> remote, List<Op> local) {
        for (int i = 0; i < remote.size(); i++) {
            Op r = remote.get(i);
            for (int j = 0; j < local.size(); j++) {
                Op l = local.get(j);
                Op nextR = transform(r, l, false);
                Op nextL = transform(l, r, true);
                r = nextR;
                local.set(j, nextL);
            }
            remote.set(i, r);
        }
    }

    private static Op transform(Op op, Op other, boolean otherWins) {
        if (op.ch == '\0' || other.ch == '\0') return op;

        if (other.ch != '\b') {
            if (op.ch != '\b') {
                if (op.pos > other.pos || (op.pos == other.pos && otherWins)) {
                    return new Op(op.pos + 1, op.ch);
                }
            } else {
                if (op.pos > other.pos) {
                    return new Op(op.pos + 1, op.ch);
                }
            }
        } else {
            if (op.ch != '\b') {
                if (op.pos >= other.pos) {
                    return new Op(op.pos - 1, op.ch);
                }
            } else {
                if (op.pos > other.pos) {
                    return new Op(op.pos - 1, op.ch);
                } else if (op.pos == other.pos) {
                    return new Op(op.pos, '\0');
                }
            }
        }
        return op;
    }
}