package com.omnisave.android;

import android.Manifest;
import android.app.Activity;
import android.app.AlertDialog;
import android.content.*;
import android.content.pm.PackageManager;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.text.TextUtils;
import android.view.Gravity;
import android.view.View;
import android.view.inputmethod.InputMethodManager;
import android.content.ClipboardManager;
import android.content.ClipData;
import android.widget.*;
import com.yausername.youtubedl_android.YoutubeDL;
import com.yausername.youtubedl_android.YoutubeDLRequest;
import com.yausername.youtubedl_android.mapper.VideoInfo;

import java.util.Locale;

public class MainActivity extends Activity {
    private static final int CYAN=0xFF24D7F2, PURPLE=0xFF9B70FF, BG=0xFF070D25;
    private EditText urlInput;
    private TextView status, titlePreview, platformLabel;
    private ProgressBar progress;
    private RadioGroup qualityGroup;
    private Button analyzeButton, downloadButton;
    private String analyzedUrl="";
    private boolean engineReady=false;
    private final android.os.Handler main=new android.os.Handler(android.os.Looper.getMainLooper());
    private final BroadcastReceiver receiver=new BroadcastReceiver(){
        @Override public void onReceive(Context c, Intent i){
            if ("com.omnisave.android.DOWNLOAD_EVENT".equals(i.getAction())) {
                String message=i.getStringExtra("message");
                int p=i.getIntExtra("progress",-1);
                if(p>=0) progress.setProgress(p);
                if(message!=null) status.setText(message);
                if(i.getBooleanExtra("finished",false)){
                    downloadButton.setEnabled(true);
                    downloadButton.setText("بدء تنزيل جديد");
                    if(i.getBooleanExtra("success",false)) progress.setProgress(100);
                }
            }
        }
    };

    @Override public void onCreate(Bundle state){
        super.onCreate(state);
        getWindow().setStatusBarColor(BG);
        getWindow().setNavigationBarColor(BG);
        buildUi();
        IntentFilter f=new IntentFilter("com.omnisave.android.DOWNLOAD_EVENT");
        if(Build.VERSION.SDK_INT>=33) registerReceiver(receiver,f,Context.RECEIVER_NOT_EXPORTED);
        else registerReceiver(receiver,f);
        if(Build.VERSION.SDK_INT>=33 && checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS)!=PackageManager.PERMISSION_GRANTED)
            requestPermissions(new String[]{Manifest.permission.POST_NOTIFICATIONS},81);
        executorInit();
        handleShareIntent(getIntent());
    }

    private void executorInit(){
        new Thread(()->{
            try{
                YoutubeDL.getInstance().init(getApplication());
                com.yausername.ffmpeg.FFmpeg.getInstance().init(getApplication());
                engineReady=true;
                main.post(()->status.setText("المحرك جاهز • الصق رابطاً للبدء"));
            }catch(Exception e){
                main.post(()->status.setText("تعذر تهيئة المحرك: "+safe(e.getMessage())));
            }
        }).start();
    }

    private void buildUi(){
        ScrollView scroll=new ScrollView(this);
        LinearLayout page=new LinearLayout(this); page.setOrientation(1);
        page.setPadding(dp(20),dp(18),dp(20),dp(28));
        page.setBackgroundColor(BG); scroll.addView(page);
        LinearLayout header=new LinearLayout(this); header.setGravity(Gravity.CENTER_VERTICAL);
        TextView menu=txt("☰",25,0xFFB9C7FF,true); header.addView(menu);
        menu.setOnClickListener(v->showMenu());
        LinearLayout brand=new LinearLayout(this); brand.setOrientation(1); brand.setGravity(Gravity.CENTER);
        TextView name=txt("🐬  DOWNTOP",27,Color.WHITE,true); brand.addView(name);
        TextView sub=txt("تنزيل ذكي • سريع • مستقل",12,0xFF9BAAD5,false); brand.addView(sub);
        header.addView(brand,new LinearLayout.LayoutParams(0,-2,1));
        TextView settings=txt("⚙",25,0xFFB9C7FF,true); header.addView(settings);
        settings.setOnClickListener(v->showSettings());
        page.addView(header);
        TextView intro=txt("كل وسائطك في مكان واحد",17,0xFFE4EAFE,true);
        intro.setGravity(Gravity.CENTER); intro.setPadding(0,dp(22),0,dp(16)); page.addView(intro);
        LinearLayout inputCard=card(); inputCard.setOrientation(1); inputCard.setPadding(dp(14),dp(14),dp(14),dp(14));
        page.addView(inputCard,params(-1,-2,0,0,0,dp(12)));
        urlInput=new EditText(this); urlInput.setSingleLine(true); urlInput.setTextDirection(View.TEXT_DIRECTION_LTR);
        urlInput.setHint("الصق رابط YouTube أو Facebook أو TikTok");
        urlInput.setHintTextColor(0xFF8793B9); urlInput.setTextColor(Color.WHITE);
        urlInput.setSelectAllOnFocus(false); urlInput.setPadding(dp(12),dp(12),dp(12),dp(12));
        urlInput.setBackground(round(0xFF172344,dp(14),0xFF31507C,1));
        inputCard.addView(urlInput,params(-1,dp(54),0,0,0,dp(10)));
        LinearLayout inputActions=new LinearLayout(this); inputActions.setOrientation(0);
        Button paste=smallButton("لصق الرابط"); Button clear=smallButton("مسح");
        inputActions.addView(paste,new LinearLayout.LayoutParams(0,dp(44),1));
        inputActions.addView(clear,new LinearLayout.LayoutParams(0,dp(44),1));
        inputCard.addView(inputActions);
        paste.setOnClickListener(v->{ClipboardManager cm=(ClipboardManager)getSystemService(CLIPBOARD_SERVICE); if(cm!=null&&cm.hasPrimaryClip()){ClipData d=cm.getPrimaryClip(); if(d!=null&&d.getItemCount()>0) urlInput.setText(d.getItemAt(0).coerceToText(this));}});
        clear.setOnClickListener(v->{urlInput.setText(""); analyzedUrl=""; titlePreview.setText("لم يتم تحليل رابط بعد");});
        analyzeButton=gradientButton("تحليل الرابط");
        page.addView(analyzeButton,params(-1,dp(54),0,dp(12),0,dp(14)));
        analyzeButton.setOnClickListener(v->analyze());
        LinearLayout preview=card(); preview.setOrientation(1); preview.setPadding(dp(14),dp(12),dp(14),dp(12)); page.addView(preview,params(-1,-2,0,0,0,dp(12)));
        platformLabel=txt("AUTO ENGINE  •  AUTO DETECT",10,CYAN,true); preview.addView(platformLabel);
        titlePreview=txt("لم يتم تحليل رابط بعد",15,Color.WHITE,true); titlePreview.setPadding(0,dp(8),0,0); preview.addView(titlePreview);
        TextView qtitle=txt("اختر الصيغة والجودة",16,Color.WHITE,true); qtitle.setPadding(0,dp(20),0,dp(8)); page.addView(qtitle);
        qualityGroup=new RadioGroup(this); qualityGroup.setOrientation(1);
        addChoice("MP3 • صوت",1,false);
        addChoice("فيديو • أعلى جودة متاحة",2,true);
        addChoice("فيديو • جودة متوسطة (حتى 720p)",3,false);
        addChoice("فيديو • جودة منخفضة (حتى 480p)",4,false);
        LinearLayout qcard=card(); qcard.setOrientation(1); qcard.setPadding(dp(12),dp(8),dp(12),dp(8)); qcard.addView(qualityGroup); page.addView(qcard);
        LinearLayout metrics= new LinearLayout(this); metrics.setPadding(0,dp(14),0,dp(4));
        metrics.addView(metric("الحجم","يظهر بعد التحليل"),new LinearLayout.LayoutParams(0,-2,1));
        metrics.addView(metric("المحرك","تلقائي"),new LinearLayout.LayoutParams(0,-2,1));
        page.addView(metrics);
        downloadButton=gradientButton("⬇  بدء التنزيل");
        page.addView(downloadButton,params(-1,dp(56),0,dp(14),0,dp(10)));
        downloadButton.setOnClickListener(v->startDownload());
        progress=new ProgressBar(this,null,android.R.attr.progressBarStyleHorizontal); progress.setMax(100); progress.setProgress(0);
        page.addView(progress,params(-1,dp(8),0,dp(8),0,dp(8)));
        status=txt("جارٍ تهيئة محرك التنزيل...",13,0xFFB9C7E9,false); status.setGravity(Gravity.CENTER); status.setPadding(0,dp(8),0,dp(8)); page.addView(status);
        TextView footer=txt("التنزيل للمحتوى الذي تملك حق حفظه أو لديك إذن بتنزيله.",11,0xFF7F8CB4,false); footer.setGravity(Gravity.CENTER); footer.setPadding(0,dp(22),0,0); page.addView(footer);
        setContentView(scroll);
    }

    private void addChoice(String label,int id,boolean checked){
        RadioButton r=new RadioButton(this); r.setId(id); r.setText(label); r.setTextColor(0xFFE7ECFF); r.setTextSize(14); r.setButtonTintList(android.content.res.ColorStateList.valueOf(CYAN)); r.setPadding(dp(4),dp(7),dp(4),dp(7)); r.setChecked(checked); qualityGroup.addView(r);
    }
    private View metric(String label,String value){ LinearLayout box=card(); box.setOrientation(1); box.setPadding(dp(10),dp(10),dp(10),dp(10)); box.addView(txt(label,11,0xFF9AA8D0,false)); box.addView(txt(value,12,CYAN,true)); return box; }
    private LinearLayout card(){ LinearLayout l=new LinearLayout(this); l.setBackground(round(0xFF111D3A,dp(18),0xFF263F70,1)); return l; }
    private GradientDrawable round(int color,int radius,int stroke,int width){ GradientDrawable d=new GradientDrawable(); d.setColor(color); d.setCornerRadius(radius); d.setStroke(width,stroke); return d; }
    private Button smallButton(String s){ Button b=new Button(this); b.setText(s); b.setTextColor(Color.WHITE); b.setAllCaps(false); b.setBackground(round(0xFF24365E,dp(12),0xFF3A6592,1)); return b; }
    private Button gradientButton(String s){ Button b=new Button(this); b.setText(s); b.setTextColor(Color.WHITE); b.setTextSize(16); b.setTypeface(null,Typeface.BOLD); b.setAllCaps(false); GradientDrawable d=new GradientDrawable(GradientDrawable.Orientation.LEFT_RIGHT,new int[]{0xFF00BDEB,0xFF4565FF,0xFF9B50E8}); d.setCornerRadius(dp(18)); b.setBackground(d); return b; }
    private TextView txt(String s,int size,int color,boolean bold){ TextView t=new TextView(this); t.setText(s); t.setTextSize(size); t.setTextColor(color); if(bold)t.setTypeface(null,Typeface.BOLD); return t; }
    private LinearLayout.LayoutParams params(int w,int h,int l,int t,int r,int b){ LinearLayout.LayoutParams p=new LinearLayout.LayoutParams(w,h); p.setMargins(l,t,r,b); return p; }

    private void analyze(){
        final String url=urlInput.getText().toString().trim();
        if(!validUrl(url)){urlInput.setError("أدخل رابط HTTPS صحيحاً");return;}
        if(!engineReady){status.setText("المحرك لم يجهز بعد");return;}
        analyzeButton.setEnabled(false); status.setText("جارٍ تحليل الرابط واكتشاف المنصة...");
        analyzedUrl=url;
        new Thread(()->{
            try{
                VideoInfo info=YoutubeDL.getInstance().getInfo(url);
                String title=info==null?"تم التعرف على الرابط":info.getTitle();
                main.post(()->{titlePreview.setText(title==null?"تم التعرف على الرابط":title); platformLabel.setText(platform(url)+"  •  AUTO ROUTING"); status.setText("تم التحليل. اختر الجودة المناسبة."); analyzeButton.setEnabled(true);});
            }catch(Exception e){main.post(()->{status.setText("تعذر التحليل: "+safe(e.getMessage())); analyzeButton.setEnabled(true);});}
        }).start();
        ((InputMethodManager)getSystemService(INPUT_METHOD_SERVICE)).hideSoftInputFromWindow(urlInput.getWindowToken(),0);
    }

    private void startDownload(){
        String url=urlInput.getText().toString().trim();
        if(!validUrl(url)){urlInput.setError("أدخل رابطاً صحيحاً");return;}
        if(!engineReady){status.setText("انتظر تهيئة المحرك");return;}
        int choice=qualityGroup.getCheckedRadioButtonId();
        String mode=choice==1?"mp3":choice==3?"720":choice==4?"480":"best";
        Intent i=new Intent(this,DownloadService.class); i.putExtra("url",url); i.putExtra("mode",mode);
        try{if(Build.VERSION.SDK_INT>=26) startForegroundService(i); else startService(i);
            downloadButton.setEnabled(false); downloadButton.setText("جارٍ بدء التنزيل..."); progress.setProgress(0); status.setText("تم إرسال المهمة إلى مدير التنزيلات.");
        }catch(Exception e){downloadButton.setEnabled(true);status.setText("تعذر بدء التنزيل: "+safe(e.getMessage()));}
    }

    private boolean validUrl(String s){
        if(TextUtils.isEmpty(s))return false;
        try{Uri u=Uri.parse(s); String scheme=u.getScheme(); String host=u.getHost(); return ("https".equalsIgnoreCase(scheme)||"http".equalsIgnoreCase(scheme))&&host!=null&&!host.contains(" ");}
        catch(Exception e){return false;}
    }
    private String platform(String u){String h=Uri.parse(u).getHost(); if(h==null)return "رابط عام"; h=h.toLowerCase(Locale.ROOT); if(h.contains("youtube")||h.equals("youtu.be"))return "YOUTUBE"; if(h.contains("facebook")||h.equals("fb.watch"))return "FACEBOOK"; if(h.contains("tiktok"))return "TIKTOK"; return "SUPPORTED MEDIA";}
    private String safe(String s){return s==null?"خطأ غير معروف":s.length()>160?s.substring(0,160):s;}
    private void handleShareIntent(Intent i){if(i!=null&&Intent.ACTION_SEND.equals(i.getAction())){CharSequence x=i.getCharSequenceExtra(Intent.EXTRA_TEXT);if(x!=null)urlInput.setText(x.toString());}}
    private void showMenu(){new AlertDialog.Builder(this).setTitle("DOWNTOP").setItems(new String[]{"معلومات المطور","إعدادات التطبيق","سياسة الاستخدام"},(d,w)->{if(w==0)showAbout();else showSettings();}).show();}
    private void showAbout(){new AlertDialog.Builder(this).setTitle("حول DOWNTOP 🐬").setMessage("المطور: Servoo5000\nالبريد: Servoo5000@gmail.com\nالإصدار: 1.1.0\nرقم التحديث: 2\nمحرك الوسائط: yt-dlp Android + FFmpeg").setPositiveButton("إغلاق",null).show();}
    private void showSettings(){new AlertDialog.Builder(this).setTitle("إعدادات DOWNTOP").setMessage("مجلد الحفظ: Downloads/DOWNTOP\nالتنزيلات المتزامنة: 1 (للاستقرار)\nصوت اكتمال التنزيل: نغمة إشعار النظام\nيمكن التحكم بصوت الإشعارات من إعدادات Android > التطبيقات > DOWNTOP > الإشعارات.").setPositiveButton("حسناً",null).show();}

    @Override protected void onNewIntent(Intent i){super.onNewIntent(i);setIntent(i);handleShareIntent(i);}
    @Override protected void onDestroy(){try{unregisterReceiver(receiver);}catch(Exception ignored){} super.onDestroy();}
}
