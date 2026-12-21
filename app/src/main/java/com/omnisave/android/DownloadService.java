package com.omnisave.android;

import android.app.*;
import android.content.*;
import android.net.Uri;
import android.os.*;
import android.media.RingtoneManager;
import android.graphics.Color;
import com.yausername.youtubedl_android.YoutubeDL;
import com.yausername.youtubedl_android.YoutubeDLRequest;
import com.yausername.ffmpeg.FFmpeg;
import java.io.File;
import java.util.Locale;

public class DownloadService extends Service {
    private static final String CHANNEL_PROGRESS="downtop_progress";
    private static final String CHANNEL_DONE="downtop_complete";
    private static final int NOTIFICATION_ID=7102;
    private Thread worker;
    @Override public void onCreate(){super.onCreate();createChannels();}
    @Override public int onStartCommand(Intent intent,int flags,int startId){
        if(intent==null){stopSelf(startId);return START_NOT_STICKY;}
        startForeground(NOTIFICATION_ID,notification("DOWNTOP جاهز للتنزيل",0,false,CHANNEL_PROGRESS));
        String url=intent.getStringExtra("url"),mode=intent.getStringExtra("mode");
        if(worker!=null&&worker.isAlive()){event("هناك تنزيل قيد التنفيذ بالفعل",-1,false,false);return START_NOT_STICKY;}
        worker=new Thread(()->runDownload(url,mode,startId),"DOWNTOP-Download");
        worker.start();
        return START_NOT_STICKY;
    }
    private void runDownload(String url,String mode,int startId){
        try{
            YoutubeDL.getInstance().init(getApplication());
            FFmpeg.getInstance().init(getApplication());
            File dir=new File(Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS),"DOWNTOP");
            if(!dir.exists()&&!dir.mkdirs())throw new Exception("تعذر إنشاء Downloads/DOWNTOP");
            String template=new File(dir,"%(title).160B.%(id)s.%(ext)s").getAbsolutePath();
            YoutubeDLRequest req=new YoutubeDLRequest(url);
            req.addOption("-o",template); req.addOption("--no-playlist"); req.addOption("--newline");
            req.addOption("--no-mtime"); req.addOption("--restrict-filenames");
            if("mp3".equals(mode)){
                req.addOption("-x");req.addOption("--audio-format","mp3");req.addOption("--audio-quality","0");
            }else{
                String selector="bestvideo*+bestaudio/best";
                if("720".equals(mode))selector="bestvideo[height<=720]+bestaudio/best[height<=720]/best";
                if("480".equals(mode))selector="bestvideo[height<=480]+bestaudio/best[height<=480]/best";
                req.addOption("-f",selector);req.addOption("--merge-output-format","mp4");
            }
            event("بدأ التنزيل عبر محرك "+detect(url),0,false,false);
            YoutubeDL.getInstance().execute(req,(p,eta)->{
                int percent=Math.max(0,Math.min(100,(int)p));
                updateProgress(percent,eta);
            });
            File latest=latestFile(dir);
            String detail=latest==null?"تم التنزيل بنجاح":latest.getName()+" • "+formatSize(latest.length());
            complete(true,detail);
        }catch(Exception e){complete(false,"فشل التنزيل: "+safe(e.getMessage()));}
        finally{stopForeground(true);stopSelf(startId);}
    }
    private File latestFile(File dir){
        File[] files=dir.listFiles(); if(files==null)return null; File best=null;
        for(File f:files)if(f.isFile()&&(best==null||f.lastModified()>best.lastModified()))best=f;
        return best;
    }
    private void updateProgress(int p,long eta){
        String m="جارٍ التنزيل: "+p+"%";
        Notification n=notification(m,p,true,CHANNEL_PROGRESS);
        ((NotificationManager)getSystemService(NOTIFICATION_SERVICE)).notify(NOTIFICATION_ID,n);
        event(m,p,false,false);
    }
    private void complete(boolean success,String detail){
        String msg=success?"تم التحميل بنجاح 🐬":"تعذر إكمال التنزيل";
        Notification n=notification(msg+" • "+detail,100,false,CHANNEL_DONE);
        ((NotificationManager)getSystemService(NOTIFICATION_SERVICE)).notify(NOTIFICATION_ID+1,n);
        event(success?msg+" • "+detail:detail,success?100:0,true,success);
    }
    private void event(String message,int progress,boolean finished,boolean success){
        Intent i=new Intent("com.omnisave.android.DOWNLOAD_EVENT"); i.setPackage(getPackageName());
        i.putExtra("message",message);i.putExtra("progress",progress);i.putExtra("finished",finished);i.putExtra("success",success);sendBroadcast(i);
    }
    private Notification notification(String text,int progress,boolean ongoing,String channel){
        Intent open=new Intent(this,MainActivity.class);open.setFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP|Intent.FLAG_ACTIVITY_SINGLE_TOP);
        PendingIntent pi=PendingIntent.getActivity(this,0,open,PendingIntent.FLAG_UPDATE_CURRENT|(Build.VERSION.SDK_INT>=23?PendingIntent.FLAG_IMMUTABLE:0));
        Notification.Builder b=Build.VERSION.SDK_INT>=26?new Notification.Builder(this,channel):new Notification.Builder(this);
        b.setSmallIcon(android.R.drawable.stat_sys_download_done).setContentTitle("DOWNTOP 🐬").setContentText(text).setContentIntent(pi).setAutoCancel(!ongoing).setOngoing(ongoing).setOnlyAlertOnce(true);
        if(ongoing)b.setProgress(100,Math.max(0,progress),false);
        return b.build();
    }
    private void createChannels(){
        if(Build.VERSION.SDK_INT>=26){
            NotificationManager nm=(NotificationManager)getSystemService(NOTIFICATION_SERVICE);
            NotificationChannel p=new NotificationChannel(CHANNEL_PROGRESS,"التنزيلات الجارية",NotificationManager.IMPORTANCE_LOW);
            p.setDescription("حالة تقدم تنزيلات DOWNTOP");p.setShowBadge(false);nm.createNotificationChannel(p);
            NotificationChannel d=new NotificationChannel(CHANNEL_DONE,"اكتمال التنزيل",NotificationManager.IMPORTANCE_DEFAULT);
            d.setDescription("إشعار لطيف عند اكتمال تنزيل ملف");d.enableVibration(true);
            Uri sound=RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION);
            android.media.AudioAttributes aa=new android.media.AudioAttributes.Builder().setUsage(android.media.AudioAttributes.USAGE_NOTIFICATION).setContentType(android.media.AudioAttributes.CONTENT_TYPE_SONIFICATION).build();
            d.setSound(sound,aa);nm.createNotificationChannel(d);
        }
    }
    private String detect(String u){String h=Uri.parse(u).getHost();if(h==null)return "yt-dlp";h=h.toLowerCase(Locale.ROOT);if(h.contains("youtube")||h.contains("youtu.be"))return "YouTube";if(h.contains("facebook")||h.contains("fb.watch"))return "Facebook";if(h.contains("tiktok"))return "TikTok";return "yt-dlp";}
    private String formatSize(long n){if(n<1024)return n+" B";if(n<1048576)return String.format(Locale.US,"%.1f KB",n/1024d);return String.format(Locale.US,"%.2f MB",n/1048576d);}
    private String safe(String s){return s==null?"خطأ غير معروف":s.length()>180?s.substring(0,180):s;}
    @Override public IBinder onBind(Intent i){return null;}
}
