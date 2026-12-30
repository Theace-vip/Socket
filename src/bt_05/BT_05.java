package bt_05;

import bt_05.client.ConnectFrame;
import java.awt.Font;
import javax.swing.SwingUtilities;
import javax.swing.UIManager;

/**
 * Chuong trinh chinh: mo man hinh ket noi Tailscale truoc, sau do moi vao menu cac bai.
 */
public class BT_05 {

    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> {
            try {
                UIManager.setLookAndFeel(UIManager.getSystemLookAndFeelClassName());
                UIManager.put("OptionPane.messageFont", new Font("Segoe UI", Font.PLAIN, 14));
                UIManager.put("OptionPane.buttonFont", new Font("Segoe UI", Font.BOLD, 13));
            } catch (Exception ignored) {
            }
            new ConnectFrame().setVisible(true);
        });
    }
}
