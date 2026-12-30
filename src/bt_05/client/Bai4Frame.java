package bt_05.client;

import bt_05.common.Net;
import bt_05.common.Session;
import bt_05.ui.Theme;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.io.IOException;
import java.net.InetAddress;
import java.net.InetSocketAddress;
import java.net.Socket;
import java.net.UnknownHostException;
import java.util.List;
import javax.swing.JButton;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTextArea;
import javax.swing.JTextField;
import javax.swing.SwingUtilities;
import javax.swing.SwingWorker;
import javax.swing.border.EmptyBorder;

/**
 * Bai 4: Hien thi thong tin socket tai may cuc bo va thong tin socket ket noi
 * toi may khac tren cong 80 (mac dinh la may chu da ket noi qua Tailscale).
 */
public class Bai4Frame extends JFrame {

    private final Session session;
    private final JTextField txtHost = new JTextField(16);
    private final JTextField txtPort = new JTextField("80", 5);
    private final JButton btnRead = Theme.primaryButton("Đọc thông tin Socket");
    private final JTextArea localArea = new JTextArea(5, 20);
    private final JTextArea socketArea = new JTextArea(9, 20);
    private final JLabel lblStatus = new JLabel("Sẵn sàng.");

    public Bai4Frame(Session session) {
        super("Bài 4 – Thông tin Socket");
        this.session = session;
        Theme.initFrame(this, 860, 720);

        Theme.styleField(txtHost);
        Theme.styleField(txtPort);
        Theme.styleArea(localArea, Theme.MONO, Theme.TEXT);
        Theme.styleArea(socketArea, Theme.MONO, Theme.TEXT);
        txtHost.setText(session.host());
        txtPort.setText("80");
        socketArea.setText("Chưa có thông tin. Đang chuẩn bị kết nối...");

        JPanel root = (JPanel) getContentPane();
        root.add(Theme.header("BÀI 4 – THÔNG TIN SOCKET",
                "Socket tại máy cục bộ và socket kết nối tới máy khác trên cổng 80  •  Máy chủ đã kết nối: "
                + session.host() + ":" + session.port()),
                BorderLayout.NORTH);

        JPanel content = new JPanel(new BorderLayout(0, 12));
        content.setOpaque(false);
        content.setBorder(new EmptyBorder(16, 20, 14, 20));

        // --- Chon may dich ---
        Theme.Card targetCard = new Theme.Card(new BorderLayout(0, 8));
        JPanel row = new JPanel(new FlowLayout(FlowLayout.LEFT, 10, 0));
        row.setOpaque(false);
        JLabel lblHost = new JLabel("Máy đích:");
        lblHost.setFont(Theme.BOLD);
        lblHost.setForeground(Theme.TEXT);
        JLabel lblPort = new JLabel("Cổng:");
        lblPort.setFont(Theme.BOLD);
        lblPort.setForeground(Theme.TEXT);
        row.add(lblHost);
        row.add(txtHost);
        row.add(lblPort);
        row.add(txtPort);
        row.add(btnRead);
        targetCard.add(row, BorderLayout.NORTH);
        targetCard.add(Theme.textBlock(
                "Mặc định kết nối tới máy chủ đã kết nối ở cổng 80. Có thể đổi sang tên miền khác, ví dụ google.com.",
                Theme.SMALL, Theme.MUTED, 2), BorderLayout.CENTER);

        // --- Thong tin may cuc bo ---
        Theme.Card localCard = new Theme.Card(new BorderLayout(0, 6));
        localCard.add(Theme.subtitleLabel("Thông tin máy cục bộ"), BorderLayout.NORTH);
        JScrollPane localScroll = Theme.scroll(localArea);
        localScroll.setPreferredSize(new Dimension(100, 125));
        localCard.add(localScroll, BorderLayout.CENTER);

        // --- Thong tin socket ket noi ---
        Theme.Card socketCard = new Theme.Card(new BorderLayout(0, 6));
        socketCard.add(Theme.subtitleLabel("Thông tin Socket kết nối"), BorderLayout.NORTH);
        socketCard.add(Theme.scroll(socketArea), BorderLayout.CENTER);

        JPanel center = new JPanel(new BorderLayout(0, 12));
        center.setOpaque(false);
        center.add(localCard, BorderLayout.NORTH);
        center.add(socketCard, BorderLayout.CENTER);

        lblStatus.setFont(Theme.BOLD);
        lblStatus.setForeground(Theme.MUTED);

        content.add(targetCard, BorderLayout.NORTH);
        content.add(center, BorderLayout.CENTER);
        content.add(lblStatus, BorderLayout.SOUTH);
        root.add(content, BorderLayout.CENTER);

        localArea.setText(buildLocalInfo());

        btnRead.addActionListener(e -> readSocketInfo());
        txtHost.addActionListener(e -> readSocketInfo());
        txtPort.addActionListener(e -> readSocketInfo());

        // Tu dong doc thong tin socket mot lan khi mo bai
        SwingUtilities.invokeLater(this::readSocketInfo);
    }

    private String buildLocalInfo() {
        StringBuilder sb = new StringBuilder();
        try {
            InetAddress local = InetAddress.getLocalHost();
            sb.append("Tên máy (hostname) : ").append(local.getHostName()).append('\n');
            sb.append("Địa chỉ IP cục bộ : ").append(local.getHostAddress()).append('\n');
        } catch (UnknownHostException e) {
            sb.append("Không đọc được thông tin máy cục bộ: ").append(e.getMessage()).append('\n');
        }
        List<String> ips = Net.localIPv4Addresses();
        sb.append("Các IPv4 đang bật : ").append(ips.isEmpty() ? "không có" : String.join(", ", ips)).append('\n');
        sb.append("Địa chỉ loopback  : ").append(InetAddress.getLoopbackAddress().getHostAddress());
        return sb.toString();
    }

    private void readSocketInfo() {
        String host = txtHost.getText().trim();
        int port;
        try {
            port = Integer.parseInt(txtPort.getText().trim());
            if (port < 1 || port > 65535) {
                throw new NumberFormatException();
            }
        } catch (NumberFormatException e) {
            setStatus("● Cổng phải là số từ 1 đến 65535.", Theme.ERROR);
            return;
        }
        if (host.isEmpty()) {
            setStatus("● Vui lòng nhập tên máy hoặc địa chỉ IP cần kết nối.", Theme.ERROR);
            return;
        }

        btnRead.setEnabled(false);
        setStatus("Đang đọc thông tin socket tới " + host + ":" + port + "...", Theme.PRIMARY_DARK);

        SwingWorker<String, Void> worker = new SwingWorker<>() {
            @Override
            protected String doInBackground() {
                try (Socket socket = new Socket()) {
                    socket.connect(new InetSocketAddress(host, port), 5000);

                    StringBuilder sb = new StringBuilder();
                    sb.append("── Socket cục bộ (đầu cuối trên máy này) ──\n");
                    sb.append("  Địa chỉ      : ").append(socket.getLocalAddress().getHostAddress()).append('\n');
                    sb.append("  Tên máy      : ").append(socket.getLocalAddress().getHostName()).append('\n');
                    sb.append("  Cổng cục bộ  : ").append(socket.getLocalPort()).append("\n\n");

                    sb.append("── Socket máy kết nối (").append(host).append(':').append(port).append(") ──\n");
                    sb.append("  Tên miền/máy : ").append(socket.getInetAddress().getHostName()).append('\n');
                    sb.append("  Địa chỉ IP   : ").append(socket.getInetAddress().getHostAddress()).append('\n');
                    sb.append("  Cổng         : ").append(socket.getPort()).append('\n');
                    sb.append("  Trạng thái   : Đã kết nối");
                    return sb.toString();
                } catch (IOException e) {
                    return "ERROR:" + Net.friendlyError(e);
                }
            }

            @Override
            protected void done() {
                btnRead.setEnabled(true);
                try {
                    String result = get();
                    if (result.startsWith("ERROR:")) {
                        socketArea.setForeground(Theme.ERROR);
                        socketArea.setText("Không kết nối được tới " + host + ":" + port
                                + "\nChi tiết: " + result.substring("ERROR:".length()));
                        socketArea.setCaretPosition(0);
                        setStatus("● Không lấy được thông tin socket.", Theme.ERROR);
                    } else {
                        socketArea.setForeground(Theme.TEXT);
                        socketArea.setText(result);
                        socketArea.setCaretPosition(0);
                        setStatus("● Đã đọc thông tin socket thành công.", Theme.SUCCESS);
                    }
                } catch (Exception ex) {
                    Throwable cause = ex.getCause() != null ? ex.getCause() : ex;
                    socketArea.setForeground(Theme.ERROR);
                    socketArea.setText("Lỗi: " + Net.friendlyError(cause));
                    socketArea.setCaretPosition(0);
                    setStatus("● Lỗi khi đọc thông tin socket.", Theme.ERROR);
                }
            }
        };
        worker.execute();
    }

    private void setStatus(String text, Color color) {
        lblStatus.setText(text);
        lblStatus.setForeground(color);
    }
}
