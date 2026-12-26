package vn.esjusto0ori.app;

import android.content.Context;
import android.content.SharedPreferences;
import java.util.Locale;
import java.util.regex.Pattern;

/** Nguồn được phép đọc và các bộ lọc. Không lưu nội dung thông báo ở đâu cả. */
final class Sources {
    static final String[][] LIST = {
        // khóa, tên hiển thị, gói đã biết (có thể rỗng), từ khóa trong tên app / người gửi SMS
        {"acb", "ACB (ACB ONE)", "mobile.acb.com.vn", "acb"},
        {"vcb", "Vietcombank (VCB Digibank)", "com.VCB", "vietcombank|vcb"},
        {"momo", "MoMo", "com.mservice.momotransfer", "momo"},
        {"zalopay", "ZaloPay", "vn.com.vng.zalopay", "zalopay"},
    };
    static final String[] SMS_APPS = {"com.google.android.apps.messaging", "com.android.mms", "com.samsung.android.messaging",
        "com.oneplus.mms", "com.coloros.mms", "com.oplus.mms", "com.miui.mms", "com.android.messaging"};
    private static final Pattern OTP = Pattern.compile("(?i)\\botp\\b|m[aã] x[aá]c (th[uự]c|nh[aậ]n|minh)|m[aậ]t kh[aẩ]u|passcode|smart ?otp");
    private static final Pattern MONEY = Pattern.compile("\\d{1,3}([.,]\\d{3})+|\\d+\\s*(đ|d|vnd|VND|k)\\b");
    private static final Pattern MOVE = Pattern.compile("(?i)[+\\-]\\s?\\d|s[oố] d[uư]|\\bsd\\b|giao d[iị]ch|\\bgd\\b|nh[aậ]n|chuy[eể]n|thanh to[aá]n|bi[eế]n đ[oộ]ng|tr[uừ]|c[oộ]ng");

    static SharedPreferences prefs(Context c) { return c.getSharedPreferences("esj", Context.MODE_PRIVATE); }
    static boolean enabled(Context c, String key) { return prefs(c).getBoolean("src_" + key, true); }
    static boolean smsEnabled(Context c) { return prefs(c).getBoolean("src_sms", true); }

    /** Trả về khóa nguồn nếu gói/tên app thuộc danh sách và đang bật; null nếu không. */
    static String matchApp(Context c, String pkg, String label) {
        String l = (label == null ? "" : label).toLowerCase(Locale.ROOT), p = pkg.toLowerCase(Locale.ROOT);
        for (String[] s : LIST) {
            if (!enabled(c, s[0])) continue;
            if (!s[2].isEmpty() && s[2].equalsIgnoreCase(pkg)) return s[0];
            if (Pattern.compile("(^|[^a-z])(" + s[3] + ")([^a-z]|$)").matcher(l).find()) return s[0];
            if (p.contains(s[0])) return s[0];
        }
        return null;
    }
    static boolean isSmsApp(String pkg) { for (String s : SMS_APPS) if (s.equals(pkg)) return true; return false; }
    /** SMS: người gửi (tiêu đề) phải là một ngân hàng đang bật. */
    static String matchSender(Context c, String title) {
        if (!smsEnabled(c) || title == null) return null;
        String t = title.toLowerCase(Locale.ROOT);
        for (String[] s : LIST) if (enabled(c, s[0]) && Pattern.compile("(^|[^a-z])(" + s[3] + ")([^a-z]|$)").matcher(t).find()) return s[0];
        return null;
    }
    static boolean isOtp(String s) { return OTP.matcher(s).find(); }
    static boolean looksLikeTx(String s) { return MONEY.matcher(s).find() && MOVE.matcher(s).find(); }
}
