package chat;

import javax.swing.*;
import java.awt.*;
import java.awt.event.*;
import java.io.*;
import java.net.*;

public class ClientGUI {
    private String username;
    private JFrame frame;
    private JTextArea chatArea;
    private JTextField inputField;
    private JButton sendBtn, fileBtn;
    private Socket socket;
    private DataInputStream in;
    private DataOutputStream out;

    public ClientGUI(String username, String host, int port) {
        this.username = username;
        setupUI();
        try {
            socket = new Socket(host, port);
            in = new DataInputStream(new BufferedInputStream(socket.getInputStream()));
            out = new DataOutputStream(new BufferedOutputStream(socket.getOutputStream()));

            // send name to server
            out.writeUTF("NAME");
            out.writeUTF(username);
            out.flush();

            new Thread(this::listen).start();
        } catch (IOException e) {
            showError("Unable to connect to server: " + e.getMessage());
        }
    }

    private void setupUI() {
        frame = new JFrame("Java Chat - " + username);
        frame.setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        frame.setSize(500, 400);
        frame.setLayout(new BorderLayout());

        chatArea = new JTextArea();
        chatArea.setEditable(false);
        frame.add(new JScrollPane(chatArea), BorderLayout.CENTER);

        JPanel bottom = new JPanel(new BorderLayout());
        inputField = new JTextField();
        bottom.add(inputField, BorderLayout.CENTER);

        JPanel buttons = new JPanel();
        sendBtn = new JButton("Send");
        fileBtn = new JButton("Send File");
        buttons.add(sendBtn);
        buttons.add(fileBtn);
        bottom.add(buttons, BorderLayout.EAST);

        frame.add(bottom, BorderLayout.SOUTH);

        sendBtn.addActionListener(e -> sendText());
        inputField.addActionListener(e -> sendText());
        fileBtn.addActionListener(e -> sendFile());

        frame.setVisible(true);
    }

    private void sendText() {
        String msg = inputField.getText().trim();
        if (msg.isEmpty()) return;
        try {
            out.writeUTF("MSG");
            out.writeUTF(username);
            out.writeUTF(msg);
            out.flush();
            inputField.setText("");
        } catch (IOException e) {
            showError("Failed to send message: " + e.getMessage());
        }
    }

    private void sendFile() {
        JFileChooser chooser = new JFileChooser();
        int res = chooser.showOpenDialog(frame);
        if (res != JFileChooser.APPROVE_OPTION) return;
        File f = chooser.getSelectedFile();
        try (FileInputStream fis = new FileInputStream(f)) {
            byte[] data = fis.readAllBytes();
            out.writeUTF("FILE");
            out.writeUTF(username);
            out.writeUTF(f.getName());
            out.writeLong(data.length);
            out.write(data);
            out.flush();
            appendText("You sent file: " + f.getName());
        } catch (IOException e) {
            showError("Failed to send file: " + e.getMessage());
        }
    }

    private void listen() {
        try {
            while (true) {
                String type = in.readUTF();
                if (type.equals("MSG")) {
                    String user = in.readUTF();
                    String msg = in.readUTF();
                    appendText(user + ": " + msg);
                } else if (type.equals("FILE")) {
                    String user = in.readUTF();
                    String filename = in.readUTF();
                    long size = in.readLong();
                    byte[] data = new byte[(int)size];
                    in.readFully(data);
                    // save to current directory with prefix
                    File outFile = new File("received_" + System.currentTimeMillis() + "_" + filename);
                    try (FileOutputStream fos = new FileOutputStream(outFile)) {
                        fos.write(data);
                    }
                    appendText(user + " sent a file: " + filename + " (saved as " + outFile.getName() + ")");
                }
            }
        } catch (IOException e) {
            appendText("Disconnected from server.");
        }
    }

    private void appendText(String txt) {
        SwingUtilities.invokeLater(() -> {
            chatArea.append(txt + "\n");
        });
    }

    private void showError(String msg) {
        SwingUtilities.invokeLater(() -> JOptionPane.showMessageDialog(frame, msg));
    }

    public static void main(String[] args) {
        String user = JOptionPane.showInputDialog("Enter your username:");
        if (user == null || user.trim().isEmpty()) return;
        String host = JOptionPane.showInputDialog("Server host (default: localhost):", "localhost");
        if (host == null || host.trim().isEmpty()) host = "localhost";
        int port = 12345;
        new ClientGUI(user, host, port);
    }
}
