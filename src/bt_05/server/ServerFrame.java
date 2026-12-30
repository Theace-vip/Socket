package bt_05.server;

import bt_05.common.Net;
import bt_05.common.Protocol;
import bt_05.ui.Theme;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.FlowLayout;
import java.awt.event.WindowAdapter;
import java.awt.event.WindowEvent;
import java.io.IOException;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.List;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JTextArea;
import javax.swing.JTextField;
import javax.swing.SwingUtilities;
import javax.swing.border.EmptyBorder;

/**
 * Giao dien dieu khien may chu: bat/dung may chu, xem IP, xem nhat ky hoat dong.
 */
public class ServerFrame extends JFrame implements ServerApp.Listener {

    private final JTextField txtPort = new JTextField(String.valueOf(Protocol.DEFAULT_PORT), 6);
    private final JButton btnToggle = Theme.primaryButton("Bắt đầu máy chủ");
    private final JLabel lblStatus = new JLabel("● Chưa chạy");
    private final JLabel lblOnline = new JLabel("Client đang kết nối: 0");
    private final JTextArea logArea = new JTextArea();
    private final ServerApp server = new ServerApp(this);
    private final SimpleDateFormat timeFormat = new SimpleDateFormat("HH:mm:ss");

    public ServerFrame() {
        super("Máy chủ – BT_05");
        Theme.initFrame(this, 920, 680);
        Theme.styleField(txtPort);

        JPanel root = (JPanel) getContentPane();
        root.add(Theme.header("MÁY CHỦ – BT_05",
                "Máy chủ TCP dùng chung cho Bài 1, 2, 3 và 5  •  Xử lý nhiều client bằng multithread"),
                BorderLayout.NORTH);

        JPanel content = new JPanel(new BorderLayout(0, 12));
        content.setOpaque(false);
        content.setBorder(new EmptyBorder(16, 20, 16, 20));

        // --- The cau hinh ---
        Theme.Card configCard = new Theme.Card();
        configCard.setLayout(new BoxLayout(configCard, BoxLayout.Y_AXIS));

        JPanel row1 = new JPanel(new FlowLayout(FlowLayout.LEFT, 10, 0));
        row1.setOpaque(false);
        row1.add(Theme.label("Cổng:"));
        row1.add(txtPort);
        row1.add(btnToggle);
        row1.add(Box.createHorizontalStrut(6));
        lblStatus.setFont(Theme.BOLD);
        lblStatus.setForeground(Theme.MUTED);
        row1.add(lblStatus);
        row1.setAlignmentX(Component.LEFT_ALIGNMENT);

        List<String> ips = Net.localIPv4Addresses();
        String ipText = ips.isEmpty() ? "127.0.0.1" : String.join(", ", ips);
        JLabel lblIp = new JLabel("<html><b>IP máy này:</b> " + ipText
                + " &nbsp;–&nbsp; máy khác nhập IP Tailscale (dạng 100.x.x.x) của máy này để kết nối.</html>");
        lblIp.setFont(Theme.BASE);
        lblIp.setForeground(Theme.TEXT);
        lblIp.setAlignmentX(Component.LEFT_ALIGNMENT);

        lblOnline.setFont(Theme.BOLD);
        lblOnline.setForeground(Theme.PRIMARY_DARK);
        lblOnline.setAlignmentX(Component.LEFT_ALIGNMENT);

        JLabel lblRule = new JLabel("<html>Bài 1, 2: máy chủ duyệt yêu cầu nghe kênh chung; chỉ client được duyệt mới nhận thông báo chung.<br>"
                + "Bài 3: máy chủ chỉ cấp quyền chat khi có đủ 2 client gửi yêu cầu. Client chưa được cấp quyền sẽ bị từ chối gửi tin nhắn.</html>");
        lblRule.setFont(Theme.SMALL);
        lblRule.setForeground(Theme.MUTED);
        lblRule.setAlignmentX(Component.LEFT_ALIGNMENT);

        configCard.add(row1);
        configCard.add(Box.createVerticalStrut(10));
        configCard.add(lblIp);
        configCard.add(Box.createVerticalStrut(6));
        configCard.add(lblOnline);
        configCard.add(Box.createVerticalStrut(6));
        configCard.add(lblRule);

        // --- The nhat ky ---
        Theme.Card logCard = new Theme.Card(new BorderLayout(0, 8));
        JPanel logTop = new JPanel(new BorderLayout());
        logTop.setOpaque(false);
        logTop.add(Theme.subtitleLabel("Nhật ký hoạt động"), BorderLayout.WEST);
        JButton btnClear = Theme.secondaryButton("Xóa nhật ký");
        btnClear.addActionListener(e -> logArea.setText(""));
        logTop.add(btnClear, BorderLayout.EAST);
        logCard.add(logTop, BorderLayout.NORTH);

        logArea.setFont(Theme.MONO);
        logArea.setForeground(Theme.TEXT);
        logArea.setEditable(false);
        logArea.setLineWrap(true);
        logArea.setWrapStyleWord(true);
        logArea.setBorder(new EmptyBorder(10, 12, 10, 12));
        logCard.add(Theme.scroll(logArea), BorderLayout.CENTER);

        content.add(configCard, BorderLayout.NORTH);
        content.add(logCard, BorderLayout.CENTER);
        root.add(content, BorderLayout.CENTER);

        btnToggle.addActionListener(e -> toggleServer());
        addWindowListener(new WindowAdapter() {
            @Override
            public void windowClosing(WindowEvent e) {
                if (server.isRunning()) {
                    server.stop();
                }
            }
        });

        log("Sẵn sàng. Bấm \"Bắt đầu máy chủ\" để mở cổng " + Protocol.DEFAULT_PORT + ".");
    }

    private void toggleServer() {
        if (!server.isRunning()) {
            int port;
            try {
                port = Integer.parseInt(txtPort.getText().trim());
                if (port < 1 || port > 65535) {
                    throw new NumberFormatException();
                }
            } catch (NumberFormatException e) {
                lblStatus.setForeground(Theme.ERROR);
                lblStatus.setText("● Cổng không hợp lệ");
                return;
            }

            try {
                server.start(port);
                txtPort.setEnabled(false);
                btnToggle.setText("Dừng máy chủ");
                if (btnToggle instanceof Theme.FlatButton flat) {
                    flat.setColors(Theme.DANGER, Color.WHITE);
                }
                lblStatus.setForeground(Theme.SUCCESS);
                lblStatus.setText("● Đang chạy ở cổng " + port);
            } catch (IOException e) {
                lblStatus.setForeground(Theme.ERROR);
                lblStatus.setText("● Không mở được cổng " + port);
                log("LỖI: Không mở được cổng " + port + ": " + e.getMessage());
                JOptionPane.showMessageDialog(this,
                        "Không mở được cổng " + port + ".\n" + e.getMessage()
                        + "\n\nHãy thử cổng khác hoặc kiểm tra chương trình đang dùng cổng này.",
                        "Lỗi máy chủ", JOptionPane.ERROR_MESSAGE);
            }
        } else {
            server.stop();
            txtPort.setEnabled(true);
            btnToggle.setText("Bắt đầu máy chủ");
            if (btnToggle instanceof Theme.FlatButton flat) {
                flat.setColors(Theme.PRIMARY, Color.WHITE);
            }
            lblStatus.setForeground(Theme.MUTED);
            lblStatus.setText("● Đã dừng");
        }
    }

    @Override
    public void log(String message) {
        Runnable task = () -> {
            logArea.append("[" + timeFormat.format(new Date()) + "] " + message + "\n");
            logArea.setCaretPosition(logArea.getDocument().getLength());
        };
        if (SwingUtilities.isEventDispatchThread()) {
            task.run();
        } else {
            SwingUtilities.invokeLater(task);
        }
    }

    @Override
    public void onlineCountChanged(int count) {
        Runnable task = () -> lblOnline.setText("Client đang kết nối: " + count);
        if (SwingUtilities.isEventDispatchThread()) {
            task.run();
        } else {
            SwingUtilities.invokeLater(task);
        }
    }
}
