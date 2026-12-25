package com.mama.status;

import android.app.*;
import android.content.Intent;
import android.graphics.*;
import android.media.*;
import android.net.Uri;
import android.os.*;
import android.provider.Settings;
import android.util.Size;
import android.view.*;
import android.widget.*;
import java.io.File;
import java.nio.file.*;
import java.util.*;

public class MainActivity extends Activity {
    private LinearLayout list;
    private int generation;

    @Override protected void onCreate(Bundle b) {
        super.onCreate(b);
        list = new LinearLayout(this);
        list.setOrientation(LinearLayout.VERTICAL);
        list.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);
        list.setPadding(dp(16), 0, dp(16), dp(24));
        ScrollView scroll = new ScrollView(this);
        scroll.addView(list);
        LinearLayout page = new LinearLayout(this);
        page.setOrientation(LinearLayout.VERTICAL);
        page.setBackgroundColor(Color.rgb(12, 16, 20));
        TextView title = new TextView(this);
        title.setText("حالات ماما 🌸");
        title.setTextSize(28);
        title.setTypeface(Typeface.DEFAULT_BOLD);
        title.setTextColor(Color.WHITE);
        title.setGravity(Gravity.CENTER);
        title.setPadding(0, dp(20), 0, dp(20));
        title.setBackground(round(Color.rgb(12, 16, 20), 0));
        page.addView(title);
        page.addView(scroll, new LinearLayout.LayoutParams(-1, 0, 1));
        getWindow().setStatusBarColor(Color.rgb(12, 16, 20));
        setContentView(page);
    }

    @Override protected void onResume() {
        super.onResume();
        show();
    }

    private void show() {
        list.removeAllViews();
        final int current = ++generation;
        if (!Environment.isExternalStorageManager()) {
            text("اضغطي الزر، ثم فعّلي السماح، ثم ارجعي");
            list.addView(button("السماح", v -> startActivity(new Intent(
                    Settings.ACTION_MANAGE_APP_ALL_FILES_ACCESS_PERMISSION,
                    Uri.parse("package:" + getPackageName())))));
            return;
        }
        List<File> files = new ArrayList<>();
        File root = Environment.getExternalStorageDirectory();
        for (String dir : new String[]{
                "Android/media/com.whatsapp/WhatsApp/Media/.Statuses",
                "Android/media/com.whatsapp.w4b/WhatsApp Business/Media/.Statuses"}) {
            File[] found = new File(root, dir).listFiles();
            if (found == null) continue;
            for (File f : found)
                if (isVideo(f) || f.getName().endsWith(".jpg")) files.add(f);
        }
        files.sort((a, c) -> Long.compare(c.lastModified(), a.lastModified()));
        list.addView(button("تحديث", v -> show()));
        if (files.isEmpty()) text("لا توجد حالات. افتحي WhatsApp وشاهدي الحالات ثم ارجعي");

        List<ImageView> images = new ArrayList<>();
        for (File f : files) {
            LinearLayout card = new LinearLayout(this);
            card.setOrientation(LinearLayout.VERTICAL);
            card.setPadding(dp(10), dp(10), dp(10), 0);
            card.setBackground(round(Color.rgb(28, 34, 39), 24));
            card.setElevation(dp(3));

            FrameLayout frame = new FrameLayout(this);
            frame.setBackground(round(Color.rgb(45, 52, 58), 18));
            frame.setClipToOutline(true);
            ImageView img = new ImageView(this);
            img.setScaleType(ImageView.ScaleType.CENTER_CROP);
            frame.addView(img, new FrameLayout.LayoutParams(-1, -1));
            if (isVideo(f)) {
                TextView play = new TextView(this);
                play.setText("▶");
                play.setTextSize(32);
                play.setTextColor(Color.WHITE);
                play.setGravity(Gravity.CENTER);
                play.setBackground(round(0x99000000, 40));
                frame.addView(play, new FrameLayout.LayoutParams(dp(80), dp(80), Gravity.CENTER));
            }
            frame.setOnClickListener(v -> preview(f));
            card.addView(frame, new LinearLayout.LayoutParams(-1, dp(320)));
            images.add(img);

            Button save = button("", null);
            mark(save, target(f).exists());
            save.setOnClickListener(v -> save(f, save));
            card.addView(save);

            LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(-1, -2);
            p.setMargins(0, dp(16), 0, 0);
            list.addView(card, p);
        }
        new Thread(() -> {
            for (int i = 0; i < files.size() && current == generation; i++) {
                try {
                    File f = files.get(i);
                    Size size = new Size(720, 720);
                    Bitmap bmp = isVideo(f)
                            ? ThumbnailUtils.createVideoThumbnail(f, size, null)
                            : ThumbnailUtils.createImageThumbnail(f, size, null);
                    ImageView img = images.get(i);
                    runOnUiThread(() -> img.setImageBitmap(bmp));
                } catch (Exception ignored) { }
            }
        }).start();
    }

    private boolean isVideo(File f) { return f.getName().endsWith(".mp4"); }

    private File target(File f) {
        String type = isVideo(f) ? Environment.DIRECTORY_MOVIES : Environment.DIRECTORY_PICTURES;
        return new File(Environment.getExternalStoragePublicDirectory(type), "Statuses/" + f.getName());
    }

    private void save(File f, Button b) {
        try {
            File out = target(f);
            out.getParentFile().mkdirs();
            Files.copy(f.toPath(), out.toPath(), StandardCopyOption.REPLACE_EXISTING);
            MediaScannerConnection.scanFile(this, new String[]{out.getPath()}, null, null);
            mark(b, true);
            Toast.makeText(this, "تم الحفظ في معرض الصور", Toast.LENGTH_LONG).show();
        } catch (Exception e) {
            Toast.makeText(this, "لم يتم الحفظ، حاولي مرة أخرى", Toast.LENGTH_LONG).show();
        }
    }

    private void mark(Button b, boolean saved) {
        b.setText(saved ? "✓ محفوظة" : "⬇ حفظ");
        b.setBackground(round(saved ? Color.rgb(110, 120, 116) : Color.rgb(0, 125, 90), 40));
    }

    private void preview(File f) {
        Dialog d = new Dialog(this, android.R.style.Theme_Black_NoTitleBar_Fullscreen);
        FrameLayout box = new FrameLayout(this);
        if (isVideo(f)) {
            VideoView video = new VideoView(this);
            video.setVideoPath(f.getPath());
            box.addView(video, new FrameLayout.LayoutParams(-1, -1, Gravity.CENTER));
            video.start();
        } else {
            ImageView img = new ImageView(this);
            img.setImageURI(Uri.fromFile(f));
            box.addView(img);
        }
        box.addView(button("✕ رجوع", v -> d.dismiss()),
                new FrameLayout.LayoutParams(-1, -2, Gravity.BOTTOM));
        d.setContentView(box);
        d.show();
    }

    private Button button(String label, View.OnClickListener action) {
        Button b = new Button(this);
        b.setText(label);
        b.setTextSize(28);
        b.setTextColor(Color.WHITE);
        b.setBackground(round(Color.rgb(7, 94, 84), 40));
        b.setStateListAnimator(null);
        b.setPadding(dp(12), dp(16), dp(12), dp(16));
        b.setOnClickListener(action);
        LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(-1, -2);
        p.setMargins(0, dp(10), 0, dp(10));
        b.setLayoutParams(p);
        return b;
    }

    private void text(String s) {
        TextView t = new TextView(this);
        t.setText(s);
        t.setTextSize(24);
        t.setGravity(Gravity.CENTER);
        t.setTextColor(Color.rgb(235, 238, 240));
        t.setPadding(0, dp(32), 0, dp(16));
        list.addView(t);
    }

    private int dp(int v) { return Math.round(v * getResources().getDisplayMetrics().density); }

    private android.graphics.drawable.GradientDrawable round(int color, int radius) {
        android.graphics.drawable.GradientDrawable d = new android.graphics.drawable.GradientDrawable();
        d.setColor(color);
        d.setCornerRadius(dp(radius));
        return d;
    }
}
