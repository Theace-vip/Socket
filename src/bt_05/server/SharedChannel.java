package bt_05.server;

import bt_05.common.Net;
import bt_05.common.Protocol;
import java.io.IOException;
import java.io.OutputStream;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import java.util.function.Consumer;

/**
 * Kenh chung cho mot bai (Bai 1 hoac Bai 2).
 *
 * Quy tac:
 * - Client phai gui yeu cau nghe kenh chung (JOIN) len may chu.
 * - May chu chap nhan va tra ve CHANNEL|GRANTED; chi nhung client da duoc
 *   chap nhan moi nam trong danh sach nhan thong bao chung (BROADCAST).
 * - Thong bao rieng (PRIVATE) van gui rieng cho client da gui yeu cau.
 */
public class SharedChannel {

    /**
     * Mot client da ket noi voi may chu o bai tuong ung.
     */
    public static class Member {

        final String nick;
        final String remote;
        private final OutputStream out;

        Member(String nick, OutputStream out, String remote) {
            this.nick = nick;
            this.out = out;
            this.remote = remote;
        }

        synchronized void send(String line) {
            try {
                Net.writeLine(out, line);
            } catch (IOException ignored) {
                // Ket noi da dong; handler se tu don dep.
            }
        }

        public String getNick() {
            return nick;
        }
    }

    private final Object lock = new Object();
    private final Set<Member> members = new LinkedHashSet<>();
    private final Consumer<String> logger;
    private final String label;

    public SharedChannel(String label, Consumer<String> logger) {
        this.label = label;
        this.logger = logger;
    }

    public Member register(String nick, OutputStream out, String remote) {
        return new Member(nick, out, remote);
    }

    /**
     * May chu chap nhan yeu cau nghe kenh chung va tra quyen ve client.
     */
    public void join(Member member) {
        boolean added;
        synchronized (lock) {
            added = members.add(member);
        }
        member.send(Protocol.CHANNEL + Protocol.SEP + Protocol.CHANNEL_GRANTED);
        if (added) {
            logger.accept(label + ": đã CHẤP NHẬN yêu cầu nghe kênh chung của \"" + member.nick
                    + "\" (" + member.remote + ").");
        }
    }

    /**
     * Client roi kenh chung; khong nhan thong bao chung nua.
     */
    public void leave(Member member) {
        boolean removed;
        synchronized (lock) {
            removed = members.remove(member);
        }
        member.send(Protocol.CHANNEL + Protocol.SEP + Protocol.CHANNEL_LEFT);
        if (removed) {
            logger.accept(label + ": \"" + member.nick + "\" đã rời kênh chung.");
        }
    }

    /**
     * Xoa client khoi kenh khi ngat ket noi (khong gui phan hoi).
     */
    public void remove(Member member) {
        boolean removed;
        synchronized (lock) {
            removed = members.remove(member);
        }
        if (removed) {
            logger.accept(label + ": \"" + member.nick + "\" ngắt kết nối, đã bị xóa khỏi kênh chung.");
        }
    }

    /**
     * Gui thong bao chung toi tat ca thanh vien da duoc chap nhan.
     */
    public void broadcast(String line) {
        List<Member> snapshot;
        synchronized (lock) {
            snapshot = new ArrayList<>(members);
        }
        for (Member member : snapshot) {
            member.send(line);
        }
    }

    public void reset() {
        synchronized (lock) {
            members.clear();
        }
    }
}
