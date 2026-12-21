package com.omnisave.android;

import com.yausername.youtubedl_android.YoutubeDLRequest;
import java.util.ArrayList;
import java.util.List;

/** Three real extraction strategies: native site extractor, native best-format fallback,
 * then yt-dlp generic extractor. These are fallback strategies over the bundled yt-dlp
 * engine, not three separately bundled third-party engines. */
public final class PlatformEngineRouter {
    public static final class Attempt {
        public final String label;
        public final YoutubeDLRequest request;
        Attempt(String label, YoutubeDLRequest request){this.label=label;this.request=request;}
    }
    private PlatformEngineRouter(){}

    public static List<Attempt> build(String url,String mode,String output){
        List<Attempt> out=new ArrayList<>();
        String selected=format(mode);
        out.add(new Attempt("مستخرج المنصة",request(url,output,selected,false,mode)));
        out.add(new Attempt("بديل الجودة",request(url,output,"best",false,mode)));
        out.add(new Attempt("المستخرج العام الاحتياطي",request(url,output,"best",true,mode)));
        return out;
    }
    private static YoutubeDLRequest request(String url,String output,String selector,boolean generic,String mode){
        YoutubeDLRequest r=new YoutubeDLRequest(url);
        r.addOption("-o",output); r.addOption("--no-playlist"); r.addOption("--newline");
        r.addOption("--no-mtime"); r.addOption("--restrict-filenames");
        if(generic)r.addOption("--force-generic-extractor");
        if("mp3".equals(mode)){
            r.addOption("-x");r.addOption("--audio-format","mp3");r.addOption("--audio-quality","0");
        }else{
            r.addOption("-f",selector);
            r.addOption("--merge-output-format","mp4");
        }
        return r;
    }
    private static String format(String mode){
        if("720".equals(mode))return "bestvideo[height<=720]+bestaudio/best[height<=720]/best";
        if("480".equals(mode))return "bestvideo[height<=480]+bestaudio/best[height<=480]/best";
        return "bestvideo*+bestaudio/best";
    }
}
