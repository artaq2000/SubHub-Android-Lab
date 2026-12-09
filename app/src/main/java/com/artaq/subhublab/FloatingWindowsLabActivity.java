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
    private static final String[] IDS={"undo","paren","symbols","diacritics","transfer","quote","cut"};
    private static final String[] LABELS={"تراجع","أقواس","رموز","تشكيل","نقل الكلمات","تنصيص","قص"};
    private static final String[] SIGNS={"؟","!","…","،",".","-","( )","\" \""};
    private static final String[] FORMS={"\ufe76","\ufe78","\ufe7a","\ufe7e","\ufe7c","\ufe70","\ufe72","\ufe74"};
    private static final String[] MARK_NAMES={"فتحة","ضمة","كسرة","سكون","شدة","تنوين فتح","تنوين ضم","تنوين كسر"};
    private static final int GAP=4, CELL=48, RAIL=32;
    private String[] cues=SAMPLES.clone();
    private int cue=0,first=-1,last=-1,letter=-1,mode=0,rowsDraft=2,sortPick=-1;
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
    private int rows(){return WordToolLayout.rows(orderDraft==null?getPreferences(MODE_PRIVATE).getInt(key("rows"),WordToolLayout.defaultRows(landscape)):rowsDraft,landscape);}
    private ArrayList<String> order(){
        if(orderDraft!=null)return new ArrayList<>(orderDraft);
        ArrayList<String> out=new ArrayList<>();Set<String> seen=new HashSet<>();List<String> known=Arrays.asList(IDS);
        for(String entry:getPreferences(MODE_PRIVATE).getString(key("order"),"").split(",")){
            String id=id(entry);if(known.contains(id)&&seen.add(id))out.add(entry);
        }
        for(String id:IDS)if(seen.add(id))out.add(id);return out;
    }
    private String id(String s){return s.startsWith("-")?s.substring(1):s;}
    private String label(String id){int i=Arrays.asList(IDS).indexOf(id);return i<0?id:LABELS[i];}
    private void beginSettings(){if(orderDraft==null){rowsDraft=rows();orderDraft=order();}settings=true;clearStatus();}
    private void discardSettings(){orderDraft=null;sorting=false;settings=false;sortPick=-1;clearStatus();}
    private void clearStatus(){if(status!=null)say("المس كلمة فوق الفيديو أو نصاً من القائمة.");}
    @Override protected void onCreate(Bundle b){
        super.onCreate(b);landscape=getResources().getConfiguration().orientation==Configuration.ORIENTATION_LANDSCAPE;
        getWindow().setSoftInputMode(WindowManager.LayoutParams.SOFT_INPUT_ADJUST_RESIZE|WindowManager.LayoutParams.SOFT_INPUT_STATE_ALWAYS_HIDDEN);
        loadAddedForms();
        if(b!=null){
            Bundle forms=b.getBundle("forms");if(forms!=null)for(String k:forms.keySet()){ArrayList<String> v=forms.getStringArrayList(k);if(v!=null)addedForms.put(k,v);}
            String[] a=b.getStringArray("cues");if(a!=null)cues=a;
            cue=Math.max(0,Math.min(cues.length-1,b.getInt("cue")));mode=b.getInt("mode");first=b.getInt("first",-1);last=b.getInt("last",-1);
            group=b.getString("group","");hideDeleteNoticeDraft=b.getBoolean("hideDeleteNoticeDraft");deleteDraft=b.getString("deleteDraft");letter=b.getInt("letter",-1);draft=b.getString("draft","");writingDelete=b.getBoolean("writingDelete");
            pendingMark=b.getString("pendingMark","");rangePicking=b.getBoolean("rangePicking");quickRange=b.getBoolean("quickRange");symbolBefore=b.getBoolean("symbolBefore");
            restoredA=b.getInt("a",-1);restoredB=b.getInt("b",-1);ArrayList<String> u=b.getStringArrayList("draftUndo");if(u!=null)draftUndo.addAll(u);
            int hn=b.getInt("historySize");for(int i=0;i<hn;i++){String[] h=b.getStringArray("h"+i);if(h!=null){history.add(h);int[] selection=b.getIntArray("hs"+i);historySelection.add(selection!=null&&selection.length==3?selection:new int[]{cue,first,last});}}
        }
        LinearLayout root=col();root.setBackgroundColor(BG);root.setPadding(dp(6),dp(4),dp(6),dp(4));root.setFocusableInTouchMode(true);setContentView(root);
        LinearLayout nav=row();nav.addView(chip("SubHub Lab 1.27 — المحرر",PANEL,null),new LinearLayout.LayoutParams(0,dp(40),1));nav.addView(chip("المختبرات",CHIP,this::onBackPressed),new LinearLayout.LayoutParams(dp(82),dp(40)));TextView menu=chip("⋮",CHIP,this::showMainMenu);menu.setTextSize(23);menu.setContentDescription("إعدادات النوافذ والتراجع");LinearLayout.LayoutParams menuLp=new LinearLayout.LayoutParams(dp(36),dp(40));menuLp.leftMargin=dp(GAP);nav.addView(menu,menuLp);root.addView(nav);
        stage=new FrameLayout(this);stage.setBackground(bg(0xff080d12,EDGE,8));root.addView(stage,new LinearLayout.LayoutParams(-1,0,1));
        LinearLayout workspace=landscape?row():col();workspace.setGravity(Gravity.TOP);workspace.setBackgroundColor(0xff0c131d);stage.addView(workspace,new FrameLayout.LayoutParams(-1,-1));
        mediaPane=col();
        workspace.addView(mediaPane,landscape?new LinearLayout.LayoutParams(0,-1,1.25f):new LinearLayout.LayoutParams(-1,0,1));
        FrameLayout video=new FrameLayout(this);video.setBackgroundColor(Color.BLACK);mediaPane.addView(video,new LinearLayout.LayoutParams(-1,0,1));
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
            chooseAt(layout.getOffsetForHorizontal(line,x));return true;
        });
        emptyUndo=chip("تراجع عن الحذف",GREEN,this::undoVideo);video.addView(emptyUndo,new FrameLayout.LayoutParams(dp(160),dp(CELL),Gravity.CENTER));emptyUndo.setVisibility(View.GONE);
        buildTimeline();
        cueScroll=new ScrollView(this);cueScroll.setFillViewport(true);cueScroll.setVerticalScrollBarEnabled(true);cueList=col();cueList.setPadding(dp(4),dp(4),dp(4),dp(4));cueScroll.addView(cueList,new ScrollView.LayoutParams(-1,-2));
        workspace.addView(cueScroll,landscape?new LinearLayout.LayoutParams(0,-1,1):new LinearLayout.LayoutParams(-1,0,1.12f));
        LinearLayout nav2=row();add(nav2,chip("التالي",CHIP,()->navigate(1)),76,40);number=chip("",PANEL,null);add(nav2,number,56,40);add(nav2,chip("السابق",CHIP,()->navigate(-1)),76,40);add(nav2,chip("استعادة",CHIP,()->{if(mode==2||mode==3){say("أغلق الكتابة أولاً");return;}cues=SAMPLES.clone();cue=0;history.clear();historySelection.clear();closeVideo();render();}),78,40);root.addView(nav2);
        status=chip("",PANEL,null);status.setTextSize(12);root.addView(status,new LinearLayout.LayoutParams(-1,dp(34)));
        render();say("المس كلمة فوق الفيديو للتحرير الذكي، أو نصاً من القائمة للكتابة مباشرةً.");
        stage.addOnLayoutChangeListener((v,l,t,r,bt,ol,ot,or,ob)->{if(window!=null&&(r-l!=or-ol||bt-t!=ob-ot)){fit();if(mode==1&&gridWidth>=0&&gridWidth!=contentWidth())stage.post(()->{if(mode==1&&valid()&&gridWidth>=0&&gridWidth!=contentWidth())showVideo();});}});
        root.getViewTreeObserver().addOnGlobalLayoutListener(()->{
            maxRootHeight=Math.max(maxRootHeight,root.getHeight());boolean keyboard=keyboardVisible(root);
            int v=mode==3&&keyboard?View.GONE:View.VISIBLE;if(mediaPane.getVisibility()!=v)mediaPane.setVisibility(v);
            int bottom=(mode==2||mode==3)&&keyboard?View.GONE:View.VISIBLE;for(View item:new View[]{nav2,status})if(item.getVisibility()!=bottom)item.setVisibility(bottom);
            if(mode!=3){inlineKeyboardSeen=false;return;}
            if(keyboard){inlineKeyboardSeen=true;return;}
            if(inlineKeyboardSeen&&inlineInput!=null&&hasWindowFocus()&&activeDialog==null){
                inlineKeyboardSeen=false;final EditText editor=inlineInput;
                root.postDelayed(()->{if(!isFinishing()&&!isDestroyed()&&mode==3&&inlineInput==editor&&!keyboardVisible(root)&&hasWindowFocus()&&activeDialog==null)finishInline(true);},180);
            }
        });
        stage.post(()->{if(mode==3&&cues.length>0)showInline(cue,true,false);else if(mode==2&&cues.length>0)showWriting(true);else if(mode==1&&valid())showVideo();else if(mode==1&&"deleted".equals(group))showDeletedPanel();else{mode=0;render();}});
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
        super.onSaveInstanceState(b);Bundle forms=new Bundle();for(Map.Entry<String,List<String>> entry:addedForms.entrySet())forms.putStringArrayList(entry.getKey(),new ArrayList<>(entry.getValue()));b.putBundle("forms",forms);b.putStringArray("cues",cues);b.putInt("cue",cue);b.putInt("mode",mode);b.putInt("first",first);b.putInt("last",last);b.putInt("letter",letter);b.putString("group",group);b.putString("deleteDraft",deleteDraft);b.putBoolean("hideDeleteNoticeDraft",hideDeleteNoticeDraft);
        b.putString("draft",draft);b.putBoolean("writingDelete",writingDelete);b.putString("pendingMark",pendingMark);b.putBoolean("rangePicking",rangePicking);b.putBoolean("quickRange",quickRange);b.putBoolean("symbolBefore",symbolBefore);
        b.putStringArrayList("draftUndo",new ArrayList<>(draftUndo));b.putInt("historySize",history.size());int n=0;for(String[] h:history)b.putStringArray("h"+n++,h);n=0;for(int[] h:historySelection)b.putIntArray("hs"+n++,h);
    }
    private boolean valid(){return cue>=0&&cue<cues.length&&first>=0&&last>first&&last<=cues[cue].length();}
    private void render(){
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
        long ms=42474L+Math.max(0,index)*3500L+(end?2000:0);
        return String.format(Locale.US,"%02d:%02d:%02d,%03d",ms/3600000,ms/60000%60,ms/1000%60,ms%1000);
    }
    private void buildTimeline(){
        HorizontalScrollView sc=new HorizontalScrollView(this);sc.setHorizontalScrollBarEnabled(false);sc.setLayoutDirection(View.LAYOUT_DIRECTION_LTR);
        LinearLayout tools=row();
        String[] names={"＋ سطر","دمج","حذف","قص","نقل الكلمات","موازنة","أغنية","تراجع"};
        String[] ids={"add","merge","line","cut","transfer","balance","music","undo"};
        for(int i=0;i<names.length;i++){final String id=ids[i];add(tools,chip(names[i],CHIP,()->timelineAction(id)),i==4?90:66,38);}
        sc.addView(tools,new FrameLayout.LayoutParams(-2,-2));mediaPane.addView(sc,new LinearLayout.LayoutParams(-1,dp(40)));
        sc.post(()->sc.fullScroll(View.FOCUS_RIGHT));
        LinearLayout track=row();track.setPadding(dp(6),dp(3),dp(6),dp(3));track.setBackgroundColor(0xff0d1823);
        View head=new View(this);head.setBackgroundColor(0xff9b91ff);track.addView(head,new LinearLayout.LayoutParams(dp(2),dp(36)));
        timelineCue=chip("",0xff123338,()->{if(mode==3||mode==2||settings||deleteDraft!=null||"deleted".equals(group))return;if(cues.length>0){closeVideo();first=0;last=cues[cue].length();mode=1;showVideo();}});
        timelineCue.setSingleLine(true);timelineCue.setEllipsize(TextUtils.TruncateAt.END);timelineCue.setBackground(bg(0xff123338,0xff4ecbbc,6));track.addView(timelineCue,new LinearLayout.LayoutParams(0,dp(36),1));mediaPane.addView(track,new LinearLayout.LayoutParams(-1,dp(42)));
        SeekBar seek=new SeekBar(this);seek.setMax(100);seek.setProgress(25);seek.setProgressTintList(android.content.res.ColorStateList.valueOf(0xff83a5b7));mediaPane.addView(seek,new LinearLayout.LayoutParams(-1,dp(26)));
        seek.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener(){public void onStartTrackingTouch(SeekBar b){}public void onStopTrackingTouch(SeekBar b){if(cues.length>0&&mode==0){cue=Math.min(cues.length-1,b.getProgress()*cues.length/101);render();}}public void onProgressChanged(SeekBar b,int p,boolean user){}});
    }
    private void timelineAction(String action){
        if(mode==2||settings||deleteDraft!=null||"deleted".equals(group)){say("أنه التعديل المفتوح أولاً");return;}
        if(mode==3&&!finishInline(true))return;
        if("undo".equals(action)){undoVideo();return;}
        if("add".equals(action)){remember();ArrayList<String> list=new ArrayList<>(Arrays.asList(cues));int at=cues.length==0?0:cue+1;list.add(at,"نص جديد");cues=list.toArray(new String[0]);cue=at;showInline(at,false,true);return;}
        if(cues.length==0)return;
        if("line".equals(action)){deleteCurrentLine();return;}
        if("merge".equals(action)){if(cue+1>=cues.length){say("لا يوجد سطر تالٍ");return;}String joined=cues[cue]+" "+cues[cue+1];if(joined.length()>400){say("النص طويل جداً");return;}remember();cues[cue]=joined;cues=LabDeleteChoice.removeLine(cues,cue+1);closeVideo();say("تم دمج النصين تجريبياً");return;}
        if(!valid()){first=0;last=cues[cue].length();}
        mode=1;group="";if("cut".equals(action)&&last>=cues[cue].length()){say("حدد كلمة فوق الفيديو أولاً للقص");showVideo();return;}
        if("transfer".equals(action)&&first==0&&last==cues[cue].length()){say("حدد الكلمات المراد نقلها أولاً");showVideo();return;}
        runTool(action);
    }
    private void drawCueList(){
        if(cueList==null)return;int oldScroll=cueScroll.getScrollY();cueList.removeAllViews();inlineInput=null;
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
        if(!LabInlineEdit.canSave(next)){say("أدخل نصاً صالحاً حتى ٤٠٠ حرف؛ لحذف السطر استخدم حذف");if(inlineInput!=null)inlineInput.setError("النص فارغ أو طويل جداً");return false;}
        return commit(next);
    }
    private void inlineStep(int step){int at=LabInlineEdit.next(cue,cues.length,step);if(at<0){say("لا يوجد سطر آخر");return;}showInline(at,false,true);}
    private void showInline(int at,boolean restore,boolean keyboard){
        if(at<0||at>=cues.length)return;
        if(!restore&&(mode==2||settings||deleteDraft!=null||"deleted".equals(group))){say("أنه التعديل المفتوح أولاً");return;}
        if(!restore&&mode==3){if(at==cue&&inlineInput!=null){inlineInput.requestFocus();return;}if(!commitInline())return;}
        if(!restore){if(mode!=3)closeVideo();inlineKeyboardSeen=false;cue=at;draft=cues[cue];draftUndo.clear();restoredA=restoredB=-1;}
        mode=3;first=last=letter=-1;render();drawCueList();final EditText e=inlineInput;if(e==null)return;e.requestFocus();
        if(keyboard)e.post(()->{if(mode==3&&inlineInput==e)((InputMethodManager)getSystemService(INPUT_METHOD_SERVICE)).showSoftInput(e,InputMethodManager.SHOW_IMPLICIT);});
        say("تحرير مباشر — حفظ تلقائي عند الانتقال أو إغلاق لوحة المفاتيح");
    }
    private boolean finishInline(boolean save){
        if(mode!=3)return true;if(save&&!commitInline())return false;
        if(inlineInput!=null)((InputMethodManager)getSystemService(INPUT_METHOD_SERVICE)).hideSoftInputFromWindow(inlineInput.getWindowToken(),0);
        inlineInput=null;inlineKeyboardSeen=false;draftUndo.clear();mode=0;stage.getRootView().requestFocus();render();say(save?"تم حفظ النص":"تم إغلاق الكتابة");return true;
    }
    private void closeInline(){if(mode!=3)return;if(!finishInline(true))confirmPanel("نص غير صالح","المسودة لم تُحفظ. يمكنك متابعة الكتابة أو تجاهلها دون تغيير النص الأصلي.","تجاهل",()->finishInline(false));}
    private void chooseAt(int offset){
        if(mode==2||mode==3)return;
        if(cues.length==0)return;String s=cues[cue];ArabicLetterEdit.Range r=ReviewTextDelete.wordAt(s,offset);if(r==null)return;
        // Include punctuation adjacent to a word, like the real video token selection.
        int a=r.start,b=r.end;while(a>0&&!Character.isWhitespace(s.charAt(a-1)))a--;while(b<s.length()&&!Character.isWhitespace(s.charAt(b)))b++;
        if(settings||deleteDraft!=null||"deleted".equals(group))return;
        clearStatus();
        if(rangePicking&&valid()){
            first=Math.min(first,a);last=Math.max(last,b);rangePicking=false;letter=-1;
            if(!pendingMark.isEmpty()){String mark=pendingMark;pendingMark="";applyPair(mark);return;}
            if(quickRange){quickRange=false;group="";applyDelete(ReviewTextDelete.Action.TEXT,false);if(valid())showVideo();return;}
            showVideo();return;
        }
        first=a;last=b;group="";letter=-1;pendingMark="";mode=1;showVideo();
    }
    private void removeWindow(){
        final FrameLayout old=window;window=null;body=null;bar=null;input=null;inside=null;fixedControls=null;windowScroll=null;gestureSurface=null;controlRail=null;moveButton=null;
        unlocked=false;drawnPanel="";restoreHorizontal.clear();drawnStrip=0;
        if(old!=null){old.setVisibility(View.GONE);stage.post(()->{if(old.getParent()==stage)stage.removeView(old);});}
    }
    private void closeVideo(){
        mode=0;deleteDraft=null;hideDeleteNoticeDraft=false;discardSettings();group="";pendingMark="";rangePicking=false;quickRange=false;first=last=letter=-1;removeWindow();if(subtitle!=null)render();
    }
    private void saveToolSettings(){
        if(mode!=1||!settings||sorting||orderDraft==null||window==null)return;
        final ArrayList<String> snapshot=new ArrayList<>(orderDraft);
        final int count=WordToolLayout.rows(rowsDraft,landscape);
        final String serialized=String.join(",",snapshot);
        boolean saved=getPreferences(MODE_PRIVATE).edit().putInt(key("rows"),count).putString(key("order"),serialized).commit();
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
        boolean special=mode==1&&settings;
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
    private int contentWidth(){return Math.max(1,Math.min(stage.getWidth(),Math.max(dp(250),wantedW))-dp(GAP)*2-(settings?0:dp(RAIL)+dp(GAP)));}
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
        TextView close=chip("×",0xff652a30,mode==2?this::closeWriting:this::closeVideo);close.setTextColor(0xfffca5a5);close.setTextSize(20);
        LinearLayout.LayoutParams closeLp=new LinearLayout.LayoutParams(-1,0,2);closeLp.bottomMargin=dp(GAP);controlRail.addView(close,closeLp);
        moveButton=new TextView(this){
            private final Paint arrow=new Paint(Paint.ANTI_ALIAS_FLAG);
            @Override protected void onDraw(Canvas c){super.onDraw(c);float r=Math.min(dp(11),Math.min(getWidth(),getHeight())*.34f);arrow.setColor(getCurrentTextColor());arrow.setStrokeWidth(dp(2));arrow.setStrokeCap(Paint.Cap.ROUND);c.save();c.translate(getWidth()/2f,getHeight()/2f);for(int i=0;i<4;i++){c.drawLine(0,0,r,0,arrow);c.drawLine(r,0,r*.48f,-r*.42f,arrow);c.drawLine(r,0,r*.48f,r*.42f,arrow);c.rotate(90);}c.restore();}
        };
        moveButton.setOnClickListener(v->{unlocked=!unlocked;refreshMove();if(!unlocked&&mode==1&&valid()&&gridWidth>=0&&gridWidth!=contentWidth())showVideo();});controlRail.addView(moveButton,new LinearLayout.LayoutParams(-1,0,3));
        applyRail();refreshMove();
    }
    private void remeasure(){if(window!=null){fit();final FrameLayout current=window;current.post(()->{if(window==current)fit();});}}
    private void equalRow(LinearLayout parent,View... views){
        LinearLayout r=row();for(View v:views){LinearLayout.LayoutParams p=new LinearLayout.LayoutParams(0,dp(CELL),1);if(r.getChildCount()>0)p.rightMargin=dp(4);r.addView(v,0,p);}LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(-1,-2);if(parent.getChildCount()>0)lp.topMargin=dp(GAP);parent.addView(r,lp);
    }
    private String deleteChoice(boolean writing){return LabDeleteChoice.normalize(getPreferences(MODE_PRIVATE).getString(writing?"quick_delete_writing":"quick_delete_video",LabDeleteChoice.TEXT),writing);}
    private void runQuickDelete(boolean writing){
        if(deleteDraft!=null){say("اضغط تم لاعتماد طريقة الحذف");return;}
        String choice=deleteChoice(writing);
        if(LabDeleteChoice.LINE.equals(choice)){if(writing&&mode==2&&input!=null){input.setText("");input.setSelection(0);say("تم حذف نص المسودة — احفظ لاعتماد الحذف");}else if(!writing&&mode==1&&valid()&&!settings)deleteCurrentLine();return;}
        if(writing){if(mode!=2||input==null)return;ReviewTextDelete.Action a=LabDeleteChoice.action(choice);if(a!=null)applyDelete(a,true);return;}
        if(mode!=1||!valid()||settings)return;
        if(LabDeleteChoice.RANGE.equals(choice)){group="";pendingMark="";quickRange=true;rangePicking=true;showVideo();return;}
        ReviewTextDelete.Action a=LabDeleteChoice.action(choice);if(a!=null)applyDelete(a,false);
    }
    private TextView actionDelete(){
        TextView v=chip("حذف",0xff7f1d1d,()->runQuickDelete(false));
        v.setContentDescription("حذف سريع، اضغط مطولاً لتغيير الخيار");
        v.setOnLongClickListener(w->{if(settings||mode!=1||!valid())return false;if(deleteDraft!=null){deleteDraft=null;group="";}else{deleteDraft=deleteChoice(false);group="delete";}rangePicking=false;quickRange=false;pendingMark="";showVideo();return true;});return v;
    }
    private TextView actionEdit(){return chip("تعديل",0xff1e293b,()->showWriting(false));}
    private void settingsHeader(){
        bar.setVisibility(View.VISIBLE);bar.removeAllViews();
        TextView x=chip("×",0xff652a30,()->{discardSettings();group="";showVideo();});x.setTextSize(20);
        TextView save=chip("✓ حفظ وإغلاق",0xff166534,this::saveToolSettings);
        save.setEnabled(!sorting);save.setAlpha(sorting?.65f:1f);
        TextView delete=actionDelete(),edit=actionEdit();delete.setEnabled(false);edit.setEnabled(false);
        headerChip(save,0,1);headerChip(edit,0,1);headerChip(delete,0,1);headerChip(x,dp(34),0);
    }
    private void headerChip(View v,int width,float weight){LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(width,-1,weight);if(bar.getChildCount()>0)lp.leftMargin=dp(GAP);bar.addView(v,lp);}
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
            "اضغط مطولاً على حذف لفتح الخيارات.",
            "اختر طريقة الحذف، ثم اضغط تم لحفظها. إلغاء يعيد الاختيار السابق.",
            "اضغط حذف ضغطة قصيرة لتنفيذ الخيار المحفوظ مباشرةً.",
            writingGuide?"حدد النص المطلوب في خانة الكتابة. التعديلات تبقى في المسودة حتى تحفظها.":"لتحديد عدة كلمات، المس آخر كلمة بعد بدء التحديد.",
            "حذف السطر كاملاً يزيل سطر الترجمة. استخدم تراجع لاستعادته.",
            "يمكن إخفاء نافذة ما بعد الحذف وإعادتها من قائمة النقاط الثلاث (⋮) ثم إعدادات النوافذ والتنبيهات.",
            "إذا اخترت إزالة العلامات أو التشكيل ولم يوجد شيء للإزالة، فلن يُحذف النص."
        }:new String[]{
            "اضغط أدوات ضغطة قصيرة لاستخدام الأدوات، أو مطولاً لفتح إعداداتها.",
            "اختر عدد الصفوف باستخدام + و −. عمودي حتى ٤ صفوف، عرضي حتى صفين.",
            "اضغط ترتيب، ثم المس الأداة ومكانها الجديد، أو اسحبها إلى المكان المطلوب.",
            "اختر أداة ثم اضغط إخفاء أو إظهار لتغيير ظهورها.",
            "اضغط تم لإنهاء الترتيب، ثم حفظ وإغلاق لاعتماد الإعدادات.",
            "الإغلاق × قبل الحفظ يلغي التغييرات. عند وجود أدوات إضافية مرّر أفقياً."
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
    private void settingsControls(boolean editing){
        LinearLayout r=row();r.setGravity(Gravity.LEFT|Gravity.CENTER_VERTICAL);
        TextView order=chip(sorting?"✓ تم":"ترتيب ⇄",sorting?0xff166534:CHIP,()->{if(sorting){sorting=false;sortPick=-1;}else{beginSettings();sorting=true;}showVideo();});
        boolean picked=sorting&&orderDraft!=null&&sortPick>=0&&sortPick<orderDraft.size();
        TextView toggle=chip(picked&&orderDraft.get(sortPick).startsWith("-")?"إظهار":"إخفاء",CHIP,()->{
            if(!sorting||orderDraft==null||sortPick<0||sortPick>=orderDraft.size())return;
            String v=orderDraft.get(sortPick);orderDraft.set(sortPick,v.startsWith("-")?id(v):"-"+v);showVideo();
        });
        // Reserve the same visible control in both modes so nothing jumps when sorting starts.
        enabled(toggle,picked);
        TextView plus=chip("+",0xff304353,()->{beginSettings();rowsDraft=WordToolLayout.rows(rowsDraft+1,landscape);showVideo();}),minus=chip("−",0xff304353,()->{beginSettings();rowsDraft=WordToolLayout.rows(rowsDraft-1,landscape);showVideo();});
        TextView count=chip(arabic(rows()),PANEL,null);count.setBackgroundColor(Color.TRANSPARENT);
        TextView title=chip("عدد الصفوف",PANEL,null);title.setTextColor(0xff83cbd3);title.setBackgroundColor(Color.TRANSPARENT);title.setSingleLine(true);
        int available=contentWidth(),gap=dp(GAP),columns=LabWindowLayout.columns(available,gap,dp(60));
        int cell=LabWindowLayout.cellWidth(available,gap,columns);
        int titleMin=(int)Math.ceil(title.getPaint().measureText(title.getText().toString()))+title.getPaddingLeft()+title.getPaddingRight();
        int actionMin=dp(48);
        for(String label:new String[]{"ترتيب ⇄","✓ تم","إخفاء","إظهار"})actionMin=Math.max(actionMin,(int)Math.ceil(order.getPaint().measureText(label))+order.getPaddingLeft()+order.getPaddingRight());
        int[] widths=LabWindowLayout.settingsWidths(available,gap,actionMin,dp(30),dp(28),dp(18),titleMin,cell);
        int toolsCount=0;for(String entry:order())if(sorting||!entry.startsWith("-"))toolsCount++;
        enabled(plus,rows()<(landscape?2:4)&&LabDeleteChoice.overflow(toolsCount,rows(),columns));enabled(minus,rows()>1);
        View[] controls={order,guideIcon("tools"),toggle,plus,count,minus,title};
        int total=0;for(int i=0;i<controls.length;i++){
            LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(widths[i],dp(CELL));if(i>0)lp.leftMargin=gap;
            r.addView(controls[i],lp);total+=widths[i]+lp.leftMargin;
        }
        HorizontalScrollView scroll=new HorizontalScrollView(this);scroll.setFillViewport(false);scroll.setHorizontalScrollBarEnabled(total>available);scroll.setLayoutDirection(View.LAYOUT_DIRECTION_LTR);
        scroll.addView(r,new FrameLayout.LayoutParams(total,dp(CELL)));
        LinearLayout.LayoutParams p=new LinearLayout.LayoutParams(-1,dp(CELL));if(fixedControls.getChildCount()>0)p.topMargin=gap;fixedControls.addView(scroll,p);
    }
    private void showVideo(){
        if(mode!=1||!valid())return;ensureWindow();String panel=settings?(sorting?"sorting":"settings"):group;
        boolean same=panel.equals(drawnPanel)&&body.getChildCount()>0;int vertical=same?windowScroll.getScrollY():0;restoreHorizontal.clear();drawnStrip=0;
        if(same)for(int i=0;i<body.getChildCount();i++){View v=body.getChildAt(i);if(v instanceof HorizontalScrollView){HorizontalScrollView h=(HorizontalScrollView)v;View cells=h.getChildAt(0);restoreHorizontal.add(Math.max(0,cells.getWidth()-h.getWidth()-h.getScrollX()));}}
        drawnPanel=panel;gridWidth=-1;head();fixedControls.removeAllViews();body.removeAllViews();windowScroll.scrollTo(0,0);render();
        if(settings){settingsHeader();drawSettings();remeasure();final ScrollView sc=windowScroll;if(sc!=null)sc.post(()->{if(windowScroll==sc)sc.scrollTo(0,vertical);});return;}
        TextView tools=chip("⇄ أدوات",group.equals("tools")?0xff17666c:0xff155761,()->{deleteDraft=null;group=group.equals("tools")?"":"tools";pendingMark="";rangePicking=false;quickRange=false;showVideo();});
        tools.setContentDescription("أدوات، اضغط مطولاً لإعدادات الترتيب والصفوف");
        tools.setOnLongClickListener(v->{if(mode!=1||!valid()||settings)return false;deleteDraft=null;pendingMark="";rangePicking=quickRange=false;group="tools";beginSettings();showVideo();return true;});
        equalRow(fixedControls,tools,actionEdit(),actionDelete());
        if(rangePicking){equalRow(body,chip("المس آخر كلمة",GREEN,null),chip("إلغاء",CHIP,()->{rangePicking=false;quickRange=false;pendingMark="";showVideo();}));remeasure();return;}
        switch(group){
            case "tools":drawTools();break;
            case "delete":drawDelete(body,false);break;
            case "diacritics":drawMarks();break;
            case "symbols":drawSigns();break;
            default:drawAlternatives();
        }
        remeasure();final ScrollView sc=windowScroll;if(sc!=null)sc.post(()->{if(windowScroll==sc)sc.scrollTo(0,vertical);});
    }
    private void drawTools(){
        ArrayList<View> chips=new ArrayList<>();for(String entry:order())if(!entry.startsWith("-"))chips.add(toolChip(entry));drawRows(chips);

    }
    private TextView toolChip(String id){TextView v=chip(label(id),CHIP,()->runTool(id));if("clear".equals(id)||"clearDiacritics".equals(id)){ReviewTextDelete.Action a="clear".equals(id)?ReviewTextDelete.Action.MARKS:ReviewTextDelete.Action.DIACRITICS;ReviewTextDelete.Edit e=ReviewTextDelete.apply(cues[cue],first,last,a);enabled(v,e!=null&&!cues[cue].equals(e.text));}return v;}
    private void drawRows(List<View> chips){
        int count=chips.size();if(count==0)return;int width=contentWidth();gridWidth=width;
        int gap=dp(GAP),columns=LabWindowLayout.columns(width,gap,dp(60));
        int cell=LabWindowLayout.cellWidth(width,gap,columns);
        int n=LabWindowLayout.rowCount(rows(),count,columns);List<List<View>> list=new ArrayList<>();for(int i=0;i<n;i++)list.add(new ArrayList<>());
        for(int i=0;i<count;i++)list.get(LabWindowLayout.rowFor(i,n,columns)).add(chips.get(i));for(List<View> r:list)if(!r.isEmpty())stripPixels(body,r,cell,true);
    }
    private void drawSettings(){
        settingsControls(true);
        if(sorting){
            TextView hint=chip("اختر أداة ثم اختر مكانها الجديد",PANEL,null);hint.setTextColor(0xff83cbd3);hint.setBackgroundColor(Color.TRANSPARENT);body.addView(hint,new LinearLayout.LayoutParams(-1,dp(34)));
        }
        ArrayList<View> chips=new ArrayList<>();final ArrayList<String> current=orderDraft;
        for(int i=0;i<current.size();i++){
            final int at=i;String entry=current.get(i);if(!sorting&&entry.startsWith("-"))continue;
            TextView c=chip((sorting?arabic(i+1)+"\n":"")+label(id(entry)),sortPick==i?GREEN:CHIP,()->{if(!sorting||orderDraft!=current)return;if(sortPick<0)sortPick=at;else if(sortPick==at)sortPick=-1;else{Collections.swap(current,sortPick,at);sortPick=-1;}showVideo();});c.setAlpha(entry.startsWith("-")?.5f:1);
            if(sorting){
                c.setOnLongClickListener(v->v.startDragAndDrop(android.content.ClipData.newPlainText("tool",id(entry)),new View.DragShadowBuilder(v),new Object[]{current,at},0));
                c.setOnDragListener((v,e)->{Object state=e.getLocalState();if(!(state instanceof Object[]))return false;Object[] a=(Object[])state;if(a.length!=2||a[0]!=current||!sorting||orderDraft!=current)return false;
                    if(e.getAction()==DragEvent.ACTION_DROP){Collections.swap(current,(Integer)a[1],at);sortPick=-1;final FrameLayout frame=window;stage.post(()->{if(window==frame&&sorting&&orderDraft==current)showVideo();});}return true;});
            }else{c.setClickable(false);c.setAlpha(1f);}chips.add(c);
        }drawRows(chips);

    }
    private void remember(){if(history.size()>=30){history.removeFirst();historySelection.removeFirst();}history.addLast(cues.clone());historySelection.addLast(new int[]{cue,first,last});}
    private void refreshSelection(int a,int b){
        if(cues.length==0){showDeletedPanel();return;}int[] selection=LabSelection.after(cues[cue],a,b);first=selection[0];last=selection[1];letter=-1;pendingMark="";rangePicking=false;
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
    private void undoVideo(){if(mode==3||mode==2){say("احفظ النص أو أغلق الكتابة أولاً");return;}if(history.isEmpty()){say("لا يوجد تراجع");return;}cues=history.removeLast();int[] old=historySelection.removeLast();cue=Math.max(0,Math.min(old[0],cues.length-1));if("deleted".equals(group))group="";hideDeleteNoticeDraft=false;deleteDraft=null;refreshSelection(old[1],old[2]);say("تم التراجع");}
    private void runTool(String id){
        if(!valid())return;
        switch(id){
            case "paren":case "quote":quickRange=false;pendingMark=id;rangePicking=true;showVideo();break;
            case "delete":group="delete";showVideo();break;
            case "diacritics":group=id;letter=-1;showVideo();break;
            case "symbols":group=id;symbolBefore=false;showVideo();break;
            case "music":{String old=cues[cue],next=UnifiedLabText.music(old);int shift=next.length()>old.length()?2:-2;commitKeepingSelection(next,first+shift,last+shift);break;}
            case "clear":applyDelete(ReviewTextDelete.Action.MARKS,false);break;
            case "clearDiacritics":applyDelete(ReviewTextDelete.Action.DIACRITICS,false);break;
            case "undo":undoVideo();break;
            case "balance":String s=cues[cue];if(s.contains("\n")){commitKeepingSelection(s.replace('\n',' '),first,last);}else{int a=s.lastIndexOf(' ',s.length()/2),b=s.indexOf(' ',s.length()/2);int p=a<0?b:b<0?a:s.length()/2-a<b-s.length()/2?a:b;if(p>0)commitKeepingSelection(s.substring(0,p)+"\n"+s.substring(p+1),first,last);}break;
            case "cut":confirmPanel("قص عند نهاية التحديد","تقسيم النص التجريبي إلى سطرين","قص",this::cut);break;
            case "transfer":confirmPanel("نقل الكلمات","نقل المحدد إلى السطر التالي","نقل",this::transfer);break;
        }
    }
    private void cut(){String s=cues[cue];if(last<=0||last>=s.length())return;String a=s.substring(0,last).trim(),b=s.substring(last).trim();if(a.isEmpty()||b.isEmpty())return;remember();ArrayList<String> list=new ArrayList<>(Arrays.asList(cues));list.set(cue,a);list.add(cue+1,b);cues=list.toArray(new String[0]);refreshSelection(first,last);}
    private void transfer(){if(!valid()||cue+1>=cues.length){say("لا يوجد سطر تالٍ");return;}String s=cues[cue],selected=s.substring(first,last);ReviewTextDelete.Edit e=ReviewTextDelete.apply(s,first,last,ReviewTextDelete.Action.TEXT);if(e==null||!VideoWordEdit.hasVisibleText(e.text))return;String next=selected+" "+cues[cue+1];if(next.length()>400)return;remember();cues[cue]=e.text;cues[cue+1]=next;refreshSelection(e.start,e.end);}
    private void applyPair(String mark){
        String s=cues[cue].substring(first,last),left="paren".equals(mark)?"(":"\"",right="paren".equals(mark)?")":"\"";
        if(s.startsWith("و")&&s.length()>1){LinearLayout content=col();Dialog d=panelDialog("موضع الواو",content);equalRow(content,chip("و"+left+s.substring(1)+right,CHIP,()->{d.dismiss();editSelection("و"+UnifiedLabText.wrap(s.substring(1),left,right));}));equalRow(content,chip(left+s+right,CHIP,()->{d.dismiss();editSelection(UnifiedLabText.wrap(s,left,right));}));}
        else editSelection(UnifiedLabText.wrap(s,left,right));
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
    private void drawAlternatives(){
        String word=cues[cue].substring(first,last);String[] forms="تريد".equals(word)?new String[]{"تريدين","يريد"}:"أنت".equals(word)?new String[]{"أنتِ","أنتم"}:"أحمد".equals(word)?new String[]{"احمد"}:new String[0];
        LinkedHashSet<String> all=new LinkedHashSet<>(Arrays.asList(forms));all.addAll(addedForms.getOrDefault(word,Collections.emptyList()));
        ArrayList<View> chips=new ArrayList<>();for(String form:all)chips.add(alternativeChip(form));
        if(!chips.isEmpty()){gridWidth=contentWidth();int gap=dp(GAP),columns=LabWindowLayout.columns(gridWidth,gap,dp(60));stripPixels(body,chips,LabWindowLayout.cellWidth(gridWidth,gap,columns));}
    }
    private TextView choiceChip(String label,String value,boolean writing,Runnable refresh){
        boolean selected=value.equals(deleteDraft);
        TextView v=chip((selected?"✓ ":"")+label,selected?0xff166534:CHIP,()->{deleteDraft=value;refresh.run();});
        if(selected)v.setBackground(bg(0xff166534,0xff65d59a,7));
        v.setContentDescription(label+(selected?"، محدد":"، اختيار"));return v;
    }
    private void drawDelete(LinearLayout into,boolean writing){
        if(deleteDraft==null)deleteDraft=deleteChoice(writing);
        Runnable refresh=writing?()->rebuildWritingActions(into):this::showVideo;
        ArrayList<View> chips=new ArrayList<>();
        if(!writing)chips.add(choiceChip("تحديد عدة كلمات",LabDeleteChoice.RANGE,false,refresh));
        chips.add(choiceChip("حذف المحدد",LabDeleteChoice.TEXT,writing,refresh));
        chips.add(choiceChip("إزالة العلامات",LabDeleteChoice.MARKS,writing,refresh));
        chips.add(choiceChip("إزالة التشكيل",LabDeleteChoice.DIACRITICS,writing,refresh));
        chips.add(choiceChip("حذف السطر كاملاً",LabDeleteChoice.LINE,writing,refresh));
        for(int k=0;k<chips.size();k+=2)equalRow(into,chips.subList(k,Math.min(k+2,chips.size())).toArray(new View[0]));
        LinearLayout r=row();TextView done=chip("✓ تم",0xff166534,()->{
            if(deleteDraft==null)return;
            if(!getPreferences(MODE_PRIVATE).edit().putString(writing?"quick_delete_writing":"quick_delete_video",deleteDraft).commit()){say("تعذر حفظ خيار الحذف");return;}
            deleteDraft=null;if(writing)writingDelete=false;else group="";refresh.run();say("تم حفظ خيار الحذف السريع");
        });
        TextView cancel=chip("إلغاء",CHIP,()->{deleteDraft=null;if(writing)writingDelete=false;else group="";refresh.run();});
        r.addView(guideIcon(writing?"deleteWriting":"delete"),new LinearLayout.LayoutParams(dp(34),dp(CELL)));
        LinearLayout.LayoutParams cp=new LinearLayout.LayoutParams(0,dp(CELL),1);cp.leftMargin=dp(GAP);r.addView(cancel,cp);
        LinearLayout.LayoutParams dpDone=new LinearLayout.LayoutParams(0,dp(CELL),1);dpDone.leftMargin=dp(GAP);r.addView(done,dpDone);
        LinearLayout.LayoutParams rp=new LinearLayout.LayoutParams(-1,-2);rp.topMargin=dp(GAP);into.addView(r,rp);
    }
    private boolean showDeleteNotice(){return getPreferences(MODE_PRIVATE).getBoolean(SHOW_DELETE_NOTICE,true);}
    private boolean setDeleteNotice(boolean show){return getPreferences(MODE_PRIVATE).edit().putBoolean(SHOW_DELETE_NOTICE,show).commit();}
    private void finishDeletedPanel(){
        if(!"deleted".equals(group))return;
        if(hideDeleteNoticeDraft&&!setDeleteNotice(false)){say("تعذر حفظ الإعداد، حاول مجدداً");return;}
        closeVideo();say("تم حذف السطر — التراجع من قائمة النقاط الثلاث");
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
        remember();cues=LabDeleteChoice.removeLine(cues,cue);cue=Math.max(0,Math.min(cue,cues.length-1));
        discardSettings();pendingMark="";rangePicking=quickRange=false;hideDeleteNoticeDraft=false;
        if(showDeleteNotice()){showDeletedPanel();say("تم حذف السطر — يمكنك التراجع");}
        else{closeVideo();say("تم حذف السطر — التراجع من قائمة النقاط الثلاث");}
    }
    private void showMainMenu(){
        if(mode==3&&!finishInline(true))return;
        LinearLayout content=col();Dialog d=panelDialog("القائمة",content);
        equalRow(content,chip("إعدادات النوافذ والتنبيهات",CHIP,()->{d.dismiss();showNoticeSettings();}));
        TextView dictionary=chip("القاموس — إضافة صيغة للكلمة",CHIP,()->{d.dismiss();addAlternative();});enabled(dictionary,mode==1&&valid()&&!settings&&deleteDraft==null);equalRow(content,dictionary);
        TextView undo=chip("تراجع عن آخر تعديل",CHIP,()->{d.dismiss();if(mode!=2&&mode!=3&&!settings){deleteDraft=null;hideDeleteNoticeDraft=false;undoVideo();}});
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
    private void drawMarks(){
        List<ArabicLetterEdit.Range> letters=VideoWordEdit.letters(cues[cue],first,last);ArrayList<View> chips=new ArrayList<>();
        for(int i=0;i<letters.size();i++){final int at=i;ArabicLetterEdit.Range r=letters.get(i);TextView t=chip(cues[cue].substring(r.start,r.end),letter==i?GREEN:CHIP,()->{letter=at;showVideo();});t.setTextSize(19);chips.add(t);}strip(body,chips,48);
        chips=new ArrayList<>();TextView clear=chip("إزالة الحرف",CHIP,()->mark(-1));enabled(clear,letter>=0);chips.add(clear);
        for(int i=0;i<8;i++){final int at=i;MarkView v=new MarkView(i);v.setOnClickListener(x->mark(at));enabled(v,letter>=0);chips.add(v);}strip(body,chips,48);
        equalRow(body,chip("إزالة تشكيل الكلمة",CHIP,()->{String old=cues[cue];ReviewTextDelete.Edit e=ReviewTextDelete.apply(old,first,last,ReviewTextDelete.Action.DIACRITICS);if(e!=null&&commit(e.text)){last+=e.text.length()-old.length();letter=-1;showVideo();}}));
    }
    private void mark(int k){if(letter<0||!valid())return;String s=cues[cue],next=VideoWordEdit.toggleLetter(s,first,last,letter,k);if(commit(next)){last+=next.length()-s.length();showVideo();}}
    private void drawSigns(){
        strip(body,Arrays.asList(chip("قبل الكلمة",symbolBefore?GREEN:CHIP,()->{symbolBefore=true;showVideo();}),chip("بعد الكلمة",!symbolBefore?GREEN:CHIP,()->{symbolBefore=false;showVideo();})),105);
        ArrayList<View> chips=new ArrayList<>();for(String s:SIGNS){TextView v=chip(s,CHIP,()->{if("( )".equals(s)||"\" \"".equals(s)){applyPair("( )".equals(s)?"paren":"quote");return;}String old=cues[cue],next=VideoWordEdit.insertSign(old,first,last,s,symbolBefore);if(commit(next)){last+=next.length()-old.length();showVideo();}});v.setTextSize(20);chips.add(v);}strip(body,chips,48);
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
        actions.removeAllViews();TextView delete=chip("حذف",writingDelete?RED:CHIP,()->runQuickDelete(true));
        delete.setOnLongClickListener(v->{writingDelete=!writingDelete;deleteDraft=writingDelete?deleteChoice(true):null;rebuildWritingActions(actions);return true;});
        equalRow(actions,chip("حفظ",GREEN,this::saveWriting),delete,chip("تراجع",CHIP,this::undoWriting));
        if(writingDelete)drawDelete(actions,true);remeasure();
    }
    private void undoWriting(){if(draftUndo.isEmpty()||input==null)return;internal=true;try{input.setText(draftUndo.removeLast());input.setSelection(input.length());}finally{internal=false;}}
    private void saveWriting(){if(input==null)return;String s=input.getText().toString();if(s.length()>400){say("النص طويل جداً");return;}if(!LabDeleteChoice.meaningful(s)){((InputMethodManager)getSystemService(INPUT_METHOD_SERVICE)).hideSoftInputFromWindow(input.getWindowToken(),0);draftUndo.clear();removeWindow();mode=1;deleteCurrentLine();return;}commit(s);finishWriting();say("تم حفظ النص");}
    private void closeWriting(){if(input!=null&&!cues[cue].equals(input.getText().toString()))confirmPanel("تعديلات غير محفوظة","هل تريد تجاهل المسودة؟","تجاهل",this::finishWriting);else finishWriting();}
    private void finishWriting(){if(input!=null)((InputMethodManager)getSystemService(INPUT_METHOD_SERVICE)).hideSoftInputFromWindow(input.getWindowToken(),0);draftUndo.clear();closeVideo();}
    @Override protected void onDestroy(){if(activeDialog!=null)activeDialog.dismiss();super.onDestroy();}
    @Override public void onBackPressed(){if(mode==3){closeInline();return;}if(mode==2&&writingDelete){writingDelete=false;deleteDraft=null;if(body!=null&&body.getChildCount()>0)rebuildWritingActions((LinearLayout)body.getChildAt(0));}else if(mode==1&&deleteDraft!=null){deleteDraft=null;group="";showVideo();}else if(mode==2)closeWriting();else if(settings){discardSettings();group="";showVideo();}else if(mode==1)closeVideo();else super.onBackPressed();}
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
