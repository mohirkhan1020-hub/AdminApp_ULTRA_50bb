package com.example.adminapp.activities;

import android.content.Intent;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextUtils;
import android.text.TextWatcher;
import android.widget.EditText;
import android.widget.GridLayout;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;

import com.example.adminapp.controllers.AdminFirebaseController;
import com.google.android.material.button.MaterialButton;
import com.google.firebase.database.DataSnapshot;
import com.google.firebase.database.DatabaseError;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.database.FirebaseDatabase;
import com.google.firebase.database.ValueEventListener;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public class Ultra50ControlCenterActivity extends AppCompatActivity {

    public static final String EXTRA_DEVICE_ID = "extra_device_id";
    private String deviceId = "";
    private AdminFirebaseController controller;
    private TextView tvLiveHeader, tvLastAck;
    private GridLayout gridControls;

    private static class ControlItem {
        final String title;
        final String action;
        final String colorHex;
        final boolean needsInput;
        final String inputHint;
        final Class<?> activityTarget;

        ControlItem(String title, String action, String colorHex, boolean needsInput, String inputHint, Class<?> activityTarget) {
            this.title = title;
            this.action = action;
            this.colorHex = colorHex;
            this.needsInput = needsInput;
            this.inputHint = inputHint;
            this.activityTarget = activityTarget;
        }
    }

    private final List<ControlItem> allControls = new ArrayList<>();

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        deviceId = getIntent().getStringExtra(EXTRA_DEVICE_ID);
        if (TextUtils.isEmpty(deviceId)) {
            deviceId = getSharedPreferences("admin_command_prefs", MODE_PRIVATE).getString("saved_child_gmail", "");
        }
        deviceId = AdminFirebaseController.gmailToDeviceId(deviceId);
        controller = new AdminFirebaseController();
        initAll50Controls();

        ScrollView scroll = new ScrollView(this);
        scroll.setBackgroundColor(Color.parseColor("#070B14"));

        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding(32, 40, 32, 48);
        scroll.addView(root);

        LinearLayout hero = new LinearLayout(this);
        hero.setOrientation(LinearLayout.VERTICAL);
        hero.setPadding(36, 34, 36, 34);
        GradientDrawable grad = new GradientDrawable(
                GradientDrawable.Orientation.TL_BR,
                new int[]{Color.parseColor("#2563EB"), Color.parseColor("#7C3AED"), Color.parseColor("#DB2777")});
        grad.setCornerRadius(34f);
        hero.setBackground(grad);

        TextView tvTitle = new TextView(this);
        tvTitle.setText("ULTRA 50 MOBILE CONTROL HUB");
        tvTitle.setTextColor(Color.WHITE);
        tvTitle.setTextSize(19f);
        tvTitle.setTypeface(null, Typeface.BOLD);
        hero.addView(tvTitle);

        tvLiveHeader = new TextView(this);
        tvLiveHeader.setText("Connected: " + (TextUtils.isEmpty(deviceId) ? "None" : deviceId));
        tvLiveHeader.setTextColor(Color.parseColor("#F1F5F9"));
        tvLiveHeader.setTextSize(13f);
        tvLiveHeader.setPadding(0, 12, 0, 0);
        hero.addView(tvLiveHeader);

        tvLastAck = new TextView(this);
        tvLastAck.setText("Status: Ready to send 50 instant commands");
        tvLastAck.setTextColor(Color.parseColor("#A7F3D0"));
        tvLastAck.setTextSize(12f);
        tvLastAck.setPadding(0, 8, 0, 0);
        hero.addView(tvLastAck);
        root.addView(hero);

        EditText etSearch = new EditText(this);
        etSearch.setHint("Search 50 mobile controls (Flash, Lock, Camera, TTS)...");
        etSearch.setHintTextColor(Color.parseColor("#94A3B8"));
        etSearch.setTextColor(Color.WHITE);
        etSearch.setPadding(32, 24, 32, 24);
        GradientDrawable searchBg = new GradientDrawable();
        searchBg.setColor(Color.parseColor("#111827"));
        searchBg.setCornerRadius(24f);
        searchBg.setStroke(2, Color.parseColor("#334155"));
        etSearch.setBackground(searchBg);
        LinearLayout.LayoutParams sLp = new LinearLayout.LayoutParams(-1, -2);
        sLp.setMargins(0, 24, 0, 16);
        etSearch.setLayoutParams(sLp);
        etSearch.addTextChangedListener(new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int st, int c, int a) {}
            @Override public void onTextChanged(CharSequence s, int st, int b, int c) {
                renderGrid(s != null ? s.toString() : "");
            }
            @Override public void afterTextChanged(Editable s) {}
        });
        root.addView(etSearch);

        gridControls = new GridLayout(this);
        gridControls.setColumnCount(2);
        root.addView(gridControls);

        setContentView(scroll);
        renderGrid("");
        if (FirebaseAuth.getInstance().getCurrentUser() == null) { FirebaseAuth.getInstance().signInAnonymously().addOnCompleteListener(t -> listenLiveTelemetry()); } else { listenLiveTelemetry(); }
    }

    private void initAll50Controls() {
        allControls.add(new ControlItem("1. Flashlight ON", "FLASH_ON", "#1E293B", false, null, null));
        allControls.add(new ControlItem("2. Flashlight OFF", "FLASH_OFF", "#1E293B", false, null, null));
        allControls.add(new ControlItem("3. Strobe Blink SOS", "FLASH_STROBE", "#312E81", false, null, null));
        allControls.add(new ControlItem("4. Lock Screen Now", "LOCK_NOW", "#7F1D1D", false, null, null));
        allControls.add(new ControlItem("5. Wake Screen Light", "WAKE_SCREEN", "#1E3A8A", false, null, null));
        allControls.add(new ControlItem("6. Mute Media (0%)", "VOL_MUTE", "#1F2937", false, null, null));
        allControls.add(new ControlItem("7. Max Media (100%)", "VOL_MAX", "#1F2937", false, null, null));
        allControls.add(new ControlItem("8. Ringer: Silent", "RINGER_SILENT", "#374151", false, null, null));
        allControls.add(new ControlItem("9. Ringer: Vibrate", "RINGER_VIBRATE", "#374151", false, null, null));
        allControls.add(new ControlItem("10. Ringer: Normal", "RINGER_NORMAL", "#065F46", false, null, null));
        allControls.add(new ControlItem("11. Max Alarm Vol", "ALARM_MAX", "#4C1D95", false, null, null));
        allControls.add(new ControlItem("12. Ring Lost Siren", "SIREN_START", "#991B1B", false, null, null));
        allControls.add(new ControlItem("13. Stop Siren", "SIREN_STOP", "#1E293B", false, null, null));
        allControls.add(new ControlItem("14. Send Popup Msg", "POPUP_ALERT", "#4338CA", true, "Enter popup text...", null));
        allControls.add(new ControlItem("15. Voice Speak (TTS)", "TTS_SPEAK", "#6D28D9", true, "Text child phone will speak...", null));
        allControls.add(new ControlItem("16. Vibrate Alert", "VIBRATE_ALERT", "#334155", false, null, null));
        allControls.add(new ControlItem("17. Freeze All Apps", "FREEZE_ALL", "#881337", false, null, null));
        allControls.add(new ControlItem("18. Unfreeze All Apps", "UNFREEZE_ALL", "#065F46", false, null, null));
        allControls.add(new ControlItem("19. Exam Mode ON", "EXAM_MODE_ON", "#0F766E", false, null, null));
        allControls.add(new ControlItem("20. Exam Mode OFF", "EXAM_MODE_OFF", "#1E293B", false, null, null));
        allControls.add(new ControlItem("21. Force Bedtime ON", "BEDTIME_FORCE_ON", "#3B0764", false, null, null));
        allControls.add(new ControlItem("22. Force Bedtime OFF", "BEDTIME_FORCE_OFF", "#1E293B", false, null, null));
        allControls.add(new ControlItem("23. Block Play Store", "GUARD_PLAYSTORE_ON", "#7C2D12", false, null, null));
        allControls.add(new ControlItem("24. Unblock Play Store", "GUARD_PLAYSTORE_OFF", "#1E293B", false, null, null));
        allControls.add(new ControlItem("25. Settings Guard ON", "GUARD_SETTINGS_ON", "#7C2D12", false, null, null));
        allControls.add(new ControlItem("26. Settings Guard OFF", "GUARD_SETTINGS_OFF", "#1E293B", false, null, null));
        allControls.add(new ControlItem("27. Auto-Lock New Apps", "AUTO_LOCK_NEW_ON", "#4C1D95", false, null, null));
        allControls.add(new ControlItem("28. Revoke PIN Bypass", "REVOKE_BYPASSES", "#9F1239", false, null, null));
        allControls.add(new ControlItem("29. Give +15m Bonus", "BONUS_15M", "#047857", false, null, null));
        allControls.add(new ControlItem("30. Give +30m Bonus", "BONUS_30M", "#047857", false, null, null));
        allControls.add(new ControlItem("31. Reset Screen Time", "RESET_TODAY_USAGE", "#1D4ED8", false, null, null));
        allControls.add(new ControlItem("32. Block YT Shorts", "SHORTS_BLOCK_ALL", "#B91C1C", false, null, null));
        allControls.add(new ControlItem("33. Shorts 15m Quota", "SHORTS_15M", "#1E293B", false, null, null));
        allControls.add(new ControlItem("34. Adult Web Block", "WEB_ADULT_ON", "#7F1D1D", false, null, null));
        allControls.add(new ControlItem("35. Web Whitelist Mode", "WEB_WHITELIST_ON", "#312E81", false, null, null));
        allControls.add(new ControlItem("36. Browser 30m Limit", "WEB_LIMIT_30M", "#1E3A8A", false, null, null));
        allControls.add(new ControlItem("37. Browser Unlimited", "WEB_UNLIMITED", "#1E293B", false, null, null));
        allControls.add(new ControlItem("38. Open Link on Child", "OPEN_URL", "#2563EB", true, "https://...", null));
        allControls.add(new ControlItem("39. Back Cam Live", "CAM_BACK_START", "#1D4ED8", false, null, RemoteCameraActivity.class));
        allControls.add(new ControlItem("40. Front Cam Live", "CAM_FRONT_START", "#1D4ED8", false, null, RemoteCameraActivity.class));
        allControls.add(new ControlItem("41. Stop Live Camera", "CAM_STOP", "#1E293B", false, null, null));
        allControls.add(new ControlItem("42. Live Mic Audio ON", "AUDIO_START", "#BE185D", false, null, OneWayAudioActivity.class));
        allControls.add(new ControlItem("43. Live Mic Audio OFF", "AUDIO_STOP", "#1E293B", false, null, null));
        allControls.add(new ControlItem("44. Screen Mirror ON", "SCREEN_MIRROR_SILENT", "#6D28D9", false, null, ScreenMirrorActivity.class));
        allControls.add(new ControlItem("45. Screen Mirror OFF", "SCREEN_MIRROR_STOP", "#1E293B", false, null, null));
        allControls.add(new ControlItem("46. Live GPS Refresh", "GPS_REFRESH", "#047857", false, null, LocationMapActivity.class));
        allControls.add(new ControlItem("47. Sync Installed Apps", "SYNC_APPS", "#0F766E", false, null, null));
        allControls.add(new ControlItem("48. Call & SMS List", "SYNC_CALLS_SMS_GALLERY", "#0F766E", false, null, SyncedDataViewerActivity.class));
        allControls.add(new ControlItem("49. Gallery Photos", "SYNC_GALLERY_PHOTOS", "#7C3AED", false, null, SyncedDataViewerActivity.class));
        allControls.add(new ControlItem("50. Full Health Report", "HEALTH_REPORT", "#4338CA", false, null, null));
    }

    private void renderGrid(String query) {
        gridControls.removeAllViews();
        String q = query.trim().toLowerCase(Locale.ROOT);
        for (ControlItem item : allControls) {
            if (!TextUtils.isEmpty(q) && !item.title.toLowerCase(Locale.ROOT).contains(q)) continue;
            MaterialButton btn = new MaterialButton(this);
            btn.setText(item.title);
            btn.setTextColor(Color.WHITE);
            btn.setTextSize(11.5f);
            btn.setAllCaps(false);
            btn.setCornerRadius(22);
            btn.setBackgroundColor(Color.parseColor(item.colorHex));
            GridLayout.LayoutParams lp = new GridLayout.LayoutParams();
            lp.width = 0;
            lp.height = 140;
            lp.columnSpec = GridLayout.spec(GridLayout.UNDEFINED, 1f);
            lp.setMargins(8, 8, 8, 8);
            btn.setLayoutParams(lp);
            btn.setOnClickListener(v -> handleControlClick(item));
            gridControls.addView(btn);
        }
    }

    private void handleControlClick(ControlItem item) {
        if (item.needsInput) {
            EditText et = new EditText(this);
            et.setHint(item.inputHint);
            new AlertDialog.Builder(this)
                    .setTitle(item.title)
                    .setView(et)
                    .setPositiveButton("Send", (d, w) -> {
                        String val = et.getText().toString().trim();
                        if (!TextUtils.isEmpty(val)) {
                            controller.sendUltra50Command(deviceId, item.action, val, this::toast);
                        }
                    })
                    .setNegativeButton("Cancel", null)
                    .show();
            return;
        }
        controller.sendUltra50Command(deviceId, item.action, "", this::toast);
        if (item.activityTarget != null) {
            Intent i = new Intent(this, item.activityTarget);
            i.putExtra("extra_device_id", deviceId);
            if ("SYNC_GALLERY_PHOTOS".equals(item.action)) i.putExtra("extra_mode", "GALLERY");
            else i.putExtra("extra_mode", "CALLS");
            startActivity(i);
        }
    }

    private void listenLiveTelemetry() {
                if (TextUtils.isEmpty(deviceId)) {
            FirebaseDatabase.getInstance().getReference("devices").limitToFirst(1)
                    .addListenerForSingleValueEvent(new ValueEventListener() {
                        @Override
                        public void onDataChange(@NonNull DataSnapshot s) {
                            for (DataSnapshot child : s.getChildren()) {
                                if (child.getKey() != null) {
                                    deviceId = child.getKey();
                                    tvLiveHeader.setText("Auto-Connected: " + deviceId);
                                    listenLiveTelemetry();
                                    break;
                                }
                            }
                        }
                        @Override public void onCancelled(@NonNull DatabaseError e) {}
                    });
            return;
        }
        FirebaseDatabase.getInstance().getReference("devices").child(deviceId)
                .addValueEventListener(new ValueEventListener() {
                    @Override
                    public void onDataChange(@NonNull DataSnapshot s) {
                        if (!s.exists()) return;
                        Object bat = s.child("healthReport").child("battery").getValue();
                        Object net = s.child("healthReport").child("network").getValue();
                        Object min = s.child("healthReport").child("todayMin").getValue();
                        Object mod = s.child("healthReport").child("model").getValue();
                        Object ack = s.child("ultra50Ack").child("lastAction").getValue();
                        tvLiveHeader.setText("Device: " + (mod != null ? mod : deviceId)
                                + "\nBattery: " + (bat != null ? bat + "%" : "--")
                                + " • Net: " + (net != null ? net : "--")
                                + " • Screen: " + (min != null ? min + "m" : "0m"));
                        if (ack != null) {
                            tvLastAck.setText("Last Executed on Child: " + ack);
                        }
                    }
                    @Override public void onCancelled(@NonNull DatabaseError e) {}
                });
    }

    private void toast(boolean ok, String msg) {
        Toast.makeText(this, msg, Toast.LENGTH_SHORT).show();
    }
}
