package bt_05.common;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.ConnectException;
import java.net.Inet4Address;
import java.net.InetAddress;
import java.net.InetSocketAddress;
import java.net.NetworkInterface;
import java.net.Socket;
import java.net.SocketTimeoutException;
import java.net.UnknownHostException;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Base64;
import java.util.Collections;
import java.util.Enumeration;
import java.util.List;

/**
 * Cac ham ho tro doc/ghi dong UTF-8 va kiem tra ket noi TCP.
 */
public final class Net {

    private Net() {
    }

    /**
     * Doc mot dong ket thuc bang '\n' tu luong byte (khong doc truoc qua dong).
     * Tra ve null neu het luong truoc khi co du lieu.
     */
    public static String readLine(InputStream in) throws IOException {
        ByteArrayOutputStream buffer = new ByteArrayOutputStream();
        int b;
        while ((b = in.read()) != -1) {
            if (b == '\n') {
                break;
            }
            buffer.write(b);
        }
        if (b == -1 && buffer.size() == 0) {
            return null;
        }
        String line = buffer.toString(StandardCharsets.UTF_8);
        if (line.endsWith("\r")) {
            line = line.substring(0, line.length() - 1);
        }
        return line;
    }

    /**
     * Ghi mot dong UTF-8 ket thuc bang '\n' va day du lieu di ngay.
     */
    public static void writeLine(OutputStream out, String line) throws IOException {
        out.write((line + "\n").getBytes(StandardCharsets.UTF_8));
        out.flush();
    }

    /**
     * Ma hoa mot truong du lieu thanh chuoi Base64 de khong bi lan voi ky tu phan cach '|'.
     */
    public static String encodeField(String text) {
        return Base64.getEncoder().encodeToString(text.getBytes(StandardCharsets.UTF_8));
    }

    /**
     * Giai ma truong du lieu Base64 thanh chuoi UTF-8.
     */
    public static String decodeField(String encoded) {
        return new String(Base64.getDecoder().decode(encoded), StandardCharsets.UTF_8);
    }

    /**
     * Mo ket noi TCP voi thoi gian cho toi da.
     */
    public static Socket connect(String host, int port, int timeoutMs) throws IOException {
        Socket socket = new Socket();
        try {
            socket.connect(new InetSocketAddress(host, port), timeoutMs);
            return socket;
        } catch (IOException e) {
            try {
                socket.close();
            } catch (IOException ignored) {
            }
            throw e;
        }
    }

    /**
     * Kiem tra may chu bang lenh PING/PONG.
     * Tra ve null neu thanh cong, nguoc lai tra ve thong bao loi de hien thi.
     */
    public static String testConnection(String host, int port, int timeoutMs) {
        try (Socket socket = new Socket()) {
            socket.connect(new InetSocketAddress(host, port), timeoutMs);
            socket.setSoTimeout(timeoutMs);
            OutputStream out = socket.getOutputStream();
            InputStream in = socket.getInputStream();
            writeLine(out, Protocol.PING);
            String reply = readLine(in);
            if (Protocol.PONG.equals(reply)) {
                return null;
            }
            return "Máy chủ trả lời không đúng giao thức (nhận được: " + reply + ").";
        } catch (IOException e) {
            return friendlyError(e);
        }
    }

    /**
     * Doi thong bao loi ky thuat sang cau de hieu.
     */
    public static String friendlyError(Throwable e) {
        if (e instanceof UnknownHostException) {
            return "Không tìm thấy địa chỉ máy chủ. Kiểm tra lại IP Tailscale hoặc tên miền.";
        }
        if (e instanceof SocketTimeoutException) {
            return "Hết thời gian chờ kết nối. Kiểm tra Tailscale, IP máy chủ và cổng.";
        }
        if (e instanceof ConnectException) {
            return "Không kết nối được. Máy chủ chưa chạy hoặc sai IP/cổng.";
        }
        String msg = e.getMessage();
        if (msg == null || msg.isBlank()) {
            return e.getClass().getSimpleName();
        }
        return msg;
    }

    /**
     * Lay danh sach dia chi IPv4 dang hoat dong cua may nay (gom ca IP Tailscale 100.x.x.x).
     */
    public static List<String> localIPv4Addresses() {
        List<String> result = new ArrayList<>();
        try {
            Enumeration<NetworkInterface> interfaces = NetworkInterface.getNetworkInterfaces();
            if (interfaces != null) {
                for (NetworkInterface ni : Collections.list(interfaces)) {
                    if (!ni.isUp() || ni.isLoopback()) {
                        continue;
                    }
                    for (InetAddress addr : Collections.list(ni.getInetAddresses())) {
                        if (addr instanceof Inet4Address && !addr.isLoopbackAddress()
                                && !addr.isLinkLocalAddress()) {
                            result.add(addr.getHostAddress());
                        }
                    }
                }
            }
        } catch (Exception ignored) {
        }
        return result;
    }
}
