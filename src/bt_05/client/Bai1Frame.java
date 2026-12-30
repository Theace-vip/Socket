package bt_05.client;

import bt_05.common.Net;
import bt_05.common.Protocol;
import bt_05.common.Session;
import bt_05.ui.Theme;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.GridLayout;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.Socket;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTextArea;
import javax.swing.JTextField;
import javax.swing.SwingUtilities;
import javax.swing.border.EmptyBorder;

/**
 * Bai 1: Client gui chuoi len may chu, nhan ket qua in hoa (thong bao rieng).
 * Client co the gui yeu cau nghe kenh chung; khi may chu chap nhan, client
 * nhan them thong bao chung cua tat ca client da duoc duyet.
 */
public class Bai1Frame extends JFrame {

    private final Session session;
    private final JTextField txtInput = new JTextField();
    private final JButton btnSend = Theme.primaryButton("Gửi chuỗi");
    private final JButton btnJoinChannel = Theme.primaryButton("Gửi yêu cầu nghe kênh chung");
    private final JButton btnLeaveChannel = Theme.secondaryButton("Rời kênh chung");
    private final JLabel lblStatus = new JLabel("Đang kết nối máy chủ...");
    private final JLabel lblChannel = new JLabel("Kênh chung: Chưa tham gia");
    private final JTextArea resultArea = new JTextArea(3, 20);
    private final JTextArea historyArea = new JTextArea(6, 20);
    private final JTextArea broadcastArea = new JTextArea(6, 20);

    private volatile Socket socket;
    private volatile OutputStream out;
    private volatile boolean closing = false;

    // Trang thai chi cap nhat tren luong giao dien
    private boolean connected = false;
    private boolean sending = false;
    private boolean channelJoined = false;
    private boolean channelPending = false;
    private boolean pendingJoin = false;
    private String pendingRequest = null;

    public Bai1Frame(Session session) {
        super("Bài 1 – Chuyển chuỗi thành chữ in hoa");
        this.session = session;
        Theme.initFrame(this, 980, 780);
        setMinimumSize(new Dimension(820, 640));

        Theme.styleField(txtInput);
        Theme.styleArea(resultArea, Theme.RESULT, Theme.PRIMARY_DARK);
        Theme.styleArea(historyArea, Theme.BASE.deriveFont(13f), Theme.TEXT);
        Theme.styleArea(broadcastArea, Theme.BASE.deriveFont(13f), Theme.TEXT);
        resultArea.setText("Kết quả in hoa sẽ hiển thị ở đây.");
        broadcastArea.setText("[Hệ thống] Bạn chưa tham gia kênh chung. "
                + "Bấm \"Gửi yêu cầu nghe kênh chung\" để xin máy chủ duyệt.\n");

        JPanel root = (JPanel) getContentPane();
        root.add(Theme.header("BÀI 1 – CHUYỂN CHUỖI THÀNH CHỮ IN HOA",
                "Máy chủ: " + session.host() + ":" + session.port()
                + "  •  Thông báo riêng + kênh chung sau khi máy chủ duyệt"),
                BorderLayout.NORTH);

        JPanel content = new JPanel(new BorderLayout(0, 12));
        content.setOpaque(false);
        content.setBorder(new EmptyBorder(16, 20, 14, 20));

        // --- Nhap chuoi ---
        Theme.Card inputCard = new Theme.Card(new BorderLayout(0, 8));
        JLabel lblInput = new JLabel("Nhập chuỗi cần chuyển thành chữ in hoa:");
        lblInput.setFont(Theme.BOLD);
        lblInput.setForeground(Theme.TEXT);
        inputCard.add(lblInput, BorderLayout.NORTH);

        JPanel inputRow = new JPanel(new BorderLayout(10, 0));
        inputRow.setOpaque(false);
        inputRow.add(txtInput, BorderLayout.CENTER);
        inputRow.add(btnSend, BorderLayout.EAST);
        inputCard.add(inputRow, BorderLayout.CENTER);

        // --- Kenh chung ---
        Theme.Card channelCard = new Theme.Card();
        channelCard.setLayout(new BoxLayout(channelCard, BoxLayout.Y_AXIS));

        lblChannel.setFont(Theme.BOLD);
        lblChannel.setForeground(Theme.MUTED);
        lblChannel.setAlignmentX(Component.LEFT_ALIGNMENT);

        JPanel channelButtons = new JPanel(new FlowLayout(FlowLayout.LEFT, 10, 0));
        channelButtons.setOpaque(false);
        channelButtons.setAlignmentX(Component.LEFT_ALIGNMENT);
        channelButtons.add(btnJoinChannel);
        channelButtons.add(btnLeaveChannel);

        JLabel channelHint = Theme.mutedLabel(
                "Sau khi máy chủ duyệt, bạn nhận thông báo chung ở khung bên phải (gồm cả kết quả của chính bạn và các client khác).");
        channelHint.setAlignmentX(Component.LEFT_ALIGNMENT);

        channelCard.add(lblChannel);
        channelCard.add(Box.createVerticalStrut(8));
        channelCard.add(channelButtons);
        channelCard.add(Box.createVerticalStrut(6));
        channelCard.add(channelHint);

        JPanel top = new JPanel(new BorderLayout(0, 10));
        top.setOpaque(false);
        top.add(inputCard, BorderLayout.NORTH);
        top.add(channelCard, BorderLayout.CENTER);

        // --- Ket qua rieng ---
        Theme.Card resultCard = new Theme.Card(new BorderLayout(0, 6));
        resultCard.add(Theme.subtitleLabel("Kết quả riêng từ máy chủ"), BorderLayout.NORTH);
        JScrollPane resultScroll = Theme.scroll(resultArea);
        resultScroll.setPreferredSize(new Dimension(100, 85));
        resultCard.add(resultScroll, BorderLayout.CENTER);

        // --- Lich su rieng + kenh chung ---
        Theme.Card historyCard = new Theme.Card(new BorderLayout(0, 6));
        historyCard.add(Theme.subtitleLabel("Lịch sử của bạn (thông báo riêng)"), BorderLayout.NORTH);
        historyCard.add(Theme.scroll(historyArea), BorderLayout.CENTER);

        Theme.Card broadcastCard = new Theme.Card(new BorderLayout(0, 6));
        broadcastCard.add(Theme.subtitleLabel("Kênh chung – Thông báo chung"), BorderLayout.NORTH);
        broadcastCard.add(Theme.scroll(broadcastArea), BorderLayout.CENTER);

        JPanel bottom = new JPanel(new GridLayout(1, 2, 12, 0));
        bottom.setOpaque(false);
        bottom.add(historyCard);
        bottom.add(broadcastCard);

        JPanel center = new JPanel(new BorderLayout(0, 12));
        center.setOpaque(false);
        center.add(resultCard, BorderLayout.NORTH);
        center.add(bottom, BorderLayout.CENTER);

        lblStatus.setFont(Theme.BOLD);
        lblStatus.setForeground(Theme.MUTED);

        content.add(top, BorderLayout.NORTH);
        content.add(center, BorderLayout.CENTER);
        content.add(lblStatus, BorderLayout.SOUTH);
        root.add(content, BorderLayout.CENTER);

        btnSend.addActionListener(e -> send());
        txtInput.addActionListener(e -> send());
        btnJoinChannel.addActionListener(e -> joinChannel());
        btnLeaveChannel.addActionListener(e -> leaveChannel());

        addWindowListener(new java.awt.event.WindowAdapter() {
            @Override
            public void windowClosing(java.awt.event.WindowEvent e) {
                closing = true;
                Socket s = socket;
                if (s != null) {
                    try {
                        s.close();
                    } catch (IOException ignored) {
                    }
                }
            }
        });

        updateControls();
        updateChannelLabel();
        connectAsync();
    }

    // ------------------------------------------------------------ Ket noi

    private void connectAsync() {
        Thread readerThread = new Thread(() -> {
            try {
                Socket s = Net.connect(session.host(), session.port(), 5000);
                if (closing) {
                    s.close();
                    return;
                }
                InputStream in = s.getInputStream();
                OutputStream o = s.getOutputStream();

                // Gui lenh Bai 1 va biet danh
                Net.writeLine(o, Protocol.BAI1);
                Net.writeLine(o, session.nickname());

                socket = s;
                out = o;

                SwingUtilities.invokeLater(() -> {
                    if (closing) {
                        return;
                    }
                    connected = true;
                    setStatus("● Đã kết nối máy chủ. Nhập chuỗi và bấm \"Gửi chuỗi\".", Theme.SUCCESS);
                    updateControls();
                });

                String line;
                while ((line = Net.readLine(in)) != null) {
                    String message = line;
                    SwingUtilities.invokeLater(() -> handleServerMessage(message));
                }
                if (!closing) {
                    SwingUtilities.invokeLater(() -> onConnectionLost("Máy chủ đã đóng kết nối."));
                }
            } catch (IOException e) {
                if (!closing) {
                    String message = Net.friendlyError(e);
                    SwingUtilities.invokeLater(() -> onConnectionLost("Lỗi kết nối: " + message));
                }
            }
        }, "bai1-reader");
        readerThread.setDaemon(true);
        readerThread.start();
    }

    // ------------------------------------------------------------ Nhan phan hoi may chu

    private void handleServerMessage(String line) {
        if (line.startsWith(Protocol.PRIVATE + Protocol.SEP)) {
            String reply = line.substring((Protocol.PRIVATE + Protocol.SEP).length());
            String sent = pendingRequest == null ? "" : pendingRequest;
            pendingRequest = null;
            sending = false;

            resultArea.setForeground(Theme.PRIMARY_DARK);
            resultArea.setText(reply);
            resultArea.setCaretPosition(0);
            historyArea.append("Gửi: " + sent + "\n→ " + reply + "\n\n");
            txtInput.setText("");
            setStatus("● Đã nhận thông báo riêng từ máy chủ.", Theme.SUCCESS);
        } else if (line.equals(Protocol.CHANNEL + Protocol.SEP + Protocol.CHANNEL_GRANTED)) {
            channelJoined = true;
            channelPending = false;
            pendingJoin = false;
            updateChannelLabel();
            appendBroadcastSystem("Máy chủ đã duyệt yêu cầu. Bạn đang nghe kênh chung của Bài 1.");
        } else if (line.equals(Protocol.CHANNEL + Protocol.SEP + Protocol.CHANNEL_LEFT)) {
            channelJoined = false;
            channelPending = false;
            pendingJoin = false;
            updateChannelLabel();
            appendBroadcastSystem("Bạn đã rời kênh chung, không còn nhận thông báo chung.");
        } else if (line.startsWith(Protocol.BROADCAST + Protocol.SEP)) {
            // Dang: BROADCAST|biet-danh|noi-dung-gui|ket-qua (moi truong ma hoa Base64)
            String[] parts = line.split("\\|", 4);
            if (parts.length == 4) {
                try {
                    String nick = Net.decodeField(parts[1]);
                    String request = Net.decodeField(parts[2]);
                    String result = Net.decodeField(parts[3]);
                    broadcastArea.append("[Kênh chung] " + nick + ": \"" + request + "\" → \"" + result + "\"\n");
                    broadcastArea.setCaretPosition(broadcastArea.getDocument().getLength());
                } catch (IllegalArgumentException ignored) {
                    // Bo qua goi tin chung khong hop le
                }
            }
        } else if (line.startsWith(Protocol.ERROR + Protocol.SEP)) {
            String error = line.substring((Protocol.ERROR + Protocol.SEP).length());
            sending = false;
            pendingRequest = null;
            setStatus("● Máy chủ báo lỗi: " + error, Theme.ERROR);
        }
        updateControls();
    }

    private void onConnectionLost(String message) {
        connected = false;
        sending = false;
        channelJoined = false;
        channelPending = false;
        pendingJoin = false;
        pendingRequest = null;
        updateControls();
        updateChannelLabel();
        setStatus("● " + message, Theme.ERROR);
        appendBroadcastSystem(message);
    }

    // ------------------------------------------------------------ Hanh dong nguoi dung

    private void send() {
        if (!connected) {
            setStatus("● Chưa kết nối máy chủ.", Theme.ERROR);
            return;
        }
        if (sending) {
            return;
        }
        String text = txtInput.getText();
        if (text.isEmpty()) {
            setStatus("Vui lòng nhập chuỗi cần gửi.", Theme.ERROR);
            txtInput.requestFocusInWindow();
            return;
        }
        OutputStream o = out;
        if (o == null) {
            return;
        }
        try {
            pendingRequest = text;
            sending = true;
            updateControls();
            setStatus("Đang gửi tới máy chủ...", Theme.PRIMARY_DARK);
            Net.writeLine(o, Protocol.SEND + Protocol.SEP + text);
        } catch (IOException e) {
            sending = false;
            pendingRequest = null;
            onConnectionLost("Không gửi được chuỗi: " + Net.friendlyError(e));
        }
    }

    private void joinChannel() {
        if (!connected || channelJoined || channelPending) {
            return;
        }
        OutputStream o = out;
        if (o == null) {
            return;
        }
        try {
            channelPending = true;
            pendingJoin = true;
            updateChannelLabel();
            updateControls();
            Net.writeLine(o, Protocol.JOIN);
        } catch (IOException e) {
            channelPending = false;
            pendingJoin = false;
            onConnectionLost("Không gửi được yêu cầu nghe kênh chung: " + Net.friendlyError(e));
        }
    }

    private void leaveChannel() {
        if (!connected || !channelJoined || channelPending) {
            return;
        }
        OutputStream o = out;
        if (o == null) {
            return;
        }
        try {
            channelPending = true;
            pendingJoin = false;
            updateChannelLabel();
            updateControls();
            Net.writeLine(o, Protocol.LEAVE);
        } catch (IOException e) {
            channelPending = false;
            onConnectionLost("Không gửi được yêu cầu rời kênh chung: " + Net.friendlyError(e));
        }
    }

    // ------------------------------------------------------------ Cap nhat giao dien

    private void updateControls() {
        btnSend.setEnabled(connected && !sending);
        btnJoinChannel.setEnabled(connected && !channelJoined && !channelPending);
        btnLeaveChannel.setEnabled(connected && channelJoined && !channelPending);
    }

    private void updateChannelLabel() {
        if (channelPending) {
            lblChannel.setText(pendingJoin
                    ? "Kênh chung: Đang chờ máy chủ duyệt yêu cầu..."
                    : "Kênh chung: Đang rời kênh chung...");
            lblChannel.setForeground(Theme.WARNING);
        } else if (channelJoined) {
            lblChannel.setText("● Kênh chung: Đã được máy chủ duyệt – bạn sẽ nhận thông báo chung.");
            lblChannel.setForeground(Theme.SUCCESS);
        } else {
            lblChannel.setText("Kênh chung: Chưa tham gia");
            lblChannel.setForeground(Theme.MUTED);
        }
    }

    private void setStatus(String text, Color color) {
        lblStatus.setText(text);
        lblStatus.setForeground(color);
    }

    private void appendBroadcastSystem(String text) {
        broadcastArea.append("[Hệ thống] " + text + "\n");
        broadcastArea.setCaretPosition(broadcastArea.getDocument().getLength());
    }
}
