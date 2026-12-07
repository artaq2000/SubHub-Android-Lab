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

public final class TextLabActivity extends Activity {
    private static final int BACK=0xff111922,PANEL=0xff192737,CHIP=0xff233448,EDGE=0xff42536a,INK=0xffe8eff8,ACTIVE=0xff155e63,ACCENT=0xff83cbd3;
    private static final String SAMPLE="السلام عليكم ورحمة الله وبركاته\nكيف حالكم اليوم";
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
    private String group="diacritics",saved=SAMPLE;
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
        landscape=getResources().getConfiguration().orientation==Configuration.ORIENTATION_LANDSCAPE;
        autoKeyboard=getPreferences(MODE_PRIVATE).getBoolean(keyboardKey(),!landscape);
        getWindow().setSoftInputMode(WindowManager.LayoutParams.SOFT_INPUT_ADJUST_RESIZE|WindowManager.LayoutParams.SOFT_INPUT_STATE_ALWAYS_HIDDEN);
        if(state!=null){saved=state.getString("saved",SAMPLE);group=state.getString("group","diacritics");tools=state.getBoolean("tools");picked=state.getInt("picked",-1);wordAnchor=state.getInt("anchor",-1);ArrayList<String> stack=state.getStringArrayList("undo");if(stack!=null)undo.addAll(stack);}
        String initial=state==null?SAMPLE:state.getString("text",SAMPLE);
        page=new ScrollView(this);page.setFillViewport(true);page.setBackgroundColor(BACK);page.setVerticalScrollBarEnabled(false);
        root=col();root.setBackgroundColor(BACK);root.setPadding(dp(8),dp(4),dp(8),dp(4));
        page.addView(root,new ScrollView.LayoutParams(-1,-2));setContentView(page);
        nav=row(true);root.addView(nav);
        TextView title=chip("SubHub Lab 1.9 — تحرير النص",false,()->{});title.setClickable(false);
        nav.addView(title,new LinearLayout.LayoutParams(0,dp(36),1));fixed(nav,chip("مختبر التشكيل",false,this::finish),110,36);
        keyboardOptions=row(true);root.addView(keyboardOptions,new LinearLayout.LayoutParams(-1,dp(44)));
        CheckBox automatic=new CheckBox(this);automatic.setText("إظهار لوحة المفاتيح تلقائياً");automatic.setTextSize(12);automatic.setTextColor(INK);automatic.setButtonTintList(android.content.res.ColorStateList.valueOf(ACCENT));automatic.setChecked(autoKeyboard);
        keyboardOptions.addView(automatic,new LinearLayout.LayoutParams(0,-1,1));
        fixed(keyboardOptions,chip("⌨ كتابة",false,()->requestKeyboard(true)),76,36);
        automatic.setOnCheckedChangeListener((button,checked)->{autoKeyboard=checked;getPreferences(MODE_PRIVATE).edit().putBoolean(keyboardKey(),checked).apply();applyKeyboardPolicy();});
        stage=new FrameLayout(this);LinearLayout.LayoutParams sl=new LinearLayout.LayoutParams(-1,-2);sl.topMargin=dp(4);root.addView(stage,sl);
        editor=landscape?row(false):col();editor.setPadding(dp(8),dp(6),dp(8),dp(6));editor.setBackground(bg(PANEL,EDGE,12));
        int width=Math.min(getResources().getDisplayMetrics().widthPixels-dp(16),dp(landscape?720:420));
        stage.addView(editor,new FrameLayout.LayoutParams(Math.max(1,width),-2,Gravity.TOP|Gravity.CENTER_HORIZONTAL));
        LinearLayout toolArea=col();
        if(landscape)editor.addView(toolArea,new LinearLayout.LayoutParams(0,-2,1.15f));else editor.addView(toolArea,new LinearLayout.LayoutParams(-1,-2));
        header=row(false);toolArea.addView(header,new LinearLayout.LayoutParams(-1,dp(36)));
        stripSlot=col();LinearLayout.LayoutParams sp=new LinearLayout.LayoutParams(-1,dp(40));sp.topMargin=dp(3);toolArea.addView(stripSlot,sp);
        input=new EditText(this);input.setId(View.generateViewId());input.setTextColor(Color.WHITE);input.setTextSize(15);
        input.setTextDirection(View.TEXT_DIRECTION_FIRST_STRONG_RTL);input.setGravity(Gravity.TOP|Gravity.RIGHT);
        input.setInputType(android.text.InputType.TYPE_CLASS_TEXT|android.text.InputType.TYPE_TEXT_FLAG_MULTI_LINE);
        input.setImeOptions(android.view.inputmethod.EditorInfo.IME_FLAG_NO_EXTRACT_UI|android.view.inputmethod.EditorInfo.IME_FLAG_NO_FULLSCREEN);
        input.setBackground(bg(0xff101c29,0xff60b9be,8));input.setHighlightColor(0xff315e68);input.setPadding(dp(8),dp(5),dp(8),dp(5));
        input.setMinLines(2);input.setMaxLines(4);input.setText(initial);
        input.setShowSoftInputOnFocus(autoKeyboard);
        LinearLayout.LayoutParams ip=landscape?new LinearLayout.LayoutParams(0,dp(88),1f):new LinearLayout.LayoutParams(-1,dp(78));
        if(landscape)ip.leftMargin=dp(5);else ip.topMargin=dp(4);editor.addView(input,ip);
        if(landscape){LinearLayout rail=col();fixed(rail,chip("×",false,this::finish),32,36);LinearLayout.LayoutParams rp=new LinearLayout.LayoutParams(dp(32),-2);rp.leftMargin=dp(4);editor.addView(rail,rp);}
        status=new TextView(this);status.setTextColor(0xffa5b4c5);status.setTextSize(12);status.setGravity(Gravity.CENTER);status.setPadding(0,dp(8),0,dp(8));root.addView(status);
        TextView reset=chip("استعادة النص التجريبي",false,()->{internal=true;input.setText(SAMPLE);internal=false;undo.clear();saved=SAMPLE;exitLetters();say("تمت استعادة النص.");});root.addView(reset,new LinearLayout.LayoutParams(-1,dp(36)));resetControl=reset;
        root.setFocusableInTouchMode(true);root.requestFocus();
        input.setSelection(Math.min(initial.length(),state==null?initial.length():state.getInt("cursor",initial.length())));
        input.setOnTouchListener((v,e)->{
            if(e.getActionMasked()==MotionEvent.ACTION_DOWN){input.setShowSoftInputOnFocus(autoKeyboard);touchTime=e.getEventTime();touchX=e.getX();touchY=e.getY();moved=false;}
            else if(e.getActionMasked()==MotionEvent.ACTION_MOVE){if(Math.abs(e.getX()-touchX)>dp(8)||Math.abs(e.getY()-touchY)>dp(8))moved=true;}
            else if(e.getActionMasked()==MotionEvent.ACTION_UP&&(moved||e.getEventTime()-touchTime>=450)){
                if(word!=null)input.post(this::exitLetters);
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
            public void afterTextChanged(Editable e){if(!internal&&word!=null)exitLetters();}
        });
        if(wordAnchor>=0&&!tools&&"diacritics".equals(group)){word=ArabicLetterEdit.wordAt(initial,wordAnchor);if(word==null)picked=-1;}
        rebuildHeader();rebuildStrip();highlight();
        say(autoKeyboard?"المس كلمة لتظهر حروفها، أو اكتب باستخدام لوحة المفاتيح.":"الكيبورد التلقائي معطّل — المس كلمة أو استخدم زر كتابة لفتحه يدوياً.");
        // Measure the actual resized viewport. Never compress the two tool rows to fit page chrome.
        windowObserver=this::reflowForKeyboard;
        page.getViewTreeObserver().addOnGlobalLayoutListener(windowObserver);
        pendingKeyboard=autoKeyboard&&(state==null||state.getBoolean("keyboardWasVisible",false));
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
        if(!explicit&&!autoKeyboard)return;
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
        super.onSaveInstanceState(b);b.putBoolean("keyboardWasVisible",keyboardVisible());b.putString("text",input.getText().toString());b.putString("saved",saved);b.putString("group",group);b.putBoolean("tools",tools);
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
    private void chooseGroup(String name){group=name;tools=false;exitLetters();rebuildStrip();say("diacritics".equals(group)?"المس كلمة لتحديد حروفها.":"الكتابة العادية — لا يتم فصل الحروف.");}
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
        if(!landscape){TextView close=chip("×",false,this::finish);close.setTextColor(0xfffca5a5);close.setBackground(bg(0xff5b2330,0xffbe5965,8));fixed(header,close,36,36);}
        fixed(header,chip("✓ حفظ",true,()->{saved=input.getText().toString();say("تم حفظ النص داخل المختبر فقط.");}),54,36);
        fixed(header,chip(tools?"تحرير النص":"⇄ أدوات",true,()->{tools=!tools;exitLetters();rebuildStrip();}),60,36);
        LinearLayout groups=row(false);HorizontalScrollView sc=scroll(groups);header.addView(sc,new LinearLayout.LayoutParams(0,dp(36),1));
        for(String[] p:new String[][]{{"diacritics","التشكيل"},{"symbols","الرموز"},{"names","الأسماء"}}){
            String key=p[0];fixed(groups,chip(p[1],!tools&&group.equals(key),()->chooseGroup(key)),54,36);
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
            fixed(line,chip("↶ تراجع",false,()->{if(undo.isEmpty()){say("لا يوجد تعديل للتراجع عنه.");return;}internal=true;input.setText(undo.removeLast());internal=false;input.setSelection(input.length());exitLetters();say("تم التراجع.");}),62,36);
            fixed(line,chip("حذف",false,()->{int a=Math.max(0,input.getSelectionStart()),b=Math.max(0,input.getSelectionEnd());if(a!=b)input.getText().delete(Math.min(a,b),Math.max(a,b));else if(a>0)input.getText().delete(input.getText().toString().offsetByCodePoints(a,-1),a);}),52,36);
            for(String name:new String[]{"القاموس","الموازنة","التنصيص","الأقواس","العلامات"})fixed(line,chip(name,false,()->say("أداة توضيحية؛ ليست ضمن اختبار الحروف.")),66,36);
        }else{
            String[] entries="symbols".equals(group)?new String[]{"؟","!","…","،",".","-","( )","\" \""}:new String[]{"(أحمد)","(علي)"};
            for(String entry:entries)fixed(line,chip(entry,false,()->{int a=Math.max(0,input.getSelectionStart()),b=Math.max(0,input.getSelectionEnd());input.getText().replace(Math.min(a,b),Math.max(a,b),entry);}),48,36);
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
        MarkView(int k){super(TextLabActivity.this);kind=k;setBackground(bg(CHIP,EDGE,8));setContentDescription(NAMES[k]);setFocusable(false);ink.setTypeface(Typeface.DEFAULT);ink.setColor(INK);}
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
