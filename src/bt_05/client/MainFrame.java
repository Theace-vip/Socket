package bt_05.client;

import bt_05.common.Session;
import bt_05.ui.Theme;
import java.awt.BorderLayout;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.GridLayout;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JTextArea;
import javax.swing.border.EmptyBorder;

/**
 * Menu chinh sau khi ket noi Tailscale thanh cong: chon mot trong 5 bai.
 */
public class MainFrame extends JFrame {

    private final Session session;

    public MainFrame(Session session) {
        super("BT_05 – Thực hành lập trình mạng");
        this.session = session;
        Theme.initFrame(this, 960, 790);
        setMinimumSize(new Dimension(880, 720));

        JPanel root = (JPanel) getContentPane();
        root.add(Theme.header("BT_05 – THỰC HÀNH LẬP TRÌNH MẠNG",
                "Máy chủ: " + session.host() + ":" + session.port() + "  •  Chọn một bài để bắt đầu"),
                BorderLayout.NORTH);

        // Thanh thong tin ket noi
        JPanel infoBar = new JPanel(new BorderLayout());
        infoBar.setOpaque(false);
        infoBar.setBorder(new EmptyBorder(14, 22, 2, 22));

        JLabel lblConn = new JLabel("● Đã kết nối máy chủ " + session.host() + ":" + session.port()
                + "   •   Biệt danh: " + session.nickname());
        lblConn.setFont(Theme.BOLD);
        lblConn.setForeground(Theme.SUCCESS);

        JButton btnChange = Theme.secondaryButton("Đổi kết nối");
        btnChange.addActionListener(e -> {
            dispose();
            new ConnectFrame().setVisible(true);
        });

        infoBar.add(lblConn, BorderLayout.WEST);
        infoBar.add(btnChange, BorderLayout.EAST);

        // Luoi 5 bai + 1 the ghi chu
        JPanel grid = new JPanel(new GridLayout(3, 2, 14, 14));
        grid.setOpaque(false);
        grid.setBorder(new EmptyBorder(10, 22, 6, 22));

        grid.add(buildCard("BÀI 1", "Chuyển chuỗi thành chữ in hoa",
                "Gửi chuỗi, nhận kết quả in hoa riêng. Có thể xin nghe kênh chung để nhận thông báo chung sau khi máy chủ duyệt.",
                "Mở Bài 1  →", () -> open(new Bai1Frame(session)), 4));

        grid.add(buildCard("BÀI 2", "Tính toán hai số nguyên",
                "Gửi hai số nguyên và phép toán, nhận kết quả riêng. Có thể xin nghe kênh chung để nhận thông báo chung sau khi máy chủ duyệt.",
                "Mở Bài 2  →", () -> open(new Bai2Frame(session)), 4));

        grid.add(buildCard("BÀI 3", "Chat hai máy có cấp quyền",
                "Hai client không nối trực tiếp với nhau. Mỗi client gửi yêu cầu lên máy chủ; máy chủ cấp quyền rồi chuyển tiếp tin nhắn.",
                "Mở Bài 3  →", () -> open(new Bai3ChatFrame(session)), 3));

        grid.add(buildCard("BÀI 4", "Thông tin Socket",
                "Đọc thông tin socket tại máy cục bộ và thông tin socket kết nối tới máy khác trên cổng 80.",
                "Mở Bài 4  →", () -> open(new Bai4Frame(session)), 3));

        grid.add(buildCard("BÀI 5", "Mô phỏng FTP",
                "Gửi đường dẫn tập tin lên máy chủ, hiển thị thông tin tập tin và lưu về thư mục downloads của máy client.",
                "Mở Bài 5  →", () -> open(new Bai5Frame(session)), 3));

        grid.add(buildCard("GHI CHÚ", "Quy tắc hoạt động",
                "• Các bài dùng chung máy chủ đang kết nối.\n"
                + "• Bài 1, 2: gửi yêu cầu nghe kênh chung để nhận thông báo chung sau khi máy chủ duyệt.\n"
                + "• Bài 3: chỉ chat được sau khi máy chủ cấp quyền.\n"
                + "• Bài 5: tập tin tải về nằm trong thư mục downloads.",
                null, null, 6));

        JPanel center = new JPanel(new BorderLayout());
        center.setOpaque(false);
        center.add(infoBar, BorderLayout.NORTH);
        center.add(grid, BorderLayout.CENTER);
        root.add(center, BorderLayout.CENTER);

        JLabel footer = Theme.mutedLabel(
                "Mọi giao tiếp đều đi qua máy chủ " + session.host() + ":" + session.port()
                + " qua mạng Tailscale.  •  Bài 3: client chưa có quyền sẽ bị máy chủ từ chối.");
        footer.setBorder(new EmptyBorder(4, 22, 12, 22));
        root.add(footer, BorderLayout.SOUTH);
    }

    private JPanel buildCard(String badge, String title, String desc, String buttonText, Runnable action,
            int descRows) {
        Theme.Card card = new Theme.Card(new BorderLayout(0, 8));

        JPanel top = new JPanel();
        top.setLayout(new BoxLayout(top, BoxLayout.Y_AXIS));
        top.setOpaque(false);

        JLabel lblBadge = new JLabel(badge);
        lblBadge.setFont(Theme.SMALL_BOLD);
        lblBadge.setForeground(Theme.PRIMARY);
        lblBadge.setAlignmentX(Component.LEFT_ALIGNMENT);

        JLabel lblTitle = new JLabel(title);
        lblTitle.setFont(Theme.BASE.deriveFont(Font.BOLD, 16f));
        lblTitle.setForeground(Theme.TEXT);
        lblTitle.setAlignmentX(Component.LEFT_ALIGNMENT);

        JTextArea lblDesc = Theme.textBlock(desc, Theme.BASE.deriveFont(13f), Theme.MUTED, descRows);

        top.add(lblBadge);
        top.add(Box.createVerticalStrut(4));
        top.add(lblTitle);
        top.add(Box.createVerticalStrut(5));
        top.add(lblDesc);
        card.add(top, BorderLayout.CENTER);

        if (action != null) {
            JPanel bottom = new JPanel(new FlowLayout(FlowLayout.LEFT, 0, 0));
            bottom.setOpaque(false);
            JButton button = Theme.primaryButton(buttonText);
            button.addActionListener(e -> action.run());
            bottom.add(button);
            card.add(bottom, BorderLayout.SOUTH);
        }
        return card;
    }

    private void open(JFrame frame) {
        frame.setLocationRelativeTo(this);
        frame.setVisible(true);
    }
}
