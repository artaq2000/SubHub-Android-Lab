package com.artaq.subhublab;

import android.app.Activity;
import android.app.AlertDialog;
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
    private static final String[] IDS={"paren","quote","diacritics","symbols","music","cut","transfer","balance","undo","clear","delete"};
    private static final String[] LABELS={"( ) أقواس","❝ تنصيص","التشكيل","؟ الرموز","♪ أغنية","✂ قص","⇄ نقل الكلمات","≡ موازنة","↶ تراجع","إزالة العلامات","حذف ذكي"};
    private static final String[] SIGNS={"؟","!","…","،",".","-","( )","\" \""};
    private static final String[] FORMS={"\ufe76","\ufe78","\ufe7a","\ufe7e","\ufe7c","\ufe70","\ufe72","\ufe74"};
    private static final String[] MARK_NAMES={"فتحة","ضمة","كسرة","سكون","شدة","تنوين فتح","تنوين ضم","تنوين كسر"};
    private String[] cues=SAMPLES.clone();
    private int cue=0,first=-1,last=-1,letter=-1,mode=0,rowsDraft=2,sortPick=-1;
    private boolean landscape,settings,sorting,rangePicking,symbolBefore,writingDelete,internal;
    private String group="",pendingMark="",draft="";
    private ArrayList<String> orderDraft;
    private final ArrayDeque<String[]> history=new ArrayDeque<>();
    private final ArrayDeque<String> draftUndo=new ArrayDeque<>();
    private FrameLayout stage,window;
    private LinearLayout body,bar;
    private TextView subtitle,status,number;
    private EditText input;
    private int wantedW,wantedH,wantedX,wantedY;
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
    private void strip(LinearLayout parent,List<? extends View> views,int width){
        HorizontalScrollView sc=new HorizontalScrollView(this);sc.setFillViewport(true);sc.setHorizontalScrollBarEnabled(false);sc.setLayoutDirection(View.LAYOUT_DIRECTION_LTR);
        LinearLayout r=row();for(View v:views)add(r,v,width,48);sc.addView(r,new FrameLayout.LayoutParams(-2,-1));
        LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(-1,dp(48));lp.topMargin=dp(3);parent.addView(sc,lp);
        sc.post(()->sc.scrollTo(Math.max(0,r.getWidth()-sc.getWidth()),0));
    }
    private void say(String text){status.setText(text);}
    private String key(String name){return WordToolLayout.key(name,landscape);}
    private int rows(){return orderDraft==null?WordToolLayout.rows(getPreferences(MODE_PRIVATE).getInt(key("rows"),2)):rowsDraft;}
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
    private void beginSettings(){if(orderDraft==null){rowsDraft=rows();orderDraft=order();}settings=true;}
    private void discardSettings(){orderDraft=null;sorting=false;settings=false;sortPick=-1;}
    @Override protected void onCreate(Bundle b){
        super.onCreate(b);landscape=getResources().getConfiguration().orientation==Configuration.ORIENTATION_LANDSCAPE;
        getWindow().setSoftInputMode(WindowManager.LayoutParams.SOFT_INPUT_ADJUST_RESIZE|WindowManager.LayoutParams.SOFT_INPUT_STATE_ALWAYS_HIDDEN);
        if(b!=null){
            String[] a=b.getStringArray("cues");if(a!=null&&a.length>0)cues=a;
            cue=Math.max(0,Math.min(cues.length-1,b.getInt("cue")));mode=b.getInt("mode");first=b.getInt("first",-1);last=b.getInt("last",-1);
            group=b.getString("group","");letter=b.getInt("letter",-1);draft=b.getString("draft","");writingDelete=b.getBoolean("writingDelete");
            pendingMark=b.getString("pendingMark","");rangePicking=b.getBoolean("rangePicking");symbolBefore=b.getBoolean("symbolBefore");
            restoredA=b.getInt("a",-1);restoredB=b.getInt("b",-1);ArrayList<String> u=b.getStringArrayList("draftUndo");if(u!=null)draftUndo.addAll(u);
            int hn=b.getInt("historySize");for(int i=0;i<hn;i++){String[] h=b.getStringArray("h"+i);if(h!=null)history.add(h);}
        }
        LinearLayout root=col();root.setBackgroundColor(BG);root.setPadding(dp(6),dp(4),dp(6),dp(4));setContentView(root);
        LinearLayout nav=row();nav.addView(chip("SubHub Lab 1.17 — النافذتان",PANEL,null),new LinearLayout.LayoutParams(0,dp(40),1));nav.addView(chip("المختبرات",CHIP,this::onBackPressed),new LinearLayout.LayoutParams(dp(82),dp(40)));root.addView(nav);
        stage=new FrameLayout(this);stage.setBackground(bg(0xff080d12,EDGE,8));root.addView(stage,new LinearLayout.LayoutParams(-1,0,1));
        LinearLayout video=col();video.setGravity(Gravity.BOTTOM);root.addView(video,new LinearLayout.LayoutParams(-1,-2));
        TextView hint=chip("محاكاة الفيديو — المس كلمة من الترجمة أدناه",0xff080d12,null);stage.addView(hint,new FrameLayout.LayoutParams(-1,dp(38),Gravity.CENTER));
        subtitle=new TextView(this);subtitle.setTextColor(Color.WHITE);subtitle.setTextSize(22);subtitle.setGravity(Gravity.CENTER);subtitle.setTextDirection(View.TEXT_DIRECTION_FIRST_STRONG);subtitle.setPadding(dp(12),dp(12),dp(12),dp(12));
        subtitle.setBackgroundColor(0xff000000);video.addView(subtitle,new LinearLayout.LayoutParams(-1,-2));subtitle.setOnTouchListener((v,e)->{
            if(e.getActionMasked()!=MotionEvent.ACTION_UP)return true;
            Layout layout=subtitle.getLayout();if(layout==null||mode==2)return true;
            float x=e.getX()-subtitle.getTotalPaddingLeft()+subtitle.getScrollX(),y=e.getY()-subtitle.getTotalPaddingTop()+subtitle.getScrollY();
            if(y<0||y>=layout.getHeight())return true;int line=layout.getLineForVertical((int)y);
            if(x<layout.getLineLeft(line)-dp(4)||x>layout.getLineRight(line)+dp(4))return true;
            chooseAt(layout.getOffsetForHorizontal(line,x));return true;
        });
        LinearLayout nav2=row();add(nav2,chip("التالي",CHIP,()->navigate(1)),76,40);number=chip("",PANEL,null);add(nav2,number,56,40);add(nav2,chip("السابق",CHIP,()->navigate(-1)),76,40);add(nav2,chip("استعادة",CHIP,()->{if(mode==2){say("أغلق الكتابة أولاً");return;}cues=SAMPLES.clone();cue=0;history.clear();closeVideo();render();}),78,40);root.addView(nav2);
        status=chip("",PANEL,null);status.setTextSize(12);root.addView(status,new LinearLayout.LayoutParams(-1,dp(34)));
        render();say("المس الكلمة لاختبار التحرير الذكي. الفيديو هنا محاكاة.");
        stage.addOnLayoutChangeListener((v,l,t,r,bt,ol,ot,or,ob)->{if(window!=null&&(r-l!=or-ol||bt-t!=ob-ot))fit();});
        root.getViewTreeObserver().addOnGlobalLayoutListener(()->{boolean compact=mode==2&&root.getHeight()<dp(330);int visibility=compact?View.GONE:View.VISIBLE;for(View v:new View[]{nav,video,nav2,status})if(v.getVisibility()!=visibility)v.setVisibility(visibility);});
        stage.post(()->{if(mode==2)showWriting(true);else if(mode==1&&valid())showVideo();else mode=0;});
    }
    @Override protected void onSaveInstanceState(Bundle b){
        if(mode==2&&input!=null){draft=input.getText().toString();b.putInt("a",input.getSelectionStart());b.putInt("b",input.getSelectionEnd());}
        super.onSaveInstanceState(b);b.putStringArray("cues",cues);b.putInt("cue",cue);b.putInt("mode",mode);b.putInt("first",first);b.putInt("last",last);b.putInt("letter",letter);b.putString("group",group);
        b.putString("draft",draft);b.putBoolean("writingDelete",writingDelete);b.putString("pendingMark",pendingMark);b.putBoolean("rangePicking",rangePicking);b.putBoolean("symbolBefore",symbolBefore);
        b.putStringArrayList("draftUndo",new ArrayList<>(draftUndo));b.putInt("historySize",history.size());int n=0;for(String[] h:history)b.putStringArray("h"+n++,h);
    }
    private boolean valid(){return first>=0&&last>first&&last<=cues[cue].length();}
    private void render(){
        SpannableString s=new SpannableString(cues[cue]);if(mode==1&&valid()){
            s.setSpan(new BackgroundColorSpan(0xff245d50),first,last,Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
            if("diacritics".equals(group)&&letter>=0){List<ArabicLetterEdit.Range> a=VideoWordEdit.letters(cues[cue],first,last);if(letter<a.size()){ArabicLetterEdit.Range r=a.get(letter);s.setSpan(new BackgroundColorSpan(0xff2489a0),r.start,r.end,Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);}}
        }subtitle.setText(s);number.setText((cue+1)+" / "+cues.length);
    }
    private void navigate(int step){if(mode==2){say("احفظ أو أغلق نافذة الكتابة أولاً");return;}closeVideo();cue=(cue+step+cues.length)%cues.length;render();}
    private void chooseAt(int offset){
        String s=cues[cue];ArabicLetterEdit.Range r=ReviewTextDelete.wordAt(s,offset);if(r==null)return;
        // Include punctuation adjacent to a word, like the real video token selection.
        int a=r.start,b=r.end;while(a>0&&!Character.isWhitespace(s.charAt(a-1)))a--;while(b<s.length()&&!Character.isWhitespace(s.charAt(b)))b++;
        if(orderDraft!=null){say("احفظ إعدادات الأدوات أو ألغها أولاً");return;}
        if(rangePicking&&valid()){
            first=Math.min(first,a);last=Math.max(last,b);rangePicking=false;letter=-1;
            if(!pendingMark.isEmpty()){String mark=pendingMark;pendingMark="";applyPair(mark);return;}
            showVideo();return;
        }
        first=a;last=b;group="";letter=-1;pendingMark="";mode=1;showVideo();
    }
    private void removeWindow(){if(window!=null){stage.removeView(window);window=null;}body=null;bar=null;input=null;}
    private void closeVideo(){discardSettings();mode=0;group="";pendingMark="";rangePicking=false;first=last=letter=-1;removeWindow();if(subtitle!=null)render();}
    private String geometryKey(){return key(mode==2?"writing":"video");}
    private void ensureWindow(){
        if(window!=null)return;
        String k=geometryKey();android.content.SharedPreferences p=getPreferences(MODE_PRIVATE);
        wantedW=p.getInt(k+"w",dp(landscape?560:340));wantedH=p.getInt(k+"h",dp(mode==2?240:230));wantedX=p.getInt(k+"x",-1);wantedY=p.getInt(k+"y",0);
        window=new FrameLayout(this){
            private float distance,midX,midY;private int startW,startH;private boolean pinching;
            private float dist(MotionEvent e){return (float)Math.hypot(e.getX(0)-e.getX(1),e.getY(0)-e.getY(1));}
            @Override public boolean onInterceptTouchEvent(MotionEvent e){
                if(e.getActionMasked()==MotionEvent.ACTION_POINTER_DOWN&&e.getPointerCount()==2){distance=Math.max(1,dist(e));startW=getWidth();startH=getHeight();pinching=true;return true;}return pinching;
            }
            @Override public boolean onTouchEvent(MotionEvent e){
                if(!pinching)return true;
                if(e.getActionMasked()==MotionEvent.ACTION_MOVE&&e.getPointerCount()>=2){float scale=dist(e)/distance;wantedW=Math.max(dp(220),Math.round(startW*scale));wantedH=Math.max(dp(120),Math.round(startH*scale));fit();}
                if(e.getActionMasked()==MotionEvent.ACTION_POINTER_UP||e.getActionMasked()==MotionEvent.ACTION_UP||e.getActionMasked()==MotionEvent.ACTION_CANCEL){pinching=false;storeGeometry();}
                return true;
            }
        };window.setBackground(bg(PANEL,EDGE,10));window.setClickable(true);window.setPadding(dp(5),dp(5),dp(5),dp(5));window.setLayoutDirection(View.LAYOUT_DIRECTION_LTR);
        LinearLayout inside=col();window.addView(inside,new FrameLayout.LayoutParams(-1,-1));bar=row();inside.addView(bar,new LinearLayout.LayoutParams(-1,dp(42)));
        ScrollView scroll=new ScrollView(this);scroll.setFillViewport(false);inside.addView(scroll,new LinearLayout.LayoutParams(-1,0,1));body=col();scroll.addView(body,new ScrollView.LayoutParams(-1,-2));
        stage.addView(window,new FrameLayout.LayoutParams(1,1,Gravity.TOP|Gravity.LEFT));fit();
    }
    private void fit(){
        if(window==null||stage.getWidth()<=0||stage.getHeight()<=0)return;
        int w=Math.max(1,Math.min(stage.getWidth(),Math.max(dp(220),wantedW))),h=Math.max(1,Math.min(stage.getHeight(),Math.max(dp(120),wantedH)));
        int x=Math.max(0,Math.min(stage.getWidth()-w,wantedX<0?(stage.getWidth()-w)/2:wantedX)),y=Math.max(0,Math.min(stage.getHeight()-h,wantedY));
        FrameLayout.LayoutParams lp=(FrameLayout.LayoutParams)window.getLayoutParams();if(lp.width==w&&lp.height==h&&lp.leftMargin==x&&lp.topMargin==y)return;lp.width=w;lp.height=h;lp.leftMargin=x;lp.topMargin=y;window.setLayoutParams(lp);
    }
    private void storeGeometry(){if(window==null)return;String k=geometryKey();getPreferences(MODE_PRIVATE).edit().putInt(k+"w",wantedW).putInt(k+"h",wantedH).putInt(k+"x",wantedX).putInt(k+"y",wantedY).apply();}
    private void size(int delta){if(window==null)return;wantedW=Math.max(dp(220),window.getWidth()+dp(delta));wantedH=Math.max(dp(120),window.getHeight()+dp(delta));fit();storeGeometry();}
    private void head(){
        bar.removeAllViews();TextView close=chip("×",RED,mode==2?this::closeWriting:()->{if(settings){discardSettings();showVideo();}else closeVideo();});bar.addView(close,new LinearLayout.LayoutParams(dp(42),-1));
        TextView move=chip("✥ تحريك",CHIP,null);bar.addView(move,new LinearLayout.LayoutParams(0,-1,1));move.setOnTouchListener(new View.OnTouchListener(){
            float x,y;int a,b;
            public boolean onTouch(View v,MotionEvent e){if(e.getActionMasked()==MotionEvent.ACTION_DOWN){x=e.getRawX();y=e.getRawY();FrameLayout.LayoutParams lp=(FrameLayout.LayoutParams)window.getLayoutParams();a=lp.leftMargin;b=lp.topMargin;return true;}
                if(e.getActionMasked()==MotionEvent.ACTION_MOVE){wantedX=Math.max(0,Math.min(stage.getWidth()-window.getWidth(),a+Math.round(e.getRawX()-x)));wantedY=Math.max(0,Math.min(stage.getHeight()-window.getHeight(),b+Math.round(e.getRawY()-y)));fit();}
                if(e.getActionMasked()==MotionEvent.ACTION_UP)storeGeometry();return true;}
        });
        bar.addView(chip("−",CHIP,()->size(-24)),new LinearLayout.LayoutParams(dp(40),-1));bar.addView(chip("+",CHIP,()->size(24)),new LinearLayout.LayoutParams(dp(40),-1));
    }
    private void showVideo(){
        if(mode!=1||!valid())return;ensureWindow();head();body.removeAllViews();render();
        if(settings){drawSettings();return;}
        strip(body,Arrays.asList(chip("حذف",RED,()->{group="delete";rangePicking=false;pendingMark="";showVideo();}),chip("تعديل",CHIP,()->showWriting(false)),chip("أدوات",group.equals("tools")?GREEN:CHIP,()->{group=group.equals("tools")?"":"tools";pendingMark="";rangePicking=false;showVideo();})),88);
        if(rangePicking){strip(body,Arrays.asList(chip("المس آخر كلمة",GREEN,null),chip("إلغاء",CHIP,()->{rangePicking=false;pendingMark="";showVideo();})),110);return;}
        switch(group){
            case "tools":drawTools();break;
            case "delete":drawDelete(body,false);break;
            case "diacritics":drawMarks();break;
            case "symbols":drawSigns();break;
            default:drawAlternatives();
        }
    }
    private void drawTools(){
        TextView count=chip("الصفوف "+rows(),CHIP,null),plus=chip("+",CHIP,()->{beginSettings();rowsDraft=WordToolLayout.rows(rowsDraft+1);showVideo();}),minus=chip("−",CHIP,()->{beginSettings();rowsDraft=WordToolLayout.rows(rowsDraft-1);showVideo();});
        enabled(plus,rows()<4);enabled(minus,rows()>1);strip(body,Arrays.asList(chip("ترتيب ⇄",CHIP,()->{beginSettings();sorting=true;showVideo();}),plus,minus,count),66);
        ArrayList<View> chips=new ArrayList<>();for(String entry:order())if(!entry.startsWith("-"))chips.add(chip(label(entry),CHIP,()->runTool(entry)));drawRows(chips);
    }
    private void drawRows(List<View> chips){
        int count=chips.size(),n=WordToolLayout.occupiedRows(rows(),count);List<List<View>> list=new ArrayList<>();for(int i=0;i<n;i++)list.add(new ArrayList<>());
        for(int i=0;i<count;i++)list.get(WordToolLayout.rowFor(i,count,rows())).add(chips.get(i));for(List<View> r:list)if(!r.isEmpty())strip(body,r,90);
    }
    private void drawSettings(){
        TextView count=chip("الصفوف "+rows(),CHIP,null),plus=chip("+",CHIP,()->{rowsDraft=WordToolLayout.rows(rowsDraft+1);showVideo();}),minus=chip("−",CHIP,()->{rowsDraft=WordToolLayout.rows(rowsDraft-1);showVideo();});
        enabled(plus,!sorting&&rows()<4);enabled(minus,!sorting&&rows()>1);
        TextView order=chip("ترتيب ⇄",GREEN,()->{sorting=true;sortPick=-1;showVideo();});enabled(order,!sorting);strip(body,Arrays.asList(order,plus,minus,count),66);
        if(sorting){
            TextView hide=chip(sortPick>=0&&orderDraft.get(sortPick).startsWith("-")?"إظهار":"إخفاء",CHIP,()->{if(sortPick>=0){String s=orderDraft.get(sortPick);orderDraft.set(sortPick,s.startsWith("-")?id(s):"-"+s);showVideo();}});enabled(hide,sortPick>=0);
            strip(body,Arrays.asList(chip("✓ تم",GREEN,()->{sorting=false;sortPick=-1;showVideo();}),hide,chip("إلغاء",RED,()->{discardSettings();showVideo();})),88);
        }else strip(body,Arrays.asList(chip("حفظ وإغلاق",GREEN,()->{getPreferences(MODE_PRIVATE).edit().putInt(key("rows"),rowsDraft).putString(key("order"),String.join(",",orderDraft)).apply();discardSettings();showVideo();}),chip("إلغاء",RED,()->{discardSettings();showVideo();})),115);
        ArrayList<View> chips=new ArrayList<>();final ArrayList<String> current=orderDraft;
        for(int i=0;i<current.size();i++){
            final int at=i;String entry=current.get(i);if(!sorting&&entry.startsWith("-"))continue;
            TextView c=chip((sorting?(i+1)+" · ":"")+label(id(entry)),sortPick==i?GREEN:CHIP,()->{if(!sorting||orderDraft!=current)return;if(sortPick<0)sortPick=at;else{Collections.swap(current,sortPick,at);sortPick=-1;}showVideo();});c.setAlpha(entry.startsWith("-")?.5f:1);
            if(sorting){
                c.setOnLongClickListener(v->v.startDragAndDrop(android.content.ClipData.newPlainText("tool",id(entry)),new View.DragShadowBuilder(v),new Object[]{current,at},0));
                c.setOnDragListener((v,e)->{Object state=e.getLocalState();if(!(state instanceof Object[]))return false;Object[] a=(Object[])state;if(a.length!=2||a[0]!=current||!sorting||orderDraft!=current)return false;
                    if(e.getAction()==DragEvent.ACTION_DROP){Collections.swap(current,(Integer)a[1],at);sortPick=-1;body.post(this::showVideo);}return true;});
            }else enabled(c,false);chips.add(c);
        }drawRows(chips);
    }
    private void remember(){if(history.size()>=30)history.removeFirst();history.addLast(cues.clone());}
    private boolean commit(String next){
        if(next==null||next.equals(cues[cue]))return false;
        if(next.length()>400||!VideoWordEdit.hasVisibleText(next)){say("لا يمكن حذف السطر كله أو تجاوز ٤٠٠ حرف");return false;}
        remember();cues[cue]=next;return true;
    }
    private void editSelection(String replacement){
        if(!valid())return;String before=cues[cue];String next=before.substring(0,first)+replacement+before.substring(last);if(commit(next)){last=first+replacement.length();if(!valid())closeVideo();else showVideo();}
    }
    private void undoVideo(){if(history.isEmpty()){say("لا يوجد تراجع");return;}cues=history.removeLast();cue=Math.min(cue,cues.length-1);closeVideo();render();say("تم التراجع");}
    private void runTool(String id){
        if(!valid())return;
        switch(id){
            case "paren":case "quote":pendingMark=id;rangePicking=true;showVideo();break;
            case "delete":group="delete";showVideo();break;
            case "diacritics":group=id;letter=-1;showVideo();break;
            case "symbols":group=id;symbolBefore=false;showVideo();break;
            case "music":if(commit(UnifiedLabText.music(cues[cue])))closeVideo();break;
            case "clear":applyDelete(ReviewTextDelete.Action.MARKS,false);break;
            case "undo":undoVideo();break;
            case "balance":String s=cues[cue];if(s.contains("\n")){if(commit(s.replace('\n',' ')))closeVideo();}else{int a=s.lastIndexOf(' ',s.length()/2),b=s.indexOf(' ',s.length()/2);int p=a<0?b:b<0?a:s.length()/2-a<b-s.length()/2?a:b;if(p>0&&commit(s.substring(0,p)+"\n"+s.substring(p+1)))closeVideo();}break;
            case "cut":new AlertDialog.Builder(this).setTitle("قص عند نهاية التحديد").setMessage("تقسيم النص التجريبي إلى سطرين").setNegativeButton("إلغاء",null).setPositiveButton("قص",(d,w)->cut()).show();break;
            case "transfer":new AlertDialog.Builder(this).setTitle("نقل المحدد إلى السطر التالي").setNegativeButton("إلغاء",null).setPositiveButton("نقل",(d,w)->transfer()).show();break;
        }
    }
    private void cut(){String s=cues[cue];if(last<=0||last>=s.length())return;String a=s.substring(0,last).trim(),b=s.substring(last).trim();if(a.isEmpty()||b.isEmpty())return;remember();ArrayList<String> list=new ArrayList<>(Arrays.asList(cues));list.set(cue,a);list.add(cue+1,b);cues=list.toArray(new String[0]);closeVideo();render();}
    private void transfer(){if(!valid()||cue+1>=cues.length){say("لا يوجد سطر تالٍ");return;}String s=cues[cue],selected=s.substring(first,last);ReviewTextDelete.Edit e=ReviewTextDelete.apply(s,first,last,ReviewTextDelete.Action.TEXT);if(e==null||!VideoWordEdit.hasVisibleText(e.text))return;String next=selected+" "+cues[cue+1];if(next.length()>400)return;remember();cues[cue]=e.text.trim();cues[cue+1]=next;closeVideo();render();}
    private void applyPair(String mark){
        String s=cues[cue].substring(first,last),left="paren".equals(mark)?"(":"\"",right="paren".equals(mark)?")":"\"";
        if(s.startsWith("و")&&s.length()>1){new AlertDialog.Builder(this).setTitle("موضع الواو").setItems(new String[]{"و"+left+s.substring(1)+right,left+s+right},(d,i)->editSelection(i==0?"و"+UnifiedLabText.wrap(s.substring(1),left,right):UnifiedLabText.wrap(s,left,right))).setNegativeButton("إلغاء",(d,w)->showVideo()).show();}
        else editSelection(UnifiedLabText.wrap(s,left,right));
    }
    private void drawAlternatives(){
        String word=cues[cue].substring(first,last);String[] forms="تريد".equals(word)?new String[]{"تريدين","يريد"}:"أنت".equals(word)?new String[]{"أنتِ","أنتم"}:"أحمد".equals(word)?new String[]{"احمد"}:new String[0];
        ArrayList<View> chips=new ArrayList<>();for(String form:forms){TextView t=chip(form,CHIP,()->editSelection(form));t.setBackground(bg(CHIP,0xff53cabb,8));chips.add(t);}if(chips.isEmpty())chips.add(chip("لا بدائل تجريبية",PANEL,null));strip(body,chips,105);
    }
    private void drawDelete(LinearLayout into,boolean writing){
        ArrayList<View> chips=new ArrayList<>();
        if(!writing)chips.add(chip("تحديد عدة كلمات",CHIP,()->{rangePicking=true;showVideo();}));
        for(ReviewTextDelete.Action a:ReviewTextDelete.Action.values()){String label=a==ReviewTextDelete.Action.TEXT?"حذف المحدد":a==ReviewTextDelete.Action.MARKS?"إزالة العلامات":"إزالة التشكيل";chips.add(chip(label,a==ReviewTextDelete.Action.TEXT?RED:CHIP,()->applyDelete(a,writing)));}
        strip(into,chips,105);
    }
    private void applyDelete(ReviewTextDelete.Action action,boolean writing){
        String s=writing?input.getText().toString():cues[cue];int a=writing?input.getSelectionStart():first,b=writing?input.getSelectionEnd():last;
        ReviewTextDelete.Edit e=ReviewTextDelete.apply(s,a,b,action);if(e==null){say("لا يوجد تحديد مناسب");return;}
        if(!VideoWordEdit.hasVisibleText(e.text)){say("لا يمكن حذف السطر كاملاً");return;}
        if(writing){input.setText(e.text);input.setSelection(e.start,e.end);say("تم تعديل المسودة");}else if(commit(e.text)){closeVideo();say("تم الحذف — استخدم تراجع لاستعادته");}
    }
    private void drawMarks(){
        List<ArabicLetterEdit.Range> letters=VideoWordEdit.letters(cues[cue],first,last);ArrayList<View> chips=new ArrayList<>();
        for(int i=0;i<letters.size();i++){final int at=i;ArabicLetterEdit.Range r=letters.get(i);TextView t=chip(cues[cue].substring(r.start,r.end),letter==i?GREEN:CHIP,()->{letter=at;showVideo();});t.setTextSize(19);chips.add(t);}strip(body,chips,48);
        chips=new ArrayList<>();TextView clear=chip("إزالة",CHIP,()->mark(-1));enabled(clear,letter>=0);chips.add(clear);
        for(int i=0;i<8;i++){final int at=i;MarkView v=new MarkView(i);v.setOnClickListener(x->mark(at));enabled(v,letter>=0);chips.add(v);}strip(body,chips,48);
    }
    private void mark(int k){if(letter<0||!valid())return;String s=cues[cue],next=VideoWordEdit.changeLetter(s,first,last,letter,k);if(commit(next)){last+=next.length()-s.length();showVideo();}}
    private void drawSigns(){
        strip(body,Arrays.asList(chip("قبل الكلمة",symbolBefore?GREEN:CHIP,()->{symbolBefore=true;showVideo();}),chip("بعد الكلمة",!symbolBefore?GREEN:CHIP,()->{symbolBefore=false;showVideo();})),105);
        ArrayList<View> chips=new ArrayList<>();for(String s:SIGNS){TextView v=chip(s,CHIP,()->{if("( )".equals(s)||"\" \"".equals(s)){applyPair("( )".equals(s)?"paren":"quote");return;}String old=cues[cue],next=VideoWordEdit.insertSign(old,first,last,s,symbolBefore);if(commit(next)){last+=next.length()-old.length();showVideo();}});v.setTextSize(20);chips.add(v);}strip(body,chips,48);
    }
    private void showWriting(boolean restore){
        if(!restore){if(!valid())return;draft=cues[cue];draftUndo.clear();writingDelete=false;restoredA=first;restoredB=last;}
        removeWindow();mode=2;discardSettings();ensureWindow();head();
        LinearLayout actions=col();body.addView(actions);rebuildWritingActions(actions);
        input=new EditText(this);input.setTextColor(INK);input.setTextSize(17);input.setTextDirection(View.TEXT_DIRECTION_FIRST_STRONG);input.setGravity(Gravity.RIGHT|Gravity.TOP);input.setInputType(android.text.InputType.TYPE_CLASS_TEXT|android.text.InputType.TYPE_TEXT_FLAG_MULTI_LINE);input.setImeOptions(android.view.inputmethod.EditorInfo.IME_FLAG_NO_EXTRACT_UI|android.view.inputmethod.EditorInfo.IME_FLAG_NO_FULLSCREEN);
        input.setBackground(bg(BG,0xff60b9be,8));input.setPadding(dp(8),dp(6),dp(8),dp(6));input.setMinLines(2);input.setMaxLines(5);input.setText(draft);body.addView(input,new LinearLayout.LayoutParams(-1,-2));
        int a=Math.max(0,Math.min(input.length(),restoredA)),b=Math.max(0,Math.min(input.length(),restoredB));input.setSelection(Math.min(a,b),Math.max(a,b));
        input.addTextChangedListener(new TextWatcher(){public void beforeTextChanged(CharSequence s,int start,int count,int after){if(!internal){if(draftUndo.size()>=50)draftUndo.removeFirst();draftUndo.addLast(s.toString());}}public void onTextChanged(CharSequence s,int st,int before,int count){}public void afterTextChanged(Editable e){draft=e.toString();}});
        render();input.requestFocus();if(!restore)input.post(()->{if(mode==2&&input!=null)((InputMethodManager)getSystemService(INPUT_METHOD_SERVICE)).showSoftInput(input,InputMethodManager.SHOW_IMPLICIT);});
    }
    private void rebuildWritingActions(LinearLayout actions){actions.removeAllViews();strip(actions,Arrays.asList(chip("حفظ",GREEN,this::saveWriting),chip("حذف ذكي",writingDelete?RED:CHIP,()->{writingDelete=!writingDelete;rebuildWritingActions(actions);}),chip("تراجع",CHIP,this::undoWriting)),86);if(writingDelete)drawDelete(actions,true);}
    private void undoWriting(){if(draftUndo.isEmpty()||input==null)return;internal=true;try{input.setText(draftUndo.removeLast());input.setSelection(input.length());}finally{internal=false;}}
    private void saveWriting(){if(input==null)return;String s=input.getText().toString();if(s.length()>400||!VideoWordEdit.hasVisibleText(s)){say("النص فارغ أو طويل جداً");return;}commit(s);finishWriting();say("تم حفظ النص");}
    private void closeWriting(){if(input!=null&&!cues[cue].equals(input.getText().toString()))new AlertDialog.Builder(this).setTitle("تعديلات غير محفوظة").setMessage("هل تريد تجاهل المسودة؟").setNegativeButton("متابعة الكتابة",null).setPositiveButton("تجاهل",(d,w)->finishWriting()).show();else finishWriting();}
    private void finishWriting(){if(input!=null)((InputMethodManager)getSystemService(INPUT_METHOD_SERVICE)).hideSoftInputFromWindow(input.getWindowToken(),0);draftUndo.clear();closeVideo();}
    @Override public void onBackPressed(){if(mode==2)closeWriting();else if(settings){discardSettings();showVideo();}else if(mode==1)closeVideo();else super.onBackPressed();}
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
