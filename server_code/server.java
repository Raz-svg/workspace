import java.net.*;
import java.io.*;
import java.util.concurrent.*;
import java.util.List;

public class server {
    static StringBuilder sb = new StringBuilder("Document collaboration\nWrite anything!\n");
    static List<Socket> clients = new CopyOnWriteArrayList<>();

    interface Task {
        void run() throws Exception;
    }

    static void startThread(Task task) {
        new Thread(() -> {
            try {
                task.run();
            } catch (Exception e) {
            }
        }).start();
    }

    static void readFromClient(Socket socket) throws Exception {
        Socket s = socket;
        DataInputStream in = new DataInputStream(new BufferedInputStream(s.getInputStream()));
        while (true) {
            int pos = in.readInt();

            String msg = in.readUTF();
            synchronized (sb) {
                apply(pos, msg);
                boradcast();
            }
        }
    }

    public static void main(String[] args) throws Exception {
        ServerSocket server = new ServerSocket(8080);
        System.out.println("Server listening on port 8080");

        startThread(() -> {
            while (true) {
                Socket client = server.accept();
                client.setTcpNoDelay(true);
                synchronized (sb) {
                    clients.add(client);
                    DataOutputStream out = new DataOutputStream(client.getOutputStream());
                    out.writeUTF(sb.toString());
                }

                startThread(() -> readFromClient(client));
            }
        });
    }

    static void boradcast() {
        for (Socket i : clients) {
            try {
                DataOutputStream out = new DataOutputStream(i.getOutputStream());
                out.writeUTF(sb.toString());
            } catch (IOException e) {
                clients.remove(i);
            }
        }
    }

    static void apply(int pos, String delta) {
        pos = Math.max(0, Math.min(pos, sb.length()));
        for (char c : delta.toCharArray()) {
            if (c == '\b') {
                if (pos > 0) {
                    sb.deleteCharAt(pos - 1);
                    pos--;
                }
            } else {
                sb.insert(pos, c);
                pos++;
            }
        }
    }
}