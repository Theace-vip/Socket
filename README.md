# BT_05 – Thực hành Lập trình mạng (TCP Socket, FTP)

Ứng dụng Java Swing mô phỏng mô hình client–server qua giao thức TCP, gồm 5 bài thực hành:
chuyển chuỗi in hoa, tính toán, chat có cấp quyền, đọc thông tin Socket và mô phỏng FTP.
Các máy khác nhau kết nối với nhau qua **Tailscale**.

- Ngôn ngữ: Java 21 (Swing)
- Không dùng thư viện ngoài
- Máy chủ dùng chung một cổng TCP, mặc định **5050**
- Mỗi client được xử lý trong một thread riêng (multithread)

## Tính năng

| Bài | Chức năng | Điểm chính |
|-----|-----------|------------|
| **Bài 1** | Client gửi chuỗi, máy chủ trả về chuỗi in hoa | Multithread; hỗ trợ **kênh chung** |
| **Bài 2** | Client gửi hai số nguyên và phép toán (+, −, ×, ÷), máy chủ trả kết quả | Báo lỗi chia cho 0, dữ liệu sai; hỗ trợ **kênh chung** |
| **Bài 3** | Chat giữa hai máy qua máy chủ trung gian | Client không nối trực tiếp với nhau; phải xin quyền chat |
| **Bài 4** | Đọc thông tin Socket tại máy cục bộ và Socket kết nối tới máy khác ở cổng 80 | Mặc định kết nối tới máy chủ đã kết nối, có thể đổi tên miền |
| **Bài 5** | Mô phỏng FTP: gửi đường dẫn tập tin, nhận thông tin và nội dung, lưu về máy client | Báo lỗi khi không tìm thấy hoặc đường dẫn là thư mục |

### Kênh chung (Bài 1 và Bài 2)

- Mỗi client vẫn nhận **thông báo riêng** cho yêu cầu của chính mình.
- Muốn nhận **thông báo chung**, client bấm **Gửi yêu cầu nghe kênh chung**.
- Máy chủ chấp nhận và trả về `CHANNEL|GRANTED`; sau đó client nhận thông báo chung
  từ mọi client đã được duyệt (kể cả kết quả của chính mình).
- Client chưa gửi yêu cầu hoặc đã bấm **Rời kênh chung** thì không nhận thông báo chung.
- Kênh chung của Bài 1 và Bài 2 hoạt động độc lập.

### Quy tắc chat (Bài 3)

- Hai client **không kết nối trực tiếp** với nhau; mọi tin nhắn đi qua máy chủ.
- Client bấm **Gửi yêu cầu chat** → gửi `REQUEST` lên máy chủ.
- Khi có đủ 2 client cùng gửi yêu cầu, máy chủ ghép cặp và trả `GRANTED` về cả hai.
- Chỉ sau khi được cấp quyền, client mới gửi được tin nhắn; nếu chưa có quyền,
  máy chủ trả `DENIED` và ghi log từ chối.
- Khi một client bấm **Rời phòng** hoặc ngắt kết nối, máy chủ thu hồi quyền của đối tác
  và thông báo cho đối tác.

## Cấu trúc thư mục

```text
BT_05/
├── build.xml
├── manifest.mf
├── nbproject/                  # Cấu hình project NetBeans
└── src/bt_05/
    ├── BT_05.java              # Điểm chạy chương trình (mở màn hình kết nối)
    ├── ui/
    │   └── Theme.java          # Màu sắc, font, nút, khung bo góc dùng chung
    ├── common/
    │   ├── Protocol.java       # Hằng số giao thức (lệnh, phản hồi)
    │   ├── Net.java            # Đọc/ghi dòng UTF-8, PING/PONG, mã hóa Base64
    │   └── Session.java        # Thông tin kết nối (host, port, biệt danh)
    ├── server/
    │   ├── ServerApp.java      # Máy chủ TCP dùng chung cho Bài 1, 2, 3, 5
    │   ├── SharedChannel.java  # Quản lý kênh chung cho Bài 1, 2
    │   ├── ChatHub.java        # Ghép cặp và cấp quyền chat cho Bài 3
    │   └── ServerFrame.java    # Giao diện máy chủ
    └── client/
        ├── ConnectFrame.java   # Màn hình kết nối Tailscale (mở đầu tiên)
        ├── MainFrame.java      # Menu chọn bài
        ├── Bai1Frame.java      # Giao diện Bài 1
        ├── Bai2Frame.java      # Giao diện Bài 2
        ├── Bai3ChatFrame.java  # Giao diện Bài 3
        ├── Bai4Frame.java      # Giao diện Bài 4
        └── Bai5Frame.java      # Giao diện Bài 5
```

## Yêu cầu

- JDK **21** trở lên (project cấu hình `javac.source=21`, `javac.target=21`).
- **NetBeans** (khuyến nghị) hoặc dòng lệnh `javac`/`java`.
- **Tailscale** trên các máy cần kết nối khác nhau (cùng một mạng Tailscale).
- Cổng TCP đã chọn (mặc định **5050**) được phép qua tường lửa của máy chủ.

## Cách chạy

### Cách 1: NetBeans

1. Mở project `BT_05` trong NetBeans.
2. Chạy lớp chính `bt_05.BT_05` (chuột phải → **Run File** hoặc bấm **Run Project**).

### Cách 2: Dòng lệnh

Linux/macOS/Git Bash:

```bash
mkdir -p build/classes
javac -encoding UTF-8 -d build/classes $(find src -name "*.java")
java -cp build/classes bt_05.BT_05
```

Windows (cmd/PowerShell) – tạo danh sách tệp rồi biên dịch:

```powershell
New-Item -ItemType Directory -Force build\classes | Out-Null
Get-ChildItem -Recurse src -Filter *.java | ForEach-Object { $_.FullName } | Set-Content sources.txt
javac -encoding UTF-8 -d build\classes @sources.txt
java -cp build\classes bt_05.BT_05
```

## Hướng dẫn sử dụng

### 1. Mở máy chủ (một máy)

1. Chạy chương trình, tại màn hình **KẾT NỐI MÁY CHỦ – TAILSCALE** bấm **Mở giao diện Máy chủ**.
2. Trong cửa sổ **MÁY CHỦ – BT_05**, kiểm tra cổng (mặc định `5050`) rồi bấm **Bắt đầu máy chủ**.
3. Ghi lại địa chỉ IP Tailscale của máy chủ (dạng `100.x.x.x`, xem ngay trong giao diện máy chủ
   hoặc chạy `tailscale ip -4`).
4. Cửa sổ máy chủ hiển thị số client đang kết nối và nhật ký hoạt động.

### 2. Kết nối từ máy client

1. Trên máy client, chạy chương trình `bt_05.BT_05`.
2. Nhập **IP Tailscale của máy chủ**, cổng (`5050`), **biệt danh** (dùng cho Bài 3).
3. Bấm **Kiểm tra kết nối** (hoặc **Vào chương trình** để kiểm tra rồi vào menu).
4. Chỉ khi máy chủ trả lời `PONG`, chương trình mới mở menu 5 bài.

> Chạy thử trên cùng một máy: dùng địa chỉ `127.0.0.1` và cổng `5050`.

### 3. Sử dụng từng bài

- **Bài 1:** Nhập chuỗi → **Gửi chuỗi** → xem kết quả in hoa ở khung kết quả riêng.
  Muốn nhận thông báo chung: bấm **Gửi yêu cầu nghe kênh chung**, chờ trạng thái
  *Đã được máy chủ duyệt*; thông báo chung hiện ở khung bên phải.
- **Bài 2:** Nhập hai số nguyên, chọn phép toán (`+ Cộng`, `- Trừ`, `* Nhân`, `/ Chia`) →
  **Tính kết quả**. Kênh chung hoạt động giống Bài 1.
- **Bài 3:** Mở Bài 3 trên hai máy (hai biệt danh khác nhau) → cả hai bấm **Gửi yêu cầu chat** →
  máy chủ ghép cặp và báo *đã cấp quyền* → nhập tin nhắn và bấm **Gửi**.
  Bấm **Rời phòng** khi muốn kết thúc.
- **Bài 4:** Mặc định đọc thông tin socket của máy chủ đã kết nối ở cổng `80`.
  Có thể sửa “Máy đích” (ví dụ `google.com`) và “Cổng” rồi bấm **Đọc thông tin Socket**.
- **Bài 5:** Nhập đường dẫn tập tin **trên máy chủ** (ví dụ `D:/BT_05/manifest.mf` hoặc
  `/home/user/file.txt`) → bấm **Tải tập tin**. Tập tin được lưu vào thư mục `downloads`
  (tính từ thư mục làm việc của chương trình client). Nếu không tìm thấy, chương trình
  hiển thị chuỗi lỗi do máy chủ trả về.

## Giao thức TCP (cổng 5050)

Dữ liệu điều khiển dùng văn bản UTF-8, mỗi dòng kết thúc bằng `\n`. Mỗi kết nối bắt đầu
bằng tên bài:

| Lệnh mở đầu | Luồng dữ liệu |
|-------------|----------------|
| `PING` | Máy chủ trả `PONG` (dùng để kiểm tra kết nối) |
| `BAI1` + biệt danh | `SEND\|chuỗi` → `PRIVATE\|kết quả`; `JOIN` → `CHANNEL\|GRANTED`; `LEAVE` → `CHANNEL\|LEFT`; thông báo chung: `BROADCAST\|biệt danh\|chuỗi\|kết quả` (mỗi trường mã hóa Base64) |
| `BAI2` + biệt danh | Giống Bài 1, nội dung gửi là `số1 phép_toán số2` |
| `BAI3` + biệt danh | `REQUEST` → `WAITING`/`GRANTED\|đối tác`; `MSG\|nội dung` → `MSG\|người gửi\|nội dung`; `LEAVE` → `INFO\|...`; máy chủ báo `PARTNER_LEFT\|...` hoặc `DENIED\|...` khi cần |
| `BAI5` | Sau dòng `BAI5`, client gửi đường dẫn bằng `DataOutputStream.writeUTF`; máy chủ trả `boolean` tìm thấy, rồi tên + kích thước + thời gian sửa đổi + nội dung tập tin, hoặc chuỗi lỗi |

- Các trường trong `BROADCAST` được mã hóa Base64 để nội dung có ký tự `|` vẫn an toàn.
- Máy chủ xử lý mỗi kết nối trong một thread riêng nên nhiều client hoạt động đồng thời.

## Kiểm thử

Đã kiểm tra trên một máy (JDK 21):

- Biên dịch toàn bộ project thành công.
- Kiểm thử giao thức: 80 trường hợp đạt – Bài 1, Bài 2 (thông báo riêng, kênh chung, rời kênh,
  ngắt kết nối, nội dung chứa `|`), Bài 3 (từ chối khi chưa có quyền, ghép cặp, chuyển tiếp,
  rời phòng), Bài 5 (tập tin nhỏ, PDF lớn, thiếu tập tin, đường dẫn là thư mục).
- Chạy giao diện thật: kết nối máy chủ, mở từng bài, gửi/nhận kết quả, xin nghe kênh chung,
  chat và tải tập tin.

Chưa kiểm tra giữa hai máy vật lý khác nhau qua Tailscale trong môi trường phát triển;
khi chạy thật cần cài Tailscale trên các máy và nhập đúng IP Tailscale của máy chủ.

## Lưu ý

- Ứng dụng không mã hóa dữ liệu (không dùng TLS); chỉ nên dùng trong mạng Tailscale tin cậy.
- Bài 5 cho phép đọc tập tin theo đường dẫn trên máy chủ; không có xác thực người dùng.
- Nếu cổng 5050 đang được dùng hoặc bị tường lửa chặn, hãy đổi cổng trong giao diện máy chủ
  và nhập cùng cổng đó ở màn hình kết nối của client.
