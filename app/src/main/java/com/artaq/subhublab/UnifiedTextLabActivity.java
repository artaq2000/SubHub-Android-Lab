package com.artaq.subhublab;

import android.app.Activity;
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

public final class UnifiedTextLabActivity extends Activity {
    private static final int BACK=0xff111922,PANEL=0xff192737,CHIP=0xff233448,EDGE=0xff42536a,INK=0xffe8eff8,ACTIVE=0xff155e63,ACCENT=0xff83cbd3;
    private static final String SAMPLE="من رواية بعنوان دريشيام. أحمد!";
    private static final String[] EXAMPLES={SAMPLE,"تحدثت مع (أَحْمَد)، ثم مع «جون».","♪ أحبك يا (حبيبي) ♪","Don't remove (John)!","تحدثت مع (أحمد علي) أمس."};
    private String[] cues=EXAMPLES.clone();
    private int cueIndex=0,selectionStart=-1,selectionEnd=-1,orderPick=-1;
    private long lastPick;
    private boolean editorOpen=false,sorting=false;
    private LinearLayout sources;
    private TextView video;
    private final ArrayList<String> order=new ArrayList<>(Arrays.asList("إضافة","القاموس","أغنية"));
    private TextView deleteSelected,deleteMarks,deleteDiacritics;
    private boolean selectionRefreshQueued;
    private final Map<String,ArrayList<String>> dictionary=new LinkedHashMap<>();
    private static final String[] FORMS={"\ufe76","\ufe78","\ufe7a","\ufe7e","\ufe7c","\ufe70","\ufe72","\ufe74"};
    private static final String[] NAMES={"فتحة","ضمة","كسرة","سكون","شدة","تنوين فتح","تنوين ضم","تنوين كسر"};
    private EditText input;
    private LinearLayout header,stripSlot,editor,letterLine;
    private TextView status;
    private boolean autoKeyboard,pendingKeyboard,wasCompact;
    private int keyboardGeneration;
    private ScrollView page;
    private LinearLayout root,nav,keyboardOptions;
    private FrameLayout stage;
    private View resetControl;
    private ViewTreeObserver.OnGlobalLayoutListener windowObserver;
    private String group="symbols",saved=SAMPLE;
    private ArabicLetterEdit.Range word;
    private int picked=-1,wordAnchor=-1;
    private boolean internal,landscape,tools;
    private long touchTime;private float touchX,touchY;private boolean moved;
    private final ArrayDeque<String> undo=new ArrayDeque<>();
    private BackgroundColorSpan wordTint,letterTint;
    private int dp(float n){return Math.round(n*getResources().getDisplayMetrics().density);}
    private GradientDrawable bg(int color,int border,int rad){GradientDrawable d=new GradientDrawable();d.setColor(color);d.setStroke(dp(1),border);d.setCornerRadius(dp(rad));return d;}
    private LinearLayout row(boolean rtl){LinearLayout l=new LinearLayout(this);l.setOrientation(LinearLayout.HORIZONTAL);l.setLayoutDirection(rtl?View.LAYOUT_DIRECTION_RTL:View.LAYOUT_DIRECTION_LTR);l.setGravity(Gravity.CENTER_VERTICAL);l.setBaselineAligned(false);return l;}
    private LinearLayout col(){LinearLayout l=new LinearLayout(this);l.setOrientation(LinearLayout.VERTICAL);return l;}
    private TextView chip(String name,boolean on,Runnable action){
        TextView t=new TextView(this);t.setText(name);t.setTextColor(INK);t.setTextSize(12);t.setGravity(Gravity.CENTER);t.setSingleLine(true);
        t.setPadding(dp(2),0,dp(2),0);t.setMinWidth(0);t.setMinimumWidth(0);
        t.setAutoSizeTextTypeUniformWithConfiguration(9,13,1,TypedValue.COMPLEX_UNIT_SP);
        t.setBackground(bg(on?ACTIVE:CHIP,on?ACCENT:EDGE,8));t.setContentDescription(name);
        t.setFocusable(false);t.setOnClickListener(v->action.run());return t;
    }
    private void fixed(LinearLayout r,View v,int w,int h){LinearLayout.LayoutParams p=new LinearLayout.LayoutParams(dp(w),dp(h));if(r.getChildCount()>0)p.setMarginStart(dp(4));r.addView(v,p);}
    private void say(String s){status.setText(s);}
    @Override public void onCreate(Bundle state){
        super.onCreate(state);
        dictionary.put("بعنوان",new ArrayList<>(Arrays.asList("باسم")));
        dictionary.put("أحمد",new ArrayList<>(Arrays.asList("احمد")));
        if(state!=null){
            String[] restored=state.getStringArray("cues");if(restored!=null&&restored.length==EXAMPLES.length)cues=restored;
            cueIndex=Math.max(0,Math.min(cues.length-1,state.getInt("cueIndex")));
            editorOpen=state.getBoolean("editorOpen");
            selectionStart=state.getInt("selectionStart",-1);selectionEnd=state.getInt("selectionEnd",-1);
            Bundle forms=state.getBundle("dictionary");if(forms!=null){dictionary.clear();for(String key:forms.keySet()){ArrayList<String> v=forms.getStringArrayList(key);if(v!=null)dictionary.put(key,v);}}
        }
        ArrayList<String> storedOrder=new ArrayList<>(Arrays.asList(getPreferences(MODE_PRIVATE).getString("tools_order_v2","إضافة,القاموس,أغنية").split(",")));
        if(storedOrder.size()==order.size()&&new HashSet<>(storedOrder).equals(new HashSet<>(order))){order.clear();order.addAll(storedOrder);}
        landscape=getResources().getConfiguration().orientation==Configuration.ORIENTATION_LANDSCAPE;
        autoKeyboard=getPreferences(MODE_PRIVATE).getBoolean(keyboardKey(),!landscape);
        getWindow().setSoftInputMode(WindowManager.LayoutParams.SOFT_INPUT_ADJUST_RESIZE|WindowManager.LayoutParams.SOFT_INPUT_STATE_ALWAYS_HIDDEN);
        if(state!=null){saved=state.getString("saved",SAMPLE);group=state.getString("group","symbols");tools=state.getBoolean("tools");picked=state.getInt("picked",-1);wordAnchor=state.getInt("anchor",-1);ArrayList<String> stack=state.getStringArrayList("undo");if(stack!=null)undo.addAll(stack);}
        String initial=state==null?SAMPLE:state.getString("text",SAMPLE);
        page=new ScrollView(this);page.setFillViewport(true);page.setBackgroundColor(BACK);page.setVerticalScrollBarEnabled(false);
        root=col();root.setBackgroundColor(BACK);root.setPadding(dp(8),dp(4),dp(8),dp(4));
        page.addView(root,new ScrollView.LayoutParams(-1,-2));setContentView(page);
        nav=row(true);root.addView(nav);
        TextView title=chip("SubHub Lab 1.13 — المحرر الموحد",false,()->{});title.setClickable(false);
        nav.addView(title,new LinearLayout.LayoutParams(0,dp(36),1));fixed(nav,chip("المختبرات",false,()->{if(editorOpen)closeEditor();else finish();}),110,36);
        keyboardOptions=row(true);root.addView(keyboardOptions,new LinearLayout.LayoutParams(-1,dp(44)));
        CheckBox automatic=new CheckBox(this);automatic.setText("إظهار لوحة المفاتيح تلقائياً");automatic.setTextSize(12);automatic.setTextColor(INK);automatic.setButtonTintList(android.content.res.ColorStateList.valueOf(ACCENT));automatic.setChecked(autoKeyboard);
        keyboardOptions.addView(automatic,new LinearLayout.LayoutParams(0,-1,1));
        fixed(keyboardOptions,chip("⌨ كتابة",false,()->requestKeyboard(true)),76,36);
        automatic.setOnCheckedChangeListener((button,checked)->{autoKeyboard=checked;getPreferences(MODE_PRIVATE).edit().putBoolean(keyboardKey(),checked).apply();applyKeyboardPolicy();});
        sources=col();root.addView(sources);renderSources();
        stage=new FrameLayout(this);LinearLayout.LayoutParams sl=new LinearLayout.LayoutParams(-1,-2);sl.topMargin=dp(4);root.addView(stage,root.indexOfChild(sources),sl);
        editor=landscape?row(false):col();editor.setPadding(dp(8),dp(6),dp(8),dp(6));editor.setBackground(bg(PANEL,EDGE,12));
        int width=Math.min(getResources().getDisplayMetrics().widthPixels-dp(16),dp(landscape?720:420));
        stage.addView(editor,new FrameLayout.LayoutParams(Math.max(1,width),-2,Gravity.TOP|Gravity.CENTER_HORIZONTAL));
        LinearLayout toolArea=col();
        if(landscape)editor.addView(toolArea,new LinearLayout.LayoutParams(0,-2,1.15f));else editor.addView(toolArea,new LinearLayout.LayoutParams(-1,-2));
        header=row(false);toolArea.addView(header,new LinearLayout.LayoutParams(-1,dp(36)));
        stripSlot=col();LinearLayout.LayoutParams sp=new LinearLayout.LayoutParams(-1,dp(40));sp.topMargin=dp(3);toolArea.addView(stripSlot,sp);
        input=new EditText(this){
            @Override protected void onSelectionChanged(int a,int b){
                super.onSelectionChanged(a,b);
                if(!selectionRefreshQueued){
                    selectionRefreshQueued=true;
                    post(()->{selectionRefreshQueued=false;refreshDeleteButtons();});
                }
            }
        };input.setId(View.generateViewId());input.setTextColor(Color.WHITE);input.setTextSize(15);
        input.setTextDirection(View.TEXT_DIRECTION_FIRST_STRONG_RTL);input.setGravity(Gravity.TOP|Gravity.RIGHT);
        input.setInputType(android.text.InputType.TYPE_CLASS_TEXT|android.text.InputType.TYPE_TEXT_FLAG_MULTI_LINE);
        input.setImeOptions(android.view.inputmethod.EditorInfo.IME_FLAG_NO_EXTRACT_UI|android.view.inputmethod.EditorInfo.IME_FLAG_NO_FULLSCREEN);
        input.setBackground(bg(0xff101c29,0xff60b9be,8));input.setHighlightColor(0xff315e68);input.setPadding(dp(8),dp(5),dp(8),dp(5));
        input.setMinLines(2);input.setMaxLines(4);input.setText(initial);
        input.setShowSoftInputOnFocus(autoKeyboard);
        LinearLayout.LayoutParams ip=landscape?new LinearLayout.LayoutParams(0,dp(88),1f):new LinearLayout.LayoutParams(-1,dp(78));
        if(landscape)ip.leftMargin=dp(5);else ip.topMargin=dp(4);editor.addView(input,ip);
        if(landscape){LinearLayout rail=col();fixed(rail,chip("×",false,this::closeEditor),32,36);LinearLayout.LayoutParams rp=new LinearLayout.LayoutParams(dp(32),-2);rp.leftMargin=dp(4);editor.addView(rail,rp);}
        status=new TextView(this);status.setTextColor(0xffa5b4c5);status.setTextSize(12);status.setGravity(Gravity.CENTER);status.setPadding(0,dp(8),0,dp(8));root.addView(status);
        TextView reset=chip("استعادة النص التجريبي",false,()->{cues=EXAMPLES.clone();if(editorOpen){internal=true;input.setText(cues[cueIndex]);internal=false;saved=cues[cueIndex];undo.clear();clearWord();exitLetters();}renderSources();say("تمت استعادة النص التجريبي.");});root.addView(reset,new LinearLayout.LayoutParams(-1,dp(36)));resetControl=reset;
        root.setFocusableInTouchMode(true);root.requestFocus();
        input.setSelection(Math.min(initial.length(),state==null?initial.length():state.getInt("cursor",initial.length())));
        input.setOnTouchListener((v,e)->{
            if(e.getActionMasked()==MotionEvent.ACTION_DOWN){input.setShowSoftInputOnFocus(autoKeyboard&&(tools||!"delete".equals(group)));touchTime=e.getEventTime();touchX=e.getX();touchY=e.getY();moved=false;}
            else if(e.getActionMasked()==MotionEvent.ACTION_MOVE){if(Math.abs(e.getX()-touchX)>dp(8)||Math.abs(e.getY()-touchY)>dp(8))moved=true;}
            else if(e.getActionMasked()==MotionEvent.ACTION_UP&&(moved||e.getEventTime()-touchTime>=450)){
                if(word!=null)input.post(this::exitLetters);
            }else if(e.getActionMasked()==MotionEvent.ACTION_UP&&!tools&&"delete".equals(group)){
                int offset=input.getOffsetForPosition(e.getX(),e.getY());
                input.post(()->{if(editorOpen&&!tools&&"delete".equals(group))pickWord(offset);});
            }else if(e.getActionMasked()==MotionEvent.ACTION_UP&&!tools&&"diacritics".equals(group)){
                int offset=input.getOffsetForPosition(e.getX(),e.getY());
                // Let EditText finish normal caret placement first. A drag/long press retains native behavior.
                input.post(()->{if(!isFinishing()&&!tools&&"diacritics".equals(group))selectWord(offset);});
            }
            return false;
        });
        input.addTextChangedListener(new TextWatcher(){
            public void beforeTextChanged(CharSequence s,int st,int count,int after){if(!internal){remember(s.toString());}}
            public void onTextChanged(CharSequence s,int st,int before,int count){}
            public void afterTextChanged(Editable e){if(!internal){clearWord();if(word!=null)exitLetters();}refreshDeleteButtons();}
        });
        if(wordAnchor>=0&&!tools&&"diacritics".equals(group)){word=ArabicLetterEdit.wordAt(initial,wordAnchor);if(word==null)picked=-1;}
        rebuildHeader();rebuildStrip();highlight();
        say(autoKeyboard?"المس كلمة لتظهر حروفها، أو اكتب باستخدام لوحة المفاتيح.":"الكيبورد التلقائي معطّل — المس كلمة أو استخدم زر كتابة لفتحه يدوياً.");
        // Measure the actual resized viewport. Never compress the two tool rows to fit page chrome.
        windowObserver=this::reflowForKeyboard;
        page.getViewTreeObserver().addOnGlobalLayoutListener(windowObserver);
        stage.setVisibility(editorOpen?View.VISIBLE:View.GONE);
        sources.setVisibility(View.VISIBLE);
        if(editorOpen&&selectionStart>=0&&selectionEnd>selectionStart&&selectionEnd<=input.length() )input.setSelection(selectionStart,selectionEnd);
        pendingKeyboard=editorOpen&&autoKeyboard&&(tools||!"delete".equals(group))&&state!=null&&state.getBoolean("keyboardWasVisible",false);
        if(pendingKeyboard&&hasWindowFocus()){pendingKeyboard=false;requestKeyboard(false);}
        page.post(this::reflowForKeyboard);
    }
    private String keyboardKey(){return (landscape?"landscape_":"portrait_")+"auto_keyboard";}
    private boolean keyboardVisible(){
        if(android.os.Build.VERSION.SDK_INT>=30){WindowInsets i=page.getRootWindowInsets();if(i!=null)return i.isVisible(WindowInsets.Type.ime());}
        Rect frame=new Rect();page.getWindowVisibleDisplayFrame(frame);
        return !frame.isEmpty()&&page.getRootView().getHeight()-frame.height()>dp(100);
    }
    private void reflowForKeyboard(){
        if(isFinishing()||page.getHeight()<=0)return;
        boolean keyboard=keyboardVisible();
        // Some older IMEs do not report insets reliably; a very short landscape viewport is also a signal to prioritize editing.
        boolean compact=landscape&&(keyboard||page.getHeight()<dp(180));
        int vis=compact?View.GONE:View.VISIBLE;
        for(View v:new View[]{nav,keyboardOptions,status,resetControl})if(v.getVisibility()!=vis)v.setVisibility(vis);
        int sourceVisibility=editorOpen&&keyboard?View.GONE:View.VISIBLE;
        if(sources.getVisibility()!=sourceVisibility)sources.setVisibility(sourceVisibility);
        int w=Math.max(1,Math.min(stage.getWidth(),dp(landscape?720:420)));
        if(stage.getWidth()>0&&editor.getLayoutParams().width!=w){editor.getLayoutParams().width=w;editor.requestLayout();}
        // The scroll container is the last resort if an exceptionally tall keyboard leaves less than two rows.
        // In normal landscape there is no vertical scrolling inside the editor.
        int top=compact?0:dp(4);LinearLayout.LayoutParams p=(LinearLayout.LayoutParams)stage.getLayoutParams();
        if(p.topMargin!=top){p.topMargin=top;stage.setLayoutParams(p);}
        if(landscape){
            int available=Math.max(dp(79),page.getHeight()-root.getPaddingTop()-root.getPaddingBottom()-editor.getPaddingTop()-editor.getPaddingBottom());
            int h=Math.min(dp(88),available);
            if(input.getLayoutParams().height!=h){input.getLayoutParams().height=h;input.requestLayout();}
        }
        if(compact&&!wasCompact)page.scrollTo(0,0);
        wasCompact=compact;
    }
    @Override public void onWindowFocusChanged(boolean focused){
        super.onWindowFocusChanged(focused);
        if(focused&&pendingKeyboard&&input!=null){pendingKeyboard=false;requestKeyboard(false);}
    }
    private void requestKeyboard(boolean explicit){
        if(!editorOpen||(!explicit&&(!autoKeyboard||(!tools&&"delete".equals(group)))))return;
        input.setShowSoftInputOnFocus(true);
        final int generation=++keyboardGeneration;
        input.requestFocus();
        input.post(()->{if(isFinishing()||!input.hasFocus()||generation!=keyboardGeneration||(!explicit&&!autoKeyboard))return;
            InputMethodManager imm=(InputMethodManager)getSystemService(INPUT_METHOD_SERVICE);
            if(imm!=null)imm.showSoftInput(input,InputMethodManager.SHOW_IMPLICIT);
        });
    }
    private void applyKeyboardPolicy(){
        pendingKeyboard=false;keyboardGeneration++;input.setShowSoftInputOnFocus(autoKeyboard);
        if(autoKeyboard){requestKeyboard(false);say("الإظهار التلقائي مفعّل لهذا الاتجاه.");}
        else{InputMethodManager imm=(InputMethodManager)getSystemService(INPUT_METHOD_SERVICE);if(imm!=null)imm.hideSoftInputFromWindow(input.getWindowToken(),0);say("الإظهار التلقائي معطّل — اختر الحروف دون كيبورد.");}
    }
    @Override protected void onDestroy(){
        keyboardGeneration++;pendingKeyboard=false;
        if(page!=null&&windowObserver!=null&&page.getViewTreeObserver().isAlive())page.getViewTreeObserver().removeOnGlobalLayoutListener(windowObserver);
        super.onDestroy();
    }
    @Override protected void onSaveInstanceState(Bundle b){
        super.onSaveInstanceState(b);b.putStringArray("cues",cues);b.putInt("cueIndex",cueIndex);b.putBoolean("editorOpen",editorOpen);
        b.putInt("selectionStart",input.getSelectionStart());b.putInt("selectionEnd",input.getSelectionEnd());
        Bundle forms=new Bundle();for(Map.Entry<String,ArrayList<String>> pair:dictionary.entrySet())forms.putStringArrayList(pair.getKey(),pair.getValue());b.putBundle("dictionary",forms);
        b.putBoolean("keyboardWasVisible",keyboardVisible());b.putString("text",input.getText().toString());b.putString("saved",saved);b.putString("group",group);b.putBoolean("tools",tools);
        b.putInt("anchor",word==null?-1:word.start);b.putInt("picked",picked);b.putInt("cursor",Math.max(0,input.getSelectionEnd()));b.putStringArrayList("undo",new ArrayList<>(undo));
    }
    private void remember(String s){if(undo.size()>=50)undo.removeFirst();undo.addLast(s);}
    private void selectWord(int offset){
        ArabicLetterEdit.Range found=ArabicLetterEdit.wordAt(input.getText().toString(),offset);
        if(found==null){exitLetters();return;}
        word=found;picked=-1;rebuildHeader();highlight();say("اختر حرفاً من الصف الأول، ثم اضغط الحركة.");
    }
    private void exitLetters(){word=null;picked=-1;highlight();rebuildHeader();}
    private void highlight(){
        Editable e=input.getText();if(wordTint!=null)e.removeSpan(wordTint);if(letterTint!=null)e.removeSpan(letterTint);
        if(word==null||word.end>e.length())return;
        wordTint=new BackgroundColorSpan(0xff244b56);e.setSpan(wordTint,word.start,word.end,Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
        List<ArabicLetterEdit.Range> letters=ArabicLetterEdit.letters(e.toString(),word);
        if(picked>=0&&picked<letters.size()){
            ArabicLetterEdit.Range r=letters.get(picked);letterTint=new BackgroundColorSpan(0xff45858a);e.setSpan(letterTint,r.start,r.end,Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
            input.setSelection(r.end);
        }
    }
    private void chooseGroup(String name){
        group=name;tools=false;sorting=false;orderPick=-1;input.setShowSoftInputOnFocus(autoKeyboard&&!"delete".equals(group));exitLetters();rebuildStrip();
        if("delete".equals(group)){hideKeyboard();say("حدد حرفاً بالسحب أو المس كلمة، والمس كلمتين بسرعة لتحديد نطاق.");}
        else say("diacritics".equals(group)?"المس كلمة لتحديد حروفها.":"الرموز — حدد النص أو موضع الإدراج.");
    }
    private void rebuildHeader(){
        header.removeAllViews();letterLine=null;
        if(word!=null){
            List<ArabicLetterEdit.Range> letters=ArabicLetterEdit.letters(input.getText().toString(),word);
            LinearLayout line=row(true);letterLine=line;HorizontalScrollView sc=scroll(line);header.addView(sc,new LinearLayout.LayoutParams(0,dp(36),1));
            for(int i=0;i<letters.size();i++){
                int at=i;ArabicLetterEdit.Range r=letters.get(i);TextView b=chip(input.getText().subSequence(r.start,r.end).toString(),i==picked,()->{picked=at;highlight();updateLetterSelection(line);say("اختر الحركة للحرف المحدد.");});
                b.setAutoSizeTextTypeWithDefaults(TextView.AUTO_SIZE_TEXT_TYPE_NONE);b.setTextSize(21);fixed(line,b,32,36);
            }
            fixed(header,chip("✓ تم",true,()->{exitLetters();say("عادت أدوات التحرير.");}),44,36);
            return;
        }
        if(!landscape){TextView close=chip("×",false,this::closeEditor);close.setTextColor(0xfffca5a5);close.setBackground(bg(0xff5b2330,0xffbe5965,8));fixed(header,close,36,36);}
        fixed(header,chip("✓ حفظ",true,this::saveEditor),54,36);
        TextView toolButton=chip(tools?"تحرير النص":"⇄ أدوات",tools,()->{tools=!tools;sorting=false;orderPick=-1;exitLetters();rebuildStrip();});
        toolButton.setOnLongClickListener(v->{tools=true;sorting=true;orderPick=-1;exitLetters();rebuildStrip();say("المس زرين لتبديل ترتيبهما، ثم تم.");return true;});
        fixed(header,toolButton,60,36);
        LinearLayout groups=row(false);HorizontalScrollView sc=scroll(groups);header.addView(sc,new LinearLayout.LayoutParams(0,dp(36),1));
        for(String[] p:new String[][]{{"diacritics","التشكيل"},{"symbols","الرموز"},{"delete","حذف"}}){
            String key=p[0];TextView b=chip(p[1],!tools&&group.equals(key),()->chooseGroup(key));
            if("delete".equals(key))b.setBackground(bg(!tools&&group.equals(key)?0xff982d38:0xff642632,0xffbf5964,8));
            fixed(groups,b,54,36);
        }
    }
    private void updateLetterSelection(LinearLayout row){
        for(int i=0;i<row.getChildCount();i++)row.getChildAt(i).setBackground(bg(i==picked?ACTIVE:CHIP,i==picked?ACCENT:EDGE,8));
    }
    private HorizontalScrollView scroll(LinearLayout line){
        HorizontalScrollView sc=new HorizontalScrollView(this);sc.setLayoutDirection(line.getLayoutDirection());sc.setHorizontalScrollBarEnabled(false);sc.setOverScrollMode(View.OVER_SCROLL_NEVER);
        sc.addView(line,new FrameLayout.LayoutParams(-2,-1));return sc;
    }
    private void rebuildStrip(){
        deleteSelected=deleteMarks=deleteDiacritics=null;
        stripSlot.removeAllViews();LinearLayout line=row(true);HorizontalScrollView sc=scroll(line);stripSlot.addView(sc,new LinearLayout.LayoutParams(-1,-1));
        if(!tools&&"diacritics".equals(group)){
            fixed(line,chip("إزالة",false,()->applyMark(-1)),28,36);
            for(int k=0;k<8;k++){int at=k;MarkView mark=new MarkView(k);mark.setOnClickListener(v->applyMark(at));fixed(line,mark,28,36);}
            Runnable size=()->{
                int available=sc.getWidth();if(available<=0)return;
                int gap=dp(2),min=dp(28),base=Math.max(min,(available-8*gap)/9);
                int extra=Math.max(0,available-8*gap-base*9);
                for(int i=0;i<9;i++){View v=line.getChildAt(i);LinearLayout.LayoutParams p=(LinearLayout.LayoutParams)v.getLayoutParams();int w=base+(i<extra?1:0);if(p.width!=w||p.getMarginStart()!=(i==0?0:gap)){p.width=w;p.setMarginStart(i==0?0:gap);v.setLayoutParams(p);}}
            };
            sc.addOnLayoutChangeListener((v,l,t,r,b,ol,ot,orr,ob)->{if(r-l!=orr-ol)size.run();});sc.post(size);
        }else if(tools){
            for(int i=0;i<order.size();i++){
                final int at=i;String name=order.get(i);
                String label="إضافة".equals(name)?"＋ إضافة":"أغنية".equals(name)?"♪ أغنية":name;
                fixed(line,chip(sorting&&orderPick==i?"✓ "+label:label,sorting&&orderPick==i,()->toolAction(at)),76,36);
            }
            if(sorting)fixed(line,chip("✓ تم",true,()->{sorting=false;orderPick=-1;getPreferences(MODE_PRIVATE).edit().putString("tools_order_v2",String.join(",",order)).apply();rebuildStrip();}),48,36);
        }else if("delete".equals(group)){
            deleteSelected=chip("حذف المحدد",false,()->deleteAction(0));
            deleteSelected.setBackground(bg(0xff792731,0xffc45660,8));
            deleteMarks=chip("إزالة العلامات",false,()->deleteAction(1));
            deleteDiacritics=chip("إزالة التشكيل",false,()->deleteAction(2));
            fixed(line,deleteSelected,88,36);fixed(line,deleteMarks,94,36);fixed(line,deleteDiacritics,94,36);
            refreshDeleteButtons();
        }else{
            for(String sign:new String[]{"؟","!","...","،",".","-","( )","\" \""}){
                fixed(line,chip(sign,false,()->insertSign(sign)),40,36);
            }
        }
    }
    private void renderSources(){
        sources.removeAllViews();
        video=chip("معاينة الفيديو\n"+cues[cueIndex],false,()->openCue(cueIndex));
        video.setSingleLine(false);video.setMaxLines(3);video.setTextSize(19);video.setTextDirection(View.TEXT_DIRECTION_FIRST_STRONG);
        video.setBackground(bg(0xff090d12,EDGE,8));sources.addView(video,new LinearLayout.LayoutParams(-1,dp(86)));
        for(int i=0;i<cues.length;i++){
            final int at=i;TextView b=chip((i+39)+"  "+cues[i],i==cueIndex,()->openCue(at));
            b.setGravity(Gravity.RIGHT|Gravity.CENTER_VERTICAL);b.setPadding(dp(8),0,dp(8),0);
            b.setTextDirection(View.TEXT_DIRECTION_FIRST_STRONG);sources.addView(b,new LinearLayout.LayoutParams(-1,dp(42)));
        }
    }
    private void hideKeyboard(){
        keyboardGeneration++;pendingKeyboard=false;
        InputMethodManager imm=(InputMethodManager)getSystemService(INPUT_METHOD_SERVICE);
        if(imm!=null)imm.hideSoftInputFromWindow(input.getWindowToken(),0);
    }
    private void openCue(int at){
        if(editorOpen)return;cueIndex=at;editorOpen=true;saved=cues[at];undo.clear();
        internal=true;input.setText(saved);internal=false;input.setSelection(input.length());clearWord();
        stage.setVisibility(View.VISIBLE);sources.setVisibility(View.VISIBLE);exitLetters();rebuildStrip();
        if("delete".equals(group)&&!tools){hideKeyboard();input.setShowSoftInputOnFocus(false);}
        else if(autoKeyboard)requestKeyboard(false);
        say("السطر "+(at+39)+" — المحرر الموحد");
    }
    private void closeEditor(){
        if(!editorOpen){finish();return;}
        if(!saved.equals(input.getText().toString())){
            new android.app.AlertDialog.Builder(this).setTitle("تعديلات غير محفوظة")
                .setMessage("هل تريد تجاهل تعديل هذا السطر؟").setNegativeButton("متابعة التحرير",null)
                .setPositiveButton("تجاهل",(dialog,which)->returnToSources()).show();
        }else returnToSources();
    }
    @Override public void onBackPressed(){if(editorOpen)closeEditor();else super.onBackPressed();}
    private void returnToSources(){
        hideKeyboard();editorOpen=false;sorting=false;orderPick=-1;clearWord();exitLetters();
        stage.setVisibility(View.GONE);sources.setVisibility(View.VISIBLE);renderSources();
    }
    private void saveEditor(){
        if(sorting){say("اضغط تم لإنهاء ترتيب الأدوات.");return;}
        String value=input.getText().toString();
        if(value.length()>400){say("النص يتجاوز الحد المسموح (٤٠٠ حرف)");return;}
        if(value.trim().isEmpty()){say("لا يمكن حفظ سطر فارغ.");return;}
        saved=value;cues[cueIndex]=value;returnToSources();say("تم حفظ السطر داخل المختبر.");
    }
    private void clearWord(){selectionStart=selectionEnd=-1;lastPick=0;}
    private void pickWord(int offset){
        ArabicLetterEdit.Range r=UnifiedLabText.wordAt(input.getText().toString(),offset);
        if(r==null){clearWord();return;}
        long now=android.os.SystemClock.uptimeMillis();
        if(selectionStart>=0&&now-lastPick<650){selectionStart=Math.min(selectionStart,r.start);selectionEnd=Math.max(selectionEnd,r.end);}
        else{selectionStart=r.start;selectionEnd=r.end;}
        lastPick=now;input.setSelection(selectionStart,selectionEnd);refreshDeleteButtons();say("اختر عملية الحذف المناسبة للتحديد.");
    }
    private int[] range(boolean wordAtCaret){
        int a=input.getSelectionStart(),b=input.getSelectionEnd();if(a<0||b<0)return null;
        if(a!=b)return new int[]{Math.min(a,b),Math.max(a,b)};
        if(wordAtCaret){ArabicLetterEdit.Range r=UnifiedLabText.wordAt(input.getText().toString(),a);if(r!=null)return new int[]{r.start,r.end};return null;}
        return new int[]{a,a};
    }
    private boolean replaceRange(int a,int b,String value){
        if(a<0||b<a||b>input.length())return false;
        if(input.length()-(b-a)+value.length()>400){say("النص يتجاوز الحد المسموح (٤٠٠ حرف)");return false;}
        input.getText().replace(a,b,value);input.setSelection(a+value.length());clearWord();return true;
    }
    private void applyWhole(String value){replaceRange(0,input.length(),value);}
    private void insertSign(String sign){
        int[] r=range(false);if(r==null)return;String selected=input.getText().subSequence(r[0],r[1]).toString();
        if("( )".equals(sign)||"\" \"".equals(sign)){
            String open="( )".equals(sign)?"(":"\"",close="( )".equals(sign)?")":"\"";
            if(replaceRange(r[0],r[1],UnifiedLabText.wrap(selected,open,close))&&selected.isEmpty())input.setSelection(r[0]+open.length());
        }else replaceRange(r[0],r[1],sign);
    }
    private void toolAction(int at){
        String id=order.get(at);
        if(sorting){
            if(orderPick<0){orderPick=at;rebuildStrip();return;}
            Collections.swap(order,orderPick,at);orderPick=-1;rebuildStrip();return;
        }
        if("إضافة".equals(id))dictionaryAction(true);
        else if("القاموس".equals(id))dictionaryAction(false);
        else if("أغنية".equals(id))applyWhole(UnifiedLabText.music(input.getText().toString()));
    }
    private int[] selectedRange(){
        if(input==null)return null;
        int a=input.getSelectionStart(),b=input.getSelectionEnd();
        if(a<0||b<0||a==b)return null;
        return UnifiedLabText.safeRange(input.getText().toString(),Math.min(a,b),Math.max(a,b));
    }
    private void enable(TextView button,boolean on){
        if(button!=null){button.setEnabled(on);button.setAlpha(on?1f:.4f);}
    }
    private void refreshDeleteButtons(){
        if(deleteSelected==null||input==null)return;
        int[] r=selectedRange();String text=input.getText().toString();
        enable(deleteSelected,r!=null);
        enable(deleteMarks,r!=null&&!text.equals(UnifiedLabText.clearRange(text,r[0],r[1])));
        enable(deleteDiacritics,r!=null&&!text.equals(UnifiedLabText.clearDiacritics(text,r[0],r[1])));
    }
    private void deleteAction(int kind){
        int[] r=selectedRange();if(r==null){say("حدد النص أولاً.");return;}
        String text=input.getText().toString();
        if(kind==0){
            int[] d=UnifiedLabText.deletionRange(text,r[0],r[1]);
            if(d!=null)replaceRange(d[0],d[1],"");
        }else{
            String next=kind==1?UnifiedLabText.clearRange(text,r[0],r[1]):UnifiedLabText.clearDiacritics(text,r[0],r[1]);
            if(next.equals(text))return;
            // Keep the transformed portion selected using common prefix/suffix, not stale offsets.
            int a=0,b=text.length(),c=next.length();
            while(a<b&&a<c&&text.charAt(a)==next.charAt(a))a++;
            while(b>a&&c>a&&text.charAt(b-1)==next.charAt(c-1)){b--;c--;}
            int left=Math.min(r[0],a),right=Math.max(c,r[1]+next.length()-text.length());
            // A common prefix/suffix may end halfway through a surrogate pair.
            if(a>0&&a<text.length()&&Character.isLowSurrogate(text.charAt(a))){a--;left=Math.min(left,a);}
            if(b<text.length()&&b>0&&Character.isLowSurrogate(text.charAt(b))&&c<next.length()){b++;c++;}
            if(replaceRange(a,b,next.substring(a,c))){
                int[] safe=UnifiedLabText.safeRange(next,Math.max(0,left),Math.max(0,Math.min(next.length(),right)));
                if(safe!=null)input.setSelection(safe[0],safe[1]);
                refreshDeleteButtons();
            }
        }
        say("تم تعديل المسودة — احفظ لاعتمادها.");
    }
    private void dictionaryAction(boolean add){
        int[] r=range(true);if(r==null){say("حدد كلمة أولاً.");return;}
        String original=input.getText().toString(),key=original.substring(r[0],r[1]);
        if(add){
            EditText form=new EditText(this);form.setSingleLine(true);form.setHint("الصيغة البديلة");
            new android.app.AlertDialog.Builder(this).setTitle("إضافة صيغة — "+key).setView(form)
                .setNegativeButton("إلغاء",null).setPositiveButton("إضافة",(dlg,which)->{
                    String value=form.getText().toString().trim();
                    if(value.isEmpty()||value.equals(key)||value.length()>400)return;
                    ArrayList<String> forms=dictionary.computeIfAbsent(key,k->new ArrayList<>());
                    if(!forms.contains(value))forms.add(value);
                    say("أضيفت الصيغة إلى قاموس المختبر، دون تعديل السطر.");
                }).show();
        }else{
            ArrayList<String> forms=dictionary.get(key);
            if(forms==null||forms.isEmpty()){say("لا توجد صيغة بديلة في قاموس المختبر.");return;}
            String[] choices=forms.toArray(new String[0]);
            new android.app.AlertDialog.Builder(this).setTitle("القاموس — "+key).setItems(choices,(dlg,which)->{
                if(original.equals(input.getText().toString()))replaceRange(r[0],r[1],choices[which]);
            }).setNegativeButton("إلغاء",null).show();
        }
    }
    private void applyMark(int k){
        if(word==null||picked<0){say("المس كلمة ثم اختر حرفاً أولاً.");return;}
        String text=input.getText().toString();List<ArabicLetterEdit.Range> letters=ArabicLetterEdit.letters(text,word);
        if(picked>=letters.size()){exitLetters();return;}
        ArabicLetterEdit.Range l=letters.get(picked);String old=text.substring(l.start,l.end),next=ArabicLetterEdit.change(old,k);
        if(!old.equals(next)){remember(text);internal=true;try{input.getText().replace(l.start,l.end,next);}finally{internal=false;}
            word=new ArabicLetterEdit.Range(word.start,word.end+next.length()-old.length());}
        highlight();
        if(letterLine!=null&&picked<letterLine.getChildCount()){
            ArabicLetterEdit.Range updated=ArabicLetterEdit.letters(input.getText().toString(),word).get(picked);
            TextView b=(TextView)letterLine.getChildAt(picked);b.setText(input.getText().subSequence(updated.start,updated.end).toString());b.setContentDescription(b.getText());
        }else rebuildHeader();
        say(k<0?"تمت إزالة تشكيل الحرف المحدد فقط.":"تمت إضافة "+NAMES[k]+" — اختر حرفاً آخر مباشرة.");
    }
    private final class MarkView extends View{
        final int kind;final Paint ink=new Paint(Paint.ANTI_ALIAS_FLAG|Paint.SUBPIXEL_TEXT_FLAG),rule=new Paint(Paint.ANTI_ALIAS_FLAG);
        final Rect bounds=new Rect(),scratch=new Rect();
        MarkView(int k){super(UnifiedTextLabActivity.this);kind=k;setBackground(bg(CHIP,EDGE,8));setContentDescription(NAMES[k]);setFocusable(false);ink.setTypeface(Typeface.DEFAULT);ink.setColor(INK);}
        boolean below(int k){return k==2||k==7;}
        @Override protected void onDraw(Canvas c){
            super.onDraw(c);float d=getResources().getDisplayMetrics().density;
            ink.setTextSize(TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_SP,40,getResources().getDisplayMetrics()));
            String form=FORMS[kind];ink.getTextBounds(form,0,form.length(),bounds);
            float x=getWidth()/2f,y=getHeight()/2f,top=dp(1),bottom=getHeight()-dp(1),left=dp(2),right=getWidth()-dp(2);
            rule.setColor(0x809bb2c7);rule.setStrokeWidth(d);rule.setStrokeCap(Paint.Cap.ROUND);
            if(!ink.hasGlyph(form)||bounds.isEmpty()){ink.setTextSize(TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_SP,19,getResources().getDisplayMetrics()));ink.setTextAlign(Paint.Align.CENTER);c.drawText("ـ"+ArabicLetterEdit.MARKS[kind],x,y-(ink.ascent()+ink.descent())/2,ink);ink.setTextAlign(Paint.Align.LEFT);return;}
            if(right-left>d)c.drawLine(left+d/2,y,right-d/2,y,rule);
            float up=0,down=0,w=0;
            for(int k=0;k<8;k++){if(!ink.hasGlyph(FORMS[k]))continue;ink.getTextBounds(FORMS[k],0,FORMS[k].length(),scratch);w=Math.max(w,scratch.width());if(below(k))down=Math.max(down,scratch.height());else up=Math.max(up,scratch.height());}
            float scale=CenteredMarkGeometry.scale(right-left,y-d/2-top,bottom-y-d/2,w,up,down,d,true);
            if(scale<=0)return;float cy=below(kind)?CenteredMarkGeometry.center(y+d/2,bottom):CenteredMarkGeometry.center(top,y-d/2);
            c.save();c.clipRect(left,top,right,bottom);c.translate(x,cy);c.scale(scale,scale);c.drawText(form,-bounds.exactCenterX(),-bounds.exactCenterY(),ink);c.restore();
        }
    }
}
