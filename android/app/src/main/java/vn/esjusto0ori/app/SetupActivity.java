package vn.esjusto0ori.app;

import android.Manifest;
import android.app.Activity;
import android.content.ComponentName;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.pm.PackageManager;
import android.graphics.Color;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.provider.Settings;
import android.text.TextUtils;
import android.view.View;
import android.widget.Button;
import android.widget.CheckBox;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.Switch;
import android.widget.TextView;

/** Màn hình cài đặt đọc thông báo (giao diện tự dựng, không cần thư viện). */
public class SetupActivity extends Activity {
    private TextView status;

    @Override
    protected void onCreate(Bundle b) {
        super.onCreate(b);
        int pad = dp(18);
        ScrollView sv = new ScrollView(this);
        LinearLayout col = new LinearLayout(this); col.setOrientation(LinearLayout.VERTICAL); col.setPadding(pad, pad, pad, pad * 2);
        sv.addView(col);
        SharedPreferences p = Sources.prefs(this);

        col.addView(text("Đọc thông báo ngân hàng", 22, true));
        col.addView(text("Khi app ngân hàng / ví báo có giao dịch, esjusto0ori hiện một thông báo \"Có giao dịch mới · bấm để lưu\". Bấm vào sẽ mở esjusto0ori với bản xem trước; bạn xác nhận mới lưu vào két 🔒.", 15, false));
        col.addView(text("• Chỉ đọc thông báo của các nguồn bạn bật bên dưới.\n• Bỏ qua tin có mã OTP / mật khẩu.\n• Không lưu nội dung, không gửi đi đâu: app này không có quyền truy cập Internet.", 14, false));

        status = text("", 16, true); status.setPadding(0, dp(14), 0, dp(6)); col.addView(status);
        Button perm = button("1. Bật quyền \"Truy cập thông báo\""); col.addView(perm);
        perm.setOnClickListener(v -> startActivity(new Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS)));
        col.addView(text("Trong danh sách hiện ra, bật \"esjusto0ori\" rồi quay lại đây.", 13, false));
        col.addView(text("Nếu máy báo bị từ chối / \"Cài đặt bị hạn chế\": bấm nút dưới → góc trên bên phải bấm ⋮ → \"Cho phép cài đặt bị hạn chế\" → xác nhận → rồi bấm lại bước 1.", 13, false));
        Button info = button("Mở thông tin ứng dụng (để cho phép cài đặt bị hạn chế)"); col.addView(info);
        info.setOnClickListener(v -> startActivity(new Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.parse("package:" + getPackageName()))));

        Button np = button("2. Cho esjusto0ori hiện thông báo"); col.addView(np);
        np.setOnClickListener(v -> {
            if (Build.VERSION.SDK_INT >= 33) requestPermissions(new String[]{Manifest.permission.POST_NOTIFICATIONS}, 7);
            else openAppNotifSettings();
        });

        Switch on = new Switch(this); on.setText("Đang bật đọc thông báo"); on.setTextSize(16); on.setChecked(p.getBoolean("on", true)); on.setPadding(0, dp(16), 0, dp(8));
        on.setOnCheckedChangeListener((v, c) -> p.edit().putBoolean("on", c).apply()); col.addView(on);

        col.addView(text("Nguồn được đọc", 17, true));
        for (String[] s : Sources.LIST) col.addView(check(s[1], "src_" + s[0]));
        col.addView(check("Tin nhắn SMS do các ngân hàng trên gửi", "src_sms"));

        Button test = button("3. Thử: tạo thông báo mẫu"); col.addView(test);
        test.setOnClickListener(v -> BankListener.sample(this));
        col.addView(text("Bấm vào thông báo mẫu: esjusto0ori phải mở ra với bản xem trước khoản 25.000đ (dữ liệu giả, đừng lưu).", 13, false));

        col.addView(text("Máy OPPO / ColorOS", 17, true));
        col.addView(text("Để app không bị tắt ngầm: Cài đặt → Pin → (Quản lý pin cho từng ứng dụng) → esjusto0ori → cho phép chạy nền / tự khởi động. Nếu một thời gian không thấy thông báo, mở lại màn hình này rồi tắt-bật lại quyền ở bước 1.", 13, false));

        Button app = button("Mở esjusto0ori"); col.addView(app);
        app.setOnClickListener(v -> { Intent i = new Intent(Intent.ACTION_VIEW, Uri.parse("https://esjusto0ori.github.io/?src=apk")); i.setComponent(new ComponentName(this, "com.google.androidbrowserhelper.trusted.LauncherActivity")); startActivity(i); });
        setContentView(sv);
    }

    @Override
    protected void onResume() {
        super.onResume();
        boolean ok = listenerOn();
        status.setText(ok ? "✓ Quyền đọc thông báo: đã bật" : "✗ Quyền đọc thông báo: chưa bật");
        status.setTextColor(ok ? Color.rgb(31, 122, 95) : Color.rgb(180, 35, 24));
    }

    private boolean listenerOn() {
        String flat = Settings.Secure.getString(getContentResolver(), "enabled_notification_listeners");
        if (TextUtils.isEmpty(flat)) return false;
        ComponentName me = new ComponentName(this, BankListener.class);
        for (String s : flat.split(":")) { ComponentName c = ComponentName.unflattenFromString(s); if (me.equals(c)) return true; }
        return false;
    }
    private void openAppNotifSettings() {
        Intent i = new Intent("android.settings.APP_NOTIFICATION_SETTINGS");
        i.putExtra("android.provider.extra.APP_PACKAGE", getPackageName());
        try { startActivity(i); } catch (Exception e) { startActivity(new Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.parse("package:" + getPackageName()))); }
    }
    @Override
    public void onRequestPermissionsResult(int code, String[] perms, int[] res) {
        if (code == 7 && (res.length == 0 || res[0] != PackageManager.PERMISSION_GRANTED)) openAppNotifSettings();
    }

    private TextView text(String s, int size, boolean bold) {
        TextView t = new TextView(this); t.setText(s); t.setTextSize(size); t.setTextColor(Color.rgb(46, 36, 64));
        if (bold) t.setTypeface(t.getTypeface(), android.graphics.Typeface.BOLD);
        t.setPadding(0, dp(6), 0, dp(6)); return t;
    }
    private Button button(String s) { Button b = new Button(this); b.setText(s); b.setAllCaps(false); return b; }
    private CheckBox check(String label, String key) {
        CheckBox c = new CheckBox(this); c.setText(label); c.setTextSize(15);
        c.setChecked(Sources.prefs(this).getBoolean(key, true));
        c.setOnCheckedChangeListener((v, on) -> Sources.prefs(this).edit().putBoolean(key, on).apply());
        return c;
    }
    private int dp(int v) { return Math.round(v * getResources().getDisplayMetrics().density); }
}
