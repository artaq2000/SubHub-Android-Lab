package com.artaq.subhublab;

import android.app.Activity;
import android.app.Dialog;
import android.os.Bundle;
import android.content.res.Configuration;
import android.graphics.*;
import android.graphics.drawable.GradientDrawable;
import android.text.*;
import android.text.style.BackgroundColorSpan;
import android.util.TypedValue;
import android.view.*;
import android.view.inputmethod.InputMethodManager;
import android.widget.*;
import java.util.*;

/** Standalone sample screen. No production playback, account, or network code. */
public final class FloatingWindowsLabActivity extends Activity {
    private static final int BG=0xff111922,PANEL=0xff192737,CHIP=0xff233448,EDGE=0xff52677d,INK=0xffe8eff8,GREEN=0xff176044,RED=0xff842c35;
    private static final String[] SAMPLES={"لا، أبداً!","مع (أحمد علي)!","وقال «فيجاي سالغاونكار» اليوم.","♪ أحبك يا حبيبي ♪","أَحْمَد عَلِيّ عاد","أنت تريد أن تذهب الآن.","هذا كلام غير مفيد الآن","Don't remove (John)!"};
    private static final String[] IDS={"paren","quote","diacritics","symbols"};
    private static final String[] LABELS={"أقواس","تنصيص","تشكيل","رموز"};
    private static final String[] SIGNS={"؟","!","…","،",".","-","؛",":"};
    private static final String[] FORMS={"\ufe76","\ufe78","\ufe7a","\ufe7e","\ufe7c","\ufe70","\ufe72","\ufe74"};
    private static final String[] MARK_NAMES={"فتحة","ضمة","كسرة","سكون","شدة","تنوين فتح","تنوين ضم","تنوين كسر"};
    private static final int GAP=4, CELL=48, RAIL=32;
    private String[] cues=SAMPLES.clone();
    private long[] times=LabTimeline.initial(cues.length);
    private final ArrayDeque<long[]> historyTimes=new ArrayDeque<>();
    private boolean timelineLocked;
    private FrameLayout videoPane;
    private View timelineBar,timelineTrack,timelineSeek;
    private TimelineStrip timelineStrip;
    private TextView lockChip;
    private int cue=0,first=-1,last=-1,letter=-1,mode=0,sortPick=-1;
    private boolean landscape,settings,sorting,rangePicking,symbolBefore,writingDelete,internal,quickRange;
    private int gridWidth=-1;private Dialog activeDialog;
    private static final String SHOW_DELETE_NOTICE="show_whole_line_delete_notice";
    private boolean hideDeleteNoticeDraft;
    private String group="",pendingMark="",draft="",deleteDraft;
    private ArrayList<String> orderDraft;
    private final ArrayDeque<String[]> history=new ArrayDeque<>();
    private final ArrayDeque<int[]> historySelection=new ArrayDeque<>();
    private final ArrayDeque<String> draftUndo=new ArrayDeque<>();
    private FrameLayout stage,window;
    private LinearLayout body,bar,inside,controlRail,fixedControls;
    private boolean automaticHeight=true;
    private String drawnPanel="";
    private final ArrayList<Integer> restoreHorizontal=new ArrayList<>();
    private int drawnStrip;
    private View gestureSurface;private TextView moveButton;private boolean unlocked;private ScrollView windowScroll;
    private TextView subtitle,status,number,emptyUndo;
    private EditText input,inlineInput;
    private LinearLayout mediaPane,cueList;
    private ScrollView cueScroll;
    private TextView timeLabel,timelineCue;
    private int maxRootHeight;
    private boolean inlineKeyboardSeen;
    private int inlineAfterDelete=-1;
    private int wantedW,wantedH,wantedX,wantedY;
    private String arabic(int n){StringBuilder out=new StringBuilder();for(char c:Integer.toString(n).toCharArray())out.append((char)(c-'0' + '٠'));return out.toString();}
    private int restoredA=-1,restoredB=-1;
    private int dp(float n){return Math.round(n*getResources().getDisplayMetrics().density);}
    private GradientDrawable bg(int color,int edge,int radius){GradientDrawable d=new GradientDrawable();d.setColor(color);d.setStroke(dp(1),edge);d.setCornerRadius(dp(radius));return d;}
    private LinearLayout col(){LinearLayout v=new LinearLayout(this);v.setOrientation(LinearLayout.VERTICAL);return v;}
    private LinearLayout row(){LinearLayout v=new LinearLayout(this);v.setOrientation(LinearLayout.HORIZONTAL);v.setGravity(Gravity.RIGHT|Gravity.CENTER_VERTICAL);v.setLayoutDirection(View.LAYOUT_DIRECTION_LTR);v.setBaselineAligned(false);return v;}
    private TextView chip(String label,int color,Runnable run){
        TextView t=new TextView(this);t.setText(label);t.setTextColor(INK);t.setTextSize(13);t.setGravity(Gravity.CENTER);t.setMaxLines(2);t.setPadding(dp(3),0,dp(3),0);t.setBackground(bg(color,EDGE,7));t.setFocusable(false);
        t.setContentDescription(label);if(run!=null)t.setOnClickListener(v->run.run());return t;
    }
    private void enabled(View v,boolean on){v.setEnabled(on);v.setAlpha(on?1f:.45f);}
    private void add(LinearLayout row,View v,int width,int height){
        LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(dp(width),dp(height));if(row.getChildCount()>0)lp.rightMargin=dp(4);row.addView(v,0,lp);
    }
    private void strip(LinearLayout parent,List<? extends View> views,int width){stripPixels(parent,views,dp(width));}
    private void stripPixels(LinearLayout parent,List<? extends View> views,int width){stripPixels(parent,views,width,false);}
    private void stripPixels(LinearLayout parent,List<? extends View> views,int width,boolean indicator){
        HorizontalScrollView sc=new HorizontalScrollView(this);sc.setFillViewport(true);sc.setHorizontalScrollBarEnabled(false);sc.setLayoutDirection(View.LAYOUT_DIRECTION_LTR);
        LinearLayout r=row();
        for(View v:views){LinearLayout.LayoutParams cell=new LinearLayout.LayoutParams(width,dp(CELL));if(r.getChildCount()>0)cell.rightMargin=dp(GAP);r.addView(v,0,cell);}
        sc.addView(r,new FrameLayout.LayoutParams(-2,-1));
        LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(-1,dp(CELL));if(parent.getChildCount()>0)lp.topMargin=dp(GAP);parent.addView(sc,lp);
        if(indicator&&views.size()*width+Math.max(0,views.size()-1)*dp(GAP)>contentWidth()){
            View track=new View(this){final Paint pen=new Paint(Paint.ANTI_ALIAS_FLAG);@Override protected void onDraw(Canvas c){int total=r.getWidth(),visible=sc.getWidth();if(total<=visible||visible<=0)return;float w=getWidth(),h=getHeight();pen.setColor(0xff304353);c.drawRoundRect(0,0,w,h,h/2,h/2,pen);float thumb=w*visible/total,x=(w-thumb)*sc.getScrollX()/Math.max(1,total-visible);pen.setColor(0xff83cbd3);c.drawRoundRect(x,0,x+thumb,h,h/2,h/2,pen);}};
            LinearLayout.LayoutParams tp=new LinearLayout.LayoutParams(-1,dp(3));tp.topMargin=dp(2);parent.addView(track,tp);sc.setOnScrollChangeListener((v,x,y,ox,oy)->track.invalidate());sc.addOnLayoutChangeListener((v,l,t,rr,b,ol,ot,or,ob)->track.invalidate());
        }
        final int index=drawnStrip++;final int offset=index<restoreHorizontal.size()?restoreHorizontal.get(index):0;
        sc.addOnLayoutChangeListener(new View.OnLayoutChangeListener(){
            public void onLayoutChange(View v,int l,int t,int rr,int b,int ol,int ot,int or,int ob){
                if(sc.getWidth()<=0||r.getWidth()<=0)return;
                sc.removeOnLayoutChangeListener(this);
                sc.scrollTo(Math.max(0,r.getWidth()-sc.getWidth()-offset),0);
            }
        });
    }
    private void say(String text){status.setText(text);}
    private String key(String name){return WordToolLayout.key(name,landscape);}
    private ArrayList<String> order(){
        if(orderDraft!=null)return new ArrayList<>(orderDraft);
        return WordToolLayout.visibleOrder(getPreferences(MODE_PRIVATE).getString(key("order"),""),IDS);
    }
    private String label(String id){int i=Arrays.asList(IDS).indexOf(id);return i<0?id:LABELS[i];}
    private void beginSettings(){if(orderDraft==null)orderDraft=order();settings=sorting=true;sortPick=-1;unlocked=false;clearStatus();}
    private void discardSettings(){orderDraft=null;sorting=false;settings=false;sortPick=-1;clearStatus();}
    private void clearStatus(){if(status!=null)say("المس كلمة فوق الفيديو أو نصاً من القائمة.");}
    @Override protected void onCreate(Bundle b){
        super.onCreate(b);landscape=getResources().getConfiguration().orientation==Configuration.ORIENTATION_LANDSCAPE;
        getWindow().setSoftInputMode(WindowManager.LayoutParams.SOFT_INPUT_ADJUST_RESIZE|WindowManager.LayoutParams.SOFT_INPUT_STATE_ALWAYS_HIDDEN);
        loadAddedForms();timelineLocked=getPreferences(MODE_PRIVATE).getBoolean("timeline_locked",false);symbolBefore=getPreferences(MODE_PRIVATE).getBoolean("symbol_before",false);
        if(b!=null){
            Bundle forms=b.getBundle("forms");if(forms!=null)for(String k:forms.keySet()){ArrayList<String> v=forms.getStringArrayList(k);if(v!=null)addedForms.put(k,v);}
            String[] a=b.getStringArray("cues");if(a!=null)cues=a;times=LabTimeline.restore(b.getLongArray("times"),cues.length);
            cue=Math.max(0,Math.min(cues.length-1,b.getInt("cue")));mode=b.getInt("mode");first=b.getInt("first",-1);last=b.getInt("last",-1);
            group=b.getString("group","");hideDeleteNoticeDraft=b.getBoolean("hideDeleteNoticeDraft");deleteDraft=null;letter=b.getInt("letter",-1);draft=b.getString("draft","");writingDelete=false;
            pendingMark=b.getString("pendingMark","");rangePicking=b.getBoolean("rangePicking");quickRange=b.getBoolean("quickRange");symbolBefore=b.getBoolean("symbolBefore");
            inlineAfterDelete=b.getInt("inlineAfterDelete",-1);restoredA=b.getInt("a",-1);restoredB=b.getInt("b",-1);ArrayList<String> u=b.getStringArrayList("draftUndo");if(u!=null)draftUndo.addAll(u);
            int hn=b.getInt("historySize");for(int i=0;i<hn;i++){String[] h=b.getStringArray("h"+i);if(h!=null){history.add(h);historyTimes.add(LabTimeline.restore(b.getLongArray("ht"+i),h.length));int[] selection=b.getIntArray("hs"+i);historySelection.add(selection!=null&&selection.length==3?selection:new int[]{cue,first,last});}}
        }
        LinearLayout root=col();root.setBackgroundColor(BG);root.setPadding(dp(6),dp(4),dp(6),dp(4));root.setFocusableInTouchMode(true);setContentView(root);
        LinearLayout nav=row();nav.addView(chip("SubHub Lab 1.30 — المحرر",PANEL,null),new LinearLayout.LayoutParams(0,dp(40),1));nav.addView(chip("المختبرات",CHIP,this::onBackPressed),new LinearLayout.LayoutParams(dp(82),dp(40)));TextView menu=chip("⋮",CHIP,this::showMainMenu);menu.setTextSize(23);menu.setContentDescription("إعدادات النوافذ والتراجع");LinearLayout.LayoutParams menuLp=new LinearLayout.LayoutParams(dp(36),dp(40));menuLp.leftMargin=dp(GAP);nav.addView(menu,menuLp);root.addView(nav);
        stage=new FrameLayout(this);stage.setBackground(bg(0xff080d12,EDGE,8));root.addView(stage,new LinearLayout.LayoutParams(-1,0,1));
        LinearLayout workspace=landscape?row():col();workspace.setGravity(Gravity.TOP);workspace.setBackgroundColor(0xff0c131d);stage.addView(workspace,new FrameLayout.LayoutParams(-1,-1));
        mediaPane=col();
        workspace.addView(mediaPane,landscape?new LinearLayout.LayoutParams(0,-1,1.25f):new LinearLayout.LayoutParams(-1,0,1));
        FrameLayout video=new FrameLayout(this);videoPane=video;video.setBackgroundColor(Color.BLACK);mediaPane.addView(video,new LinearLayout.LayoutParams(-1,0,1));
        timeLabel=chip("",0xff000000,null);timeLabel.setTextColor(0xffefd36b);timeLabel.setTextSize(12);timeLabel.setGravity(Gravity.LEFT|Gravity.CENTER_VERTICAL);timeLabel.setBackgroundColor(Color.TRANSPARENT);
        FrameLayout.LayoutParams tl=new FrameLayout.LayoutParams(-1,dp(30),Gravity.TOP|Gravity.LEFT);tl.leftMargin=dp(8);video.addView(timeLabel,tl);
        subtitle=new TextView(this);subtitle.setTextColor(Color.WHITE);subtitle.setTextSize(landscape?19:22);subtitle.setGravity(Gravity.CENTER);subtitle.setTextDirection(View.TEXT_DIRECTION_FIRST_STRONG);subtitle.setPadding(dp(12),dp(8),dp(12),dp(8));
        FrameLayout.LayoutParams sub=new FrameLayout.LayoutParams(-1,-2,Gravity.BOTTOM);sub.bottomMargin=dp(8);video.addView(subtitle,sub);
        subtitle.setOnTouchListener((v,e)->{
            if(e.getActionMasked()!=MotionEvent.ACTION_UP)return true;
            if(mode==2||mode==3)return true;Layout layout=subtitle.getLayout();if(layout==null)return true;
            float x=e.getX()-subtitle.getTotalPaddingLeft()+subtitle.getScrollX(),y=e.getY()-subtitle.getTotalPaddingTop()+subtitle.getScrollY();
            if(y<0||y>=layout.getHeight())return true;int line=layout.getLineForVertical((int)y);
            if(x<layout.getLineLeft(line)-dp(4)||x>layout.getLineRight(line)+dp(4))return true;
            int offset=layout.getOffsetForHorizontal(line,x),hit=-1;
            int start=layout.getLineStart(line),end=layout.getLineEnd(line);String text=cues.length==0?"":cues[cue];
            // Use actual glyph selection rectangles, not just the nearest caret (RTL punctuation).
            for(int i=Math.max(start,offset-2);i<Math.min(Math.min(end,text.length()),offset+3);i++){
                if(Character.isLowSurrogate(text.charAt(i)))continue;
                Path bounds=new Path();layout.getSelectionPath(i,i+Character.charCount(text.codePointAt(i)),bounds);
                RectF rect=new RectF();bounds.computeBounds(rect,true);
                if(rect.contains(x,y)&&rect.width()>0){hit=i;break;}
            }
            chooseAt(hit>=0?hit:Math.min(offset,text.length()-1),e.getEventTime()-e.getDownTime()>=ViewConfiguration.getLongPressTimeout());return true;
        });
        emptyUndo=chip("تراجع عن الحذف",GREEN,this::undoVideo);video.addView(emptyUndo,new FrameLayout.LayoutParams(dp(160),dp(CELL),Gravity.CENTER));emptyUndo.setVisibility(View.GONE);
        buildTimeline();
        cueScroll=new ScrollView(this);cueScroll.setFillViewport(true);cueScroll.setVerticalScrollBarEnabled(true);cueList=col();cueList.setPadding(dp(4),dp(4),dp(4),dp(4));cueScroll.addView(cueList,new ScrollView.LayoutParams(-1,-2));
        workspace.addView(cueScroll,landscape?new LinearLayout.LayoutParams(0,-1,1):new LinearLayout.LayoutParams(-1,0,1.12f));if(landscape)cueScroll.setVisibility(View.GONE);
        LinearLayout nav2=row();add(nav2,chip("التالي",CHIP,()->navigate(1)),76,40);number=chip("",PANEL,null);add(nav2,number,56,40);add(nav2,chip("السابق",CHIP,()->navigate(-1)),76,40);add(nav2,chip("استعادة",CHIP,()->{if(mode==2||mode==3){say("أغلق الكتابة أولاً");return;}cues=SAMPLES.clone();times=LabTimeline.initial(cues.length);cue=0;history.clear();historySelection.clear();historyTimes.clear();closeVideo();render();}),78,40);root.addView(nav2);
        status=chip("",PANEL,null);status.setTextSize(12);root.addView(status,new LinearLayout.LayoutParams(-1,dp(34)));
        render();say("المس كلمة فوق الفيديو للتحرير الذكي، أو نصاً من القائمة للكتابة مباشرةً.");
        stage.addOnLayoutChangeListener((v,l,t,r,bt,ol,ot,or,ob)->{if(window!=null&&(r-l!=or-ol||bt-t!=ob-ot)){fit();if(mode==1&&gridWidth>=0&&gridWidth!=contentWidth())stage.post(()->{if(mode==1&&valid()&&gridWidth>=0&&gridWidth!=contentWidth())showVideo();});}});
        root.getViewTreeObserver().addOnGlobalLayoutListener(()->{
            maxRootHeight=Math.max(maxRootHeight,root.getHeight());boolean keyboard=keyboardVisible(root);
            int v=!landscape&&mode==3&&keyboard?View.GONE:View.VISIBLE;if(mediaPane.getVisibility()!=v)mediaPane.setVisibility(v);
            if(landscape){boolean compact=mode==3&&keyboard;int vis=compact?View.GONE:View.VISIBLE;for(View item:new View[]{timelineBar,timelineSeek})if(item!=null&&item.getVisibility()!=vis)item.setVisibility(vis);int trackVis=compact&&stage.getHeight()<dp(115)?View.GONE:View.VISIBLE;if(timelineTrack!=null&&timelineTrack.getVisibility()!=trackVis)timelineTrack.setVisibility(trackVis);}
            int top=landscape&&mode==3&&keyboard?View.GONE:View.VISIBLE;if(nav.getVisibility()!=top)nav.setVisibility(top);
            int bottom=(mode==2||mode==3)&&keyboard?View.GONE:View.VISIBLE;for(View item:new View[]{nav2,status})if(item.getVisibility()!=bottom)item.setVisibility(bottom);
            if(mode!=3){inlineKeyboardSeen=false;return;}
            if(keyboard){if(!inlineKeyboardSeen&&inlineInput!=null){final EditText editor=inlineInput;editor.post(()->{if(mode==3&&inlineInput==editor){if(!landscape){View line=(View)editor.getParent().getParent();cueScroll.scrollTo(0,line.getTop());}}});}inlineKeyboardSeen=true;return;}
            if(inlineKeyboardSeen&&inlineInput!=null&&hasWindowFocus()&&activeDialog==null){
                inlineKeyboardSeen=false;final EditText editor=inlineInput;
                root.postDelayed(()->{if(!isFinishing()&&!isDestroyed()&&mode==3&&inlineInput==editor&&!keyboardVisible(root)&&hasWindowFocus()&&activeDialog==null)finishInline(true);},180);
            }
        });
        stage.post(()->{if(mode==3&&cues.length>0)showInline(cue,true,false);else if(mode==2&&cues.length>0)showWriting(true);else if(mode==1&&"deleted".equals(group))showDeletedPanel();else if(mode==1&&valid())showVideo();else{mode=0;render();}});
    }
    private boolean keyboardVisible(View root){
        if(android.os.Build.VERSION.SDK_INT>=30){
            WindowInsets insets=root.getRootWindowInsets();
            if(insets!=null)return insets.isVisible(WindowInsets.Type.ime());
        }
        Rect visible=new Rect();root.getWindowVisibleDisplayFrame(visible);
        return maxRootHeight-root.getHeight()>dp(100)||root.getRootView().getHeight()-visible.bottom>dp(120);
    }
    @Override protected void onSaveInstanceState(Bundle b){
        if(mode==2&&input!=null){draft=input.getText().toString();b.putInt("a",input.getSelectionStart());b.putInt("b",input.getSelectionEnd());}
        if(mode==3&&inlineInput!=null){draft=inlineInput.getText().toString();b.putInt("a",inlineInput.getSelectionStart());b.putInt("b",inlineInput.getSelectionEnd());}
        super.onSaveInstanceState(b);Bundle forms=new Bundle();for(Map.Entry<String,List<String>> entry:addedForms.entrySet())forms.putStringArrayList(entry.getKey(),new ArrayList<>(entry.getValue()));b.putBundle("forms",forms);b.putStringArray("cues",cues);b.putLongArray("times",times);b.putInt("cue",cue);b.putInt("mode",mode);b.putInt("first",first);b.putInt("last",last);b.putInt("letter",letter);b.putString("group",group);b.putString("deleteDraft",deleteDraft);b.putBoolean("hideDeleteNoticeDraft",hideDeleteNoticeDraft);
        b.putInt("inlineAfterDelete",inlineAfterDelete);b.putString("draft",draft);b.putBoolean("writingDelete",writingDelete);b.putString("pendingMark",pendingMark);b.putBoolean("rangePicking",rangePicking);b.putBoolean("quickRange",quickRange);b.putBoolean("symbolBefore",symbolBefore);
        b.putStringArrayList("draftUndo",new ArrayList<>(draftUndo));b.putInt("historySize",history.size());int n=0;for(String[] h:history)b.putStringArray("h"+n++,h);n=0;for(int[] h:historySelection)b.putIntArray("hs"+n++,h);n=0;for(long[] h:historyTimes)b.putLongArray("ht"+n++,h);
    }
    private boolean valid(){return cue>=0&&cue<cues.length&&first>=0&&last>first&&last<=cues[cue].length();}
    private void render(){
        if(timelineStrip!=null)timelineStrip.invalidate();
        if(emptyUndo!=null)emptyUndo.setVisibility(cues.length==0&&mode==0&&!history.isEmpty()?View.VISIBLE:View.GONE);
        if(cues.length==0){subtitle.setText("");number.setText("٠ / ٠");if(timeLabel!=null)timeLabel.setText("00:00:00,000");if(timelineCue!=null)timelineCue.setText("لا توجد ترجمة");if(mode!=3)drawCueList();return;}
        SpannableString s=new SpannableString(cues[cue]);if(mode==1&&valid()){
            s.setSpan(new BackgroundColorSpan(0xff245d50),first,last,Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
            if("diacritics".equals(group)&&letter>=0){List<ArabicLetterEdit.Range> a=VideoWordEdit.letters(cues[cue],first,last);if(letter<a.size()){ArabicLetterEdit.Range r=a.get(letter);s.setSpan(new BackgroundColorSpan(0xff2489a0),r.start,r.end,Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);}}
        }subtitle.setText(s);number.setText(arabic(cue+1)+" / "+arabic(cues.length));if(timeLabel!=null)timeLabel.setText(sampleTime(cue,false)+"   • تجريبي");if(timelineCue!=null)timelineCue.setText(cues[cue]);if(mode!=3)drawCueList();
    }
    private void navigate(int step){if(mode==3){inlineStep(step);return;}if(mode==2){say("احفظ أو أغلق نافذة الكتابة أولاً");return;}if("deleted".equals(group)){say("اضغط تم أو تراجع أولاً");return;}if(cues.length==0)return;closeVideo();cue=(cue+step+cues.length)%cues.length;render();}
    // The laboratory has text cues only; time labels and playback controls are illustrative.
    private String sampleTime(int index,boolean end){
        long ms=index>=0&&index*2+1<times.length?times[index*2+(end?1:0)]:0;
        return String.format(Locale.US,"%02d:%02d:%02d,%03d",ms/3600000,ms/60000%60,ms/1000%60,ms%1000);
    }
    private void buildTimeline(){
        HorizontalScrollView sc=new HorizontalScrollView(this);sc.setHorizontalScrollBarEnabled(false);sc.setLayoutDirection(View.LAYOUT_DIRECTION_LTR);
        LinearLayout tools=row();
        String[] names={"＋ سطر","دمج","حذف","قص","نقل الكلمات","موازنة","أغنية","تراجع"};
        String[] ids={"add","merge","line","cut","transfer","balance","music","undo"};
        for(int i=0;i<names.length;i++){final String id=ids[i];add(tools,chip(names[i],CHIP,()->timelineAction(id)),i==4?90:66,38);}
        sc.addView(tools,new FrameLayout.LayoutParams(-2,-2));mediaPane.addView(sc,new LinearLayout.LayoutParams(-1,dp(40)));timelineBar=sc;
        sc.post(()->sc.fullScroll(View.FOCUS_RIGHT));
        LinearLayout track=row();track.setPadding(dp(6),dp(3),dp(6),dp(3));track.setBackgroundColor(0xff0d1823);
        if(landscape){lockChip=chip(timelineLocked?"🔒":"🔓",timelineLocked?GREEN:CHIP,()->{timelineLocked=!timelineLocked;getPreferences(MODE_PRIVATE).edit().putBoolean("timeline_locked",timelineLocked).apply();lockChip.setText(timelineLocked?"🔒":"🔓");lockChip.setBackground(bg(timelineLocked?GREEN:CHIP,EDGE,7));say(timelineLocked?"التوقيت مقفل — السحب للتنقل فقط":"السحب للتنقل، اضغط مطولاً لتحريك التوقيت");});lockChip.setContentDescription("قفل تعديل التوقيت");track.addView(lockChip,new LinearLayout.LayoutParams(dp(42),-1));timelineStrip=new TimelineStrip();track.addView(timelineStrip,new LinearLayout.LayoutParams(0,-1,1));}
        else{
        View head=new View(this);head.setBackgroundColor(0xff9b91ff);track.addView(head,new LinearLayout.LayoutParams(dp(2),dp(36)));
        timelineCue=chip("",0xff123338,()->{if(mode==3||mode==2||settings||deleteDraft!=null||"deleted".equals(group))return;if(cues.length>0){closeVideo();first=0;last=cues[cue].length();mode=1;showVideo();}});
        timelineCue.setSingleLine(true);timelineCue.setEllipsize(TextUtils.TruncateAt.END);timelineCue.setBackground(bg(0xff123338,0xff4ecbbc,6));track.addView(timelineCue,new LinearLayout.LayoutParams(0,dp(36),1));}mediaPane.addView(track,new LinearLayout.LayoutParams(-1,dp(48)));timelineTrack=track;
        SeekBar seek=new SeekBar(this);seek.setMax(100);seek.setProgress(25);seek.setProgressTintList(android.content.res.ColorStateList.valueOf(0xff83a5b7));mediaPane.addView(seek,new LinearLayout.LayoutParams(-1,dp(26)));timelineSeek=seek;
        seek.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener(){public void onStartTrackingTouch(SeekBar b){}public void onStopTrackingTouch(SeekBar b){if(cues.length>0&&mode==0){cue=Math.min(cues.length-1,b.getProgress()*cues.length/101);render();}}public void onProgressChanged(SeekBar b,int p,boolean user){}});
    }
    /** Toolbar commands never enter the floating word selection mode. */
    private void timelineAction(String action){
        if("undo".equals(action)&&mode==1&&"deleted".equals(group)){undo(false);return;}
        if(mode==2||settings||deleteDraft!=null||"deleted".equals(group)){say("أنه التعديل المفتوح أولاً");return;}
        if(mode==3&&!finishInline(true))return;
        closeVideo();
        switch(action){
            case "undo":undo(false);return;
            case "add":{
                int at=cues.length==0?0:cue+1;long[] nextTimes=LabTimeline.insert(times,at);
                if(nextTimes==null){say("لا توجد مساحة زمنية كافية لإضافة سطر");return;}
                remember();ArrayList<String> list=new ArrayList<>(Arrays.asList(cues));list.add(at,"نص جديد");
                cues=list.toArray(new String[0]);times=nextTimes;cue=at;render();say("تمت إضافة سطر — التراجع متاح");return;
            }
        }
        if(cues.length==0){say("لا يوجد سطر محدد");return;}
        switch(action){
            case "line":{
                remember();cues=LabDeleteChoice.removeLine(cues,cue);times=LabTimeline.remove(times,cue);
                cue=Math.max(0,Math.min(cue,cues.length-1));render();say("تم حذف السطر — التراجع متاح");break;
            }
            case "merge":openTimelineMerge();break;
            case "cut":openTimelineCut();break;
            case "transfer":openTimelineTransfer();break;
            case "balance":applyTimelineText(LabTimelineActions.balance(cues[cue]),"تمت موازنة السطر");break;
            case "music":applyTimelineText(UnifiedLabText.music(cues[cue]),"تم تعديل علامات الأغنية");break;
        }
    }
    private void applyTimelineText(String next,String message){
        if(commit(next)){render();say(message+" — التراجع متاح");}
        else say("لم يتغير السطر");
    }
    private boolean sameToolbarCue(int at,String original,long[] originalTimes){
        return mode==0&&cue==at&&at>=0&&at<cues.length&&original.equals(cues[at])&&Arrays.equals(times,originalTimes);
    }
    private void openTimelineMerge(){
        if(cue+1>=cues.length){say("لا يوجد سطر تالٍ للدمج");return;}
        final int at=cue;final String original=cues[at],following=cues[at+1];final long[] originalTimes=times.clone();
        LinearLayout content=col();Dialog d=panelDialog("دمج",content);
        for(boolean dialogue:new boolean[]{false,true}){
            TextView button=chip(dialogue?"دمج حوار":"دمج مع السطر التالي",CHIP,()->{
                if(!sameToolbarCue(at,original,originalTimes)||at+1>=cues.length||!following.equals(cues[at+1])){d.dismiss();say("تغيّر السطر — أعد فتح الأداة");return;}
                String next=LabTimelineActions.merge(original,following,dialogue);
                if(next==null){say("تعذّر الدمج");return;}
                remember();cues[at]=next;cues=LabDeleteChoice.removeLine(cues,at+1);times=LabTimeline.merge(times,at);
                d.dismiss();render();say("تم الدمج — التراجع متاح");
            });
            equalRow(content,button);
        }
    }
    private void openTimelineCut(){
        final int at=cue;final String original=cues[at];final long[] originalTimes=times.clone();
        String[] words=LabTimelineActions.words(original);
        if(words.length<2){say("لا يوجد موضع صالح للقص");return;}
        LinearLayout content=col();Dialog d=panelDialog("قص",content);
        equalRow(content,chip("قص عند المنتصف التجريبي",CHIP,()->finishTimelineCut(d,at,original,originalTimes,(words.length-1)/2,false)));
        TextView choose=chip("قص كلمة — اختر آخر كلمة",PANEL,null);choose.setBackgroundColor(Color.TRANSPARENT);equalRow(content,choose);
        ArrayList<View> buttons=new ArrayList<>();
        for(int i=0;i<words.length-1;i++){final int end=i;buttons.add(chip(words[i],CHIP,()->finishTimelineCut(d,at,original,originalTimes,end,false)));}
        strip(content,buttons,104);
        equalRow(content,chip("فصل المتحدثين",CHIP,()->{
            d.dismiss();LinearLayout parts=col();Dialog dialog=panelDialog("فصل المتحدثين — اختر نهاية كلام الأول",parts);
            ArrayList<View> options=new ArrayList<>();
            for(int i=0;i<words.length-1;i++){final int end=i;options.add(chip(words[i],CHIP,()->finishTimelineCut(dialog,at,original,originalTimes,end,true)));}
            strip(parts,options,104);
        }));
    }
    private void finishTimelineCut(Dialog dialog,int at,String original,long[] originalTimes,int end,boolean dialogue){
        if(!sameToolbarCue(at,original,originalTimes)){dialog.dismiss();say("تغيّر السطر — أعد فتح الأداة");return;}
        String[] parts=LabTimelineActions.split(original,end);if(parts==null){say("لا يوجد موضع صالح للقص");return;}
        if(dialogue){
            String next=LabTimelineActions.merge(parts[0],parts[1],true);
            if(next!=null&&commit(next)){dialog.dismiss();render();say("تم فصل المتحدثين دون تغيير التوقيت");}else say("تعذّر فصل المتحدثين");
            return;
        }
        long[] nextTimes=LabTimeline.split(times,at);if(nextTimes==null){say("التوقيت أقصر من أن يُقسّم");return;}
        remember();ArrayList<String> list=new ArrayList<>(Arrays.asList(cues));list.set(at,parts[0]);list.add(at+1,parts[1]);
        cues=list.toArray(new String[0]);times=nextTimes;dialog.dismiss();render();say("تم القص عند منتصف التوقيت التجريبي — التراجع متاح");
    }
    private void openTimelineTransfer(){
        if(cue+1>=cues.length){say("لا يوجد سطر تالٍ لنقل الكلمات");return;}
        final int at=cue;final String[] original={cues[at],cues[at+1]},work=original.clone();final long[] originalTimes=times.clone();
        if(LabTimelineActions.words(original[0]).length==0||LabTimelineActions.words(original[1]).length==0){say("لا يمكن نقل كلمات هذا السطر");return;}
        final int[] source={-1};final Set<Integer> selected=new LinkedHashSet<>();final ArrayDeque<String[]> localUndo=new ArrayDeque<>();
        LinearLayout frame=col(),content=col();ScrollView scroll=new ScrollView(this);scroll.setFillViewport(false);scroll.addView(content,new ScrollView.LayoutParams(-1,-2));
        int max=Math.max(dp(100),Math.min(dp(330),getResources().getDisplayMetrics().heightPixels-dp(115)));frame.addView(scroll,new LinearLayout.LayoutParams(-1,max));
        Dialog d=panelDialog("نقل الكلمات",frame);
        final Runnable[] draw={null};
        draw[0]=()->{
            content.removeAllViews();
            for(int r=0;r<2;r++){
                final int line=r;TextView title=chip(r==0?"السطر الحالي":"السطر التالي",PANEL,null);title.setBackgroundColor(Color.TRANSPARENT);
                title.setTextColor(0xff83cbd3);content.addView(title,new LinearLayout.LayoutParams(-1,dp(24)));
                String[] words=LabTimelineActions.words(work[r]);ArrayList<View> chips=new ArrayList<>();
                for(int i=0;i<words.length;i++){
                    final int index=i;boolean picked=source[0]==line&&selected.contains(i);
                    chips.add(chip(words[i],picked?GREEN:CHIP,()->{
                        if(source[0]!=line){selected.clear();source[0]=line;}
                        if(!selected.add(index))selected.remove(index);
                        if(selected.isEmpty())source[0]=-1;draw[0].run();
                    }));
                }
                strip(content,chips,88);
            }
            java.util.function.Consumer<Boolean> move=before->{
                if(source[0]<0||selected.isEmpty())return;
                boolean[] mask=new boolean[LabTimelineActions.words(work[source[0]]).length];
                for(int index:selected)if(index>=0&&index<mask.length)mask[index]=true;
                String[] next=LabTimelineActions.transfer(work[0],work[1],source[0],mask,before);
                if(next==null){Toast.makeText(this,"اترك كلمة على الأقل في السطر وراعِ طول النص",Toast.LENGTH_SHORT).show();return;}
                if(localUndo.size()>=30)localUndo.removeFirst();localUndo.addLast(work.clone());
                work[0]=next[0];work[1]=next[1];source[0]=-1;selected.clear();draw[0].run();
            };
            TextView before=chip("نقل إلى البداية",GREEN,()->move.accept(true)),after=chip("نقل إلى النهاية",GREEN,()->move.accept(false));
            enabled(before,source[0]>=0);enabled(after,source[0]>=0);equalRow(content,before,after);
            TextView undo=chip("تراجع",CHIP,()->{if(!localUndo.isEmpty()){String[] previous=localUndo.removeLast();work[0]=previous[0];work[1]=previous[1];source[0]=-1;selected.clear();draw[0].run();}});
            enabled(undo,!localUndo.isEmpty());
            equalRow(content,chip("حفظ ✓",GREEN,()->{
                if(!sameToolbarCue(at,original[0],originalTimes)||at+1>=cues.length||!original[1].equals(cues[at+1])){d.dismiss();say("تغيّر السطران — أعد فتح الأداة");return;}
                if(!Arrays.equals(work,original)){remember();cues[at]=work[0];cues[at+1]=work[1];}
                d.dismiss();render();say("تم حفظ نقل الكلمات دون تغيير التوقيت");
            }),undo);
        };
        draw[0].run();
    }
    private void drawCueList(){
        if(cueList==null||landscape)return;int oldScroll=cueScroll.getScrollY();cueList.removeAllViews();inlineInput=null;
        for(int i=0;i<cues.length;i++){
            final int at=i;LinearLayout line=row();line.setGravity(Gravity.CENTER_VERTICAL);
            TextView replay=chip("↻",CHIP,()->{if(mode==2||settings||deleteDraft!=null||"deleted".equals(group)){say("أنه التحرير أولاً");return;}if(mode==3&&!finishInline(true))return;closeVideo();cue=at;render();say("إعادة الجملة — محاكاة دون فيديو");});replay.setTextSize(20);line.addView(replay,new LinearLayout.LayoutParams(dp(34),dp(42)));
            LinearLayout cell=col();cell.setPadding(dp(GAP),dp(GAP),dp(GAP),dp(GAP));
            if(at==cue&&mode!=3)cell.setBackground(bg(0xff102b32,0xff4dcebb,8));
            if(mode==3&&at==cue){
                EditText e=new EditText(this);inlineInput=e;e.setTextColor(INK);e.setTextSize(landscape?14:17);e.setTextDirection(View.TEXT_DIRECTION_FIRST_STRONG);e.setGravity(Gravity.RIGHT|Gravity.TOP);e.setInputType(android.text.InputType.TYPE_CLASS_TEXT|android.text.InputType.TYPE_TEXT_FLAG_MULTI_LINE);e.setImeOptions(android.view.inputmethod.EditorInfo.IME_FLAG_NO_EXTRACT_UI|android.view.inputmethod.EditorInfo.IME_FLAG_NO_FULLSCREEN);e.setBackground(bg(0xff1d283a,0xff8279d6,6));e.setPadding(dp(4),dp(5),dp(4),dp(5));e.setMinLines(1);e.setText(draft);cell.addView(e,new LinearLayout.LayoutParams(-1,-2));
                int a=restoredA<0?e.length():Math.max(0,Math.min(e.length(),restoredA)),b=restoredB<0?a:Math.max(0,Math.min(e.length(),restoredB));e.setSelection(Math.min(a,b),Math.max(a,b));
                e.addTextChangedListener(new TextWatcher(){public void beforeTextChanged(CharSequence t,int st,int count,int after){if(!internal){if(draftUndo.size()>=50)draftUndo.removeFirst();draftUndo.addLast(t.toString());}}public void onTextChanged(CharSequence t,int st,int before,int count){}public void afterTextChanged(Editable t){draft=t.toString();}});

            }else{
                TextView t=new TextView(this);t.setText(cues[at]);t.setTextSize(landscape?14:17);t.setTextColor(INK);t.setTextDirection(View.TEXT_DIRECTION_FIRST_STRONG);t.setGravity(Gravity.RIGHT);t.setPadding(dp(4),dp(5),dp(4),dp(5));final int[] touched={-1};t.setOnTouchListener((v,event)->{if(event.getActionMasked()==MotionEvent.ACTION_UP)touched[0]=t.getOffsetForPosition(event.getX(),event.getY());return false;});
                t.setOnClickListener(v->{showInline(at,false,true);if(mode==3&&cue==at&&inlineInput!=null&&touched[0]>=0)inlineInput.setSelection(Math.min(touched[0],inlineInput.length()));touched[0]=-1;});cell.addView(t,new LinearLayout.LayoutParams(-1,-2));
            }
            TextView timing=chip(sampleTime(at,false)+" --> "+sampleTime(at,true),BG,null);timing.setTextColor(0xff9aabbe);timing.setTextSize(10);timing.setBackgroundColor(Color.TRANSPARENT);timing.setTypeface(Typeface.MONOSPACE);timing.setSingleLine(true);timing.setTextDirection(View.TEXT_DIRECTION_LTR);cell.addView(timing,new LinearLayout.LayoutParams(-1,dp(24)));
            LinearLayout.LayoutParams cp=new LinearLayout.LayoutParams(0,-2,1);cp.setMargins(dp(GAP),0,dp(GAP),0);line.addView(cell,cp);
            TextView n=chip(arabic(at+1),BG,null);n.setBackgroundColor(Color.TRANSPARENT);n.setTextColor(0xff93a1b1);line.addView(n,new LinearLayout.LayoutParams(dp(22),dp(40)));
            cueList.addView(line,new LinearLayout.LayoutParams(-1,-2));View divider=new View(this);divider.setBackgroundColor(0xff253242);cueList.addView(divider,new LinearLayout.LayoutParams(-1,dp(1)));
        }
        cueScroll.post(()->{if(mode==3&&inlineInput!=null){View line=(View)inlineInput.getParent().getParent();cueScroll.smoothScrollTo(0,Math.max(0,line.getTop()-dp(12)));}else cueScroll.scrollTo(0,oldScroll);});
    }
    private boolean commitInline(){
        if(mode!=3||cue<0||cue>=cues.length)return false;
        String next=inlineInput==null?draft:inlineInput.getText().toString();
        if(next.equals(cues[cue]))return true;
        if(!LabInlineEdit.canSave(next)){say("النص يتجاوز ٤٠٠ حرف");if(inlineInput!=null)inlineInput.setError("النص طويل جداً");return false;}
        return commit(next);
    }
    private void inlineStep(int step){int at=LabInlineEdit.next(cue,cues.length,step);if(at<0){say("لا يوجد سطر آخر");return;}showInline(at,false,true);}
    private void showInline(int at,boolean restore,boolean keyboard){
        if(at<0||at>=cues.length)return;
        if(!restore&&(mode==2||settings||deleteDraft!=null||"deleted".equals(group))){say("أنه التعديل المفتوح أولاً");return;}
        if(!restore&&mode==3){if(at==cue&&inlineInput!=null){inlineInput.requestFocus();return;}if(inlineInput!=null)draft=inlineInput.getText().toString();if(LabInlineEdit.shouldDelete(draft)){deleteInline(at);return;}if(!commitInline())return;}
        if(!restore){if(mode!=3)closeVideo();inlineKeyboardSeen=false;cue=at;draft=cues[cue];draftUndo.clear();restoredA=restoredB=-1;}
        mode=3;first=last=letter=-1;render();if(landscape)showTimelineInline();else drawCueList();final EditText e=inlineInput;if(e==null)return;e.requestFocus();
        if(keyboard)e.post(()->{if(mode==3&&inlineInput==e)((InputMethodManager)getSystemService(INPUT_METHOD_SERVICE)).showSoftInput(e,InputMethodManager.SHOW_IMPLICIT);});
        say("تحرير مباشر — حفظ تلقائي عند الانتقال أو إغلاق لوحة المفاتيح");
    }
    private boolean finishInline(boolean save){
        if(mode!=3)return true;if(inlineInput!=null)draft=inlineInput.getText().toString();if(save&&LabInlineEdit.shouldDelete(draft)){deleteInline(-1);return false;}if(save&&!commitInline())return false;
        if(inlineInput!=null)((InputMethodManager)getSystemService(INPUT_METHOD_SERVICE)).hideSoftInputFromWindow(inlineInput.getWindowToken(),0);
        removeTimelineInline();inlineInput=null;inlineKeyboardSeen=false;draftUndo.clear();mode=0;stage.getRootView().requestFocus();render();say(save?"تم حفظ النص":"تم إغلاق الكتابة");return true;
    }
    private void closeInline(){if(mode!=3)return;if(!finishInline(true)&&mode==3)confirmPanel("نص غير صالح","المسودة لم تُحفظ. يمكنك متابعة الكتابة أو تجاهلها دون تغيير النص الأصلي.","تجاهل",()->finishInline(false));}
    private void deleteInline(int requested){
        if(mode!=3||cue<0||cue>=cues.length||!LabInlineEdit.shouldDelete(draft))return;
        int target=LabInlineEdit.afterDelete(requested,cue,cues.length);
        if(!showDeleteNotice()&&target>=0){
            remember();cues=LabDeleteChoice.removeLine(cues,cue);times=LabTimeline.remove(times,cue);cue=target;draft=cues[cue];draftUndo.clear();restoredA=restoredB=-1;inlineKeyboardSeen=false;
            showInline(cue,true,true);say("تم حذف السطر والانتقال إلى السطر المحدد");return;
        }
        if(inlineInput!=null)((InputMethodManager)getSystemService(INPUT_METHOD_SERVICE)).hideSoftInputFromWindow(inlineInput.getWindowToken(),0);
        removeTimelineInline();inlineInput=null;inlineKeyboardSeen=false;draftUndo.clear();mode=0;inlineAfterDelete=target;
        deleteCurrentLine();
    }
    private void removeTimelineInline(){
        if(!landscape||videoPane==null)return;
        if(inlineInput!=null&&inlineInput.getParent()==videoPane)videoPane.removeView(inlineInput);
        subtitle.setVisibility(View.VISIBLE);timeLabel.setVisibility(View.VISIBLE);
    }
    private void showTimelineInline(){
        removeTimelineInline();subtitle.setVisibility(View.GONE);timeLabel.setVisibility(View.GONE);
        EditText e=new EditText(this);inlineInput=e;e.setTextColor(INK);e.setTextSize(18);e.setTextDirection(View.TEXT_DIRECTION_FIRST_STRONG);e.setGravity(Gravity.RIGHT|Gravity.TOP);
        e.setInputType(android.text.InputType.TYPE_CLASS_TEXT|android.text.InputType.TYPE_TEXT_FLAG_MULTI_LINE);
        e.setImeOptions(android.view.inputmethod.EditorInfo.IME_FLAG_NO_EXTRACT_UI|android.view.inputmethod.EditorInfo.IME_FLAG_NO_FULLSCREEN);
        e.setBackground(bg(0xff192737,0xff70cfc1,7));e.setPadding(dp(8),dp(6),dp(8),dp(6));e.setText(draft);
        FrameLayout.LayoutParams p=new FrameLayout.LayoutParams(-1,-1);p.setMargins(dp(4),dp(4),dp(4),dp(4));videoPane.addView(e,p);
        int a=restoredA<0?e.length():Math.max(0,Math.min(e.length(),restoredA)),b=restoredB<0?a:Math.max(0,Math.min(e.length(),restoredB));e.setSelection(Math.min(a,b),Math.max(a,b));
        e.addTextChangedListener(new TextWatcher(){public void beforeTextChanged(CharSequence t,int st,int count,int after){if(!internal){if(draftUndo.size()>=50)draftUndo.removeFirst();draftUndo.addLast(t.toString());}}public void onTextChanged(CharSequence t,int st,int before,int count){}public void afterTextChanged(Editable t){draft=t.toString();if(timelineStrip!=null)timelineStrip.invalidate();}});
    }
    private final class TimelineStrip extends View{
        final Paint paint=new Paint(Paint.ANTI_ALIAS_FLAG);final TextPaint letters=new TextPaint(Paint.ANTI_ALIAS_FLAG);
        float downX,downY,dx;int hit=-1,edge,gesture=LabTimeline.TAP,base;boolean active;long[] original,preview;
        TimelineStrip(){super(FloatingWindowsLabActivity.this);setContentDescription("التايم لاين: اسحب للتنقل، المس السطر المحدد لتحريره");setClickable(true);}
        float cell(){return Math.max(dp(80),getWidth()*.48f);}
        float left(int i,int center){return getWidth()/2f-cell()/2+(i-center)*cell();}
        @Override protected void onDraw(Canvas c){
            super.onDraw(c);c.drawColor(0xff0d1823);if(cues.length==0)return;
            int center=active?base:cue;float shift=active&&gesture==LabTimeline.SCROLL?Math.max(-(cues.length-1-center)*cell(),Math.min(center*cell(),dx)):0;
            long[] shown=preview==null?times:preview;
            for(int i=0;i<cues.length;i++){
                float x=left(i,center)+shift,r=x+cell()-dp(4);if(r<0||x>getWidth())continue;
                boolean chosen=i==center;paint.setColor(chosen?0xff123338:CHIP);c.drawRoundRect(x+dp(2),dp(2),r,getHeight()-dp(2),dp(6),dp(6),paint);
                paint.setStyle(Paint.Style.STROKE);paint.setStrokeWidth(dp(chosen?2:1));paint.setColor(chosen?0xff70cfc1:EDGE);c.drawRoundRect(x+dp(2),dp(2),r,getHeight()-dp(2),dp(6),dp(6),paint);paint.setStyle(Paint.Style.FILL);
                if(chosen&&!timelineLocked){paint.setColor(0xff70cfc1);c.drawRect(x+dp(4),dp(8),x+dp(9),getHeight()-dp(8),paint);c.drawRect(r-dp(7),dp(8),r-dp(2),getHeight()-dp(8),paint);}
                int width=Math.max(1,(int)(r-x-dp(24)));letters.setTextSize(dp(14));letters.setColor(INK);
                String label=cues[i].replace('\n',' ');if(mode==3&&i==cue)label=draft.replace('\n',' ');
                StaticLayout line=StaticLayout.Builder.obtain(label,0,label.length(),letters,width).setMaxLines(1).setEllipsize(TextUtils.TruncateAt.END).setAlignment(Layout.Alignment.ALIGN_CENTER).setTextDirection(TextDirectionHeuristics.FIRSTSTRONG_RTL).build();
                c.save();c.translate(x+dp(12),dp(4));line.draw(c);c.restore();
                if(shown.length>2*i+1){paint.setColor(0xff9aacbc);paint.setTextSize(dp(10));paint.setTextAlign(Paint.Align.CENTER);c.drawText(String.format(Locale.US,"%.3f — %.3f",shown[i*2]/1000d,shown[i*2+1]/1000d),(x+r)/2,getHeight()-dp(5),paint);}
            }
        }
        @Override public boolean onTouchEvent(MotionEvent e){
            if(e.getPointerCount()!=1){active=false;preview=null;invalidate();return true;}
            switch(e.getActionMasked()){
                case MotionEvent.ACTION_DOWN:
                    if(cues.length==0||mode==2||settings||"deleted".equals(group))return false;
                    downX=e.getX();downY=e.getY();dx=0;base=cue;gesture=LabTimeline.TAP;edge=0;hit=-1;original=times.clone();preview=null;active=true;
                    for(int i=0;i<cues.length;i++){float x=left(i,base);if(downX>=x&&downX<x+cell()){hit=i;break;}}
                    if(hit==base&&mode!=3&&!timelineLocked){float local=downX-left(base,base);if(local<dp(13))edge=LabTimeline.START;else if(local>cell()-dp(15))edge=LabTimeline.END;}
                    getParent().requestDisallowInterceptTouchEvent(true);return true;
                case MotionEvent.ACTION_MOVE:
                    if(!active)return true;dx=e.getX()-downX;
                    if(gesture==LabTimeline.TAP&&Math.abs(dx)>ViewConfiguration.get(getContext()).getScaledTouchSlop()){
                        gesture=LabTimeline.gesture(timelineLocked||mode==3||hit<0,edge,e.getEventTime()-e.getDownTime(),ViewConfiguration.getLongPressTimeout());
                        if(gesture!=LabTimeline.SCROLL)performHapticFeedback(HapticFeedbackConstants.LONG_PRESS);
                    }
                    if(gesture!=LabTimeline.TAP&&gesture!=LabTimeline.SCROLL)preview=LabTimeline.adjust(original,hit,gesture,Math.round(dx*1000/cell()));
                    invalidate();return true;
                case MotionEvent.ACTION_UP:
                    if(!active)return true;active=false;getParent().requestDisallowInterceptTouchEvent(false);
                    int g=gesture;long[] result=preview;preview=null;invalidate();
                    if(g==LabTimeline.SCROLL){int target=LabTimeline.scrollTarget(base,cues.length,dx,cell());if(Math.abs(dx)>ViewConfiguration.get(getContext()).getScaledTouchSlop()&&target!=cue)pickTimeline(target,false);}
                    else if(g!=LabTimeline.TAP){if(!timelineLocked&&result!=null&&!Arrays.equals(times,result)){remember();times=result;closeVideo();cue=hit;render();say("تم تعديل التوقيت — التراجع متاح");}}
                    else if(hit>=0&&Math.abs(e.getY()-downY)<=ViewConfiguration.get(getContext()).getScaledTouchSlop()&&edge==0){performClick();pickTimeline(hit,hit==cue);}
                    return true;
                case MotionEvent.ACTION_CANCEL:active=false;preview=null;getParent().requestDisallowInterceptTouchEvent(false);invalidate();return true;
            }return true;
        }
        @Override public boolean performClick(){super.performClick();return true;}
    }
    private void pickTimeline(int target,boolean edit){
        if(target<0||target>=cues.length)return;
        if(mode==3){if(target==cue&&inlineInput!=null){inlineInput.requestFocus();((InputMethodManager)getSystemService(INPUT_METHOD_SERVICE)).showSoftInput(inlineInput,InputMethodManager.SHOW_IMPLICIT);}else showInline(target,false,true);return;}
        closeVideo();cue=target;render();
        if(edit)showInline(target,false,true);else say("تم تحديد السطر — المس نصه للتحرير");
    }
    private void chooseAt(int offset,boolean extend){
        if(mode==2||mode==3)return;
        if(cues.length==0)return;String s=cues[cue];int[] token=LabDirectEdit.token(s,offset);if(token==null)return;int a=token[0],b=token[1];
        if(settings||deleteDraft!=null||"deleted".equals(group))return;
        clearStatus();
        if((rangePicking||extend)&&valid()){
            first=Math.min(first,a);last=Math.max(last,b);rangePicking=false;letter=-1;
            if(!pendingMark.isEmpty()){String mark=pendingMark;pendingMark="";applyPair(mark);return;}
            if(quickRange){quickRange=false;group="";showVideo();say("تم تحديد الكلمات — اضغط حذف");return;}
            showVideo();return;
        }
        int[] selected=LabDirectEdit.wawSelection(s,offset,a,b,mode==1?first:-1,mode==1?last:-1);
        first=selected[0];last=selected[1];group="";letter=-1;pendingMark="";drawnPanel="new-selection";mode=1;showVideo();
    }
    private void removeWindow(){
        final FrameLayout old=window;window=null;body=null;bar=null;input=null;inside=null;fixedControls=null;windowScroll=null;gestureSurface=null;controlRail=null;moveButton=null;
        unlocked=false;drawnPanel="";restoreHorizontal.clear();drawnStrip=0;
        if(old!=null){old.setVisibility(View.GONE);stage.post(()->{if(old.getParent()==stage)stage.removeView(old);});}
    }
    private void closeVideo(){
        mode=0;inlineAfterDelete=-1;deleteDraft=null;hideDeleteNoticeDraft=false;discardSettings();group="";pendingMark="";rangePicking=false;quickRange=false;first=last=letter=-1;removeWindow();if(subtitle!=null)render();
    }
    private void saveToolSettings(){
        if(mode!=1||!settings||orderDraft==null||window==null)return;
        final ArrayList<String> snapshot=new ArrayList<>(orderDraft);
        final String serialized=String.join(",",snapshot);
        boolean saved=getPreferences(MODE_PRIVATE).edit().putString(key("order"),serialized).commit();
        if(!saved){say("تعذر حفظ الإعدادات، حاول مجدداً");return;}
        discardSettings();group="";showVideo();say("تم حفظ إعدادات الأدوات");
    }
    private String geometryKey(){return key(mode==2?"writing_v19":"video_v19");}
    private void ensureWindow(){
        if(window!=null)return;
        String k=geometryKey();android.content.SharedPreferences p=getPreferences(MODE_PRIVATE);
        wantedW=p.getInt(k+"w",dp(landscape?370:340));wantedH=p.getInt(k+"h",-1);automaticHeight=wantedH<=0;wantedX=p.getInt(k+"x",-1);wantedY=p.getInt(k+"y",mode==2?Math.max(0,stage.getHeight()/2-dp(90)):dp(8));
        window=new FrameLayout(this);window.setBackground(bg(PANEL,EDGE,12));window.setClickable(true);window.setClipToOutline(true);window.setLayoutDirection(View.LAYOUT_DIRECTION_LTR);window.setMotionEventSplittingEnabled(false);
        inside=col();inside.setClipChildren(true);inside.setClipToPadding(true);window.addView(inside,new FrameLayout.LayoutParams(-1,-1));
        bar=row();inside.addView(bar,new LinearLayout.LayoutParams(-1,dp(CELL)));
        fixedControls=col();fixedControls.setBackgroundColor(PANEL);inside.addView(fixedControls,new LinearLayout.LayoutParams(-1,-2));
        windowScroll=new ScrollView(this);windowScroll.setFillViewport(false);windowScroll.setClipChildren(true);windowScroll.setClipToPadding(true);windowScroll.setVerticalScrollBarEnabled(false);windowScroll.setOverScrollMode(View.OVER_SCROLL_NEVER);inside.addView(windowScroll,new LinearLayout.LayoutParams(-1,0,1));
        body=col();body.setClipChildren(true);windowScroll.addView(body,new ScrollView.LayoutParams(-1,-2));
        gestureSurface=new View(this);gestureSurface.setBackgroundColor(0x30203846);
        gestureSurface.setOnTouchListener(new View.OnTouchListener(){
            float x,y,distance;int startX,startY,startW,startH;boolean pinch;
            float dist(MotionEvent e){return (float)Math.hypot(e.getX(0)-e.getX(1),e.getY(0)-e.getY(1));}
            public boolean onTouch(View v,MotionEvent e){
                int action=e.getActionMasked();
                if(action==MotionEvent.ACTION_DOWN){FrameLayout.LayoutParams lp=(FrameLayout.LayoutParams)window.getLayoutParams();x=e.getRawX();y=e.getRawY();startX=lp.leftMargin;startY=lp.topMargin;pinch=false;return true;}
                if(action==MotionEvent.ACTION_POINTER_DOWN&&e.getPointerCount()==2){distance=Math.max(1,dist(e));startW=window.getWidth();startH=window.getHeight();pinch=true;return true;}
                if(action==MotionEvent.ACTION_MOVE){if(pinch&&e.getPointerCount()>=2){float scale=dist(e)/distance;wantedW=Math.max(dp(250),Math.round(startW*scale));wantedH=Math.max(dp(84),Math.round(startH*scale));automaticHeight=false;fit();}
                    else if(!pinch){wantedX=Math.max(0,Math.min(stage.getWidth()-window.getWidth(),startX+Math.round(e.getRawX()-x)));wantedY=Math.max(0,Math.min(stage.getHeight()-window.getHeight(),startY+Math.round(e.getRawY()-y)));fit();}}
                if(action==MotionEvent.ACTION_UP||action==MotionEvent.ACTION_CANCEL){pinch=false;storeGeometry();}return true;
            }
        });
        window.addView(gestureSurface,new FrameLayout.LayoutParams(-1,-1));
        controlRail=col();controlRail.setBackground(bg(0xff26384b,EDGE,8));
        window.addView(controlRail,new FrameLayout.LayoutParams(dp(RAIL),-1));
        stage.addView(window,new FrameLayout.LayoutParams(1,1,Gravity.TOP|Gravity.LEFT));fit();
    }
    private void applyRail(){
        boolean special=false;
        FrameLayout.LayoutParams ip=(FrameLayout.LayoutParams)inside.getLayoutParams();
        ip.setMargins(dp(GAP)+(special||mode!=1?0:dp(RAIL)+dp(GAP)),dp(GAP),dp(GAP)+(special||mode!=2?0:dp(RAIL)+dp(GAP)),dp(GAP));inside.setLayoutParams(ip);
        FrameLayout.LayoutParams cp=(FrameLayout.LayoutParams)controlRail.getLayoutParams();
        cp.gravity=Gravity.TOP|(mode==2?Gravity.RIGHT:Gravity.LEFT);cp.setMargins(dp(GAP),dp(GAP),dp(GAP),dp(GAP));controlRail.setLayoutParams(cp);
        controlRail.setVisibility(special?View.GONE:View.VISIBLE);gestureSurface.setVisibility(!special&&unlocked?View.VISIBLE:View.GONE);
        if(special)unlocked=false;
    }
    private int naturalHeight(LinearLayout area,int width){
        int h=area.getPaddingTop()+area.getPaddingBottom();
        for(int i=0;i<area.getChildCount();i++){
            View child=area.getChildAt(i);if(child.getVisibility()==View.GONE)continue;
            LinearLayout.LayoutParams lp=(LinearLayout.LayoutParams)child.getLayoutParams();
            int w=Math.max(1,width-lp.leftMargin-lp.rightMargin-area.getPaddingLeft()-area.getPaddingRight());
            child.measure(View.MeasureSpec.makeMeasureSpec(w,View.MeasureSpec.EXACTLY),lp.height>=0?View.MeasureSpec.makeMeasureSpec(lp.height,View.MeasureSpec.EXACTLY):View.MeasureSpec.makeMeasureSpec(0,View.MeasureSpec.UNSPECIFIED));
            h+=child.getMeasuredHeight()+lp.topMargin+lp.bottomMargin;
        }return h;
    }
    private int contentWidth(){return Math.max(1,Math.min(stage.getWidth(),Math.max(dp(250),wantedW))-dp(GAP)*2-dp(RAIL)-dp(GAP));}
    private void fit(){
        if(window==null||stage.getWidth()<=0||stage.getHeight()<=0)return;
        int w=Math.max(1,Math.min(stage.getWidth(),Math.max(dp(250),wantedW)));
        int contentWidth=contentWidth();
        int controls=naturalHeight(fixedControls,contentWidth),scroll=naturalHeight(body,contentWidth);
        int header=bar.getVisibility()==View.VISIBLE?dp(CELL):0;
        int headerGap=header>0&&controls>0?dp(GAP):0,scrollGap=scroll>0&&header+controls>0?dp(GAP):0;
        LinearLayout.LayoutParams fp=(LinearLayout.LayoutParams)fixedControls.getLayoutParams();
        if(fp.topMargin!=headerGap){fp.topMargin=headerGap;fixedControls.setLayoutParams(fp);}
        int fixed=header+controls+headerGap+scrollGap;
        int inset=dp(GAP)*2;
        int h=LabWindowLayout.height(stage.getHeight(),inset,fixed,scroll,dp(84),dp(CELL),automaticHeight||settings?-1:wantedH);
        int scrollSpace=Math.max(0,h-inset-fixed);
        LinearLayout.LayoutParams sp=(LinearLayout.LayoutParams)windowScroll.getLayoutParams();
        if(sp.height!=scrollSpace||sp.weight!=0||sp.topMargin!=scrollGap){sp.height=scrollSpace;sp.weight=0;sp.topMargin=scrollGap;windowScroll.setLayoutParams(sp);}
        int x=Math.max(0,Math.min(stage.getWidth()-w,wantedX<0?(stage.getWidth()-w)/2:wantedX)),y=Math.max(0,Math.min(stage.getHeight()-h,wantedY));
        FrameLayout.LayoutParams lp=(FrameLayout.LayoutParams)window.getLayoutParams();
        if(lp.width!=w||lp.height!=h||lp.leftMargin!=x||lp.topMargin!=y){lp.width=w;lp.height=h;lp.leftMargin=x;lp.topMargin=y;window.setLayoutParams(lp);}
    }
    private void storeGeometry(){if(window==null)return;String k=geometryKey();getPreferences(MODE_PRIVATE).edit().putInt(k+"w",wantedW).putInt(k+"h",automaticHeight?-1:wantedH).putInt(k+"x",wantedX).putInt(k+"y",wantedY).apply();}
    private void refreshMove(){
        if(moveButton==null)return;moveButton.setTextColor(unlocked?0xff72e2d5:0xffb8c8d8);controlRail.setBackground(bg(unlocked?0xff12565c:0xff26384b,unlocked?0xff50c8c0:EDGE,8));
        gestureSurface.setVisibility(unlocked&&!settings?View.VISIBLE:View.GONE);moveButton.setContentDescription(unlocked?"تثبيت النافذة":"تحريك النافذة وتغيير حجمها بإصبعين");
    }
    private void head(){
        bar.removeAllViews();bar.setVisibility(View.GONE);controlRail.removeAllViews();
        TextView close=chip("×",0xff652a30,mode==2?this::closeWriting:()->{if(settings){discardSettings();group="";showVideo();}else closeVideo();});close.setTextColor(0xfffca5a5);close.setTextSize(20);
        LinearLayout.LayoutParams closeLp=new LinearLayout.LayoutParams(-1,0,2);closeLp.bottomMargin=dp(GAP);controlRail.addView(close,closeLp);
        moveButton=new TextView(this){
            private final Paint arrow=new Paint(Paint.ANTI_ALIAS_FLAG);
            @Override protected void onDraw(Canvas c){super.onDraw(c);float r=Math.min(dp(11),Math.min(getWidth(),getHeight())*.34f);arrow.setColor(getCurrentTextColor());arrow.setStrokeWidth(dp(2));arrow.setStrokeCap(Paint.Cap.ROUND);c.save();c.translate(getWidth()/2f,getHeight()/2f);for(int i=0;i<4;i++){c.drawLine(0,0,r,0,arrow);c.drawLine(r,0,r*.48f,-r*.42f,arrow);c.drawLine(r,0,r*.48f,r*.42f,arrow);c.rotate(90);}c.restore();}
        };
        moveButton.setOnClickListener(v->{if(settings)return;unlocked=!unlocked;refreshMove();if(!unlocked&&mode==1&&valid()&&gridWidth>=0&&gridWidth!=contentWidth())showVideo();});controlRail.addView(moveButton,new LinearLayout.LayoutParams(-1,0,3));
        applyRail();refreshMove();
    }
    private void remeasure(){if(window!=null){fit();final FrameLayout current=window;current.post(()->{if(window==current)fit();});}}
    private void equalRow(LinearLayout parent,View... views){
        LinearLayout r=row();for(View v:views){LinearLayout.LayoutParams p=new LinearLayout.LayoutParams(0,dp(CELL),1);if(r.getChildCount()>0)p.rightMargin=dp(4);r.addView(v,0,p);}LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(-1,-2);if(parent.getChildCount()>0)lp.topMargin=dp(GAP);parent.addView(r,lp);
    }
    private void directDelete(){
        if(mode!=1||!valid()||settings)return;
        if(first==0&&last==cues[cue].length()){deleteCurrentLine();return;}
        ReviewTextDelete.Edit e=LabDirectEdit.delete(cues[cue],first,last);
        if(e==null){say("لا يوجد تحديد مناسب");return;}
        if(LabDirectEdit.empty(e.text)){deleteCurrentLine();return;}
        if(commit(e.text)){group="";refreshSelection(e.start,e.end);say("تم الحذف");}
    }
    private TextView actionDelete(){
        TextView v=chip("حذف",0xff7f1d1d,this::directDelete);
        v.setContentDescription("حذف المحدد مباشرةً، اضغط مطولاً لتحديد نطاق");
        v.setOnLongClickListener(w->{if(settings||mode!=1||!valid())return false;group="";pendingMark="";quickRange=rangePicking=true;showVideo();say("المس آخر كلمة ثم اضغط حذف");return true;});return v;
    }
    private View guideIcon(String section){
        View icon=new View(this){
            final Paint pen=new Paint(Paint.ANTI_ALIAS_FLAG);
            @Override protected void onDraw(Canvas canvas){
                super.onDraw(canvas);float size=Math.min(getWidth(),getHeight())*.65f;
                canvas.save();canvas.translate((getWidth()-size)/2,(getHeight()-size)/2);canvas.scale(size/24f,size/24f);
                pen.setColor(0xff8acbd5);pen.setStyle(Paint.Style.STROKE);pen.setStrokeWidth(1.6f);pen.setStrokeJoin(Paint.Join.ROUND);pen.setStrokeCap(Paint.Cap.ROUND);
                Path p=new Path();p.moveTo(12,5);p.cubicTo(8,2,4,3,2,4);p.lineTo(2,19);p.cubicTo(5,17,9,18,12,21);p.cubicTo(15,18,19,17,22,19);p.lineTo(22,4);p.cubicTo(18,2,15,3,12,5);p.close();canvas.drawPath(p,pen);
                canvas.drawLine(12,5,12,21,pen);
                for(int y=8;y<=14;y+=3){canvas.drawLine(5,y,9,y+1,pen);canvas.drawLine(15,y+1,19,y,pen);}canvas.restore();
            }
        };
        icon.setBackground(bg(CHIP,EDGE,7));icon.setContentDescription("دليل الاستخدام");icon.setFocusable(true);icon.setOnClickListener(v->showGuide(section));return icon;
    }
    private void showGuide(String section){
        boolean deletion=section.startsWith("delete"),writingGuide="deleteWriting".equals(section);
        String title=deletion?"دليل الحذف السريع":"دليل ترتيب الأدوات";
        String[] steps=deletion?new String[]{
            "حدد كلمة أو علامة ثم اضغط حذف مباشرةً.",
            "لحذف عدة كلمات، اضغط مطولاً على حذف ثم المس آخر كلمة واضغط حذف.",
            "عند تحديد علامة مزدوجة تُزال العلامتان دون حذف الاسم.",
            writingGuide?"حدد النص المطلوب في خانة الكتابة. التعديلات تبقى في المسودة حتى تحفظها.":"يمكن أيضاً لمس آخر كلمة مطولاً لتوسيع التحديد.",
            "حذف السطر كاملاً يزيل سطر الترجمة. استخدم تراجع لاستعادته.",
            "يمكن إخفاء نافذة ما بعد الحذف وإعادتها من قائمة النقاط الثلاث (⋮) ثم إعدادات النوافذ والتنبيهات.",
            "أداة التشكيل تزيل الحركات دون حذف الحروف."
        }:new String[]{
            "الصف الثاني يجمع الأدوات والبدائل؛ مرّر أفقياً عند الحاجة.",
            "اضغط ترتيب، ثم المس الأداة ومكانها الجديد، أو اسحبها.",
            "اضغط تم لحفظ الترتيب. إلغاء أو × يعيدان الترتيب السابق.",
            "حدد الكلمات ثم اضغط الأقواس أو التنصيص. المس الواو في أول الكلمة لتغيير تحديدها دون نافذة إضافية."
        };
        LinearLayout content=col(),list=col();
        for(int i=0;i<steps.length;i++){
            TextView t=new TextView(this);t.setText(arabic(i+1)+" ـ "+steps[i]);t.setTextColor(INK);t.setTextSize(14);t.setGravity(Gravity.RIGHT);t.setTextDirection(View.TEXT_DIRECTION_RTL);t.setPadding(dp(GAP),dp(GAP),dp(GAP),dp(GAP));
            LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(-1,-2);if(i>0)lp.topMargin=dp(GAP);list.addView(t,lp);
        }
        ScrollView scroll=new ScrollView(this);scroll.setFillViewport(false);scroll.addView(list,new ScrollView.LayoutParams(-1,-2));
        int max=Math.max(dp(96),Math.min(dp(310),getResources().getDisplayMetrics().heightPixels-dp(180)));
        list.measure(View.MeasureSpec.makeMeasureSpec(Math.max(1,Math.min(dp(360),getResources().getDisplayMetrics().widthPixels-dp(16))-dp(GAP)*2),View.MeasureSpec.EXACTLY),View.MeasureSpec.makeMeasureSpec(0,View.MeasureSpec.UNSPECIFIED));
        content.addView(scroll,new LinearLayout.LayoutParams(-1,Math.min(max,list.getMeasuredHeight())));
        Dialog d=panelDialog(title,content);equalRow(content,chip("✓ تم",GREEN,d::dismiss));
    }
    private void showVideo(){
        if(mode!=1||!valid())return;ensureWindow();String panel=settings?"sorting":group;
        boolean same=panel.equals(drawnPanel);int vertical=0;restoreHorizontal.clear();drawnStrip=0;
        if(same)for(int i=0;i<fixedControls.getChildCount();i++){View v=fixedControls.getChildAt(i);if(v instanceof HorizontalScrollView){HorizontalScrollView h=(HorizontalScrollView)v;View cells=h.getChildAt(0);restoreHorizontal.add(Math.max(0,cells.getWidth()-h.getWidth()-h.getScrollX()));}}
        drawnPanel=panel;gridWidth=-1;head();fixedControls.removeAllViews();body.removeAllViews();windowScroll.scrollTo(0,0);render();
        if(!settings&&!rangePicking&&("diacritics".equals(group)||"symbols".equals(group))){if("diacritics".equals(group))drawMarks();else drawSigns();remeasure();return;}
        TextView edit=chip("تعديل",CHIP,()->showWriting(false));
        TextView delete=actionDelete(),undo=chip("↶ تراجع",CHIP,()->{group="";pendingMark="";rangePicking=quickRange=false;undoVideo();});
        TextView reorder=chip(settings?"✓ تم":"ترتيب ⇄",settings?GREEN:0xff155761,()->{
            if(settings){saveToolSettings();return;}
            deleteDraft=null;group="";pendingMark="";rangePicking=quickRange=false;beginSettings();showVideo();
        });
        reorder.setOnLongClickListener(v->{showGuide("tools");return true;});
        enabled(edit,!settings&&!rangePicking&&deleteDraft==null);enabled(delete,!settings&&!rangePicking);enabled(undo,!settings&&deleteDraft==null&&!history.isEmpty());enabled(reorder,deleteDraft==null&&!rangePicking);
        equalRow(fixedControls,delete,edit,undo,reorder);
        drawToolRow();
        if(settings)say("اختر أداة ثم مكانها — اضغط تم للحفظ أو × للإلغاء");
        else if(rangePicking)say("المس آخر كلمة لتحديد النطاق");
        remeasure();final ScrollView sc=windowScroll;if(sc!=null)sc.post(()->{if(windowScroll==sc)sc.scrollTo(0,vertical);});
    }
    private void drawToolRow(){
        ArrayList<View> chips=new ArrayList<>();
        final ArrayList<String> current=orderDraft;
        ArrayList<String> entries=order();
        for(int i=0;i<entries.size();i++){
            final int at=i;final String id=entries.get(i);
            if(settings&&current!=null){
                TextView c=chip(arabic(i+1)+"\n"+label(id),sortPick==i?GREEN:CHIP,()->{
                    if(!settings||orderDraft!=current)return;
                    if(sortPick<0)sortPick=at;else if(sortPick==at)sortPick=-1;else{Collections.swap(current,sortPick,at);sortPick=-1;}showVideo();
                });
                c.setOnLongClickListener(v->v.startDragAndDrop(android.content.ClipData.newPlainText("tool",id),new View.DragShadowBuilder(v),new Object[]{current,at},0));
                c.setOnDragListener((v,e)->{Object state=e.getLocalState();if(!(state instanceof Object[]))return false;Object[] a=(Object[])state;if(a.length!=2||a[0]!=current||!settings||orderDraft!=current)return false;
                    if(e.getAction()==DragEvent.ACTION_DROP){Collections.swap(current,(Integer)a[1],at);sortPick=-1;final FrameLayout frame=window;stage.post(()->{if(window==frame&&settings&&orderDraft==current)showVideo();});}return true;});
                chips.add(c);
            }else{
                TextView c=chip(label(id),id.equals(group)||id.equals(pendingMark)?GREEN:CHIP,()->{
                    if(deleteDraft!=null||rangePicking)return;
                    if(id.equals(group)&&("symbols".equals(id)||"diacritics".equals(id))){group="";showVideo();return;}
                    group="";runTool(id);
                });
                enabled(c,deleteDraft==null&&!rangePicking);
                
                chips.add(c);
            }
        }
        if(!settings&&!rangePicking){ArrayList<View> combined=alternativeViews();combined.addAll(chips);chips=combined;}
        if(chips.size()<=4)equalRow(fixedControls,chips.toArray(new View[0]));
        else{gridWidth=contentWidth();stripPixels(fixedControls,chips,Math.max(dp(48),(gridWidth-3*dp(GAP))/4));}
    }
    private void remember(){if(history.size()>=30){history.removeFirst();historySelection.removeFirst();historyTimes.removeFirst();}history.addLast(cues.clone());historyTimes.addLast(times.clone());historySelection.addLast(new int[]{cue,first,last});}
    private void refreshSelection(int a,int b){
        if(cues.length==0){showDeletedPanel();return;}int[] selection=LabSelection.after(cues[cue],a,b);first=selection[0];last=selection[1];letter=-1;pendingMark="";rangePicking=false;quickRange=false;
        if(!valid()){closeVideo();return;}mode=1;showVideo();
    }
    private void commitKeepingSelection(String next,int a,int b){if(commit(next))refreshSelection(a,b);}
    private boolean commit(String next){
        if(next==null||next.equals(cues[cue]))return false;
        if(next.length()>400||!VideoWordEdit.hasVisibleText(next)){say("لا يمكن حذف السطر كله أو تجاوز ٤٠٠ حرف");return false;}
        remember();cues[cue]=next;return true;
    }
    private void editSelection(String replacement){
        if(!valid())return;String before=cues[cue];String next=before.substring(0,first)+replacement+before.substring(last);commitKeepingSelection(next,first,first+replacement.length());
    }
    private void undoVideo(){undo(mode==1&&!"deleted".equals(group));}
    private void undo(boolean keepWindow){if(mode==3||mode==2){say("احفظ النص أو أغلق الكتابة أولاً");return;}if(history.isEmpty()){say("لا يوجد تراجع");return;}cues=history.removeLast();times=historyTimes.removeLast();int[] old=historySelection.removeLast();cue=Math.max(0,Math.min(old[0],cues.length-1));group="";inlineAfterDelete=-1;hideDeleteNoticeDraft=false;deleteDraft=null;discardSettings();if(keepWindow&&cues.length>0){first=old[1];last=old[2];letter=-1;rangePicking=quickRange=false;pendingMark="";if(valid()){mode=1;showVideo();}else refreshSelection(first,last);}else closeVideo();say("تم التراجع");}
    private void runTool(String id){
        if(!valid())return;
        switch(id){
            case "paren":case "quote":applyPair(id);break;
            case "delete":directDelete();break;
            case "diacritics":group=id;letter=VideoWordEdit.letters(cues[cue],first,last).isEmpty()?-1:0;showVideo();break;
            case "symbols":group=id;showVideo();break;
            case "music":{String old=cues[cue],next=UnifiedLabText.music(old);int shift=next.length()>old.length()?2:-2;commitKeepingSelection(next,first+shift,last+shift);break;}
            case "clear":applyDelete(ReviewTextDelete.Action.MARKS,false);break;
            case "clearDiacritics":applyDelete(ReviewTextDelete.Action.DIACRITICS,false);break;
            case "undo":undoVideo();break;
            case "balance":String s=cues[cue];if(s.contains("\n")){commitKeepingSelection(s.replace('\n',' '),first,last);}else{int a=s.lastIndexOf(' ',s.length()/2),b=s.indexOf(' ',s.length()/2);int p=a<0?b:b<0?a:s.length()/2-a<b-s.length()/2?a:b;if(p>0)commitKeepingSelection(s.substring(0,p)+"\n"+s.substring(p+1),first,last);}break;
            case "cut":confirmPanel("قص عند نهاية التحديد","تقسيم النص التجريبي إلى سطرين","قص",this::cut);break;
            case "transfer":confirmPanel("نقل الكلمات","نقل المحدد إلى السطر التالي","نقل",this::transfer);break;
        }
    }
    private void cut(){String s=cues[cue];if(last<=0||last>=s.length())return;String a=s.substring(0,last).trim(),b=s.substring(last).trim();if(a.isEmpty()||b.isEmpty())return;long[] nextTimes=LabTimeline.split(times,cue);if(nextTimes==null){say("التوقيت أقصر من أن يُقسّم");return;}remember();ArrayList<String> list=new ArrayList<>(Arrays.asList(cues));list.set(cue,a);list.add(cue+1,b);cues=list.toArray(new String[0]);times=nextTimes;refreshSelection(first,last);}
    private void transfer(){if(!valid()||cue+1>=cues.length){say("لا يوجد سطر تالٍ");return;}String s=cues[cue],selected=s.substring(first,last);ReviewTextDelete.Edit e=ReviewTextDelete.apply(s,first,last,ReviewTextDelete.Action.TEXT);if(e==null||!VideoWordEdit.hasVisibleText(e.text))return;String next=selected+" "+cues[cue+1];if(next.length()>400)return;remember();cues[cue]=e.text;cues[cue+1]=next;refreshSelection(e.start,e.end);}
    private void applyPair(String mark){
        if(!valid())return;
        ReviewTextDelete.Edit edit=LabSmartPair.direct(cues[cue],first,last,"quote".equals(mark));
        if(edit==null){say("حدد كلمة أو نطاقاً متوازناً");showVideo();return;}
        commitKeepingSelection(edit.text,edit.start,edit.end);
    }
    private TextView alternativeChip(String form){
        TextView t=new TextView(this){
            private final Paint stroke=new Paint(Paint.ANTI_ALIAS_FLAG);
            @Override protected void onDraw(Canvas canvas){
                super.onDraw(canvas);float d=dp(1),phase=(android.os.SystemClock.uptimeMillis()%1800)/1800f;
                stroke.setStyle(Paint.Style.STROKE);stroke.setStrokeWidth(d*1.2f);stroke.setColor(0xff70e3da);
                stroke.setPathEffect(new DashPathEffect(new float[]{dp(18),dp(10)},-phase*dp(28)));
                canvas.drawRoundRect(d,d,getWidth()-d,getHeight()-d,dp(7),dp(7),stroke);
                if(isShown())postInvalidateDelayed(48);
            }
        };
        t.setText(form);t.setTextColor(INK);t.setTextSize(13);t.setGravity(Gravity.CENTER);t.setMaxLines(2);t.setPadding(dp(3),0,dp(3),0);t.setBackground(bg(CHIP,EDGE,7));t.setOnClickListener(v->editSelection(form));return t;
    }
    private final Map<String,List<String>> addedForms=new HashMap<>();
    private void loadAddedForms(){
        try{
            org.json.JSONObject data=new org.json.JSONObject(getPreferences(MODE_PRIVATE).getString("lab_added_forms","{}"));
            Iterator<String> keys=data.keys();while(keys.hasNext()){
                String k=keys.next();org.json.JSONArray values=data.optJSONArray(k);if(values==null)continue;
                ArrayList<String> list=new ArrayList<>();for(int i=0;i<values.length();i++){String v=values.optString(i,"");if(!v.isEmpty()&&!list.contains(v))list.add(v);}if(!list.isEmpty())addedForms.put(k,list);
            }
        }catch(org.json.JSONException ignored){}
    }
    private boolean persistAddedForms(){
        try{
            org.json.JSONObject data=new org.json.JSONObject();
            for(Map.Entry<String,List<String>> e:addedForms.entrySet())data.put(e.getKey(),new org.json.JSONArray(e.getValue()));
            return getPreferences(MODE_PRIVATE).edit().putString("lab_added_forms",data.toString()).commit();
        }catch(org.json.JSONException e){return false;}
    }
    private Dialog panelDialog(String title,LinearLayout content){
        if(activeDialog!=null)activeDialog.dismiss();
        Dialog dialog=new Dialog(this);dialog.requestWindowFeature(Window.FEATURE_NO_TITLE);
        LinearLayout panel=col();panel.setBackground(bg(PANEL,EDGE,12));panel.setPadding(dp(GAP),dp(GAP),dp(GAP),dp(GAP));
        LinearLayout header=row();TextView caption=chip(title,PANEL,null);caption.setTextSize(16);caption.setBackgroundColor(Color.TRANSPARENT);
        TextView x=chip("×",0xff652a30,dialog::dismiss);x.setTextColor(0xfffca5a5);x.setTextSize(20);
        header.addView(caption,new LinearLayout.LayoutParams(0,dp(CELL),1));LinearLayout.LayoutParams xp=new LinearLayout.LayoutParams(dp(34),dp(CELL));xp.leftMargin=dp(GAP);header.addView(x,xp);panel.addView(header);
        LinearLayout.LayoutParams cp=new LinearLayout.LayoutParams(-1,-2);cp.topMargin=dp(GAP);panel.addView(content,cp);
        dialog.setContentView(panel);dialog.setCancelable(true);dialog.setCanceledOnTouchOutside(false);
        dialog.setOnDismissListener(d->{if(activeDialog==dialog)activeDialog=null;});activeDialog=dialog;
        dialog.show();Window w=dialog.getWindow();if(w!=null){
            w.setBackgroundDrawable(new android.graphics.drawable.ColorDrawable(Color.TRANSPARENT));
            w.setLayout(Math.min(dp(360),getResources().getDisplayMetrics().widthPixels-dp(16)),-2);
            w.setSoftInputMode(WindowManager.LayoutParams.SOFT_INPUT_ADJUST_RESIZE|WindowManager.LayoutParams.SOFT_INPUT_STATE_ALWAYS_HIDDEN);
        }return dialog;
    }
    private void confirmPanel(String title,String message,String action,Runnable accepted){
        LinearLayout content=col();TextView text=chip(message,PANEL,null);text.setBackgroundColor(Color.TRANSPARENT);text.setMaxLines(4);text.setPadding(dp(GAP),dp(GAP),dp(GAP),dp(GAP));content.addView(text,new LinearLayout.LayoutParams(-1,-2));
        Dialog d=panelDialog(title,content);
        equalRow(content,chip(action,GREEN,()->{d.dismiss();accepted.run();}),chip("إلغاء",CHIP,d::dismiss));
    }
    private void addAlternative(){
        if(mode!=1||!valid()||settings||deleteDraft!=null)return;group="";showVideo();final int target=cue,a=first,b=last;final String key=cues[cue].substring(a,b);
        LinearLayout content=col();EditText e=new EditText(this);e.setTextColor(INK);e.setHintTextColor(0xffa5b4c5);e.setHint("الصيغة الجديدة");e.setTextSize(17);e.setTextDirection(View.TEXT_DIRECTION_FIRST_STRONG);e.setGravity(Gravity.RIGHT|Gravity.CENTER_VERTICAL);
        e.setSingleLine(true);e.setInputType(android.text.InputType.TYPE_CLASS_TEXT);e.setImeOptions(android.view.inputmethod.EditorInfo.IME_FLAG_NO_EXTRACT_UI|android.view.inputmethod.EditorInfo.IME_FLAG_NO_FULLSCREEN|android.view.inputmethod.EditorInfo.IME_ACTION_DONE);
        e.setBackground(bg(BG,0xff60b9be,8));e.setPadding(dp(GAP),dp(GAP),dp(GAP),dp(GAP));content.addView(e,new LinearLayout.LayoutParams(-1,dp(CELL)));
        TextView error=chip("",PANEL,null);error.setTextColor(0xffffa5a5);error.setBackgroundColor(Color.TRANSPARENT);error.setVisibility(View.GONE);content.addView(error,new LinearLayout.LayoutParams(-1,-2));
        Dialog d=panelDialog("إضافة صيغة",content);
        Runnable submit=()->{
            String v=e.getText().toString().trim();String problem=null;
            if(v.isEmpty())problem="اكتب الصيغة أولاً";else if(v.equals(key))problem="الصيغة مطابقة للكلمة";else if(v.length()>400||cues[target].length()-(b-a)+v.length()>400)problem="الصيغة طويلة جداً";
            else if(addedForms.getOrDefault(key,Collections.emptyList()).contains(v))problem="الصيغة موجودة بالفعل";
            if(problem!=null){error.setText(problem);error.setVisibility(View.VISIBLE);return;}
            if(mode!=1||cue!=target||!valid()||first!=a||last!=b||!cues[cue].substring(a,b).equals(key)){d.dismiss();return;}
            List<String> forms=addedForms.computeIfAbsent(key,k->new ArrayList<>());forms.add(v);
            if(!persistAddedForms()){forms.remove(v);error.setText("تعذر حفظ الصيغة");error.setVisibility(View.VISIBLE);return;}
            ((InputMethodManager)getSystemService(INPUT_METHOD_SERVICE)).hideSoftInputFromWindow(e.getWindowToken(),0);d.dismiss();group="";showVideo();say("تمت إضافة الصيغة");
        };
        equalRow(content,chip("إضافة",GREEN,submit),chip("إلغاء",CHIP,d::dismiss));
        e.setOnEditorActionListener((v,action,event)->{if(action==android.view.inputmethod.EditorInfo.IME_ACTION_DONE){submit.run();return true;}return false;});e.requestFocus();
        e.post(()->{if(d.isShowing())((InputMethodManager)getSystemService(INPUT_METHOD_SERVICE)).showSoftInput(e,InputMethodManager.SHOW_IMPLICIT);});
    }
    private ArrayList<View> alternativeViews(){
        String word=cues[cue].substring(first,last);LinkedHashSet<String> all=new LinkedHashSet<>();
        for(String[] forms:new String[][]{{"تريد","تريدين","يريد"},{"أنت","أنتِ","أنتم"},{"أحمد","احمد"}})if(Arrays.asList(forms).contains(word))all.addAll(Arrays.asList(forms));
        all.addAll(addedForms.getOrDefault(word,Collections.emptyList()));
        for(Map.Entry<String,List<String>> entry:addedForms.entrySet())if(entry.getValue().contains(word)){all.add(entry.getKey());all.addAll(entry.getValue());}
        ArrayList<View> chips=new ArrayList<>();for(String form:all)if(!form.equals(word))chips.add(alternativeChip(form));return chips;
    }
    private boolean showDeleteNotice(){return getPreferences(MODE_PRIVATE).getBoolean(SHOW_DELETE_NOTICE,true);}
    private boolean setDeleteNotice(boolean show){return getPreferences(MODE_PRIVATE).edit().putBoolean(SHOW_DELETE_NOTICE,show).commit();}
    private void finishDeletedPanel(){
        if(!"deleted".equals(group))return;
        if(hideDeleteNoticeDraft&&!setDeleteNotice(false)){say("تعذر حفظ الإعداد، حاول مجدداً");return;}
        int target=inlineAfterDelete;inlineAfterDelete=-1;closeVideo();
        if(target>=0&&target<cues.length)showInline(target,false,true);
        say("تم حذف السطر — التراجع من قائمة النقاط الثلاث");
    }
    private void showDeletedPanel(){
        mode=1;group="deleted";first=last=letter=-1;deleteDraft=null;ensureWindow();head();fixedControls.removeAllViews();body.removeAllViews();gridWidth=-1;
        equalRow(fixedControls,chip("✓ تم",GREEN,this::finishDeletedPanel),chip("تراجع",CHIP,this::undoVideo));
        CheckBox skip=new CheckBox(this);skip.setText("عدم إظهار هذه النافذة مرة أخرى");skip.setTextColor(INK);skip.setTextSize(12);skip.setButtonTintList(android.content.res.ColorStateList.valueOf(0xff83cbd3));skip.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);skip.setGravity(Gravity.RIGHT|Gravity.CENTER_VERTICAL);skip.setChecked(hideDeleteNoticeDraft);
        skip.setOnCheckedChangeListener((v,checked)->hideDeleteNoticeDraft=checked);
        body.addView(skip,new LinearLayout.LayoutParams(-1,-2));render();remeasure();
    }
    private void deleteCurrentLine(){
        if(cue<0||cue>=cues.length)return;
        remember();cues=LabDeleteChoice.removeLine(cues,cue);times=LabTimeline.remove(times,cue);cue=Math.max(0,Math.min(cue,cues.length-1));
        discardSettings();pendingMark="";rangePicking=quickRange=false;hideDeleteNoticeDraft=false;
        if(showDeleteNotice()){showDeletedPanel();say("تم حذف السطر — يمكنك التراجع");}
        else{closeVideo();say("تم حذف السطر — التراجع من قائمة النقاط الثلاث");}
    }
    private void showMainMenu(){
        if(mode==3&&!finishInline(true))return;
        LinearLayout content=col();Dialog d=panelDialog("القائمة",content);
        equalRow(content,chip("إعدادات النوافذ والتنبيهات",CHIP,()->{d.dismiss();showNoticeSettings();}));
        TextView writing=chip("نافذة الكتابة",CHIP,()->{d.dismiss();showWriting(false);});enabled(writing,mode==1&&valid()&&!settings&&!rangePicking);equalRow(content,writing);
        TextView dictionary=chip("القاموس — إضافة صيغة للكلمة",CHIP,()->{d.dismiss();addAlternative();});enabled(dictionary,mode==1&&valid()&&!settings&&deleteDraft==null);equalRow(content,dictionary);
        TextView undo=chip("تراجع عن آخر تعديل",CHIP,()->{d.dismiss();if(mode!=2&&mode!=3&&!settings){deleteDraft=null;hideDeleteNoticeDraft=false;undo(false);}});
        enabled(undo,mode!=2&&mode!=3&&!settings&&!history.isEmpty());equalRow(content,undo);
    }
    private View eyeButton(boolean shown,Runnable toggle){
        View v=new View(this){
            final Paint pen=new Paint(Paint.ANTI_ALIAS_FLAG);
            @Override protected void onDraw(Canvas canvas){
                super.onDraw(canvas);float size=Math.min(getWidth(),getHeight())*.62f;canvas.save();canvas.translate((getWidth()-size)/2,(getHeight()-size)/2);canvas.scale(size/24f,size/24f);
                pen.setColor(Color.WHITE);pen.setStyle(Paint.Style.STROKE);pen.setStrokeWidth(1.8f);pen.setStrokeCap(Paint.Cap.ROUND);pen.setStrokeJoin(Paint.Join.ROUND);
                Path eye=new Path();eye.moveTo(2,12);eye.cubicTo(7,3,17,3,22,12);eye.cubicTo(17,21,7,21,2,12);eye.close();canvas.drawPath(eye,pen);canvas.drawCircle(12,12,3,pen);
                if(!shown)canvas.drawLine(3,3,21,21,pen);canvas.restore();
            }
        };
        v.setBackground(bg(shown?0xff166534:RED,shown?0xff65d59a:0xffb45b60,7));v.setContentDescription(shown?"إخفاء نافذة حذف السطر":"إظهار نافذة حذف السطر");v.setFocusable(true);v.setOnClickListener(w->toggle.run());return v;
    }
    private void showNoticeSettings(){
        LinearLayout content=col();Dialog d=panelDialog("إعدادات النوافذ والتنبيهات",content);
        Runnable refresh=()->{d.dismiss();showNoticeSettings();};
        boolean shown=showDeleteNotice();
        LinearLayout r=row();TextView label=chip("نافذة حذف السطر بالكامل\n"+(shown?"ظاهرة":"مخفية"),PANEL,null);label.setBackgroundColor(Color.TRANSPARENT);
        r.addView(eyeButton(shown,()->{if(setDeleteNotice(!shown))refresh.run();else say("تعذر حفظ الإعداد");}),new LinearLayout.LayoutParams(dp(CELL),dp(CELL)));
        LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(0,dp(CELL),1);lp.leftMargin=dp(GAP);r.addView(label,lp);content.addView(r);
        equalRow(content,chip("استعادة الإعدادات الافتراضية",CHIP,()->{if(setDeleteNotice(true))refresh.run();else say("تعذر حفظ الإعداد");}));
        equalRow(content,chip("✓ تم",GREEN,d::dismiss));
    }
    private void applyDelete(ReviewTextDelete.Action action,boolean writing){
        if(writing?(mode!=2||input==null):(mode!=1||!valid()))return;
        String s=writing?input.getText().toString():cues[cue];int a=writing?input.getSelectionStart():first,b=writing?input.getSelectionEnd():last;
        ReviewTextDelete.Edit e=ReviewTextDelete.apply(s,a,b,action);if(e==null){say(action==ReviewTextDelete.Action.MARKS?"لا توجد علامات للإزالة":action==ReviewTextDelete.Action.DIACRITICS?"لا يوجد تشكيل للإزالة":"لا يوجد تحديد مناسب");return;}
        if(action==ReviewTextDelete.Action.TEXT&&!LabDeleteChoice.meaningful(e.text)){if(writing){input.setText("");input.setSelection(0);say("تم حذف نص المسودة");}else deleteCurrentLine();return;}
        if(!VideoWordEdit.hasVisibleText(e.text)){say("لا يوجد نص متبقٍ");return;}
        if(writing){input.setText(e.text);input.setSelection(e.start,e.end);say("تم تعديل المسودة");}else if(commit(e.text)){if("delete".equals(group))group="";refreshSelection(e.start,e.end);say(action==ReviewTextDelete.Action.TEXT?"تم الحذف":"تمت الإزالة");}
    }
    private TextView backTool(){return chip("↩ عودة",0xff155761,()->{group="";letter=-1;showVideo();});}
    private void drawMarks(){
        List<ArabicLetterEdit.Range> letters=VideoWordEdit.letters(cues[cue],first,last);ArrayList<View> chips=new ArrayList<>();
        chips.add(backTool());
        for(int i=0;i<letters.size();i++){final int at=i;ArabicLetterEdit.Range r=letters.get(i);TextView t=chip(cues[cue].substring(r.start,r.end),letter==i?GREEN:CHIP,()->{letter=at;showVideo();});t.setTextSize(19);chips.add(t);}
        strip(fixedControls,chips,48);
        chips=new ArrayList<>();TextView clear=chip("⌫",RED,()->mark(-1));clear.setTextSize(22);clear.setContentDescription("إزالة تشكيل الحرف؛ ضغط مطول لإزالة تشكيل الكلمة");enabled(clear,letter>=0);clear.setOnLongClickListener(v->{String old=cues[cue];ReviewTextDelete.Edit e=ReviewTextDelete.apply(old,first,last,ReviewTextDelete.Action.DIACRITICS);if(e!=null&&commit(e.text)){last+=e.text.length()-old.length();showVideo();}return true;});chips.add(clear);
        for(int i=0;i<8;i++){final int at=i;MarkView v=new MarkView(i);v.setOnClickListener(x->mark(at));enabled(v,letter>=0);if(letter>=0&&letter<letters.size()){ArabicLetterEdit.Range r=letters.get(letter);if(cues[cue].substring(r.start,r.end).contains(ArabicLetterEdit.MARKS[i]))v.setBackground(bg(GREEN,0xff65d59a,8));}chips.add(v);}strip(fixedControls,chips,48);
    }
    private void mark(int k){if(letter<0||!valid())return;String s=cues[cue],next=VideoWordEdit.toggleLetter(s,first,last,letter,k);if(commit(next)){last+=next.length()-s.length();showVideo();}}
    private void setSymbolSide(boolean before){symbolBefore=before;getPreferences(MODE_PRIVATE).edit().putBoolean("symbol_before",before).apply();showVideo();}
    private void drawSigns(){
        equalRow(fixedControls,backTool(),chip("قبل الكلمة",symbolBefore?GREEN:CHIP,()->setSymbolSide(true)),chip("بعد الكلمة",!symbolBefore?GREEN:CHIP,()->setSymbolSide(false)));
        ArrayList<View> chips=new ArrayList<>();for(String sign:SIGNS){TextView v=chip(sign,CHIP,()->{ReviewTextDelete.Edit e=LabDirectEdit.sign(cues[cue],first,last,sign,symbolBefore);if(e!=null){if(LabDirectEdit.empty(e.text)){deleteCurrentLine();return;}if(commit(e.text)){first=e.start;last=e.end;showVideo();}}});v.setTextSize(20);chips.add(v);}strip(fixedControls,chips,48);
    }
    private void showWriting(boolean restore){
        if(!restore){deleteDraft=null;if(!valid())return;draft=cues[cue];draftUndo.clear();writingDelete=false;restoredA=first;restoredB=last;}
        removeWindow();mode=2;discardSettings();ensureWindow();head();
        LinearLayout actions=col();body.addView(actions);rebuildWritingActions(actions);
        input=new EditText(this);input.setTextColor(INK);input.setTextSize(17);input.setTextDirection(View.TEXT_DIRECTION_FIRST_STRONG);input.setGravity(Gravity.RIGHT|Gravity.TOP);input.setInputType(android.text.InputType.TYPE_CLASS_TEXT|android.text.InputType.TYPE_TEXT_FLAG_MULTI_LINE);input.setImeOptions(android.view.inputmethod.EditorInfo.IME_FLAG_NO_EXTRACT_UI|android.view.inputmethod.EditorInfo.IME_FLAG_NO_FULLSCREEN);
        input.setBackground(bg(BG,0xff60b9be,8));input.setPadding(dp(GAP),dp(GAP),dp(GAP),dp(GAP));input.setMinLines(2);input.setMaxLines(5);input.setText(draft);LinearLayout.LayoutParams inputLp=new LinearLayout.LayoutParams(-1,-2);inputLp.topMargin=dp(GAP);body.addView(input,inputLp);
        int a=Math.max(0,Math.min(input.length(),restoredA)),b=Math.max(0,Math.min(input.length(),restoredB));input.setSelection(Math.min(a,b),Math.max(a,b));
        input.addTextChangedListener(new TextWatcher(){public void beforeTextChanged(CharSequence s,int start,int count,int after){if(!internal){if(draftUndo.size()>=50)draftUndo.removeFirst();draftUndo.addLast(s.toString());}}public void onTextChanged(CharSequence s,int st,int before,int count){}public void afterTextChanged(Editable e){draft=e.toString();}});
        render();remeasure();input.requestFocus();if(!restore)input.post(()->{if(mode==2&&input!=null)((InputMethodManager)getSystemService(INPUT_METHOD_SERVICE)).showSoftInput(input,InputMethodManager.SHOW_IMPLICIT);});
    }
    private void rebuildWritingActions(LinearLayout actions){
        actions.removeAllViews();TextView delete=chip("حذف",RED,()->{
            if(input==null)return;int a=Math.min(input.getSelectionStart(),input.getSelectionEnd()),b=Math.max(input.getSelectionStart(),input.getSelectionEnd());
            if(a<0||a==b){say("حدد النص المراد حذفه");return;}
            ReviewTextDelete.Edit e=LabDirectEdit.delete(input.getText().toString(),a,b);
            if(e!=null){input.setText(e.text);input.setSelection(Math.min(e.start,input.length()));say("تم حذف المحدد من المسودة");}
        });
        equalRow(actions,chip("حفظ",GREEN,this::saveWriting),delete,chip("تراجع",CHIP,this::undoWriting));remeasure();
    }
    private void undoWriting(){if(draftUndo.isEmpty()||input==null)return;internal=true;try{input.setText(draftUndo.removeLast());input.setSelection(input.length());}finally{internal=false;}}
    private void saveWriting(){if(input==null)return;String s=input.getText().toString();if(s.length()>400){say("النص طويل جداً");return;}if(LabDirectEdit.empty(s)){((InputMethodManager)getSystemService(INPUT_METHOD_SERVICE)).hideSoftInputFromWindow(input.getWindowToken(),0);draftUndo.clear();removeWindow();mode=1;deleteCurrentLine();return;}commit(s);finishWriting();say("تم حفظ النص");}
    private void closeWriting(){if(input!=null&&!cues[cue].equals(input.getText().toString()))confirmPanel("تعديلات غير محفوظة","هل تريد تجاهل المسودة؟","تجاهل",this::finishWriting);else finishWriting();}
    private void finishWriting(){if(input!=null)((InputMethodManager)getSystemService(INPUT_METHOD_SERVICE)).hideSoftInputFromWindow(input.getWindowToken(),0);draftUndo.clear();closeVideo();}
    @Override protected void onDestroy(){if(activeDialog!=null)activeDialog.dismiss();super.onDestroy();}
    @Override public void onBackPressed(){if(mode==3){closeInline();return;}if(mode==2)closeWriting();else if(settings){discardSettings();group="";showVideo();}else if(mode==1&&("symbols".equals(group)||"diacritics".equals(group)||rangePicking)){group="";rangePicking=quickRange=false;pendingMark="";showVideo();}else if(mode==1)closeVideo();else super.onBackPressed();}
    private final class MarkView extends View{
        final int kind;final Paint ink=new Paint(Paint.ANTI_ALIAS_FLAG|Paint.SUBPIXEL_TEXT_FLAG),rule=new Paint(Paint.ANTI_ALIAS_FLAG);final Rect bounds=new Rect(),scratch=new Rect();
        MarkView(int k){super(FloatingWindowsLabActivity.this);kind=k;setBackground(bg(CHIP,EDGE,8));setContentDescription(MARK_NAMES[k]);ink.setTypeface(Typeface.DEFAULT);ink.setColor(INK);}
        boolean below(int k){return k==2||k==7;}
        @Override protected void onDraw(Canvas c){
            super.onDraw(c);float d=getResources().getDisplayMetrics().density;ink.setTextSize(TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_SP,40,getResources().getDisplayMetrics()));
            String form=FORMS[kind];ink.getTextBounds(form,0,form.length(),bounds);float x=getWidth()/2f,y=getHeight()/2f,top=dp(1),bottom=getHeight()-dp(1),left=dp(2),right=getWidth()-dp(2);
            rule.setColor(0x809bb2c7);rule.setStrokeWidth(d);rule.setStrokeCap(Paint.Cap.ROUND);
            if(!ink.hasGlyph(form)||bounds.isEmpty()){ink.setTextSize(TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_SP,19,getResources().getDisplayMetrics()));ink.setTextAlign(Paint.Align.CENTER);c.drawText("ـ"+ArabicLetterEdit.MARKS[kind],x,y-(ink.ascent()+ink.descent())/2,ink);ink.setTextAlign(Paint.Align.LEFT);return;}
            if(right-left>d)c.drawLine(left+d/2,y,right-d/2,y,rule);float up=0,down=0,w=0;
            for(int k=0;k<8;k++){if(!ink.hasGlyph(FORMS[k]))continue;ink.getTextBounds(FORMS[k],0,FORMS[k].length(),scratch);w=Math.max(w,scratch.width());if(below(k))down=Math.max(down,scratch.height());else up=Math.max(up,scratch.height());}
            float scale=CenteredMarkGeometry.scale(right-left,y-d/2-top,bottom-y-d/2,w,up,down,d,true);if(scale<=0)return;float cy=below(kind)?CenteredMarkGeometry.center(y+d/2,bottom):CenteredMarkGeometry.center(top,y-d/2);
            c.save();c.clipRect(left,top,right,bottom);c.translate(x,cy);c.scale(scale,scale);c.drawText(form,-bounds.exactCenterX(),-bounds.exactCenterY(),ink);c.restore();
        }
    }
}
