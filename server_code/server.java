import java.net.*;
import java.io.*;
import java.util.concurrent.*;
import java.util.List;

public class server {
    static StringBuilder sb = new StringBuilder("Document collaboration\nWrite anything!\n");
    static BlockingQueue<String> inbox = new LinkedBlockingQueue<>();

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
        DataInputStream in = new DataInputStream(s.getInputStream());
        while (true) {
            String msg = in.readUTF();
            inbox.put(msg);
        }
    }

    public static void main(String[] args) throws Exception {
        List<Socket> clients = new CopyOnWriteArrayList<>();

        ServerSocket server = new ServerSocket(8080);
        System.out.println("Server listening on port 8080");

        startThread(() -> {
            while (true) {
                Socket client = server.accept();
                clients.add(client);
                DataOutputStream out = new DataOutputStream(client.getOutputStream());
                out.writeUTF(sb.toString());

                startThread(() -> readFromClient(client));
            }
        });

        while (true) {
            String k = inbox.take();
            apply(k);
            for (Socket i : clients) {
                try {
                    DataOutputStream out = new DataOutputStream(i.getOutputStream());
                    out.writeUTF(sb.toString());
                } catch (IOException e) {
                    clients.remove(i);
                }
            }
        }
    }

    static void apply(String delta) {
        for (char c : delta.toCharArray()) {
            if (c == '\b') {
                if (sb.length() > 0) {
                    sb.deleteCharAt(sb.length() - 1);
                }
            } else {
                sb.append(c);
            }
        }
    }
}