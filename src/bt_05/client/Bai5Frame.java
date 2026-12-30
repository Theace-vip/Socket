package bt_05.client;

import bt_05.common.Net;
import bt_05.common.Protocol;
import bt_05.common.Session;
import bt_05.ui.Theme;
import java.awt.BorderLayout;
import java.awt.Color;
import java.io.BufferedOutputStream;
import java.io.DataInputStream;
import java.io.DataOutputStream;
import java.io.EOFException;
import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.Socket;
import java.text.SimpleDateFormat;
import java.util.Date;
import javax.swing.JButton;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JTextArea;
import javax.swing.JTextField;
import javax.swing.SwingWorker;
import javax.swing.border.EmptyBorder;

/**
 * Bai 5: Client mo phong FTP.
 * Gui duong dan tap tin len may chu, nhan thong tin + du lieu tap tin,
 * hien thi thong tin va luu vao thu muc "downloads". Nhan duoc chuoi loi neu khong co tap tin.
 */
public class Bai5Frame extends JFrame {

    private static final int BUFFER_SIZE = 8192;

    private final Session session;
    private final JTextField txtPath = new JTextField();
    private final JButton btnDownload = Theme.primaryButton("Tải tập tin");
    private final JTextArea infoArea = new JTextArea(8, 20);
    private final JLabel lblStatus = new JLabel("Nhập đường dẫn tập tin trên máy chủ rồi bấm \"Tải tập tin\".");

    /**
     * Ket qua mot lan tai tap tin.
     */
    private static class DownloadResult {
        boolean ok;
        String fileName;
        long size;
        long modified;
        File savedFile;
        String error;
    }

    public Bai5Frame(Session session) {
        super("Bài 5 – Mô phỏng FTP");
        this.session = session;
        Theme.initFrame(this, 860, 660);

        Theme.styleField(txtPath);
        Theme.styleArea(infoArea, Theme.MONO, Theme.TEXT);
        infoArea.setText("Chưa có tập tin nào được tải.");

        JPanel root = (JPanel) getContentPane();
        root.add(Theme.header("BÀI 5 – MÔ PHỎNG FTP",
                "Máy chủ: " + session.host() + ":" + session.port()
                + "  •  Tập tin tải về được lưu vào thư mục downloads"),
                BorderLayout.NORTH);

        JPanel content = new JPanel(new BorderLayout(0, 12));
        content.setOpaque(false);
        content.setBorder(new EmptyBorder(16, 20, 14, 20));

        // --- Nhap duong dan tap tin ---
        Theme.Card inputCard = new Theme.Card(new BorderLayout(0, 8));
        JLabel lblPath = new JLabel("Đường dẫn tập tin trên máy chủ:");
        lblPath.setFont(Theme.BOLD);
        lblPath.setForeground(Theme.TEXT);
        inputCard.add(lblPath, BorderLayout.NORTH);

        JPanel inputRow = new JPanel(new BorderLayout(10, 0));
        inputRow.setOpaque(false);
        inputRow.add(txtPath, BorderLayout.CENTER);
        inputRow.add(btnDownload, BorderLayout.EAST);
        inputCard.add(inputRow, BorderLayout.CENTER);

        inputCard.add(Theme.textBlock(
                "Ví dụ: D:/BT_05/manifest.mf (Windows) hoặc /home/user/file.txt (Linux). "
                + "Đường dẫn được hiểu trên máy đang chạy máy chủ.",
                Theme.SMALL, Theme.MUTED, 2), BorderLayout.SOUTH);

        // --- Thong tin tap tin ---
        Theme.Card infoCard = new Theme.Card(new BorderLayout(0, 6));
        infoCard.add(Theme.subtitleLabel("Thông tin tập tin nhận được"), BorderLayout.NORTH);
        infoCard.add(Theme.scroll(infoArea), BorderLayout.CENTER);

        lblStatus.setFont(Theme.BOLD);
        lblStatus.setForeground(Theme.MUTED);

        content.add(inputCard, BorderLayout.NORTH);
        content.add(infoCard, BorderLayout.CENTER);
        content.add(lblStatus, BorderLayout.SOUTH);
        root.add(content, BorderLayout.CENTER);

        btnDownload.addActionListener(e -> download());
        txtPath.addActionListener(e -> download());
    }

    private void download() {
        String path = txtPath.getText().trim();
        if (path.isEmpty()) {
            setStatus("● Vui lòng nhập đường dẫn tập tin trên máy chủ.", Theme.ERROR);
            txtPath.requestFocusInWindow();
            return;
        }

        btnDownload.setEnabled(false);
        setStatus("Đang tải tập tin từ máy chủ...", Theme.PRIMARY_DARK);

        SwingWorker<DownloadResult, Void> worker = new SwingWorker<>() {
            @Override
            protected DownloadResult doInBackground() {
                DownloadResult result = new DownloadResult();
                try (Socket socket = Net.connect(session.host(), session.port(), 5000)) {
                    OutputStream out = socket.getOutputStream();
                    InputStream in = socket.getInputStream();

                    // Gui lenh Bai 5 va duong dan tap tin
                    Net.writeLine(out, Protocol.BAI5);
                    DataOutputStream dataOut = new DataOutputStream(out);
                    dataOut.writeUTF(path);
                    dataOut.flush();

                    // Nhan phan hoi: tim thay hay khong
                    DataInputStream dataIn = new DataInputStream(in);
                    boolean found = dataIn.readBoolean();
                    if (!found) {
                        result.error = dataIn.readUTF();
                        return result;
                    }

                    String fileName = dataIn.readUTF();
                    long size = dataIn.readLong();
                    long modified = dataIn.readLong();

                    // Luu tap tin vao thu muc downloads cua may client
                    File dir = new File("downloads");
                    if (!dir.exists() && !dir.mkdirs()) {
                        throw new IOException("Không tạo được thư mục " + dir.getAbsolutePath());
                    }
                    File dest = new File(dir, new File(fileName).getName());
                    try (BufferedOutputStream bos = new BufferedOutputStream(new FileOutputStream(dest))) {
                        byte[] buffer = new byte[BUFFER_SIZE];
                        long remaining = size;
                        while (remaining > 0) {
                            int read = dataIn.read(buffer, 0, (int) Math.min(buffer.length, remaining));
                            if (read == -1) {
                                throw new EOFException("Kết nối bị ngắt khi đang nhận dữ liệu.");
                            }
                            bos.write(buffer, 0, read);
                            remaining -= read;
                        }
                    }

                    result.ok = true;
                    result.fileName = fileName;
                    result.size = size;
                    result.modified = modified;
                    result.savedFile = dest;
                    return result;
                } catch (IOException e) {
                    result.error = Net.friendlyError(e);
                    return result;
                }
            }

            @Override
            protected void done() {
                btnDownload.setEnabled(true);
                DownloadResult result;
                try {
                    result = get();
                } catch (Exception ex) {
                    Throwable cause = ex.getCause() != null ? ex.getCause() : ex;
                    result = new DownloadResult();
                    result.error = Net.friendlyError(cause);
                }

                if (result.ok) {
                    infoArea.setForeground(Theme.TEXT);
                    String time = new SimpleDateFormat("dd/MM/yyyy HH:mm:ss").format(new Date(result.modified));
                    infoArea.setText("Trạng thái        : Tải thành công\n"
                            + "Tên tập tin       : " + result.fileName + "\n"
                            + "Kích thước        : " + result.size + " byte\n"
                            + "Thời gian sửa đổi : " + time + "\n"
                            + "Đã lưu tại        : " + result.savedFile.getAbsolutePath());
                    infoArea.setCaretPosition(0);
                    setStatus("● Tải tập tin thành công.", Theme.SUCCESS);
                } else {
                    infoArea.setForeground(Theme.ERROR);
                    infoArea.setText("Trạng thái : Thất bại\nLỗi từ máy chủ: " + result.error);
                    infoArea.setCaretPosition(0);
                    setStatus("● Không tải được tập tin. Xem chi tiết ở trên.", Theme.ERROR);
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
