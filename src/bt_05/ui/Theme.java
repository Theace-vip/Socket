package bt_05.ui;

import java.awt.Color;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.LayoutManager;
import java.awt.RenderingHints;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JComponent;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTextArea;
import javax.swing.JTextField;
import javax.swing.WindowConstants;
import javax.swing.border.EmptyBorder;
import javax.swing.border.LineBorder;

/**
 * Bo mau, kieu chu va cac thanh phan giao dien dung chung.
 */
public final class Theme {

    public static final Color PRIMARY = new Color(0x2563EB);
    public static final Color PRIMARY_DARK = new Color(0x1E3A8A);
    public static final Color BG = new Color(0xF1F5F9);
    public static final Color CARD_BG = Color.WHITE;
    public static final Color TEXT = new Color(0x0F172A);
    public static final Color MUTED = new Color(0x64748B);
    public static final Color BORDER = new Color(0xCBD5E1);
    public static final Color SUCCESS = new Color(0x15803D);
    public static final Color ERROR = new Color(0xB91C1C);
    public static final Color WARNING = new Color(0xB45309);
    public static final Color SOFT_BLUE = new Color(0xDBEAFE);
    public static final Color SECONDARY_BG = new Color(0xE2E8F0);
    public static final Color DANGER = new Color(0xDC2626);

    public static final Font BASE = new Font("Segoe UI", Font.PLAIN, 14);
    public static final Font SMALL = BASE.deriveFont(12f);
    public static final Font SMALL_BOLD = BASE.deriveFont(Font.BOLD, 12f);
    public static final Font BOLD = BASE.deriveFont(Font.BOLD, 14f);
    public static final Font SUBTITLE = BASE.deriveFont(Font.BOLD, 15f);
    public static final Font TITLE = BASE.deriveFont(Font.BOLD, 20f);
    public static final Font HEADER = BASE.deriveFont(Font.BOLD, 21f);
    public static final Font RESULT = BASE.deriveFont(Font.BOLD, 20f);
    public static final Font MONO = new Font("Consolas", Font.PLAIN, 13);
    public static final Font MONO_BIG = new Font("Consolas", Font.BOLD, 17);

    private Theme() {
    }

    public static JButton primaryButton(String text) {
        return new FlatButton(text, PRIMARY, Color.WHITE);
    }

    public static JButton secondaryButton(String text) {
        return new FlatButton(text, SECONDARY_BG, TEXT);
    }

    public static JButton dangerButton(String text) {
        return new FlatButton(text, DANGER, Color.WHITE);
    }

    public static void styleField(JTextField field) {
        field.setFont(BASE);
        field.setForeground(TEXT);
        field.setBackground(Color.WHITE);
        field.setBorder(BorderFactory.createCompoundBorder(
                new LineBorder(BORDER, 1, true),
                new EmptyBorder(8, 10, 8, 10)));
    }

    public static void styleArea(JTextArea area, Font font, Color foreground) {
        area.setFont(font);
        area.setForeground(foreground);
        area.setBackground(Color.WHITE);
        area.setEditable(false);
        area.setLineWrap(true);
        area.setWrapStyleWord(true);
        area.setBorder(new EmptyBorder(10, 12, 10, 12));
    }

    public static JLabel label(String text) {
        JLabel label = new JLabel(text);
        label.setFont(BASE);
        label.setForeground(TEXT);
        return label;
    }

    public static JLabel mutedLabel(String text) {
        JLabel label = new JLabel(text);
        label.setFont(SMALL);
        label.setForeground(MUTED);
        return label;
    }

    public static JLabel subtitleLabel(String text) {
        JLabel label = new JLabel(text);
        label.setFont(SUBTITLE);
        label.setForeground(TEXT);
        return label;
    }

    /**
     * Doan van ban khong vien, khong nen, tu dong xuong dong (dung cho mo ta).
     */
    public static JTextArea textBlock(String text, Font font, Color fg, int rows) {
        JTextArea area = new JTextArea(text, rows, 0);
        area.setFont(font);
        area.setForeground(fg);
        area.setOpaque(false);
        area.setEditable(false);
        area.setFocusable(false);
        area.setLineWrap(true);
        area.setWrapStyleWord(true);
        area.setBorder(new EmptyBorder(0, 0, 0, 0));
        area.setAlignmentX(java.awt.Component.LEFT_ALIGNMENT);
        area.setMaximumSize(new Dimension(Integer.MAX_VALUE, area.getPreferredSize().height));
        return area;
    }

    public static JScrollPane scroll(JComponent view) {
        JScrollPane scrollPane = new JScrollPane(view);
        scrollPane.setBorder(new LineBorder(BORDER, 1, true));
        scrollPane.getViewport().setBackground(Color.WHITE);
        return scrollPane;
    }

    public static JPanel header(String title, String subtitle) {
        JPanel header = new JPanel(new java.awt.BorderLayout(0, 4));
        header.setBackground(PRIMARY_DARK);
        header.setBorder(new EmptyBorder(18, 24, 18, 24));

        JLabel lblTitle = new JLabel(title);
        lblTitle.setFont(HEADER);
        lblTitle.setForeground(Color.WHITE);
        header.add(lblTitle, java.awt.BorderLayout.NORTH);

        JLabel lblSub = new JLabel(subtitle);
        lblSub.setFont(BASE);
        lblSub.setForeground(SOFT_BLUE);
        header.add(lblSub, java.awt.BorderLayout.SOUTH);
        return header;
    }

    public static void initFrame(JFrame frame, int width, int height) {
        frame.setDefaultCloseOperation(WindowConstants.DISPOSE_ON_CLOSE);
        frame.setSize(width, height);
        frame.setMinimumSize(new Dimension(Math.min(width, 560), Math.min(height, 440)));
        frame.setLocationRelativeTo(null);
        JPanel root = new JPanel(new java.awt.BorderLayout());
        root.setBackground(BG);
        frame.setContentPane(root);
    }

    /**
     * Khung nen trang co goc bo tron va vien mong.
     */
    public static class Card extends JPanel {

        public Card() {
            this(new java.awt.BorderLayout());
        }

        public Card(LayoutManager layout) {
            super(layout);
            setOpaque(false);
            setBorder(new EmptyBorder(16, 18, 16, 18));
        }

        @Override
        public Dimension getMaximumSize() {
            return new Dimension(Integer.MAX_VALUE, getPreferredSize().height);
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setColor(CARD_BG);
            g2.fillRoundRect(0, 0, getWidth() - 1, getHeight() - 1, 16, 16);
            g2.setColor(BORDER);
            g2.drawRoundRect(0, 0, getWidth() - 1, getHeight() - 1, 16, 16);
            g2.dispose();
            super.paintComponent(g);
        }
    }

    /**
     * Nut bam co mau nen bo tron, co hieu ung khi di chuot.
     */
    public static class FlatButton extends JButton {

        private Color bg;
        private Color hover;

        public FlatButton(String text, Color bg, Color fg) {
            super(text);
            setColors(bg, fg);
            setFocusPainted(false);
            setBorderPainted(false);
            setContentAreaFilled(false);
            setOpaque(false);
            setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
            setBorder(new EmptyBorder(9, 18, 9, 18));
            setRolloverEnabled(true);
            addMouseListener(new MouseAdapter() {
                @Override
                public void mouseEntered(MouseEvent e) {
                    repaint();
                }

                @Override
                public void mouseExited(MouseEvent e) {
                    repaint();
                }
            });
        }

        public void setColors(Color bg, Color fg) {
            this.bg = bg;
            this.hover = bg.darker();
            setForeground(fg);
            repaint();
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            Color fill;
            if (!isEnabled()) {
                fill = new Color(0xCBD5E1);
            } else if (getModel().isPressed()) {
                fill = bg.darker().darker();
            } else if (getModel().isRollover()) {
                fill = hover;
            } else {
                fill = bg;
            }
            g2.setColor(fill);
            g2.fillRoundRect(0, 0, getWidth(), getHeight(), 12, 12);
            g2.dispose();
            super.paintComponent(g);
        }
    }
}
