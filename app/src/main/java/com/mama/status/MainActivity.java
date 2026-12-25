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
        list.setPadding(32, 32, 32, 32);
        ScrollView scroll = new ScrollView(this);
        scroll.addView(list);
        setContentView(scroll);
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
            ImageView img = new ImageView(this);
            img.setScaleType(ImageView.ScaleType.FIT_CENTER);
            img.setOnClickListener(v -> preview(f));
            list.addView(img, new LinearLayout.LayoutParams(-1, 700));
            images.add(img);
            if (isVideo(f)) text("▶ فيديو (اضغطي على الصورة لمشاهدته)");
            Button save = button("", null);
            mark(save, target(f).exists());
            save.setOnClickListener(v -> save(f, save));
            list.addView(save);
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
        b.setBackgroundColor(saved ? Color.GRAY : Color.rgb(0, 110, 70));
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
        b.setBackgroundColor(Color.rgb(0, 80, 140));
        b.setPadding(24, 36, 24, 36);
        b.setOnClickListener(action);
        LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(-1, -2);
        p.setMargins(0, 8, 0, 48);
        b.setLayoutParams(p);
        return b;
    }

    private void text(String s) {
        TextView t = new TextView(this);
        t.setText(s);
        t.setTextSize(24);
        t.setGravity(Gravity.CENTER);
        list.addView(t);
    }
}
