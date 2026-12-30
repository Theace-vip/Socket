package bt_05.client;

import bt_05.common.Net;
import bt_05.common.Protocol;
import bt_05.common.Session;
import bt_05.server.ServerFrame;
import bt_05.ui.Theme;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.FlowLayout;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;
import java.util.prefs.Preferences;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JTextField;
import javax.swing.SwingWorker;
import javax.swing.border.EmptyBorder;

/**
 * Man hinh ket noi dau tien: nhap IP Tailscale va cong cua may chu,
 * kiem tra ket noi thanh cong roi moi vao menu cac bai.
 */
public class ConnectFrame extends JFrame {

    private static final Preferences PREFS = Preferences.userRoot().node("bt_05_tailscale");

    private final JTextField txtHost = new JTextField();
    private final JTextField txtPort = new JTextField();
    private final JTextField txtNick = new JTextField();
    private final JLabel lblStatus = new JLabel("Chưa kiểm tra kết nối.");
    private final JButton btnTest = Theme.secondaryButton("Kiểm tra kết nối");
    private final JButton btnEnter = Theme.primaryButton("Vào chương trình  →");
    private final JButton btnServer = Theme.secondaryButton("Mở giao diện Máy chủ");

    public ConnectFrame() {
        super("BT_05 – Kết nối Tailscale");
        Theme.initFrame(this, 660, 720);

        Theme.styleField(txtHost);
        Theme.styleField(txtPort);
        Theme.styleField(txtNick);
        txtHost.setText(PREFS.get("host", ""));
        txtPort.setText(PREFS.get("port", String.valueOf(Protocol.DEFAULT_PORT)));
        txtNick.setText(PREFS.get("nick", ""));

        JPanel root = (JPanel) getContentPane();
        root.add(Theme.header("KẾT NỐI MÁY CHỦ – TAILSCALE",
                "Nhập IP Tailscale của máy chủ trước khi vào các bài thực hành"),
                BorderLayout.NORTH);

        JPanel content = new JPanel(new BorderLayout(0, 10));
        content.setOpaque(false);
        content.setBorder(new EmptyBorder(18, 22, 18, 22));

        // --- The nhap thong tin ket noi ---
        Theme.Card formCard = new Theme.Card(new GridBagLayout());
        GridBagConstraints gbc = new GridBagConstraints();
        gbc.gridx = 0;
        gbc.weightx = 1;
        gbc.fill = GridBagConstraints.HORIZONTAL;
        gbc.anchor = GridBagConstraints.WEST;

        gbc.gridy = 0;
        gbc.insets = new Insets(0, 0, 12, 0);
        formCard.add(formRow("IP Tailscale của máy chủ:", txtHost,
                "Ví dụ: 100.101.102.103 (hoặc tên máy trong Tailscale)"), gbc);

        gbc.gridy = 1;
        formCard.add(formRow("Cổng kết nối:", txtPort,
                "Mặc định: " + Protocol.DEFAULT_PORT), gbc);

        gbc.gridy = 2;
        formCard.add(formRow("Biệt danh (dùng cho Bài 3 – Chat):", txtNick,
                "Ví dụ: An, Bình... (để trống sẽ dùng \"Khách\")"), gbc);

        gbc.gridy = 3;
        gbc.insets = new Insets(0, 0, 12, 0);
        lblStatus.setFont(Theme.BOLD);
        lblStatus.setForeground(Theme.MUTED);
        formCard.add(lblStatus, gbc);

        gbc.gridy = 4;
        gbc.insets = new Insets(0, 0, 0, 0);
        JPanel buttonRow = new JPanel(new FlowLayout(FlowLayout.LEFT, 10, 0));
        buttonRow.setOpaque(false);
        buttonRow.add(btnTest);
        buttonRow.add(btnEnter);
        formCard.add(buttonRow, gbc);

        // --- The danh cho may chu ---
        Theme.Card serverCard = new Theme.Card(new BorderLayout(0, 8));
        JPanel serverText = new JPanel();
        serverText.setLayout(new BoxLayout(serverText, BoxLayout.Y_AXIS));
        serverText.setOpaque(false);
        serverText.add(Theme.subtitleLabel("Bạn là máy chủ?"));
        serverText.add(Box.createVerticalStrut(6));
        serverText.add(Theme.textBlock(
                "Mở giao diện máy chủ và bấm \"Bắt đầu máy chủ\". Sau đó các máy khác nhập IP Tailscale của máy này để kết nối.",
                Theme.BASE, Theme.MUTED, 2));
        serverCard.add(serverText, BorderLayout.CENTER);
        JPanel serverButtonRow = new JPanel(new FlowLayout(FlowLayout.LEFT, 0, 0));
        serverButtonRow.setOpaque(false);
        serverButtonRow.add(btnServer);
        serverCard.add(serverButtonRow, BorderLayout.SOUTH);

        JPanel cards = new JPanel();
        cards.setLayout(new BoxLayout(cards, BoxLayout.Y_AXIS));
        cards.setOpaque(false);
        cards.add(formCard);
        cards.add(Box.createVerticalStrut(12));
        cards.add(serverCard);

        JPanel noteRow = new JPanel(new FlowLayout(FlowLayout.LEFT, 0, 0));
        noteRow.setOpaque(false);
        noteRow.add(Theme.mutedLabel(
                "Lưu ý: Các máy cần cài Tailscale và cùng mạng. IP Tailscale thường có dạng 100.x.x.x."));

        content.add(cards, BorderLayout.CENTER);
        content.add(noteRow, BorderLayout.SOUTH);
        root.add(content, BorderLayout.CENTER);

        btnTest.addActionListener(e -> runCheck(false));
        btnEnter.addActionListener(e -> runCheck(true));
        getRootPane().setDefaultButton(btnEnter);
        btnServer.addActionListener(e -> {
            ServerFrame serverFrame = new ServerFrame();
            serverFrame.setLocationRelativeTo(this);
            serverFrame.setVisible(true);
        });
    }

    private JPanel formRow(String labelText, JTextField field, String hint) {
        JPanel row = new JPanel();
        row.setLayout(new BoxLayout(row, BoxLayout.Y_AXIS));
        row.setOpaque(false);

        JLabel label = new JLabel(labelText);
        label.setFont(Theme.BOLD);
        label.setForeground(Theme.TEXT);
        label.setAlignmentX(Component.LEFT_ALIGNMENT);

        field.setAlignmentX(Component.LEFT_ALIGNMENT);
        field.setMaximumSize(new java.awt.Dimension(Integer.MAX_VALUE, field.getPreferredSize().height));

        JLabel hintLabel = Theme.mutedLabel(hint);
        hintLabel.setAlignmentX(Component.LEFT_ALIGNMENT);

        row.add(label);
        row.add(Box.createVerticalStrut(5));
        row.add(field);
        row.add(Box.createVerticalStrut(4));
        row.add(hintLabel);
        return row;
    }

    private void runCheck(boolean enterAfter) {
        String host = txtHost.getText().trim();
        int port = parsePort();
        if (host.isEmpty()) {
            setStatus("Vui lòng nhập IP Tailscale của máy chủ.", Theme.ERROR);
            txtHost.requestFocusInWindow();
            return;
        }
        if (port < 0) {
            setStatus("Cổng phải là số từ 1 đến 65535.", Theme.ERROR);
            txtPort.requestFocusInWindow();
            return;
        }

        btnTest.setEnabled(false);
        btnEnter.setEnabled(false);
        btnServer.setEnabled(false);
        setStatus("Đang kiểm tra kết nối tới " + host + ":" + port + "...", Theme.PRIMARY_DARK);

        SwingWorker<String, Void> worker = new SwingWorker<>() {
            @Override
            protected String doInBackground() {
                return Net.testConnection(host, port, 4000);
            }

            @Override
            protected void done() {
                btnTest.setEnabled(true);
                btnEnter.setEnabled(true);
                btnServer.setEnabled(true);

                String error;
                try {
                    error = get();
                } catch (Exception ex) {
                    error = Net.friendlyError(ex);
                }

                if (error == null) {
                    setStatus("● Kết nối thành công! Máy chủ " + host + ":" + port + " đã sẵn sàng.",
                            Theme.SUCCESS);
                    if (enterAfter) {
                        String nick = txtNick.getText().trim();
                        if (nick.isEmpty()) {
                            nick = "Khách";
                        }
                        try {
                            PREFS.put("host", host);
                            PREFS.put("port", String.valueOf(port));
                            PREFS.put("nick", nick);
                        } catch (Exception ignored) {
                        }
                        Session session = new Session(host, port, nick);
                        dispose();
                        new MainFrame(session).setVisible(true);
                    }
                } else {
                    setStatus("● Kết nối thất bại: " + error, Theme.ERROR);
                }
            }
        };
        worker.execute();
    }

    private int parsePort() {
        try {
            int port = Integer.parseInt(txtPort.getText().trim());
            if (port >= 1 && port <= 65535) {
                return port;
            }
        } catch (NumberFormatException ignored) {
        }
        return -1;
    }

    private void setStatus(String text, Color color) {
        lblStatus.setText(text);
        lblStatus.setForeground(color);
    }
}
