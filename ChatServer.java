import java.io.*;
import java.net.*;
import java.util.*;

public class ChatServer {
    private static Map<String, PrintWriter> clients = new HashMap<>();

    public static void main(String[] args) {
        System.out.println("Private chat server started on port 5000...");

        try (ServerSocket serverSocket = new ServerSocket(5000)) {
            while (true) {
                Socket clientSocket = serverSocket.accept();
                new ClientHandler(clientSocket).start();
            }
        } catch (IOException e) {
            e.printStackTrace();
        }
    }

    private static class ClientHandler extends Thread {
        private Socket socket;
        private PrintWriter out;
        private BufferedReader in;
        private String userName;

        public ClientHandler(Socket socket) {
            this.socket = socket;
        }

        public void run() {
            try {
                in = new BufferedReader(new InputStreamReader(socket.getInputStream()));
                out = new PrintWriter(socket.getOutputStream(), true);

                // Ask for username
                out.println("Enter your username:");
                userName = in.readLine();

                synchronized (clients) {
                    if (clients.containsKey(userName)) {
                        out.println("Username already taken. Disconnecting...");
                        socket.close();
                        return;
                    }
                    clients.put(userName, out);
                }

                out.println("Welcome, " + userName + "! To message someone, type: @username message");

                String message;
                while ((message = in.readLine()) != null) {
                    if (message.startsWith("@")) {
                        int space = message.indexOf(" ");
                        if (space != -1) {
                            String targetUser = message.substring(1, space);
                            String msg = message.substring(space + 1);
                            sendPrivateMessage(targetUser, userName + " (private): " + msg);
                        }
                    } else {
                        broadcast(userName + ": " + message);
                    }
                }

            } catch (IOException e) {
                System.out.println(userName + " disconnected.");
            } finally {
                try {
                    synchronized (clients) {
                        clients.remove(userName);
                    }
                    if (socket != null) socket.close();
                } catch (IOException e) {
                    e.printStackTrace();
                }
            }
        }

        private void broadcast(String message) {
            synchronized (clients) {
                for (PrintWriter writer : clients.values()) {
                    writer.println(message);
                }
            }
        }

        private void sendPrivateMessage(String targetUser, String message) {
            synchronized (clients) {
                PrintWriter writer = clients.get(targetUser);
                if (writer != null) {
                    writer.println(message);
                    // Optional: show sender a copy
                    out.println(message);
                } else {
                    out.println("User " + targetUser + " not found.");
                }
            }
        }
    }
}
