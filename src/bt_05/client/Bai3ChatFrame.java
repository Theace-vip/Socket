package bt_05.client;

import bt_05.common.Net;
import bt_05.common.Protocol;
import bt_05.common.Session;
import bt_05.ui.Theme;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.FlowLayout;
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
import javax.swing.JTextArea;
import javax.swing.JTextField;
import javax.swing.SwingUtilities;
import javax.swing.border.EmptyBorder;

/**
 * Bai 3: Client chat qua may chu trung gian.
 *
 * Client KHONG ket noi truc tiep voi client kia. Moi tin nhan deu gui len may chu.
 * Client phai bam "Gui yeu cau chat"; may chu ghep cap 2 client dang cho va tra quyen
 * (GRANTED) ve cho ca hai. Khi chua co quyen, nut Gui bi khoa va may chu cung tu choi.
 */
public class Bai3ChatFrame extends JFrame {

    private final Session session;
    private final JButton btnRequest = Theme.primaryButton("Gửi yêu cầu chat");
    private final JButton btnLeave = Theme.secondaryButton("Rời phòng");
    private final JButton btnSend = Theme.primaryButton("Gửi");
    private final JTextField txtMessage = new JTextField();
    private final JTextArea chatArea = new JTextArea();
    private final JLabel lblStatus = new JLabel("Đang kết nối máy chủ chat...");

    private volatile Socket socket;
    private volatile OutputStream out;
    private volatile boolean closing = false;

    // Cac trang thai quyen chat (chi cap nhat tren luong giao dien)
    private boolean connected = false;
    private boolean granted = false;
    private boolean waiting = false;
    private boolean requesting = false;

    public Bai3ChatFrame(Session session) {
        super("Bài 3 – Chat có cấp quyền");
        this.session = session;
        Theme.initFrame(this, 840, 700);
        buildUI();
        updateControls();
        connectAsync();
    }

    private void buildUI() {
        JPanel root = (JPanel) getContentPane();
        root.add(Theme.header("BÀI 3 – CHAT GIỮA HAI MÁY",
                "Máy chủ: " + session.host() + ":" + session.port()
                + "  •  Biệt danh: " + session.nickname()),
                BorderLayout.NORTH);

        JPanel content = new JPanel(new BorderLayout(0, 12));
        content.setOpaque(false);
        content.setBorder(new EmptyBorder(16, 20, 14, 20));

        // --- Dieu khien quyen chat ---
        Theme.Card controlCard = new Theme.Card();
        controlCard.setLayout(new BoxLayout(controlCard, BoxLayout.Y_AXIS));

        lblStatus.setFont(Theme.BOLD);
        lblStatus.setForeground(Theme.PRIMARY_DARK);
        lblStatus.setAlignmentX(Component.LEFT_ALIGNMENT);

        JPanel actionRow = new JPanel(new FlowLayout(FlowLayout.LEFT, 10, 0));
        actionRow.setOpaque(false);
        actionRow.setAlignmentX(Component.LEFT_ALIGNMENT);
        actionRow.add(btnRequest);
        actionRow.add(btnLeave);

        JLabel hint = Theme.mutedLabel(
                "Hai client không kết nối trực tiếp với nhau. Tin nhắn chỉ được máy chủ chuyển tiếp sau khi máy chủ cấp quyền.");
        hint.setAlignmentX(Component.LEFT_ALIGNMENT);

        controlCard.add(lblStatus);
        controlCard.add(Box.createVerticalStrut(10));
        controlCard.add(actionRow);
        controlCard.add(Box.createVerticalStrut(8));
        controlCard.add(hint);

        // --- Khung chat ---
        Theme.Card chatCard = new Theme.Card(new BorderLayout(0, 6));
        chatCard.add(Theme.subtitleLabel("Cuộc trò chuyện"), BorderLayout.NORTH);
        Theme.styleArea(chatArea, Theme.BASE.deriveFont(14f), Theme.TEXT);
        chatCard.add(Theme.scroll(chatArea), BorderLayout.CENTER);

        // --- Nhap tin nhan ---
        Theme.Card inputCard = new Theme.Card(new BorderLayout(10, 0));
        Theme.styleField(txtMessage);
        inputCard.add(txtMessage, BorderLayout.CENTER);
        inputCard.add(btnSend, BorderLayout.EAST);

        content.add(controlCard, BorderLayout.NORTH);
        content.add(chatCard, BorderLayout.CENTER);
        content.add(inputCard, BorderLayout.SOUTH);
        root.add(content, BorderLayout.CENTER);

        btnRequest.addActionListener(e -> requestChat());
        btnLeave.addActionListener(e -> leaveChat());
        btnSend.addActionListener(e -> sendMessage());
        txtMessage.addActionListener(e -> sendMessage());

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
    }

    // ------------------------------------------------------------ Ket noi

    private void connectAsync() {
        appendSystem("Đang kết nối tới máy chủ " + session.host() + ":" + session.port() + "...");

        Thread readerThread = new Thread(() -> {
            try {
                Socket s = Net.connect(session.host(), session.port(), 5000);
                if (closing) {
                    s.close();
                    return;
                }
                InputStream in = s.getInputStream();
                OutputStream o = s.getOutputStream();

                // Gui lenh Bai 3 va biet danh
                Net.writeLine(o, Protocol.BAI3);
                Net.writeLine(o, session.nickname());

                socket = s;
                out = o;

                SwingUtilities.invokeLater(() -> {
                    if (closing) {
                        return;
                    }
                    connected = true;
                    setStatus("Đã vào phòng chờ. Bấm \"Gửi yêu cầu chat\" để xin máy chủ cấp quyền.",
                            Theme.PRIMARY_DARK);
                    appendSystem("Đã kết nối với biệt danh \"" + session.nickname()
                            + "\". Bạn chưa được cấp quyền chat.");
                    updateControls();
                });

                readLoop(in);
            } catch (IOException e) {
                if (!closing) {
                    String message = Net.friendlyError(e);
                    SwingUtilities.invokeLater(() -> {
                        connected = false;
                        granted = false;
                        waiting = false;
                        requesting = false;
                        updateControls();
                        setStatus("● Lỗi kết nối: " + message, Theme.ERROR);
                        appendSystem("Không kết nối được tới máy chủ chat: " + message);
                    });
                }
            }
        }, "chat-reader");
        readerThread.setDaemon(true);
        readerThread.start();
    }

    private void readLoop(InputStream in) throws IOException {
        String line;
        while ((line = Net.readLine(in)) != null) {
            String message = line;
            SwingUtilities.invokeLater(() -> handleServerMessage(message));
        }
        if (!closing) {
            SwingUtilities.invokeLater(() -> onConnectionLost("Máy chủ đã đóng kết nối."));
        }
    }

    // ------------------------------------------------------------ Xu ly lenh tu may chu

    private void handleServerMessage(String line) {
        if (line.equals(Protocol.WAITING)) {
            waiting = true;
            granted = false;
            requesting = false;
            setStatus("Đang chờ client khác... Máy chủ sẽ cấp quyền khi có đủ 2 client gửi yêu cầu.",
                    Theme.WARNING);
            appendSystem("Máy chủ đã nhận yêu cầu. Đang chờ một client khác gửi yêu cầu...");
        } else if (line.startsWith(Protocol.GRANTED + Protocol.SEP)) {
            String partner = line.substring((Protocol.GRANTED + Protocol.SEP).length());
            waiting = false;
            requesting = false;
            granted = true;
            setStatus("● Máy chủ đã cấp quyền chat. Đối tác của bạn: " + partner, Theme.SUCCESS);
            appendSystem("Máy chủ đã cấp quyền chat. Đối tác của bạn: " + partner);
            txtMessage.requestFocusInWindow();
        } else if (line.startsWith(Protocol.MSG + Protocol.SEP)) {
            String[] parts = line.split("\\|", 3);
            if (parts.length == 3) {
                appendChat(parts[1] + ": " + parts[2]);
            }
        } else if (line.startsWith(Protocol.PARTNER_LEFT + Protocol.SEP)) {
            String partner = line.substring((Protocol.PARTNER_LEFT + Protocol.SEP).length());
            granted = false;
            waiting = false;
            requesting = false;
            setStatus("Đối tác \"" + partner + "\" đã rời phòng. Bấm \"Gửi yêu cầu chat\" để chat tiếp.",
                    Theme.WARNING);
            appendSystem("Đối tác \"" + partner + "\" đã rời phòng. Quyền chat của bạn đã kết thúc.");
        } else if (line.startsWith(Protocol.DENIED + Protocol.SEP)) {
            String reason = line.substring((Protocol.DENIED + Protocol.SEP).length());
            setStatus("● Máy chủ từ chối: " + reason, Theme.ERROR);
            appendSystem("Máy chủ từ chối tin nhắn: " + reason);
        } else if (line.startsWith(Protocol.INFO + Protocol.SEP)) {
            String info = line.substring((Protocol.INFO + Protocol.SEP).length());
            appendSystem(info);
            if (info.contains("Đã hủy yêu cầu")) {
                waiting = false;
                requesting = false;
                granted = false;
                setStatus("Đã hủy yêu cầu chat.", Theme.PRIMARY_DARK);
            } else if (info.contains("rời phòng chat")) {
                waiting = false;
                requesting = false;
                granted = false;
                setStatus("Bạn đã rời phòng chat. Bấm \"Gửi yêu cầu chat\" để chat tiếp.", Theme.PRIMARY_DARK);
            } else if (info.contains("chưa ở trong phòng")) {
                setStatus("Bạn chưa ở trong phòng chat.", Theme.PRIMARY_DARK);
            } else if (info.contains("đã được máy chủ cấp quyền")) {
                setStatus(info, Theme.SUCCESS);
            } else {
                setStatus(info, Theme.PRIMARY_DARK);
            }
        } else if (line.startsWith(Protocol.ERROR + Protocol.SEP)) {
            String error = line.substring((Protocol.ERROR + Protocol.SEP).length());
            appendSystem("Lỗi từ máy chủ: " + error);
        }
        updateControls();
    }

    private void onConnectionLost(String message) {
        connected = false;
        granted = false;
        waiting = false;
        requesting = false;
        updateControls();
        setStatus("● " + message, Theme.ERROR);
        appendSystem(message + " Hãy đóng và mở lại Bài 3 để kết nối lại.");
    }

    // ------------------------------------------------------------ Hanh dong nguoi dung

    private void requestChat() {
        if (!connected || granted || waiting || requesting) {
            return;
        }
        OutputStream o = out;
        if (o == null) {
            return;
        }
        try {
            Net.writeLine(o, Protocol.REQUEST);
            requesting = true;
            setStatus("Đang gửi yêu cầu chat tới máy chủ...", Theme.PRIMARY_DARK);
            updateControls();
        } catch (IOException e) {
            onConnectionLost("Không gửi được yêu cầu: " + Net.friendlyError(e));
        }
    }

    private void leaveChat() {
        if (!connected || (!granted && !waiting)) {
            return;
        }
        OutputStream o = out;
        try {
            if (o != null) {
                Net.writeLine(o, Protocol.LEAVE);
            }
        } catch (IOException e) {
            onConnectionLost("Không gửi được yêu cầu rời phòng: " + Net.friendlyError(e));
            return;
        }
        granted = false;
        waiting = false;
        requesting = false;
        setStatus("Đang rời phòng chat...", Theme.PRIMARY_DARK);
        updateControls();
    }

    private void sendMessage() {
        if (!granted) {
            setStatus("Bạn chưa được máy chủ cấp quyền chat.", Theme.ERROR);
            return;
        }
        String text = txtMessage.getText().trim();
        if (text.isEmpty()) {
            return;
        }
        OutputStream o = out;
        if (o == null) {
            return;
        }
        try {
            // Tin nhan luon gui len may chu; may chu moi chuyen tiep cho doi tac
            Net.writeLine(o, Protocol.MSG + Protocol.SEP + text);
        } catch (IOException e) {
            onConnectionLost("Không gửi được tin nhắn: " + Net.friendlyError(e));
            return;
        }
        appendChat("Bạn (" + session.nickname() + "): " + text);
        txtMessage.setText("");
        txtMessage.requestFocusInWindow();
    }

    private void updateControls() {
        boolean canRequest = connected && !granted && !waiting && !requesting;
        btnRequest.setEnabled(canRequest);
        if (waiting) {
            btnRequest.setText("Đang chờ client khác...");
        } else if (requesting) {
            btnRequest.setText("Đang gửi yêu cầu...");
        } else {
            btnRequest.setText("Gửi yêu cầu chat");
        }

        btnLeave.setEnabled(connected && (granted || waiting));

        boolean canSend = connected && granted;
        btnSend.setEnabled(canSend);
        txtMessage.setEnabled(canSend);
    }

    private void setStatus(String text, Color color) {
        lblStatus.setText(text);
        lblStatus.setForeground(color);
    }

    private void appendSystem(String text) {
        chatArea.append("[Hệ thống] " + text + "\n");
        scrollToBottom();
    }

    private void appendChat(String text) {
        chatArea.append(text + "\n\n");
        scrollToBottom();
    }

    private void scrollToBottom() {
        chatArea.setCaretPosition(chatArea.getDocument().getLength());
    }
}
