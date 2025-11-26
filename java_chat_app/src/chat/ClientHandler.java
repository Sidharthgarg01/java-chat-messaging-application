package chat;

import java.io.*;
import java.net.*;

public class ClientHandler implements Runnable {
    private Socket socket;
    private Server server;
    private DataInputStream in;
    private DataOutputStream out;
    private String user;

    public ClientHandler(Socket socket, Server server) {
        this.socket = socket;
        this.server = server;
        try {
            in = new DataInputStream(new BufferedInputStream(socket.getInputStream()));
            out = new DataOutputStream(new BufferedOutputStream(socket.getOutputStream()));
        } catch (IOException e) {
            e.printStackTrace();
        }
    }

    public void sendMessage(String type, String user, String message) {
        try {
            out.writeUTF(type);
            out.writeUTF(user);
            out.writeUTF(message);
            out.flush();
        } catch (IOException e) {
            // client likely disconnected
            close();
        }
    }

    public void sendFile(String user, String filename, byte[] data) {
        try {
            out.writeUTF("FILE");
            out.writeUTF(user);
            out.writeUTF(filename);
            out.writeLong(data.length);
            out.write(data);
            out.flush();
        } catch (IOException e) {
            close();
        }
    }

    private void close() {
        server.removeClient(this);
        try { socket.close(); } catch (IOException ex) {}
    }

    @Override
    public void run() {
        try {
            while (true) {
                String type = in.readUTF(); // "MSG" or "FILE" or "NAME"
                if (type.equals("NAME")) {
                    user = in.readUTF();
                    server.broadcastMessage("Server", user + " joined the chat");
                } else if (type.equals("MSG")) {
                    String user = in.readUTF();
                    String message = in.readUTF();
                    server.broadcastMessage(user, message);
                } else if (type.equals("FILE")) {
                    String user = in.readUTF();
                    String filename = in.readUTF();
                    long size = in.readLong();
                    byte[] data = new byte[(int)size];
                    in.readFully(data);
                    server.broadcastFile(user, filename, data);
                }
            }
        } catch (IOException e) {
            // e.printStackTrace();
        } finally {
            close();
        }
    }
}
