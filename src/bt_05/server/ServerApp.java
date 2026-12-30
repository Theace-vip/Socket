package bt_05.server;

import bt_05.common.Net;
import bt_05.common.Protocol;
import java.io.BufferedInputStream;
import java.io.DataInputStream;
import java.io.DataOutputStream;
import java.io.File;
import java.io.FileInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.InetSocketAddress;
import java.net.ServerSocket;
import java.net.Socket;
import java.util.Locale;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * May chu TCP dung chung cho ca 4 bai can may chu (Bai 1, 2, 3, 5).
 * Moi ket noi vao duoc xu ly trong mot thread rieng (multithread).
 */
public class ServerApp {

    /**
     * Nhan su kien de giao dien may chu cap nhat trang thai va nhat ky.
     */
    public interface Listener {
        void log(String message);

        void onlineCountChanged(int count);
    }

    private static final int BUFFER_SIZE = 8192;

    private final Listener listener;
    private final ChatHub chatHub;
    private final SharedChannel channelBai1;
    private final SharedChannel channelBai2;
    private final AtomicInteger online = new AtomicInteger();
    private final Set<Socket> clients = ConcurrentHashMap.newKeySet();

    private ServerSocket serverSocket;
    private volatile boolean running;
    private int port;

    public ServerApp(Listener listener) {
        this.listener = listener;
        this.chatHub = new ChatHub(listener::log);
        this.channelBai1 = new SharedChannel("Bài 1", listener::log);
        this.channelBai2 = new SharedChannel("Bài 2", listener::log);
    }

    public boolean isRunning() {
        return running;
    }

    public int getPort() {
        return port;
    }

    /**
     * Mo cong va bat dau nhan ket noi. Nem IOException neu cong da bi chiem.
     */
    public synchronized void start(int port) throws IOException {
        if (running) {
            return;
        }
        ServerSocket ss = new ServerSocket();
        ss.setReuseAddress(true);
        try {
            ss.bind(new InetSocketAddress(port));
        } catch (IOException e) {
            try {
                ss.close();
            } catch (IOException ignored) {
            }
            throw e;
        }
        this.serverSocket = ss;
        this.port = port;
        this.running = true;

        Thread acceptThread = new Thread(this::acceptLoop, "server-accept");
        acceptThread.setDaemon(true);
        acceptThread.start();

        log("Máy chủ bắt đầu lắng nghe ở cổng " + port + " (mọi giao diện mạng, gồm Tailscale).");
        log("Hỗ trợ: Bài 1 (chữ in hoa), Bài 2 (tính toán), Bài 3 (chat có cấp quyền), Bài 5 (FTP).");
    }

    /**
     * Dung may chu va dong tat ca ket noi.
     */
    public synchronized void stop() {
        if (!running) {
            return;
        }
        running = false;
        if (serverSocket != null) {
            try {
                serverSocket.close();
            } catch (IOException ignored) {
            }
        }
        for (Socket socket : clients) {
            try {
                socket.close();
            } catch (IOException ignored) {
            }
        }
        clients.clear();
        chatHub.reset();
        channelBai1.reset();
        channelBai2.reset();
        online.set(0);
        listener.onlineCountChanged(0);
        log("Máy chủ đã dừng.");
    }

    private void acceptLoop() {
        while (running) {
            try {
                Socket socket = serverSocket.accept();
                clients.add(socket);
                listener.onlineCountChanged(online.incrementAndGet());
                log("Kết nối mới từ " + socket.getRemoteSocketAddress());
                Thread thread = new Thread(new ClientHandler(socket), "client-handler");
                thread.setDaemon(true);
                thread.start();
            } catch (IOException e) {
                if (running) {
                    log("Lỗi chấp nhận kết nối: " + e.getMessage());
                }
            }
        }
    }

    private void log(String message) {
        listener.log(message);
    }

    /**
     * Xu ly mot ket noi client.
     */
    private class ClientHandler implements Runnable {

        private final Socket socket;

        ClientHandler(Socket socket) {
            this.socket = socket;
        }

        @Override
        public void run() {
            String remote = String.valueOf(socket.getRemoteSocketAddress());
            try (Socket s = socket) {
                InputStream in = s.getInputStream();
                OutputStream out = s.getOutputStream();

                String command = Net.readLine(in);
                if (command == null) {
                    return;
                }
                switch (command.trim()) {
                    case Protocol.PING -> Net.writeLine(out, Protocol.PONG);
                    case Protocol.BAI1 -> handleBai1(in, out, remote);
                    case Protocol.BAI2 -> handleBai2(in, out, remote);
                    case Protocol.BAI3 -> handleBai3(in, out, remote);
                    case Protocol.BAI5 -> handleBai5(in, out, remote);
                    default -> Net.writeLine(out, Protocol.ERROR + Protocol.SEP
                            + "Lệnh không hợp lệ: " + command);
                }
            } catch (IOException e) {
                if (running) {
                    log("Ngắt kết nối " + remote + ": " + e.getMessage());
                }
            } finally {
                clients.remove(socket);
                listener.onlineCountChanged(online.updateAndGet(v -> Math.max(0, v - 1)));
                log("Đã đóng kết nối " + remote);
            }
        }
    }

    // ------------------------------------------------------------------ Bai 1

    private void handleBai1(InputStream in, OutputStream out, String remote) throws IOException {
        String rawNick = Net.readLine(in);
        if (rawNick == null) {
            return;
        }
        String nick = cleanNick(rawNick);
        SharedChannel.Member member = channelBai1.register(nick, out, remote);
        log("Bài 1: \"" + nick + "\" (" + remote + ") đã kết nối, chưa vào kênh chung.");
        try {
            String line;
            while ((line = Net.readLine(in)) != null) {
                if (line.equals(Protocol.JOIN)) {
                    // Client xin nghe kenh chung -> may chu chap nhan
                    channelBai1.join(member);
                } else if (line.equals(Protocol.LEAVE)) {
                    channelBai1.leave(member);
                } else if (line.startsWith(Protocol.SEND + Protocol.SEP)) {
                    String text = line.substring((Protocol.SEND + Protocol.SEP).length());
                    String result = text.toUpperCase(Locale.forLanguageTag("vi"));
                    // Thong bao rieng cho nguoi gui
                    member.send(Protocol.PRIVATE + Protocol.SEP + result);
                    log("Bài 1: \"" + nick + "\": \"" + text + "\" → \"" + result + "\" (trả riêng)");
                    // Thong bao chung cho cac client da duoc duyet nghe kenh chung
                    // (ma hoa Base64 tung truong de noi dung co ky tu '|' van an toan)
                    channelBai1.broadcast(Protocol.BROADCAST + Protocol.SEP + Net.encodeField(nick)
                            + Protocol.SEP + Net.encodeField(text) + Protocol.SEP + Net.encodeField(result));
                } else {
                    member.send(Protocol.ERROR + Protocol.SEP + "Lệnh không hợp lệ.");
                }
            }
        } finally {
            channelBai1.remove(member);
            log("Bài 1: \"" + nick + "\" đã ngắt kết nối.");
        }
    }

    // ------------------------------------------------------------------ Bai 2

    private void handleBai2(InputStream in, OutputStream out, String remote) throws IOException {
        String rawNick = Net.readLine(in);
        if (rawNick == null) {
            return;
        }
        String nick = cleanNick(rawNick);
        SharedChannel.Member member = channelBai2.register(nick, out, remote);
        log("Bài 2: \"" + nick + "\" (" + remote + ") đã kết nối, chưa vào kênh chung.");
        try {
            String line;
            while ((line = Net.readLine(in)) != null) {
                if (line.equals(Protocol.JOIN)) {
                    channelBai2.join(member);
                } else if (line.equals(Protocol.LEAVE)) {
                    channelBai2.leave(member);
                } else if (line.startsWith(Protocol.SEND + Protocol.SEP)) {
                    String request = line.substring((Protocol.SEND + Protocol.SEP).length());
                    String result = tinh(request);
                    // Thong bao rieng cho nguoi gui
                    member.send(Protocol.PRIVATE + Protocol.SEP + result);
                    log("Bài 2: \"" + nick + "\": \"" + request + "\" → \"" + result + "\" (trả riêng)");
                    // Thong bao chung cho cac client da duoc duyet nghe kenh chung
                    channelBai2.broadcast(Protocol.BROADCAST + Protocol.SEP + Net.encodeField(nick)
                            + Protocol.SEP + Net.encodeField(request) + Protocol.SEP + Net.encodeField(result));
                } else {
                    member.send(Protocol.ERROR + Protocol.SEP + "Lệnh không hợp lệ.");
                }
            }
        } finally {
            channelBai2.remove(member);
            log("Bài 2: \"" + nick + "\" đã ngắt kết nối.");
        }
    }

    /**
     * Tinh phep toan tren dong yeu cau dang: "so1 phep_toan so2".
     */
    static String tinh(String request) {
        String[] parts = request.trim().split("\\s+");
        if (parts.length != 3) {
            return "Lỗi: yêu cầu phải có dạng: số1 phép_toán số2 (ví dụ: 12 + 5)";
        }

        int a;
        int b;
        try {
            a = Integer.parseInt(parts[0]);
            b = Integer.parseInt(parts[2]);
        } catch (NumberFormatException e) {
            return "Lỗi: hai toán hạng phải là số nguyên";
        }

        switch (parts[1]) {
            case "+":
                return String.valueOf((long) a + b);
            case "-":
                return String.valueOf((long) a - b);
            case "*":
                return String.valueOf((long) a * b);
            case "/":
                if (b == 0) {
                    return "Lỗi: không thể chia cho 0";
                }
                if (a % b == 0) {
                    return String.valueOf(a / b);
                }
                return String.valueOf((double) a / b);
            default:
                return "Lỗi: phép toán không hợp lệ (chỉ hỗ trợ +, -, *, /)";
        }
    }

    // ------------------------------------------------------------------ Bai 3

    private void handleBai3(InputStream in, OutputStream out, String remote) throws IOException {
        String rawNick = Net.readLine(in);
        if (rawNick == null) {
            return;
        }
        String nick = cleanNick(rawNick);
        ChatHub.Client client = chatHub.register(nick, out, remote);
        log("Chat: \"" + nick + "\" (" + remote + ") đã kết nối, chưa có quyền chat.");

        try {
            String line;
            while ((line = Net.readLine(in)) != null) {
                if (line.equals(Protocol.REQUEST)) {
                    chatHub.request(client);
                } else if (line.startsWith(Protocol.MSG + Protocol.SEP)) {
                    chatHub.relay(client, line.substring(Protocol.MSG.length() + 1));
                } else if (line.equals(Protocol.LEAVE)) {
                    chatHub.leave(client);
                } else if (line.equals("QUIT")) {
                    break;
                } else {
                    client.send(Protocol.INFO + "|Lệnh không hợp lệ.");
                }
            }
        } finally {
            chatHub.disconnect(client);
        }
    }

    private static String cleanNick(String raw) {
        String nick = raw.replace("|", "").replace("\r", " ").replace("\n", " ").trim();
        if (nick.isEmpty()) {
            nick = "Khách";
        }
        if (nick.length() > 30) {
            nick = nick.substring(0, 30);
        }
        return nick;
    }

    // ------------------------------------------------------------------ Bai 5

    private void handleBai5(InputStream in, OutputStream out, String remote) throws IOException {
        DataInputStream dataIn = new DataInputStream(in);
        DataOutputStream dataOut = new DataOutputStream(out);

        String requestedPath = dataIn.readUTF().trim();
        log("Bài 5: " + remote + " yêu cầu tập tin \"" + requestedPath + "\"");

        if (requestedPath.isEmpty()) {
            sendFileError(dataOut, "Lỗi: đường dẫn tập tin rỗng");
            return;
        }

        File file = new File(requestedPath);
        if (!file.exists()) {
            sendFileError(dataOut, "Lỗi: Không tìm thấy tập tin \"" + requestedPath + "\"");
            return;
        }
        if (!file.isFile()) {
            sendFileError(dataOut, "Lỗi: \"" + requestedPath + "\" không phải là tập tin");
            return;
        }
        if (!file.canRead()) {
            sendFileError(dataOut, "Lỗi: Không có quyền đọc tập tin \"" + requestedPath + "\"");
            return;
        }

        // Gui thong tin tap tin: ten, kich thuoc, thoi gian sua doi
        dataOut.writeBoolean(true);
        dataOut.writeUTF(file.getName());
        dataOut.writeLong(file.length());
        dataOut.writeLong(file.lastModified());

        // Gui noi dung tap tin theo tung khoi byte
        try (BufferedInputStream bis = new BufferedInputStream(new FileInputStream(file))) {
            byte[] buffer = new byte[BUFFER_SIZE];
            int n;
            while ((n = bis.read(buffer)) != -1) {
                dataOut.write(buffer, 0, n);
            }
        }
        dataOut.flush();
        log("Bài 5: đã gửi \"" + file.getName() + "\" (" + file.length() + " byte) → đóng luồng.");
    }

    private void sendFileError(DataOutputStream dataOut, String message) throws IOException {
        dataOut.writeBoolean(false);
        dataOut.writeUTF(message);
        dataOut.flush();
        log("Bài 5: trả lỗi: " + message);
    }
}
