package com.omnisave.android;

import android.Manifest;
import android.app.Activity;
import android.os.Bundle;
import android.os.Environment;
import android.content.pm.PackageManager;
import android.graphics.Typeface;
import android.view.Gravity;
import android.view.View;
import android.widget.*;
import android.text.TextUtils;
import android.os.Build;
import android.content.Intent;
import android.net.Uri;
import android.provider.Settings;
import android.os.Handler;
import android.os.Looper;

import com.yausername.youtubedl_android.YoutubeDL;
import com.yausername.youtubedl_android.YoutubeDLRequest;
import com.yausername.youtubedl_android.mapper.VideoInfo;
import com.yausername.ffmpeg.FFmpeg;

import java.io.File;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class MainActivity extends Activity {
    private EditText urlInput;
    private RadioGroup formatGroup;
    private Button downloadButton;
    private TextView status;
    private ProgressBar progress;
    private final ExecutorService executor = Executors.newSingleThreadExecutor();
    private final Handler main = new Handler(Looper.getMainLooper());

    @Override public void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        buildUi();
        try {
            YoutubeDL.getInstance().init(getApplication());
            FFmpeg.getInstance().init(getApplication());
            status.setText("جاهز للتنزيل");
        } catch (Exception e) {
            status.setText("تعذر تهيئة محرك التنزيل: " + e.getMessage());
            downloadButton.setEnabled(false);
        }
    }

    private void buildUi() {
        ScrollView scroll = new ScrollView(this);
        LinearLayout page = new LinearLayout(this);
        page.setOrientation(LinearLayout.VERTICAL);
        page.setPadding(dp(22), dp(30), dp(22), dp(24));
        page.setGravity(Gravity.CENTER_HORIZONTAL);
        page.setBackgroundColor(0xFFF4F7F6);
        scroll.addView(page);

        TextView title = new TextView(this);
        title.setText("OmniSave");
        title.setTextSize(30);
        title.setTypeface(Typeface.DEFAULT, Typeface.BOLD);
        title.setTextColor(0xFF087F5B);
        page.addView(title);

        TextView subtitle = new TextView(this);
        subtitle.setText("تنزيل الفيديو والصوت إلى هاتفك");
        subtitle.setTextSize(16);
        subtitle.setTextColor(0xFF455A64);
        subtitle.setPadding(0, dp(6), 0, dp(24));
        page.addView(subtitle);

        urlInput = new EditText(this);
        urlInput.setSingleLine(true);
        urlInput.setTextDirection(View.TEXT_DIRECTION_LTR);
        urlInput.setHint("https://example.com/video");
        urlInput.setPadding(dp(12), dp(12), dp(12), dp(12));
        page.addView(urlInput, new LinearLayout.LayoutParams(-1, dp(54)));

        TextView choose = new TextView(this);
        choose.setText("صيغة الملف");
        choose.setTextSize(16);
        choose.setTypeface(null, Typeface.BOLD);
        choose.setTextColor(0xFF263238);
        choose.setPadding(0, dp(20), 0, dp(4));
        page.addView(choose);

        formatGroup = new RadioGroup(this);
        formatGroup.setOrientation(RadioGroup.VERTICAL);
        RadioButton mp4 = new RadioButton(this);
        mp4.setId(1); mp4.setText("فيديو MP4"); mp4.setChecked(true);
        RadioButton mp3 = new RadioButton(this);
        mp3.setId(2); mp3.setText("صوت MP3");
        formatGroup.addView(mp4); formatGroup.addView(mp3);
        page.addView(formatGroup);

        downloadButton = new Button(this);
        downloadButton.setText("بدء التنزيل");
        downloadButton.setTextColor(0xFFFFFFFF);
        downloadButton.setBackgroundTintList(android.content.res.ColorStateList.valueOf(0xFF087F5B));
        LinearLayout.LayoutParams bp = new LinearLayout.LayoutParams(-1, dp(52));
        bp.topMargin = dp(18);
        page.addView(downloadButton, bp);

        progress = new ProgressBar(this, null, android.R.attr.progressBarStyleHorizontal);
        progress.setMax(100); progress.setProgress(0);
        LinearLayout.LayoutParams pp = new LinearLayout.LayoutParams(-1, dp(8));
        pp.topMargin = dp(20);
        page.addView(progress, pp);

        status = new TextView(this);
        status.setText("تهيئة المحرك...");
        status.setTextSize(14);
        status.setTextColor(0xFF37474F);
        status.setPadding(0, dp(14), 0, dp(14));
        page.addView(status);

        TextView note = new TextView(this);
        note.setText("استخدمه فقط لتنزيل المحتوى الذي تملك حق تنزيله أو لديك إذن بتنزيله. قد لا تدعم بعض المواقع التنزيل.");
        note.setTextSize(12);
        note.setTextColor(0xFF607D8B);
        page.addView(note);

        setContentView(scroll);
        downloadButton.setOnClickListener(v -> startDownload());
    }

    private void startDownload() {
        final String url = urlInput.getText().toString().trim();
        if (TextUtils.isEmpty(url) || !(url.startsWith("https://") || url.startsWith("http://"))) {
            urlInput.setError("أدخل رابطًا صحيحًا يبدأ بـ http أو https");
            return;
        }
        if (Build.VERSION.SDK_INT <= 28 &&
                checkSelfPermission(Manifest.permission.WRITE_EXTERNAL_STORAGE) != PackageManager.PERMISSION_GRANTED) {
            requestPermissions(new String[]{Manifest.permission.WRITE_EXTERNAL_STORAGE}, 44);
            return;
        }

        final boolean audio = formatGroup.getCheckedRadioButtonId() == 2;
        downloadButton.setEnabled(false);
        progress.setProgress(0);
        status.setText("جارٍ تجهيز التنزيل...");
        executor.execute(() -> {
            try {
                File dir = new File(Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS), "OmniSave");
                if (!dir.exists() && !dir.mkdirs()) throw new Exception("تعذر إنشاء مجلد Downloads/OmniSave");
                YoutubeDLRequest request = new YoutubeDLRequest(url);
                request.addOption("-o", new File(dir, "%(title).180B.%(ext)s").getAbsolutePath());
                request.addOption("--no-playlist");
                request.addOption("--newline");
                if (audio) {
                    request.addOption("-x");
                    request.addOption("--audio-format", "mp3");
                    request.addOption("--audio-quality", "0");
                } else {
                    request.addOption("-f", "best[ext=mp4]/best");
                    request.addOption("--merge-output-format", "mp4");
                }
                YoutubeDL.getInstance().execute(request, (p, eta) -> main.post(() -> {
                    progress.setProgress((int)p);
                    status.setText("جارٍ التنزيل: " + (int)p + "%");
                }));
                main.post(() -> {
                    status.setText("اكتمل التنزيل — Downloads/OmniSave");
                    downloadButton.setEnabled(true);
                    progress.setProgress(100);
                });
            } catch (Exception e) {
                main.post(() -> {
                    status.setText("فشل التنزيل: " + e.getMessage());
                    downloadButton.setEnabled(true);
                });
            }
        });
    }

    private int dp(int value) { return (int)(value * getResources().getDisplayMetrics().density + 0.5f); }

    @Override protected void onDestroy() {
        executor.shutdownNow();
        super.onDestroy();
    }
}
