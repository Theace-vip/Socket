package bt_05.server;

import bt_05.common.Net;
import bt_05.common.Protocol;
import java.io.IOException;
import java.io.OutputStream;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;

/**
 * Quan ly phong chat Bai 3.
 *
 * Quy tac:
 * - Client khong ket noi truc tiep voi nhau; tat ca di qua may chu.
 * - Client chua duoc cap quyen thi khong duoc gui tin nhan.
 * - Hai client muon chat phai gui yeu cau (REQUEST). May chu ghep cap 2 client
 *   dang cho va tra quyen (GRANTED) ve cho ca hai.
 * - Sau khi co quyen, tin nhan cua client nay duoc may chu chuyen tiep cho client kia.
 */
public class ChatHub {

    /**
     * Mot client dang chat voi may chu.
     */
    public static class Client {

        final String nick;
        final String remote;
        private final OutputStream out;
        Client partner;
        boolean waiting;
        boolean permitted;

        Client(String nick, OutputStream out, String remote) {
            this.nick = nick;
            this.out = out;
            this.remote = remote;
        }

        synchronized void send(String line) {
            try {
                Net.writeLine(out, line);
            } catch (IOException ignored) {
                // Ket noi da dong; luong doc se phat hien va goi disconnect().
            }
        }

        public String getNick() {
            return nick;
        }

        public String getRemote() {
            return remote;
        }
    }

    private final Object lock = new Object();
    private final List<Client> waitingClients = new ArrayList<>();
    private final Consumer<String> logger;

    public ChatHub(Consumer<String> logger) {
        this.logger = logger;
    }

    public Client register(String nick, OutputStream out, String remote) {
        return new Client(nick, out, remote);
    }

    /**
     * Client xin quyen chat. Neu co 2 client cung cho thi may chu ghep cap va cap quyen.
     */
    public void request(Client client) {
        synchronized (lock) {
            if (client.permitted) {
                client.send(Protocol.INFO + "|Bạn đã được máy chủ cấp quyền chat.");
                return;
            }
            if (client.waiting) {
                client.send(Protocol.WAITING);
                return;
            }
            if (waitingClients.isEmpty()) {
                client.waiting = true;
                waitingClients.add(client);
                client.send(Protocol.WAITING);
                logger.accept("Chat: \"" + client.nick + "\" (" + client.remote
                        + ") xin quyền chat → đang chờ client khác.");
                return;
            }

            Client other = waitingClients.remove(0);
            other.waiting = false;
            other.permitted = true;
            client.waiting = false;
            client.permitted = true;
            other.partner = client;
            client.partner = other;

            other.send(Protocol.GRANTED + Protocol.SEP + client.nick);
            client.send(Protocol.GRANTED + Protocol.SEP + other.nick);
            logger.accept("Chat: máy chủ đã cấp quyền chat cho \"" + other.nick
                    + "\" và \"" + client.nick + "\" (mọi tin nhắn đi qua máy chủ).");
        }
    }

    /**
     * Chuyen tiep tin nhan giua 2 client da duoc cap quyen.
     */
    public void relay(Client client, String text) {
        synchronized (lock) {
            if (!client.permitted || client.partner == null) {
                client.send(Protocol.DENIED
                        + "|Bạn chưa được máy chủ cấp quyền chat. Hãy bấm \"Gửi yêu cầu chat\" trước.");
                logger.accept("Chat: TỪ CHỐI tin nhắn từ \"" + client.nick
                        + "\" vì client này chưa được cấp quyền.");
                return;
            }

            String clean = text.replace("\r", " ").replace("\n", " ").trim();
            if (clean.isEmpty()) {
                return;
            }
            client.partner.send(Protocol.MSG + Protocol.SEP + client.nick + Protocol.SEP + clean);
            logger.accept("Chat: \"" + client.nick + "\" → \"" + client.partner.nick + "\": " + clean);
        }
    }

    /**
     * Client chu dong roi phong chat hoac huy yeu cau dang cho.
     */
    public void leave(Client client) {
        synchronized (lock) {
            if (client.waiting) {
                waitingClients.remove(client);
                client.waiting = false;
                client.send(Protocol.INFO + "|Đã hủy yêu cầu chat.");
                logger.accept("Chat: \"" + client.nick + "\" đã hủy yêu cầu chat.");
                return;
            }

            if (client.partner != null) {
                Client partner = client.partner;
                client.partner = null;
                client.permitted = false;
                client.waiting = false;
                partner.partner = null;
                partner.permitted = false;
                partner.waiting = false;

                partner.send(Protocol.PARTNER_LEFT + Protocol.SEP + client.nick);
                client.send(Protocol.INFO
                        + "|Bạn đã rời phòng chat. Quyền chat đã kết thúc; hãy gửi yêu cầu mới nếu muốn chat tiếp.");
                logger.accept("Chat: \"" + client.nick + "\" rời phòng; quyền chat của \"" + partner.nick
                        + "\" đã bị thu hồi.");
            } else {
                client.permitted = false;
                client.send(Protocol.INFO + "|Bạn chưa ở trong phòng chat.");
            }
        }
    }

    /**
     * Client ngat ket noi: thu hoi quyen cua doi tac va thong bao cho doi tac.
     */
    public void disconnect(Client client) {
        synchronized (lock) {
            waitingClients.remove(client);
            client.waiting = false;

            if (client.partner != null) {
                Client partner = client.partner;
                client.partner = null;
                client.permitted = false;
                partner.partner = null;
                partner.permitted = false;
                partner.waiting = false;

                partner.send(Protocol.PARTNER_LEFT + Protocol.SEP + client.nick);
                logger.accept("Chat: \"" + client.nick + "\" ngắt kết nối; quyền chat của \"" + partner.nick
                        + "\" đã bị thu hồi.");
            } else {
                logger.accept("Chat: \"" + client.nick + "\" đã rời máy chủ.");
            }
        }
    }

    /**
     * Xoa danh sach cho khi may chu dung.
     */
    public void reset() {
        synchronized (lock) {
            for (Client c : waitingClients) {
                c.waiting = false;
            }
            waitingClients.clear();
        }
    }
}
