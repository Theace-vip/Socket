package bt_05.common;

/**
 * Cac hang so giao thuc dung chung giua may chu va client.
 * Tat ca cac bai dung chung mot cong TCP; moi ket noi bat dau bang ten bai.
 */
public final class Protocol {

    public static final int DEFAULT_PORT = 5050;

    // Lenh chung
    public static final String PING = "PING";
    public static final String PONG = "PONG";
    public static final String ERROR = "ERROR";

    // Ten bai (dong dau tien client gui len may chu)
    public static final String BAI1 = "BAI1";
    public static final String BAI2 = "BAI2";
    public static final String BAI3 = "BAI3";
    public static final String BAI5 = "BAI5";

    // Bai 1, Bai 2: gui yeu cau va nhan ket qua
    public static final String SEND = "SEND";
    public static final String PRIVATE = "PRIVATE";
    public static final String BROADCAST = "BROADCAST";

    // Kenh chung (Bai 1, Bai 2): client -> may chu
    public static final String JOIN = "JOIN";

    // Kenh chung (Bai 1, Bai 2): may chu -> client
    public static final String CHANNEL = "CHANNEL";
    public static final String CHANNEL_GRANTED = "GRANTED";
    public static final String CHANNEL_LEFT = "LEFT";

    // Bai 3: client -> may chu
    public static final String REQUEST = "REQUEST";
    public static final String MSG = "MSG";
    public static final String LEAVE = "LEAVE";

    // Bai 3: may chu -> client
    public static final String INFO = "INFO";
    public static final String WAITING = "WAITING";
    public static final String GRANTED = "GRANTED";
    public static final String DENIED = "DENIED";
    public static final String PARTNER_LEFT = "PARTNER_LEFT";

    public static final String SEP = "|";

    private Protocol() {
    }
}
