package bt_05.common;

/**
 * Thong tin ket noi cua client sau man hinh ket noi Tailscale.
 *
 * @param host dia chi IP Tailscale (hoac ten mien) cua may chu
 * @param port cong TCP cua may chu
 * @param nickname biet danh dung khi chat (Bai 3)
 */
public record Session(String host, int port, String nickname) {
}
