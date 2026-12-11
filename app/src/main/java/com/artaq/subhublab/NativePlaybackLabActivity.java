package com.artaq.subhublab;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.Intent;
import android.graphics.Color;
import android.graphics.drawable.GradientDrawable;
import android.net.Uri;
import android.os.Bundle;
import android.view.Gravity;
import android.view.View;
import android.view.WindowManager;
import android.widget.FrameLayout;
import android.widget.HorizontalScrollView;
import android.widget.LinearLayout;
import android.widget.TextView;
import androidx.media3.common.C;
import androidx.media3.common.Format;
import androidx.media3.common.MediaItem;
import androidx.media3.common.PlaybackException;
import androidx.media3.common.Player;
import androidx.media3.common.TrackSelectionOverride;
import androidx.media3.common.Tracks;
import androidx.media3.exoplayer.ExoPlayer;
import androidx.media3.exoplayer.DefaultRenderersFactory;
import androidx.media3.ui.PlayerView;
import androidx.media3.ui.AspectRatioFrameLayout;
import java.util.ArrayList;

/** Standalone lab implementation of the main player's visual conventions.
 * Only the bundled sample and user-selected local documents are supported. */
@androidx.media3.common.util.UnstableApi
public final class NativePlaybackLabActivity extends Activity {
    private static final int PANEL_2=Color.rgb(12,38,58),BORDER=Color.rgb(34,83,116);
    private static final int OPEN_VIDEO=901;
    private static final Uri SAMPLE=Uri.parse("asset:///lab_sample.mp4");
    private ExoPlayer player;
    private PlayerView screen;
    private FrameLayout root;
    private HorizontalScrollView quickStrip;
    private TextView status,subtitle,menuButton;
    private boolean rendered, resumePlaying, cc, menuOpen;
    private String error="",errorDetail="";
    private long resumePosition;
    private int resizeMode,subtitleSize=24,subtitlePosition=16,subtitleOpacity=65;
    private Uri source=SAMPLE;
    private int dp(float v){return Math.round(v*getResources().getDisplayMetrics().density);}
    private GradientDrawable round(int fill,int border,int radius){
        GradientDrawable d=new GradientDrawable();d.setColor(fill);d.setStroke(dp(1),border);d.setCornerRadius(dp(radius));return d;
    }
    private TextView chip(String label,Runnable action){
        TextView v=new TextView(this);v.setText(label);v.setTextColor(Color.WHITE);v.setTextSize(13);
        v.setGravity(Gravity.CENTER);v.setTextDirection(View.TEXT_DIRECTION_FIRST_STRONG_RTL);
        v.setPadding(dp(12),0,dp(12),0);v.setBackground(round(PANEL_2,BORDER,14));
        v.setOnClickListener(x->action.run());return v;
    }
    private FrameLayout.LayoutParams pos(int w,int h,int gravity,int left,int top,int right,int bottom){
        FrameLayout.LayoutParams p=new FrameLayout.LayoutParams(w,h,gravity);
        p.setMargins(dp(left),dp(top),dp(right),dp(bottom));return p;
    }
    @Override protected void onCreate(Bundle saved){
        super.onCreate(saved);
        if(saved!=null){
            resumePosition=saved.getLong("position",0);resumePlaying=saved.getBoolean("playing",false);
            String stored=saved.getString("source","");Uri u=Uri.parse(stored);
            if("content".equals(u.getScheme())||SAMPLE.equals(u))source=u;
            cc=saved.getBoolean("cc");resizeMode=saved.getInt("resize",0);
            subtitleSize=saved.getInt("size",24);subtitlePosition=saved.getInt("subtitlePosition",16);
            subtitleOpacity=saved.getInt("opacity",65);menuOpen=saved.getBoolean("menu");
        }
        getWindow().addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
        root=new FrameLayout(this);root.setBackgroundColor(Color.BLACK);setContentView(root);
        screen=new PlayerView(this);screen.setUseController(true);screen.setKeepScreenOn(true);
        root.addView(screen,new FrameLayout.LayoutParams(-1,-1));applyResizeMode();
        int gear=getResources().getIdentifier("exo_settings","id",getPackageName());
        View g=gear==0?null:screen.findViewById(gear);if(g!=null)g.setVisibility(View.GONE);
        subtitle=new TextView(this);subtitle.setText("هذه عينة لاختبار شكل الترجمة.");
        subtitle.setGravity(Gravity.CENTER);subtitle.setTextColor(Color.WHITE);
        subtitle.setPadding(dp(8),dp(4),dp(8),dp(4));
        root.addView(subtitle,pos(-2,-2,Gravity.BOTTOM|Gravity.CENTER_HORIZONTAL,12,0,12,0));
        root.addOnLayoutChangeListener((v,l,t,r,b,ol,ot,or,ob)->{if(b-t!=ob-ot)applySubtitle();});
        applySubtitle();
        TextView close=chip("×",this::finish);close.setTextSize(23);
        root.addView(close,pos(dp(44),dp(44),Gravity.TOP|Gravity.LEFT,10,10,0,0));
        menuButton=chip("⋮",this::toggleMenu);menuButton.setTextSize(25);
        menuButton.setBackground(round(0x77101823,0x664E718B,28));
        root.addView(menuButton,pos(dp(44),dp(44),Gravity.TOP|Gravity.RIGHT,0,10,10,0));
        quickStrip=new HorizontalScrollView(this);quickStrip.setHorizontalScrollBarEnabled(false);
        quickStrip.setFillViewport(false);quickStrip.setBackground(round(0xcc0b1725,0x884E718B,14));
        LinearLayout row=new LinearLayout(this);row.setGravity(Gravity.CENTER_VERTICAL);
        row.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);row.setPadding(dp(3),dp(3),dp(3),dp(3));
        quickStrip.addView(row,new FrameLayout.LayoutParams(-2,-2));
        addQuick(row,"CC",this::subtitleOptions);
        addQuick(row,"الصوت",()->chooseTrack(C.TRACK_TYPE_AUDIO));
        addQuick(row,"الجودة",()->chooseTrack(C.TRACK_TYPE_VIDEO));
        addQuick(row,"العرض",this::resizeOptions);
        addQuick(row,"المصدر",this::chooseSource);
        addQuick(row,"التشخيص",this::report);
        root.addView(quickStrip,pos(-1,dp(46),Gravity.TOP,10,60,10,0));
        quickStrip.setVisibility(menuOpen?View.VISIBLE:View.GONE);
        status=new TextView(this);status.setTextColor(0xff9bd6d8);status.setTextSize(12);
        status.setGravity(Gravity.CENTER);status.setPadding(dp(8),dp(5),dp(8),dp(5));
        status.setBackground(round(0xcc0b1725,0x884E718B,14));
        root.addView(status,pos(-2,-2,Gravity.TOP|Gravity.CENTER_HORIZONTAL,58,10,58,0));
        screen.setControllerVisibilityListener((PlayerView.ControllerVisibilityListener) visibility->{
            if(visibility!=View.VISIBLE&&!menuOpen&&player!=null&&player.isPlaying())status.setVisibility(View.GONE);
            else status.setVisibility(View.VISIBLE);
        });
        enterImmersive();
    }
    private void addQuick(LinearLayout row,String label,Runnable action){
        TextView v=chip(label,action);LinearLayout.LayoutParams p=new LinearLayout.LayoutParams(-2,dp(36));
        p.setMargins(dp(2),0,dp(2),0);row.addView(v,p);
    }
    private void enterImmersive(){
        getWindow().getDecorView().setSystemUiVisibility(View.SYSTEM_UI_FLAG_FULLSCREEN|View.SYSTEM_UI_FLAG_HIDE_NAVIGATION|
            View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY|View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN|View.SYSTEM_UI_FLAG_LAYOUT_HIDE_NAVIGATION|
            View.SYSTEM_UI_FLAG_LAYOUT_STABLE);
    }
    @Override public void onWindowFocusChanged(boolean focus){super.onWindowFocusChanged(focus);if(focus)enterImmersive();}
    private void toggleMenu(){menuOpen=!menuOpen;quickStrip.setVisibility(menuOpen?View.VISIBLE:View.GONE);if(menuOpen)status.setVisibility(View.VISIBLE);}
    @Override public void onBackPressed(){if(menuOpen)toggleMenu();else finish();}
    @Override protected void onStart(){
        super.onStart();rendered=false;error="";errorDetail="";
        DefaultRenderersFactory renderers=new DefaultRenderersFactory(this).setEnableDecoderFallback(true);
        player=new ExoPlayer.Builder(this,renderers).build();screen.setPlayer(player);
        player.setAudioAttributes(new androidx.media3.common.AudioAttributes.Builder()
            .setUsage(C.USAGE_MEDIA).setContentType(C.AUDIO_CONTENT_TYPE_MOVIE).build(),true);
        player.addListener(new Player.Listener(){
            @Override public void onPlaybackStateChanged(int state){refresh();}
            @Override public void onIsPlayingChanged(boolean playing){refresh();}
            @Override public void onRenderedFirstFrame(){rendered=true;refresh();}
            @Override public void onPlayerError(PlaybackException e){
                error=e.getErrorCodeName();StringBuilder details=new StringBuilder();
                Throwable t=e;for(int i=0;t!=null&&i<5;i++,t=t.getCause()){
                    if(i>0)details.append('\n');details.append(t.getClass().getSimpleName()).append(": ").append(String.valueOf(t.getMessage()));
                }
                errorDetail=details.length()>1600?details.substring(0,1600):details.toString();refresh();
            }
        });
        prepareSource(resumePosition,resumePlaying);
    }
    private void prepareSource(long position,boolean play){
        if(player==null)return;
        rendered=false;error="";errorDetail="";
        player.setTrackSelectionParameters(player.getTrackSelectionParameters().buildUpon()
            .clearOverridesOfType(C.TRACK_TYPE_AUDIO).clearOverridesOfType(C.TRACK_TYPE_VIDEO)
            .setTrackTypeDisabled(C.TRACK_TYPE_AUDIO,false).build());
        player.setMediaItem(MediaItem.fromUri(source),Math.max(0,position));player.prepare();
        player.setPlayWhenReady(play);refresh();
    }
    private void chooseSource(){
        new AlertDialog.Builder(this).setTitle("المصدر المحلي").setItems(new String[]{"عينة المختبر","اختيار فيديو من الجهاز"},(d,i)->{
            if(i==0){source=SAMPLE;resumePosition=0;resumePlaying=false;prepareSource(0,false);}
            else{
                Intent intent=new Intent(Intent.ACTION_OPEN_DOCUMENT);intent.addCategory(Intent.CATEGORY_OPENABLE);
                intent.setType("video/*");intent.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
                try{startActivityForResult(intent,OPEN_VIDEO);}catch(android.content.ActivityNotFoundException ex){
                    new AlertDialog.Builder(this).setMessage("لم يتوفر منتقي الملفات.").setPositiveButton("إغلاق",null).show();
                }
            }
        }).setNegativeButton("إغلاق",null).show();
    }
    @Override protected void onActivityResult(int request,int result,Intent data){
        super.onActivityResult(request,result,data);
        if(request!=OPEN_VIDEO||result!=RESULT_OK||data==null||data.getData()==null)return;
        Uri u=data.getData();if(!"content".equals(u.getScheme()))return;
        source=u;resumePosition=0;resumePlaying=false;prepareSource(0,false);
    }
    private void applyResizeMode(){
        if(screen==null)return;
        screen.setResizeMode(resizeMode==1?AspectRatioFrameLayout.RESIZE_MODE_FILL:
            resizeMode==2?AspectRatioFrameLayout.RESIZE_MODE_ZOOM:AspectRatioFrameLayout.RESIZE_MODE_FIT);
    }
    private void resizeOptions(){
        new AlertDialog.Builder(this).setTitle("طريقة العرض").setSingleChoiceItems(new String[]{"احتواء","ملء الشاشة","قص الأطراف"},resizeMode,(d,i)->{
            resizeMode=i;applyResizeMode();d.dismiss();
        }).setNegativeButton("إغلاق",null).show();
    }
    private void applySubtitle(){
        if(subtitle==null)return;
        subtitle.setVisibility(cc?View.VISIBLE:View.GONE);subtitle.setTextSize(subtitleSize);
        subtitle.setBackgroundColor(Color.argb(subtitleOpacity*255/100,0,0,0));
        FrameLayout.LayoutParams p=(FrameLayout.LayoutParams)subtitle.getLayoutParams();
        int margin=Math.max(dp(6),root.getHeight()*subtitlePosition/100);
        if(p.bottomMargin!=margin){p.bottomMargin=margin;subtitle.setLayoutParams(p);}
    }
    private void subtitleOptions(){
        LinearLayout panel=new LinearLayout(this);panel.setOrientation(LinearLayout.VERTICAL);
        panel.setPadding(dp(16),dp(6),dp(16),dp(6));
        android.widget.CheckBox preview=new android.widget.CheckBox(this);preview.setText("إظهار عينة الترجمة");
        preview.setChecked(cc);panel.addView(preview);preview.setOnCheckedChangeListener((v,checked)->{cc=checked;applySubtitle();});
        addSlider(panel,"حجم الخط",14,54,subtitleSize,v->{subtitleSize=v;applySubtitle();});
        addSlider(panel,"ارتفاع الترجمة",0,72,subtitlePosition,v->{subtitlePosition=v;applySubtitle();});
        addSlider(panel,"شفافية الخلفية",0,100,subtitleOpacity,v->{subtitleOpacity=v;applySubtitle();});
        new AlertDialog.Builder(this).setTitle("CC — معاينة الترجمة").setView(panel).setPositiveButton("إغلاق",null).show();
    }
    private interface IntChange{void accept(int value);}
    private void addSlider(LinearLayout panel,String name,int min,int max,int value,IntChange change){
        TextView caption=new TextView(this);caption.setText(name+": "+value);panel.addView(caption);
        android.widget.SeekBar seek=new android.widget.SeekBar(this);seek.setMax(max-min);seek.setProgress(value-min);panel.addView(seek);
        seek.setOnSeekBarChangeListener(new android.widget.SeekBar.OnSeekBarChangeListener(){
            public void onStartTrackingTouch(android.widget.SeekBar b){}
            public void onStopTrackingTouch(android.widget.SeekBar b){}
            public void onProgressChanged(android.widget.SeekBar b,int p,boolean user){int v=p+min;caption.setText(name+": "+v);change.accept(v);}
        });
    }
    private void chooseTrack(int type){
        if(player==null)return;
        final ExoPlayer current=player;final Uri opened=source;
        ArrayList<String> labels=new ArrayList<>();ArrayList<TrackSelectionOverride> choices=new ArrayList<>();
        labels.add("تلقائي");choices.add(null);int selected=0;
        for(Tracks.Group group:current.getCurrentTracks().getGroups()){
            if(group.getType()!=type)continue;
            for(int i=0;i<group.length;i++){
                if(!group.isTrackSupported(i))continue;
                Format f=group.getTrackFormat(i);
                String name=type==C.TRACK_TYPE_VIDEO?(f.height>0?f.height+"p":"مسار فيديو"):
                    (f.label!=null?f.label:f.language!=null?f.language:"مسار صوت "+(choices.size()));
                labels.add(name);choices.add(new TrackSelectionOverride(group.getMediaTrackGroup(),i));
                TrackSelectionOverride active=current.getTrackSelectionParameters().overrides.get(group.getMediaTrackGroup());
                if(active!=null&&active.trackIndices.size()==1&&active.trackIndices.contains(i))selected=choices.size()-1;
            }
        }
        if(choices.size()==1){
            new AlertDialog.Builder(this).setTitle(type==C.TRACK_TYPE_AUDIO?"الصوت":"الجودة")
                .setMessage("لا توجد مسارات قابلة للاختيار في المصدر الحالي.").setPositiveButton("إغلاق",null).show();return;
        }
        new AlertDialog.Builder(this).setTitle(type==C.TRACK_TYPE_AUDIO?"الصوت":"الجودة")
            .setSingleChoiceItems(labels.toArray(new String[0]),selected,(d,i)->{
                if(player!=current||!opened.equals(source)){d.dismiss();return;}
                androidx.media3.common.TrackSelectionParameters.Builder b=current.getTrackSelectionParameters().buildUpon().clearOverridesOfType(type);
                if(choices.get(i)!=null)b.addOverride(choices.get(i));
                current.setTrackSelectionParameters(b.build());d.dismiss();
            }).setNegativeButton("إغلاق",null).show();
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
    private void refresh(){if(status!=null){status.setText(phase()+" — "+(rendered?"ظهر أول إطار":"لم يظهر إطار بعد"));if(!error.isEmpty())status.setVisibility(View.VISIBLE);}}
    private void report(){
        if(player==null)return;
        long duration=player.getDuration(),position=player.getCurrentPosition();
        new AlertDialog.Builder(this).setTitle("تشخيص المشغّل الأصلي")
            .setMessage("المصدر: "+(SAMPLE.equals(source)?"عينة MP4 محلية":"ملف من الجهاز")+"\nالحالة: "+phase()+
                "\nأول إطار: "+(rendered?"ظهر":"لم يظهر")+
                "\nالمدة: "+(duration>=0?duration+" ms":"غير معروفة")+
                "\nالموضع: "+position+" ms"+
                "\nفك الترميز البديل: مفعّل"+(errorDetail.isEmpty()?"":"\nتفاصيل الخطأ: "+errorDetail))
            .setPositiveButton("إغلاق",null).show();
    }
    @Override protected void onSaveInstanceState(Bundle state){
        super.onSaveInstanceState(state);state.putString("source",source.toString());
        state.putLong("position",player==null?resumePosition:player.getCurrentPosition());
        state.putBoolean("playing",player==null?resumePlaying:player.getPlayWhenReady());
        state.putBoolean("cc",cc);state.putInt("resize",resizeMode);state.putInt("size",subtitleSize);
        state.putInt("subtitlePosition",subtitlePosition);state.putInt("opacity",subtitleOpacity);state.putBoolean("menu",menuOpen);
    }
    @Override protected void onStop(){
        if(player!=null){resumePosition=player.getCurrentPosition();resumePlaying=player.getPlayWhenReady();screen.setPlayer(null);player.release();player=null;}
        super.onStop();
    }
}
