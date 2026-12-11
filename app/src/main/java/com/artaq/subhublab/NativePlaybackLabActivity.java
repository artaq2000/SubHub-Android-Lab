package com.artaq.subhublab;

import android.app.Activity;
import android.app.AlertDialog;
import android.os.Bundle;
import android.graphics.Color;
import android.view.Gravity;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.TextView;
import androidx.media3.common.MediaItem;
import androidx.media3.common.PlaybackException;
import androidx.media3.common.Player;
import androidx.media3.exoplayer.ExoPlayer;
import androidx.media3.exoplayer.DefaultRenderersFactory;
import androidx.media3.ui.PlayerView;

/** Isolated native playback test with a bundled, original three-second MP4.
 * No site navigation, stream discovery, credentials or production integration. */
@androidx.media3.common.util.UnstableApi
public final class NativePlaybackLabActivity extends Activity {
    private ExoPlayer player;
    private PlayerView screen;
    private TextView status;
    private boolean rendered;
    private String error="", errorDetail="";
    private long resumePosition;
    private int dp(float v){return Math.round(v*getResources().getDisplayMetrics().density);}
    private Button button(String text,Runnable action){
        Button b=new Button(this);b.setText(text);b.setAllCaps(false);b.setTextSize(13);
        b.setOnClickListener(v->action.run());return b;
    }
    @Override protected void onCreate(Bundle saved){
        super.onCreate(saved);
        if(saved!=null)resumePosition=saved.getLong("position",0);
        LinearLayout root=new LinearLayout(this);root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding(dp(6),dp(6),dp(6),dp(6));root.setBackgroundColor(0xff111922);
        setContentView(root);
        TextView title=new TextView(this);title.setText("اختبار مشغّل Media3 — عينة محلية");title.setTextColor(Color.WHITE);
        title.setGravity(Gravity.CENTER);title.setTextSize(16);root.addView(title);
        screen=new PlayerView(this);root.addView(screen,new LinearLayout.LayoutParams(-1,0,1));
        status=new TextView(this);status.setTextColor(0xff9bd6d8);status.setTextSize(14);
        status.setPadding(dp(8),dp(8),dp(8),dp(8));root.addView(status);
        LinearLayout tools=new LinearLayout(this);root.addView(tools);
        for(Button b:new Button[]{button("تشغيل / إيقاف",this::toggle),button("التشخيص",this::report),button("إغلاق",this::finish)})
            tools.addView(b,new LinearLayout.LayoutParams(0,dp(48),1));
    }
    @Override protected void onStart(){
        super.onStart();
        rendered=false;error="";errorDetail="";
        DefaultRenderersFactory renderers=new DefaultRenderersFactory(this).setEnableDecoderFallback(true);
        player=new ExoPlayer.Builder(this,renderers).build();screen.setPlayer(player);
        screen.setKeepScreenOn(true);
        player.addListener(new Player.Listener(){
            @Override public void onPlaybackStateChanged(int state){refresh();}
            @Override public void onIsPlayingChanged(boolean playing){refresh();}
            @Override public void onRenderedFirstFrame(){rendered=true;refresh();}
            @Override public void onPlayerError(PlaybackException e){
                error=e.getErrorCodeName();StringBuilder details=new StringBuilder();
                Throwable t=e;for(int i=0;t!=null&&i<5;i++,t=t.getCause()){
                    if(i>0)details.append("\n");details.append(t.getClass().getSimpleName()).append(": ").append(String.valueOf(t.getMessage()));
                }
                errorDetail=details.length()>1600?details.substring(0,1600):details.toString();refresh();
            }
        });
        player.setMediaItem(MediaItem.fromUri("asset:///lab_sample.mp4"));
        player.seekTo(resumePosition);
        player.prepare();refresh();
    }
    private void toggle(){
        if(player==null)return;
        if(player.isPlaying()){player.pause();return;}
        if(player.getPlaybackState()==Player.STATE_ENDED)player.seekTo(0);
        if(player.getPlayerError()!=null){error="";errorDetail="";rendered=false;player.prepare();}
        player.play();
    }
    private String phase(){
        if(player==null)return "غير متاح";
        if(!error.isEmpty())return "خطأ: "+error;
        if(player.isPlaying())return "يعمل";
        switch(player.getPlaybackState()){
            case Player.STATE_BUFFERING:return "جارٍ التحميل";
            case Player.STATE_READY:return "جاهز أو متوقف مؤقتاً";
            case Player.STATE_ENDED:return "انتهى";
            default:return "لم يبدأ";
        }
    }
    private void refresh(){if(status!=null)status.setText(phase()+" — "+(rendered?"ظهر أول إطار":"لم يظهر إطار بعد"));}
    private void report(){
        if(player==null)return;
        long duration=player.getDuration(),position=player.getCurrentPosition();
        new AlertDialog.Builder(this).setTitle("تشخيص المشغّل الأصلي")
            .setMessage("المصدر: MP4 محلي مولّد للمختبر\nالحالة: "+phase()+
                "\nأول إطار: "+(rendered?"ظهر":"لم يظهر")+
                "\nالمدة: "+(duration>=0?duration+" ms":"غير معروفة")+
                "\nالموضع: "+position+" ms"+
                "\nفك الترميز البديل: مفعّل"+(errorDetail.isEmpty()?"":"\nتفاصيل الخطأ: "+errorDetail)+
                "\nلا يجري الاتصال بأي موقع خارجي في هذا الاختبار.")
            .setPositiveButton("إغلاق",null).show();
    }
    @Override protected void onSaveInstanceState(Bundle state){
        super.onSaveInstanceState(state);
        state.putLong("position",player==null?resumePosition:player.getCurrentPosition());
    }
    @Override protected void onStop(){
        if(player!=null){resumePosition=player.getCurrentPosition();screen.setPlayer(null);player.release();player=null;}
        super.onStop();
    }
}
