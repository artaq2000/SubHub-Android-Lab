package com.artaq.subhublab;

import android.app.Activity;
import android.os.Bundle;
import android.content.SharedPreferences;
import android.content.res.Configuration;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Rect;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.*;
import java.util.ArrayList;
import java.util.List;

/** Standalone experiments; the isolated browser screen alone uses network access. */
public final class MainActivity extends Activity {
    private static final String[] MARKS={"\u064e","\u064f","\u0650","\u0652","\u0651","\u064b","\u064c","\u064d"};
    // Isolated presentation forms are display-only, never inserted into text.
    private static final String[] FORMS={"\ufe76","\ufe78","\ufe7a","\ufe7e","\ufe7c","\ufe70","\ufe72","\ufe74"};
    private static final String[] NAMES={"فتحة","ضمة","كسرة","سكون","شدة","تنوين فتح","تنوين ضم","تنوين كسر"};
    private static final String BASE="ـ";
    private static final int INK=0xffe8eff8, BACK=0xff111922, PANEL=0xff192534, CHIP=0xff233448, EDGE=0xff42536a;
    private static final int[][] GEOMETRY={{40,40},{48,36},{48,32},{28,24},{40,36}};
    private final List<MarkChip> previewChips=new ArrayList<>();
    private final List<MarkChip> originalChips=new ArrayList<>();
    private final List<Binding> bindings=new ArrayList<>();
    private final List<Strip> strips=new ArrayList<>();
    private boolean autoWidth=true;
    private int viewportPercent=100,minCell=28,cellGap=2;
    private TextView widthStatus;
    private int markSize=30,lineSize=22,upperGap=4,lowerGap=4,shiftX=0,shiftY=0,pad=0,width=40,height=36;
    private int mode=4,geometry=4,font=0;
    private int lineLength=100,lineThickness=8,lineOffset=0;
    private final List<View> fixedControls=new ArrayList<>(), legacyControls=new ArrayList<>(), manualControls=new ArrayList<>();
    private boolean fit=true,compare=true,fontPadding=true,single=false,alignBaseline=false;
    private String selected="";
    private TextView status,sample,dimensions,info;
    private LinearLayout originalGroup;
    private Spinner geometrySpinner,modeSpinner,fontSpinner;
    private CheckBox compareBox,fitBox,fpBox,singleBox,baselineBox;
    private boolean updating;

    private int dp(float n){return Math.round(n*getResources().getDisplayMetrics().density);}
    private float sp(float n){return TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_SP,n,getResources().getDisplayMetrics());}
    private int clamp(int v,int lo,int hi){return Math.max(lo,Math.min(hi,v));}
    private GradientDrawable bg(int color,int border,int radius){
        GradientDrawable d=new GradientDrawable();d.setColor(color);d.setCornerRadius(dp(radius));d.setStroke(dp(1),border);return d;
    }
    private TextView label(String value,int size){
        TextView t=new TextView(this);t.setText(value);t.setTextColor(INK);t.setTextSize(size);
        t.setGravity(Gravity.RIGHT|Gravity.CENTER_VERTICAL);return t;
    }
    private LinearLayout vertical(){
        LinearLayout l=new LinearLayout(this);l.setOrientation(LinearLayout.VERTICAL);l.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);return l;
    }
    private LinearLayout row(){
        LinearLayout l=new LinearLayout(this);l.setOrientation(LinearLayout.HORIZONTAL);l.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);
        l.setGravity(Gravity.CENTER_VERTICAL);return l;
    }
    private void heading(LinearLayout parent,String s,int size){
        TextView t=label(s,size);t.setPadding(0,dp(4),0,dp(4));parent.addView(t);
    }
    private Typeface face(){return font==1?Typeface.create("sans-serif",Typeface.NORMAL):font==2?Typeface.SERIF:Typeface.DEFAULT;}
    private boolean below(int k){return k==2||k==7;}
    private boolean separate(int k){return mode>=2||(mode==1&&below(k));}
    private int cellW(){return geometry==4?width:GEOMETRY[geometry][0];}
    private int cellH(){return geometry==4?height:GEOMETRY[geometry][1];}

    @Override public void onCreate(Bundle saved){
        super.onCreate(saved);
        SharedPreferences p=getSharedPreferences("lab13",MODE_PRIVATE);
        markSize=clamp(p.getInt("mark",30),16,48);lineSize=clamp(p.getInt("line",22),0,40);
        upperGap=clamp(p.getInt("upper",4),-8,12);lowerGap=clamp(p.getInt("lower",4),0,12);
        shiftX=clamp(p.getInt("x",0),-8,8);shiftY=clamp(p.getInt("y",0),-8,8);pad=clamp(p.getInt("pad",0),0,8);
        width=clamp(p.getInt("width",40),24,60);height=clamp(p.getInt("height",36),24,64);
        geometry=clamp(p.getInt("geometry",4),0,4);mode=clamp(p.getInt("mode",4),0,4);font=clamp(p.getInt("font",0),0,2);
        fit=p.getBoolean("fit",true);compare=p.getBoolean("compare",true);fontPadding=p.getBoolean("fp",true);
        single=p.getBoolean("single",false);alignBaseline=p.getBoolean("baseline",false);
        selected=p.getString("selected","");
        autoWidth=p.getBoolean("autoWidth",true);viewportPercent=clamp(p.getInt("viewportPercent",100),50,100);
        minCell=clamp(p.getInt("minCell",28),24,44);cellGap=clamp(p.getInt("cellGap",2),0,6);
        lineLength=clamp(p.getInt("fixedLineLength",100),0,100);
        lineThickness=clamp(p.getInt("fixedLineThickness",8),4,20);
        lineOffset=clamp(p.getInt("fixedLineOffset",0),-6,6);
        if(!p.getBoolean("centered17",false)){
            mode=4;markSize=40;lineLength=100;lineThickness=10;lineOffset=0;
            upperGap=4;lowerGap=5;shiftX=shiftY=pad=0;height=36;geometry=4;
            font=0;fit=true;autoWidth=true;viewportPercent=100;minCell=28;cellGap=2;
        }
        
        build();
    }
    private void save(){
        getSharedPreferences("lab13",MODE_PRIVATE).edit()
            .putInt("mark",markSize).putInt("line",lineSize).putInt("upper",upperGap).putInt("lower",lowerGap)
            .putInt("x",shiftX).putInt("y",shiftY).putInt("pad",pad).putInt("width",width).putInt("height",height)
            .putInt("geometry",geometry).putInt("mode",mode).putInt("font",font).putBoolean("fit",fit)
            .putBoolean("compare",compare).putBoolean("fp",fontPadding).putBoolean("single",single)
            .putBoolean("baseline",alignBaseline).putString("selected",selected)
            .putBoolean("centered17",true).putInt("fixedLineLength",lineLength).putInt("fixedLineThickness",lineThickness).putInt("fixedLineOffset",lineOffset)
            .putBoolean("autoWidth",autoWidth).putInt("viewportPercent",viewportPercent).putInt("minCell",minCell).putInt("cellGap",cellGap).apply();
    }
    @Override protected void onPause(){save();super.onPause();}
    @Override public void onConfigurationChanged(Configuration cfg){super.onConfigurationChanged(cfg);build();}

    private void build(){
        updating=true;bindings.clear();previewChips.clear();originalChips.clear();strips.clear();fixedControls.clear();legacyControls.clear();manualControls.clear();widthStatus=null;
        LinearLayout root=vertical();root.setBackgroundColor(BACK);root.setPadding(dp(8),dp(6),dp(8),dp(6));
        setContentView(root);
        LinearLayout tabs=row();
        TextView title=label("التشكيل 1.39",13);tabs.addView(title,new LinearLayout.LayoutParams(0,dp(36),1));
        TextView edit=label("تحرير سابق",13);edit.setGravity(Gravity.CENTER);edit.setBackground(bg(CHIP,EDGE,7));
        tabs.addView(edit,new LinearLayout.LayoutParams(0,dp(36),1));
        edit.setOnClickListener(v->startActivity(new android.content.Intent(this,TextLabActivity.class)));
        TextView direction=label("اتجاه النص",13);direction.setGravity(Gravity.CENTER);direction.setBackground(bg(CHIP,EDGE,7));
        tabs.addView(direction,new LinearLayout.LayoutParams(0,dp(36),1));
        direction.setOnClickListener(v->startActivity(new android.content.Intent(this,DirectionLabActivity.class)));
        root.addView(tabs);
        TextView unified=label("المحرر الموحد",13);unified.setGravity(Gravity.CENTER);unified.setBackground(bg(CHIP,EDGE,7));
        LinearLayout experiments=row();
        experiments.addView(unified,new LinearLayout.LayoutParams(0,dp(36),1));
        unified.setOnClickListener(v->startActivity(new android.content.Intent(this,UnifiedTextLabActivity.class)));
        TextView names=label("فحص الأسماء",13);names.setGravity(Gravity.CENTER);names.setBackground(bg(CHIP,EDGE,7));
        experiments.addView(names,new LinearLayout.LayoutParams(0,dp(36),1));
        names.setOnClickListener(v->startActivity(new android.content.Intent(this,NamesLabActivity.class)));
        TextView windows=label("النافذتان",13);windows.setGravity(Gravity.CENTER);windows.setBackground(bg(CHIP,EDGE,7));
        experiments.addView(windows,new LinearLayout.LayoutParams(0,dp(36),1));
        windows.setOnClickListener(v->startActivity(new android.content.Intent(this,FloatingWindowsLabActivity.class)));
        root.addView(experiments);
        TextView browser=label("اختبار المتصفح",14);browser.setGravity(Gravity.CENTER);browser.setBackground(bg(CHIP,EDGE,7));
        LinearLayout browserTools=row();root.addView(browserTools);
        browserTools.addView(browser,new LinearLayout.LayoutParams(0,dp(36),1));
        browser.setOnClickListener(v->startActivity(new android.content.Intent(this,BrowserLabActivity.class)));
        TextView nativeTest=label("اختبار المشغّل",14);nativeTest.setGravity(Gravity.CENTER);nativeTest.setBackground(bg(CHIP,EDGE,7));
        browserTools.addView(nativeTest,new LinearLayout.LayoutParams(0,dp(36),1));
        nativeTest.setOnClickListener(v->startActivity(new android.content.Intent(this,NativePlaybackLabActivity.class)));
        boolean landscape=getResources().getConfiguration().orientation==Configuration.ORIENTATION_LANDSCAPE;
        LinearLayout body=landscape?row():vertical();body.setGravity(Gravity.TOP);
        root.addView(body,new LinearLayout.LayoutParams(-1,0,1f));
        // Preview remains outside the scrolling controls in both orientations.
        LinearLayout preview=vertical();preview.setPadding(dp(5),dp(4),dp(5),dp(4));preview.setBackground(bg(PANEL,EDGE,9));
        ScrollView previewScroll=new ScrollView(this);previewScroll.setFillViewport(false);previewScroll.addView(preview);
        if(landscape)body.addView(previewScroll,new LinearLayout.LayoutParams(0,-1,1.15f));
        else body.addView(previewScroll,new LinearLayout.LayoutParams(-1,-2));
        dimensions=label("",12);preview.addView(dimensions);
        widthStatus=label("",11);preview.addView(widthStatus);
        heading(preview,"التجربة — النتيجة مباشرة",13);
        addStrip(preview,false);
        originalGroup=vertical();preview.addView(originalGroup);
        heading(originalGroup,"الأصل — النص المتصل للمقارنة",12);addStrip(originalGroup,true);
        LinearLayout sampleRow=row();preview.addView(sampleRow);
        TextView hint=label("إدراج الحركة: المس أي زر",11);sampleRow.addView(hint,new LinearLayout.LayoutParams(0,dp(32),1));
        sample=label("ب"+selected,25);sample.setGravity(Gravity.CENTER);sampleRow.addView(sample,new LinearLayout.LayoutParams(dp(70),dp(40)));
        status=label("",11);preview.addView(status);

        ScrollView sc=new ScrollView(this);sc.setFillViewport(true);
        if(landscape)body.addView(sc,new LinearLayout.LayoutParams(0,-1,1f));
        else body.addView(sc,new LinearLayout.LayoutParams(-1,0,1f));
        LinearLayout controls=vertical();controls.setPadding(dp(5),dp(3),dp(5),dp(6));sc.addView(controls);
        heading(controls,"اختبار عرض أزرار نافذة التحرير",15);
        check(controls,"إظهار الأزرار التسعة تلقائياً إن اتسعت النافذة",autoWidth,v->{autoWidth=v;refresh();});
        slider(controls,"عرض نافذة الاختبار","%",50,100,()->viewportPercent,v->viewportPercent=v);
        slider(controls,"أقل عرض للزر (تلقائي)","dp",24,44,()->minCell,v->minCell=v);
        slider(controls,"المسافة بين الأزرار","dp",0,6,()->cellGap,v->cellGap=v);
        heading(controls,"التحكم في الشكل والحجم",15);
        modeSpinner=spinner(controls,new String[]{"الأصل: نص واحد","فصل الكسرة وتنوين الكسر فقط","فصل الحركات الثماني عن التطويل","خط ثابت — ضبط يدوي","خط ثابت — توسيط تلقائي لكل نصف"},mode,v->{mode=v;refresh();});
        geometrySpinner=spinner(controls,new String[]{"مربع 40 × 40 dp","أفقي 48 × 36 dp","أفقي 48 × 32 dp","ضيق 28 × 24 dp","مقاس قابل للتعديل"},geometry,v->{geometry=v;refresh();});
        slider(controls,"حجم التشكيل", "sp",16,48,()->markSize,v->markSize=v);
        legacyControls.add(slider(controls,"حجم التطويل القديم (0 = إخفاء)", "sp",0,40,()->lineSize,v->lineSize=v));
        fixedControls.add(slider(controls,"طول الخط (0 = إخفاء)","%",0,100,()->lineLength,v->lineLength=v));
        fixedControls.add(slider(controls,"سماكة الخط (10 = 1 dp)","",4,20,()->lineThickness,v->lineThickness=v));
        manualControls.add(slider(controls,"موضع الخط (− أعلى / + أسفل)","dp",-6,6,()->lineOffset,v->lineOffset=v));
        manualControls.add(slider(controls,"المسافة العلوية (− إنزال الحركة)", "dp",-8,12,()->upperGap,v->upperGap=v));
        manualControls.add(slider(controls,"المسافة تحت الشرطة", "dp",0,12,()->lowerGap,v->lowerGap=v));
        manualControls.add(slider(controls,"إزاحة الحركة (− يسار / + يمين)","dp",-8,8,()->shiftX,v->shiftX=v));
        manualControls.add(slider(controls,"إزاحة الحركة عمودياً في وضع الخط (− أعلى / + أسفل)","dp",-8,8,()->shiftY,v->shiftY=v));
        slider(controls,"عرض الزر اليدوي (عند إلغاء التلقائي)","dp",24,60,()->width,v->{width=v;geometry=4;});
        slider(controls,"ارتفاع الزر المتغير","dp",24,64,()->height,v->{height=v;geometry=4;});
        slider(controls,"الحشوة العمودية","dp",0,8,()->pad,v->pad=v);
        fitBox=check(controls,"ملاءمة تلقائية عند ضيق الزر",fit,v->{fit=v;refresh();});
        compareBox=check(controls,"إظهار صف المقارنة القديم",compare,v->{compare=v;refresh();});
        heading(controls,"خيارات الخط والطريقة القديمة",13);
        fpBox=check(controls,"حشوة الخط IncludeFontPadding",fontPadding,v->{fontPadding=v;refresh();});
        singleBox=check(controls,"سطر واحد SingleLine",single,v->{single=v;refresh();});
        baselineBox=check(controls,"محاذاة الشرطة مع النص (وضع الكسرة فقط)",alignBaseline,v->{alignBaseline=v;refresh();});
        fontSpinner=spinner(controls,new String[]{"خط النظام الافتراضي","sans-serif","serif"},font,v->{font=v;refresh();});
        TextView reset=label("استعادة الإعدادات الافتراضية",14);reset.setGravity(Gravity.CENTER);
        reset.setBackground(bg(CHIP,EDGE,6));controls.addView(reset,new LinearLayout.LayoutParams(-1,dp(40)));
        reset.setOnClickListener(v->{markSize=40;lineSize=22;upperGap=lowerGap=4;shiftX=shiftY=pad=0;width=40;height=36;
            mode=4;geometry=4;font=0;fit=compare=fontPadding=true;single=alignBaseline=false;selected="";
            lineLength=100;lineThickness=10;lineOffset=0;upperGap=4;lowerGap=5;
            autoWidth=true;viewportPercent=100;minCell=28;cellGap=2;build();save();});
        info=label("",11);controls.addView(info);
        updating=false;refresh();
    }
    private interface IntValue{int get();}
    private interface IntChange{void set(int v);}
    private interface BoolChange{void set(boolean v);}
    private static final class Binding{
        final TextView label;final SeekBar seek;final String name,unit;final int min;final IntValue read;
        Binding(TextView l,SeekBar s,String n,String u,int m,IntValue r){label=l;seek=s;name=n;unit=u;min=m;read=r;}
    }
    private View slider(LinearLayout parent,String name,String unit,int min,int max,IntValue read,IntChange action){
        LinearLayout r=row();parent.addView(r,new LinearLayout.LayoutParams(-1,dp(37)));
        TextView t=label("",12);r.addView(t,new LinearLayout.LayoutParams(0,-1,1.2f));
        SeekBar s=new SeekBar(this);s.setLayoutDirection(View.LAYOUT_DIRECTION_LTR);s.setMax(max-min);s.setProgress(read.get()-min);
        r.addView(s,new LinearLayout.LayoutParams(0,-1,1f));
        bindings.add(new Binding(t,s,name,unit,min,read));
        s.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener(){
            public void onProgressChanged(SeekBar b,int n,boolean user){if(!updating&&user){action.set(n+min);refresh();}}
            public void onStartTrackingTouch(SeekBar b){}
            public void onStopTrackingTouch(SeekBar b){save();}
        });
        return r;
    }
    private Spinner spinner(LinearLayout parent,String[] names,int value,IntChange action){
        Spinner s=new Spinner(this);ArrayAdapter<String> a=new ArrayAdapter<>(this,android.R.layout.simple_spinner_item,names);
        a.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);s.setAdapter(a);s.setSelection(value);parent.addView(s,new LinearLayout.LayoutParams(-1,dp(42)));
        s.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener(){
            public void onItemSelected(AdapterView<?> p,View v,int n,long id){
                if(updating||s!=modeSpinner&&s!=geometrySpinner&&s!=fontSpinner)return;
                if(s==modeSpinner&&mode==n||s==geometrySpinner&&geometry==n||s==fontSpinner&&font==n)return;
                action.set(n);save();
            }
            public void onNothingSelected(AdapterView<?> p){}
        });return s;
    }
    private CheckBox check(LinearLayout parent,String text,boolean value,BoolChange action){
        CheckBox c=new CheckBox(this);c.setText(text);c.setTextSize(12);c.setChecked(value);parent.addView(c);
        c.setOnCheckedChangeListener((b,v)->{if(!updating){action.set(v);save();}});return c;
    }
    private final class Strip {
        final FrameLayout slot;
        final HorizontalScrollView scroll;
        final LinearLayout cells;
        final TextView clear;
        final boolean original;
        Strip(FrameLayout slot,HorizontalScrollView scroll,LinearLayout cells,TextView clear,boolean original){
            this.slot=slot;this.scroll=scroll;this.cells=cells;this.clear=clear;this.original=original;
        }
    }
    private void addStrip(LinearLayout parent,boolean original){
        FrameLayout slot=new FrameLayout(this);parent.addView(slot,new LinearLayout.LayoutParams(-1,-2));
        HorizontalScrollView sc=new HorizontalScrollView(this);
        sc.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);sc.setHorizontalScrollBarEnabled(false);sc.setOverScrollMode(View.OVER_SCROLL_NEVER);
        slot.addView(sc,new FrameLayout.LayoutParams(-1,-2,Gravity.RIGHT));
        LinearLayout r=row();r.setBaselineAligned(false);sc.addView(r,new HorizontalScrollView.LayoutParams(-2,-2));
        TextView clear=label("إزالة",12);clear.setGravity(Gravity.CENTER);clear.setSingleLine(true);
        clear.setContentDescription("إزالة التشكيل");clear.setBackground(bg(CHIP,EDGE,7));
        clear.setMinWidth(0);clear.setMinimumWidth(0);clear.setPadding(0,0,0,0);
        clear.setAutoSizeTextTypeUniformWithConfiguration(8,12,1,TypedValue.COMPLEX_UNIT_SP);
        r.addView(clear,new LinearLayout.LayoutParams(dp(cellW()),dp(cellH())));
        clear.setOnClickListener(v->{selected="";sample.setText("ب");save();});
        for(int k=0;k<8;k++){
            final int at=k;
            MarkChip c=new MarkChip(k,original);
            r.addView(c,new LinearLayout.LayoutParams(dp(cellW()),dp(cellH())));
            (original?originalChips:previewChips).add(c);
            c.setOnClickListener(v->{selected=MARKS[at];sample.setText("ب"+selected);save();});
        }
        Strip strip=new Strip(slot,sc,r,clear,original);strips.add(strip);
        slot.addOnLayoutChangeListener((v,l,t,rr,bb,ol,ot,orr,obb)->{
            if(rr-l!=orr-ol&&strips.contains(strip))sizeStrip(strip);
        });
    }
    // Use actual measured preview width, not screen pixels or a guessed cell width.
    private void sizeStrip(Strip strip){
        int available=strip.slot.getWidth();
        if(available<=0)return;
        int viewport=Math.max(1,Math.round(available*viewportPercent/100f));
        FrameLayout.LayoutParams sp=(FrameLayout.LayoutParams)strip.scroll.getLayoutParams();
        if(sp.width!=viewport){sp.width=viewport;strip.scroll.setLayoutParams(sp);}
        int gap=dp(cellGap),count=strip.cells.getChildCount(),gaps=Math.max(0,count-1)*gap;
        if(count==0)return;
        int min=dp(minCell);
        int base=autoWidth?Math.max(min,Math.max(0,viewport-gaps)/count):dp(cellW());
        int total=base*count+gaps;
        int remainder=autoWidth&&total<=viewport?viewport-total:0;
        for(int i=0;i<count;i++){
            View child=strip.cells.getChildAt(i);
            LinearLayout.LayoutParams p=(LinearLayout.LayoutParams)child.getLayoutParams();
            int w=base+(i<remainder?1:0),h=dp(cellH()),margin=i==0?0:gap;
            if(p.width!=w||p.height!=h||p.getMarginStart()!=margin){
                p.width=w;p.height=h;p.setMarginStart(margin);p.setMarginEnd(0);child.setLayoutParams(p);
            }
        }
        if(total<=viewport)strip.scroll.scrollTo(0,0);
        if(!strip.original&&widthStatus!=null){
            float density=getResources().getDisplayMetrics().density;
            int full=total<=viewport?count:Math.max(0,Math.min(count,(viewport+gap)/(base+gap)));
            widthStatus.setText("عرض الصف: "+Math.round(viewport/density)+" dp • الزر: "+String.format(java.util.Locale.US,"%.1f",base/density)+" dp • "+
                (total<=viewport?"9/9 ظاهرة — دون سحب":full+"/9 ظاهرة بالكامل — يلزم السحب")+
                " • الفاصل "+cellGap+" dp");
        }
    }

    // The group uses font text only. Each of the two text sizes is independent.
    // A single fitted scale is computed from all eight glyphs, preserving common line alignment.
    private final class MarkChip extends TextView{
        final int kind;final boolean original;
        final Paint lineInk=new Paint(Paint.ANTI_ALIAS_FLAG|Paint.SUBPIXEL_TEXT_FLAG);
        final Paint ruleInk=new Paint(Paint.ANTI_ALIAS_FLAG);
        final Paint markInk=new Paint(Paint.ANTI_ALIAS_FLAG|Paint.SUBPIXEL_TEXT_FLAG);
        final Rect lineBounds=new Rect(), markBounds=new Rect(), scratch=new Rect();
        MarkChip(int k,boolean original){
            super(MainActivity.this);kind=k;this.original=original;
            setText(BASE+MARKS[k]);setTextColor(INK);setGravity(Gravity.CENTER);
            setTextDirection(View.TEXT_DIRECTION_RTL);setContentDescription(NAMES[k]+(original?" — الأصل":" — التجربة"));
            setBackground(bg(CHIP,EDGE,7));setMinWidth(0);setMinimumWidth(0);setMinHeight(0);setMinimumHeight(0);
            setAutoSizeTextTypeWithDefaults(TextView.AUTO_SIZE_TEXT_TYPE_NONE);
        }
        boolean canSeparate(){return getPaint().hasGlyph(FORMS[kind]);}
        void update(){
            setTypeface(face(),Typeface.NORMAL);setTextSize(TypedValue.COMPLEX_UNIT_SP,markSize);
            setSingleLine(single);setMaxLines(1);setHorizontallyScrolling(false);setIncludeFontPadding(fontPadding);
            setEllipsize(null);setPadding(0,dp(pad),0,dp(pad));
            invalidate();
        }
        // A thin physical line, not a font glyph. It does not move or scale
        // when the user adjusts the glyph size, offsets, or automatic fit.
        private void drawFixedRule(Canvas c,String form){
            float density=getResources().getDisplayMetrics().density;
            float left=getPaddingLeft()+dp(2),right=getWidth()-getPaddingRight()-dp(2);
            float top=getPaddingTop()+dp(1),bottom=getHeight()-getPaddingBottom()-dp(1);
            if(right<=left||bottom<=top)return;
            float cx=(left+right)/2f;
            float anchor=getHeight()/2f+dp(lineOffset);
            float stroke=lineThickness*density/10f;
            float half=lineLength>0?stroke/2f:0;
            float x=dp(shiftX),y=dp(shiftY);
            // Fit only the font glyphs, using the largest bounds of each group
            // so all eight buttons use a consistent font scale.
            float up=0,down=0,maxW=0;
            for(int k=0;k<8;k++){
                if(!markInk.hasGlyph(FORMS[k]))continue;
                markInk.getTextBounds(FORMS[k],0,FORMS[k].length(),scratch);
                if(scratch.isEmpty())continue;
                maxW=Math.max(maxW,scratch.width());
                if(below(k))down=Math.max(down,scratch.height());
                else up=Math.max(up,scratch.height());
            }
            float upperEdge=anchor-half-dp(upperGap)+y;
            float lowerEdge=anchor+half+dp(lowerGap)+y;
            float scale=1f;
            if(fit){
                // Clamp movement only when necessary to leave room for the glyph.
                float room=right-left;
                x=Math.max(-room/2f+1,Math.min(room/2f-1,x));
                upperEdge=Math.max(top+1,Math.min(bottom,upperEdge));
                lowerEdge=Math.max(top,Math.min(bottom-1,lowerEdge));
                if(up>0)scale=Math.min(scale,(upperEdge-top)/up);
                if(down>0)scale=Math.min(scale,(bottom-lowerEdge)/down);
                if(maxW>0)scale=Math.min(scale,(room-2*Math.abs(x))/maxW);
            }
            c.save();c.clipRect(left,top,right,bottom);
            if(lineLength>0){
                ruleInk.setColor(0x809bb2c7);
                ruleInk.setStrokeWidth(stroke);
                ruleInk.setStrokeCap(Paint.Cap.ROUND);
                float length=Math.max(0,(right-left-stroke)*lineLength/100f);
                if(length>0)c.drawLine(cx-length/2f,anchor,cx+length/2f,anchor,ruleInk);
            }
            if(scale>0&&Float.isFinite(scale)){
                float edge=below(kind)?lowerEdge:upperEdge;
                c.translate(cx+x,edge);c.scale(scale,scale);
                float glyphY=below(kind)?-markBounds.top:-markBounds.bottom;
                c.drawText(form,-markBounds.exactCenterX(),glyphY,markInk);
            }
            c.restore();
        }
        // Center actual glyph ink bounds, not its text baseline, in its own half.
        private void drawCenteredRule(Canvas c,String form){
            float density=getResources().getDisplayMetrics().density;
            float left=getPaddingLeft()+dp(2),right=getWidth()-getPaddingRight()-dp(2);
            float top=getPaddingTop()+dp(1),bottom=getHeight()-getPaddingBottom()-dp(1);
            if(right<=left||bottom<=top)return;
            float cx=(left+right)/2f,anchor=getHeight()/2f;
            float stroke=lineThickness*density/10f;
            float half=lineLength>0?stroke/2f:0;
            float upperEnd=anchor-half,lowerStart=anchor+half;
            float inset=density; // one dp clearance from the divider and border
            float up=0,down=0,maxW=0;
            for(int k=0;k<8;k++){
                if(!markInk.hasGlyph(FORMS[k]))continue;
                markInk.getTextBounds(FORMS[k],0,FORMS[k].length(),scratch);
                if(scratch.isEmpty())continue;
                maxW=Math.max(maxW,scratch.width());
                if(below(k))down=Math.max(down,scratch.height());
                else up=Math.max(up,scratch.height());
            }
            // Width is the minimum shared width in a row (cells can differ by 1 px).
            float sharedW=right-left;
            if(getParent() instanceof LinearLayout){
                LinearLayout row=(LinearLayout)getParent();
                for(int i=0;i<row.getChildCount();i++){
                    View v=row.getChildAt(i);
                    if(v instanceof MarkChip&&v.getWidth()>0)
                        sharedW=Math.min(sharedW,v.getWidth()-v.getPaddingLeft()-v.getPaddingRight()-2*dp(2));
                }
            }
            float scale=CenteredMarkGeometry.scale(sharedW,upperEnd-top,bottom-lowerStart,maxW,up,down,inset,fit);
            c.save();c.clipRect(left,top,right,bottom);
            if(lineLength>0){
                ruleInk.setColor(0x809bb2c7);ruleInk.setStrokeWidth(stroke);ruleInk.setStrokeCap(Paint.Cap.ROUND);
                float length=Math.max(0,(right-left-stroke)*lineLength/100f);
                if(length>0)c.drawLine(cx-length/2f,anchor,cx+length/2f,anchor,ruleInk);
            }
            if(scale>0&&Float.isFinite(scale)){
                float cy=below(kind)?CenteredMarkGeometry.center(lowerStart,bottom):CenteredMarkGeometry.center(top,upperEnd);
                c.translate(cx,cy);c.scale(scale,scale);
                c.drawText(form,-markBounds.exactCenterX(),-markBounds.exactCenterY(),markInk);
            }
            c.restore();
        }
        @Override protected void onDraw(Canvas c){
            if(original||!separate(kind)||!canSeparate()){super.onDraw(c);return;}
            markInk.set(getPaint());markInk.setColor(getCurrentTextColor());markInk.setTextAlign(Paint.Align.LEFT);
            lineInk.set(markInk);lineInk.setTextSize(sp(Math.max(1,lineSize)));
            String form=FORMS[kind];markInk.getTextBounds(form,0,form.length(),markBounds);
            if(markBounds.isEmpty()){super.onDraw(c);return;}
            if(mode==4){drawCenteredRule(c,form);return;}
            if(mode==3){drawFixedRule(c,form);return;}
            lineInk.getTextBounds(BASE,0,BASE.length(),lineBounds);
            if(lineSize>0&&lineBounds.isEmpty()){super.onDraw(c);return;}
            float left=getPaddingLeft()+dp(1),right=getWidth()-getPaddingRight()-dp(1);
            float top=getPaddingTop()+dp(1),bottom=getHeight()-getPaddingBottom()-dp(1);
            if(right<=left||bottom<=top)return;
            float cx=(left+right)/2f,cy=(top+bottom)/2f;
            float up=0,down=0,maxMarkW=0;
            for(int k=0;k<8;k++){
                if(!separate(k)||!markInk.hasGlyph(FORMS[k]))continue;
                markInk.getTextBounds(FORMS[k],0,FORMS[k].length(),scratch);
                if(scratch.isEmpty())continue;
                maxMarkW=Math.max(maxMarkW,scratch.width());
                if(below(k))down=Math.max(down,scratch.height());else up=Math.max(up,scratch.height());
            }
            float baseH=lineSize>0?lineBounds.height():0;
            // Reserve the zero-gap layout when lowering upper marks below zero.
            // Negative upperGap moves only the upper glyph; the line, lower glyphs
            // and fitted scale keep their zero-gap positions.
            float upper=up>0?up+dp(Math.max(0,upperGap)):0,lower=down>0?down+dp(lowerGap):0;
            float groupH=upper+baseH+lower,groupW=Math.max(lineSize>0?lineBounds.width():0,maxMarkW+2f*Math.abs(dp(shiftX)));
            float scale=1f;
            if(fit&&groupH>0&&groupW>0){
                scale=Math.min(1f,Math.min((bottom-top)/groupH,(right-left)/groupW));
                if(!(scale>0f))return;
            }
            float move=dp(shiftY);
            if(fit){float space=Math.max(0,(bottom-top-groupH*scale)/2f);move=Math.max(-space,Math.min(space,move));}
            float anchor=cy+(upper-lower)/2f*scale+move;
            if(mode==1&&alignBaseline&&getBaseline()>=0&&lineSize>0){
                float wanted=getBaseline()+lineBounds.exactCenterY()*scale+move;
                if(fit){
                    float min=top+(upper+baseH/2f)*scale,max=bottom-(lower+baseH/2f)*scale;
                    if(min<=max)wanted=Math.max(min,Math.min(max,wanted));
                }
                anchor=wanted;
            }
            // No manual glyph shapes and no bitmap layers. Draw the two text glyphs once.
            c.save();c.clipRect(left,top,right,bottom);c.translate(cx,anchor);c.scale(scale,scale);
            if(lineSize>0)c.drawText(BASE,-lineBounds.exactCenterX(),-lineBounds.exactCenterY(),lineInk);
            float markTop=below(kind)?baseH/2f+dp(lowerGap):-baseH/2f-dp(upperGap)-markBounds.height();
            c.drawText(form,dp(shiftX)-markBounds.exactCenterX(),markTop-markBounds.top,markInk);
            c.restore();
        }
    }
    private void refresh(){
        if(status==null||dimensions==null||sample==null)return;
        updating=true;
        for(Binding b:bindings){int n=b.read.get();b.label.setText(b.name+": "+n+" "+b.unit);if(b.seek.getProgress()!=n-b.min)b.seek.setProgress(n-b.min);}
        if(modeSpinner.getSelectedItemPosition()!=mode)modeSpinner.setSelection(mode);
        if(geometrySpinner.getSelectedItemPosition()!=geometry)geometrySpinner.setSelection(geometry);
        if(fontSpinner.getSelectedItemPosition()!=font)fontSpinner.setSelection(font);
        baselineBox.setEnabled(mode==1);originalGroup.setVisibility(compare?View.VISIBLE:View.GONE);
        for(View v:fixedControls)v.setVisibility(mode>=3?View.VISIBLE:View.GONE);
        for(int i=0;i<manualControls.size();i++)manualControls.get(i).setVisibility(mode==4||mode==0||(i==0&&mode!=3)?View.GONE:View.VISIBLE);
        for(View v:legacyControls)v.setVisibility(mode==1||mode==2?View.VISIBLE:View.GONE);
        dimensions.setText("ارتفاع "+cellH()+" dp  •  التشكيل "+markSize+" sp  •  "+(mode==4?"توسيط تلقائي":mode==3?"خط ثابت":("التطويل "+lineSize+" sp")));
        int missing=0,active=0;
        for(MarkChip chip:previewChips){chip.update();if(separate(chip.kind)){active++;if(!chip.canSeparate())missing++;}}
        for(MarkChip chip:originalChips)chip.update();
        for(Strip strip:strips)sizeStrip(strip);
        sample.setText("ب"+selected);
        status.setText(mode==0?"النص الأصلي: حجما الشرطة والحركة مرتبطان.":
            "الأشكال المنفصلة المدعومة: "+(active-missing)+"/"+active+
            (missing>0?" • غير المدعوم يعرض النص الأصلي.":"")+
            (fit?(mode>=3?" • الملاءمة للحركة فقط؛ الخط ثابت.":" • الملاءمة قد تصغّر المجموعة إذا ضاق الزر."):" • عرض بالحجم المختار دون ملاءمة."));
        info.setText("Android "+android.os.Build.VERSION.RELEASE+" • "+getResources().getDisplayMetrics().densityDpi+
            " dpi • تكبير الخط "+getResources().getConfiguration().fontScale+" • لا يوجد اتصال أو تعديل لملفات الترجمة.");
        updating=false;
    }
}
