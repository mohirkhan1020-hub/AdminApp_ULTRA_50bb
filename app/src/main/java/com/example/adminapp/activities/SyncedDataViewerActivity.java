package com.example.adminapp.activities;

import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.os.Bundle;
import android.text.TextUtils;
import android.util.Base64;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;

import com.example.adminapp.controllers.AdminFirebaseController;
import com.google.android.material.button.MaterialButton;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.database.DataSnapshot;
import com.google.firebase.database.DatabaseError;
import com.google.firebase.database.DatabaseReference;
import com.google.firebase.database.FirebaseDatabase;
import com.google.firebase.database.ValueEventListener;

import java.text.DateFormat;
import java.util.Date;
import java.util.Locale;

public class SyncedDataViewerActivity extends AppCompatActivity {

    public static final String EXTRA_DEVICE_ID = "extra_device_id";
    public static final String EXTRA_MODE = "extra_mode"; // CALLS, SMS, GALLERY

    private String deviceId = "";
    private String mode = "CALLS";
    private LinearLayout listContainer;
    private TextView tvHeader;
    private AdminFirebaseController controller;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        deviceId = getIntent().getStringExtra(EXTRA_DEVICE_ID);
        String m = getIntent().getStringExtra(EXTRA_MODE);
        if (!TextUtils.isEmpty(m)) mode = m;
        deviceId = AdminFirebaseController.gmailToDeviceId(deviceId != null ? deviceId : "");
        controller = new AdminFirebaseController();

        ScrollView scroll = new ScrollView(this);
        scroll.setBackgroundColor(Color.parseColor("#070B14"));

        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding(32, 36, 32, 48);
        scroll.addView(root);

        tvHeader = new TextView(this);
        tvHeader.setText("Child " + mode + " Viewer (" + deviceId + ")");
        tvHeader.setTextColor(Color.WHITE);
        tvHeader.setTextSize(18f);
        tvHeader.setTypeface(null, Typeface.BOLD);
        root.addView(tvHeader);

        // Top Switch Tabs: Calls | SMS | Gallery Photos | Force Sync
        LinearLayout tabRow = new LinearLayout(this);
        tabRow.setOrientation(LinearLayout.HORIZONTAL);
        tabRow.setPadding(0, 20, 0, 20);
        addTabBtn(tabRow, "Calls", () -> { mode = "CALLS"; loadData(); });
        addTabBtn(tabRow, "SMS", () -> { mode = "SMS"; loadData(); });
        addTabBtn(tabRow, "Gallery", () -> { mode = "GALLERY"; loadData(); });
        addTabBtn(tabRow, "Sync Now", () -> {
            controller.sendUltra50Command(deviceId, "SYNC_CALLS_SMS_GALLERY", "", (ok, msg) ->
                    Toast.makeText(this, "Sync requested! Wait 3 seconds...", Toast.LENGTH_SHORT).show());
        });
        root.addView(tabRow);

        listContainer = new LinearLayout(this);
        listContainer.setOrientation(LinearLayout.VERTICAL);
        root.addView(listContainer);

        setContentView(scroll);

        if (FirebaseAuth.getInstance().getCurrentUser() == null) {
            FirebaseAuth.getInstance().signInAnonymously().addOnCompleteListener(t -> loadData());
        } else {
            loadData();
        }
    }

    private void addTabBtn(LinearLayout row, String label, Runnable onClick) {
        MaterialButton b = new MaterialButton(this);
        b.setText(label);
        b.setTextSize(11f);
        b.setTextColor(Color.WHITE);
        b.setBackgroundColor(Color.parseColor("#1E293B"));
        b.setCornerRadius(18);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, -2, 1f);
        lp.setMargins(6, 0, 6, 0);
        b.setLayoutParams(lp);
        b.setOnClickListener(v -> onClick.run());
        row.addView(b);
    }

    private void loadData() {
        tvHeader.setText("Child " + mode + " List (" + deviceId + ")");
        listContainer.removeAllViews();
        addInfoText("Loading " + mode + " from Firebase...");

        DatabaseReference devRef = FirebaseDatabase.getInstance().getReference("devices").child(deviceId);
        if ("CALLS".equals(mode)) {
            devRef.child("callLogs3Months").addValueEventListener(new ValueEventListener() {
                @Override
                public void onDataChange(@NonNull DataSnapshot s) {
                    listContainer.removeAllViews();
                    if (!s.exists() || s.getChildrenCount() == 0) {
                        addInfoText("No Call Logs synced yet. Tap 'Sync Now' above (Child phone must be online).");
                        return;
                    }
                    int i = 0;
                    for (DataSnapshot c : s.getChildren()) {
                        i++;
                        String name = String.valueOf(c.child("name").getValue());
                        String num = String.valueOf(c.child("number").getValue());
                        String type = String.valueOf(c.child("type").getValue());
                        Object dur = c.child("durationSec").getValue();
                        Long dt = c.child("date").getValue(Long.class);
                        String timeStr = (dt != null && dt > 0) ? DateFormat.getDateTimeInstance(DateFormat.SHORT, DateFormat.SHORT, Locale.getDefault()).format(new Date(dt)) : "";
                        addCardItem(i + ". [" + type + "] " + (!"null".equals(name) && !TextUtils.isEmpty(name) ? name : num),
                                "Number: " + num + " • Duration: " + dur + "s\nTime: " + timeStr);
                    }
                }
                @Override public void onCancelled(@NonNull DatabaseError e) { addInfoText("Error: " + e.getMessage()); }
            });
        } else if ("SMS".equals(mode)) {
            devRef.child("smsLogs3Months").addValueEventListener(new ValueEventListener() {
                @Override
                public void onDataChange(@NonNull DataSnapshot s) {
                    listContainer.removeAllViews();
                    if (!s.exists() || s.getChildrenCount() == 0) {
                        addInfoText("No SMS Logs synced yet. Tap 'Sync Now' above.");
                        return;
                    }
                    int i = 0;
                    for (DataSnapshot c : s.getChildren()) {
                        i++;
                        String box = String.valueOf(c.child("box").getValue());
                        String addr = String.valueOf(c.child("address").getValue());
                        String body = String.valueOf(c.child("body").getValue());
                        Long dt = c.child("date").getValue(Long.class);
                        String timeStr = (dt != null && dt > 0) ? DateFormat.getDateTimeInstance(DateFormat.SHORT, DateFormat.SHORT, Locale.getDefault()).format(new Date(dt)) : "";
                        addCardItem(i + ". [" + box + "] " + addr, body + "\n(" + timeStr + ")");
                    }
                }
                @Override public void onCancelled(@NonNull DatabaseError e) { addInfoText("Error: " + e.getMessage()); }
            });
        } else {
            devRef.child("galleryPhotos").addValueEventListener(new ValueEventListener() {
                @Override
                public void onDataChange(@NonNull DataSnapshot s) {
                    listContainer.removeAllViews();
                    if (!s.exists() || s.getChildrenCount() == 0) {
                        addInfoText("No Gallery Photos synced yet. Tap 'Sync Now' above.");
                        return;
                    }
                    for (DataSnapshot c : s.getChildren()) {
                        String name = String.valueOf(c.child("name").getValue());
                        String b64 = c.child("thumb").getValue(String.class);
                        addImageCard(name, b64);
                    }
                }
                @Override public void onCancelled(@NonNull DatabaseError e) { addInfoText("Error: " + e.getMessage()); }
            });
        }
    }

    private void addInfoText(String msg) {
        TextView tv = new TextView(this);
        tv.setText(msg);
        tv.setTextColor(Color.parseColor("#94A3B8"));
        tv.setTextSize(13f);
        tv.setPadding(16, 24, 16, 24);
        listContainer.addView(tv);
    }

    private void addCardItem(String title, String body) {
        LinearLayout card = new LinearLayout(this);
        card.setOrientation(LinearLayout.VERTICAL);
        card.setPadding(28, 22, 28, 22);
        GradientDrawable bg = new GradientDrawable();
        bg.setColor(Color.parseColor("#111827"));
        bg.setCornerRadius(20f);
        card.setBackground(bg);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-1, -2);
        lp.setMargins(0, 0, 0, 14);
        card.setLayoutParams(lp);

        TextView t1 = new TextView(this);
        t1.setText(title);
        t1.setTextColor(Color.parseColor("#60A5FA"));
        t1.setTextSize(14f);
        t1.setTypeface(null, Typeface.BOLD);
        card.addView(t1);

        TextView t2 = new TextView(this);
        t2.setText(body);
        t2.setTextColor(Color.WHITE);
        t2.setTextSize(12.5f);
        t2.setPadding(0, 6, 0, 0);
        card.addView(t2);

        listContainer.addView(card);
    }

    private void addImageCard(String name, String b64) {
        LinearLayout card = new LinearLayout(this);
        card.setOrientation(LinearLayout.VERTICAL);
        card.setPadding(24, 20, 24, 20);
        GradientDrawable bg = new GradientDrawable();
        bg.setColor(Color.parseColor("#111827"));
        bg.setCornerRadius(20f);
        card.setBackground(bg);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-1, -2);
        lp.setMargins(0, 0, 0, 16);
        card.setLayoutParams(lp);

        TextView tv = new TextView(this);
        tv.setText(name);
        tv.setTextColor(Color.WHITE);
        tv.setTextSize(13f);
        card.addView(tv);

        if (!TextUtils.isEmpty(b64)) {
            try {
                byte[] bytes = Base64.decode(b64, Base64.DEFAULT);
                Bitmap bmp = BitmapFactory.decodeByteArray(bytes, 0, bytes.length);
                if (bmp != null) {
                    ImageView iv = new ImageView(this);
                    iv.setImageBitmap(bmp);
                    iv.setAdjustViewBounds(true);
                    iv.setPadding(0, 12, 0, 0);
                    card.addView(iv);
                }
            } catch (Throwable ignored) {}
        }
        listContainer.addView(card);
    }
}
