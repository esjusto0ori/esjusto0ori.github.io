package vn.esjusto0ori.app;

import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.content.pm.ApplicationInfo;
import android.content.pm.PackageManager;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.service.notification.NotificationListenerService;
import android.service.notification.StatusBarNotification;

/**
 * Nghe thông báo. Chỉ xét thông báo của app ngân hàng / ví đang bật (hoặc SMS do ngân hàng gửi),
 * bỏ qua tin có mã OTP / mật khẩu, bỏ qua tin không giống giao dịch. Khi khớp: hiện một thông báo
 * của esjusto0ori; bấm vào mới mở app web kèm nội dung (app web hiện bản xem trước, bạn xác nhận mới lưu).
 * Không lưu, không gửi đi đâu (app không có quyền Internet).
 */
public class BankListener extends NotificationListenerService {
    static final String CHANNEL = "esj_bank";
    private String last = "";
    private static int seq = 0;

    @Override
    public void onNotificationPosted(StatusBarNotification sbn) {
        try { handle(sbn); } catch (Throwable ignored) { /* không bao giờ làm sập dịch vụ */ }
    }

    private void handle(StatusBarNotification sbn) {
        String pkg = sbn.getPackageName();
        if (pkg.equals(getPackageName()) || !Sources.prefs(this).getBoolean("on", true)) return;
        Notification n = sbn.getNotification(); if (n == null) return;
        if ((n.flags & Notification.FLAG_GROUP_SUMMARY) != 0) return;
        Bundle ex = n.extras; if (ex == null) return;
        String title = str(ex.getCharSequence(Notification.EXTRA_TITLE));
        String body = str(ex.getCharSequence(Notification.EXTRA_BIG_TEXT));
        if (body.isEmpty()) body = str(ex.getCharSequence(Notification.EXTRA_TEXT));
        String all = (title + " " + body).trim();
        if (all.isEmpty()) return;

        String src = Sources.isSmsApp(pkg) ? Sources.matchSender(this, title) : Sources.matchApp(this, pkg, label(pkg));
        if (src == null) return;
        if (Sources.isOtp(all) || !Sources.looksLikeTx(all)) return;
        String key = Integer.toHexString(all.hashCode());
        if (key.equals(last)) return;   // cùng một tin được cập nhật lại
        last = key;
        String text = (body.contains(title) || title.isEmpty() ? body : title + ": " + body);
        if (text.length() > 1500) text = text.substring(0, 1500);
        notifyUser(this, text);
    }

    static void notifyUser(Context c, String text) {
        NotificationManager nm = (NotificationManager) c.getSystemService(NOTIFICATION_SERVICE);
        if (Build.VERSION.SDK_INT >= 26 && nm.getNotificationChannel(CHANNEL) == null) {
            NotificationChannel ch = new NotificationChannel(CHANNEL, "Giao dịch ngân hàng", NotificationManager.IMPORTANCE_DEFAULT);
            ch.setDescription("Nhắc lưu giao dịch vào esjusto0ori");
            ch.setLockscreenVisibility(Notification.VISIBILITY_PRIVATE);
            nm.createNotificationChannel(ch);
        }
        Uri uri = Uri.parse("https://esjusto0ori.github.io/?src=bank&text=" + Uri.encode(text));
        Intent open = new Intent(Intent.ACTION_VIEW, uri);
        open.setComponent(new ComponentName(c, "com.google.androidbrowserhelper.trusted.LauncherActivity"));
        open.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
        int flags = PendingIntent.FLAG_UPDATE_CURRENT | (Build.VERSION.SDK_INT >= 23 ? PendingIntent.FLAG_IMMUTABLE : 0);
        int id = 4100 + (seq++ % 50);
        PendingIntent pi = PendingIntent.getActivity(c, id, open, flags);
        Notification.Builder b = Build.VERSION.SDK_INT >= 26 ? new Notification.Builder(c, CHANNEL) : new Notification.Builder(c);
        Notification pub = (Build.VERSION.SDK_INT >= 26 ? new Notification.Builder(c, CHANNEL) : new Notification.Builder(c))
            .setSmallIcon(R.drawable.ic_stat).setContentTitle("Có giao dịch mới").setContentText("Mở máy để xem").build();
        b.setSmallIcon(R.drawable.ic_stat)
            .setContentTitle("Có giao dịch mới · bấm để lưu")
            .setContentText(text)
            .setStyle(new Notification.BigTextStyle().bigText(text))
            .setContentIntent(pi)
            .setAutoCancel(true)
            .setVisibility(Notification.VISIBILITY_PRIVATE)
            .setPublicVersion(pub);
        try { nm.notify(id, b.build()); } catch (SecurityException ignored) { /* chưa cho phép hiện thông báo */ }
    }

    private String label(String pkg) {
        try { PackageManager pm = getPackageManager(); ApplicationInfo ai = pm.getApplicationInfo(pkg, 0); return String.valueOf(pm.getApplicationLabel(ai)); }
        catch (Exception e) { return ""; }
    }
    private static String str(CharSequence c) { return c == null ? "" : c.toString().trim(); }

    /** Tạo một thông báo mẫu (dữ liệu giả) để thử đường đi. */
    static void sample(Context c) {
        notifyUser(c, "ACB: TK 1234…(VND) - 25,000 luc 10:00 01/01/2027. GD: Thu nghiem esjusto0ori (du lieu mau)");
    }
}
