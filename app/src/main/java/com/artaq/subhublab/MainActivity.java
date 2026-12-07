package com.artaq.subhublab;

import android.app.Activity;
import android.os.Bundle;
import android.graphics.Typeface;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Rect;
import android.graphics.drawable.GradientDrawable;
import android.content.res.Configuration;
import android.view.Gravity;
import android.widget.*;
import android.util.TypedValue;
import java.util.ArrayList;
import java.util.List;

public final class MainActivity extends Activity {
    private static final String[] MARKS={"\u064e","\u064f","\u0650","\u0652","\u0651","\u064b","\u064c","\u064d"};
    private static final String[] NAMES={"فتحة","ضمة","كسرة","سكون","شدة","تنوين فتح","تنوين ضم","تنوين كسر"};
    private final List<TextView> chips=new ArrayList<>();
    private final List<TextView> custom=new ArrayList<>();
    private final List<LowerMarkChip> lowerTests=new ArrayList<>();
    private int lowerX=0, lowerGap=4;
    private boolean mixed=true, alignBaseline=false;
    private TextView xLabel, gapLabel, lowerStatus;
    private float size=30;
    private int pad=0, height=36;
    private boolean fontPadding=true, single=false;
    private TextView sizeLabel, heightLabel, padLabel, sample, info;
    private int font=0;
    private LinearLayout root;
    private int dp(float n){return Math.round(n*getResources().getDisplayMetrics().density);}
    private GradientDrawable bg(int color,int border,int radius){
        GradientDrawable d=new GradientDrawable();
        d.setColor(color); d.setCornerRadius(dp(radius));
        d.setStroke(dp(1),border);return d;
    }
    private TextView label(String s,int sp){
        TextView t=new TextView(this);
        t.setText(s);t.setTextColor(0xffe8eff8);
        t.setTextSize(sp);t.setGravity(Gravity.RIGHT|Gravity.CENTER_VERTICAL);
        return t;
    }
    private LinearLayout vertical(){
        LinearLayout l=new LinearLayout(this);l.setOrientation(LinearLayout.VERTICAL);return l;
    }
    private LinearLayout row(){
        LinearLayout l=new LinearLayout(this);l.setOrientation(LinearLayout.HORIZONTAL);
        l.setLayoutDirection(android.view.View.LAYOUT_DIRECTION_RTL);l.setGravity(Gravity.CENTER_VERTICAL);return l;
    }
    private void addLabel(LinearLayout parent,String s,int sp){
        TextView t=label(s,sp);t.setPadding(0,dp(7),0,dp(5));parent.addView(t);
    }
    @Override public void onCreate(Bundle state){
        super.onCreate(state);
        if(state!=null){size=state.getFloat("size",30);pad=state.getInt("pad",0);height=state.getInt("height",36);fontPadding=state.getBoolean("fp",true);single=state.getBoolean("single",false);font=state.getInt("font",0);lowerX=state.getInt("lowerX",0);lowerGap=state.getInt("lowerGap",4);mixed=state.getBoolean("mixed",true);alignBaseline=state.getBoolean("alignBaseline",false);}
        build();
    }
    @Override protected void onSaveInstanceState(Bundle out){
        out.putFloat("size",size);out.putInt("pad",pad);out.putInt("height",height);
        out.putBoolean("mixed",mixed);out.putBoolean("alignBaseline",alignBaseline);
        out.putInt("lowerX",lowerX);out.putInt("lowerGap",lowerGap);
        out.putBoolean("fp",fontPadding);out.putBoolean("single",single);out.putInt("font",font);
        super.onSaveInstanceState(out);
    }
    @Override public void onConfigurationChanged(Configuration cfg){
        super.onConfigurationChanged(cfg); refresh();
    }
    private void build(){
        chips.clear();custom.clear();lowerTests.clear();
        ScrollView scroll=new ScrollView(this);scroll.setFillViewport(true);scroll.setBackgroundColor(0xff111922);
        root=vertical();root.setPadding(dp(12),dp(12),dp(12),dp(20));root.setLayoutDirection(android.view.View.LAYOUT_DIRECTION_RTL);scroll.addView(root);setContentView(scroll);
        addLabel(root,"SubHub Lab 1.2 — مختبر التشكيل",22);
        addLabel(root,"Android TextView حقيقي • دون رسم يدوي • دون اتصال أو اشتراكات",13);
        info=label("",12);root.addView(info);
        LinearLayout controls=vertical();controls.setPadding(dp(10),dp(6),dp(10),dp(8));controls.setBackground(bg(0xff192534,0xff42536a,12));root.addView(controls);
        sizeLabel=label("",16);controls.addView(sizeLabel);
        SeekBar sizeBar=new SeekBar(this);sizeBar.setMax(24);sizeBar.setProgress(Math.round(size)-16);controls.addView(sizeBar);
        LinearLayout presets=row();controls.addView(presets);
        for(int n:new int[]{18,22,26,30,34,40}){
            TextView b=label(""+n,14);b.setGravity(Gravity.CENTER);b.setBackground(bg(0xff233448,0xff42536a,6));
            LinearLayout.LayoutParams p=new LinearLayout.LayoutParams(0,dp(34),1);p.setMargins(dp(2),0,dp(2),0);presets.addView(b,p);
            b.setOnClickListener(v->sizeBar.setProgress(n-16));
        }
        sizeBar.setOnSeekBarChangeListener(listener(v->{size=v+16;refresh();}));
        heightLabel=label("",15);controls.addView(heightLabel);
        SeekBar hBar=new SeekBar(this);hBar.setMax(44);hBar.setProgress(height-24);controls.addView(hBar);
        hBar.setOnSeekBarChangeListener(listener(v->{height=v+24;refresh();}));
        padLabel=label("",15);controls.addView(padLabel);
        SeekBar pBar=new SeekBar(this);pBar.setMax(8);pBar.setProgress(pad);controls.addView(pBar);
        pBar.setOnSeekBarChangeListener(listener(v->{pad=v;refresh();}));
        CheckBox fp=new CheckBox(this);fp.setText("حشوة الخط IncludeFontPadding");fp.setChecked(fontPadding);controls.addView(fp);
        fp.setOnCheckedChangeListener((b,c)->{fontPadding=c;refresh();});
        CheckBox sl=new CheckBox(this);sl.setText("سطر واحد SingleLine");sl.setChecked(single);controls.addView(sl);
        sl.setOnCheckedChangeListener((b,c)->{single=c;refresh();});
        Spinner fonts=new Spinner(this);
        ArrayAdapter<String> ad=new ArrayAdapter<>(this,android.R.layout.simple_spinner_dropdown_item,new String[]{"خط النظام الافتراضي","sans-serif","serif"});
        fonts.setAdapter(ad);fonts.setSelection(font);controls.addView(fonts);
        fonts.setOnItemSelectedListener(new android.widget.AdapterView.OnItemSelectedListener(){
            public void onItemSelected(android.widget.AdapterView<?> p,android.view.View v,int pos,long id){font=pos;refresh();}
            public void onNothingSelected(android.widget.AdapterView<?> p){}
        });
        addLabel(root,"مقارنة الكسرة وتنوين الكسر — تجربة جديدة",17);
        addLabel(root,"الأصل: النص القديم. التجربة: تطويل وحركة طباعية منفصلة، دون مسارات أو رسم يدوي. جرّب المسافة والمحاذاة.",12);
        xLabel=label("",14);root.addView(xLabel);
        SeekBar xBar=new SeekBar(this);xBar.setLayoutDirection(android.view.View.LAYOUT_DIRECTION_LTR);xBar.setMax(16);xBar.setProgress(lowerX+8);root.addView(xBar);
        xBar.setOnSeekBarChangeListener(listener(v->{lowerX=v-8;refresh();}));
        gapLabel=label("",14);root.addView(gapLabel);
        SeekBar gapBar=new SeekBar(this);gapBar.setLayoutDirection(android.view.View.LAYOUT_DIRECTION_LTR);gapBar.setMax(12);gapBar.setProgress(lowerGap);root.addView(gapBar);
        gapBar.setOnSeekBarChangeListener(listener(v->{lowerGap=v;refresh();}));
        addLowerComparison();
        lowerStatus=label("",12);root.addView(lowerStatus);
        CheckBox apply=new CheckBox(this);apply.setText("تطبيق الكسرة الجديدة على صفوف الحركات الثماني");apply.setChecked(mixed);root.addView(apply);
        apply.setOnCheckedChangeListener((b,c)->{mixed=c;refresh();});
        CheckBox baseline=new CheckBox(this);baseline.setText("محاذاة الشرطة مع خط النص الأصلي (اختبار إضافي)");baseline.setChecked(alignBaseline);root.addView(baseline);
        baseline.setOnCheckedChangeListener((b,c)->{alignBaseline=c;refresh();});
        addStrip("مربع — 40 × 40 dp",40,40,false);
        addStrip("أفقي — 48 × 36 dp",48,36,false);
        addStrip("أفقي — 48 × 32 dp",48,32,false);
        addStrip("ضيق — 28 × 24 dp",28,24,false);
        addStrip("ارتفاع قابل للتعديل — عرض 40 dp",40,height,true);
        addLabel(root,"اختبار إدراج الحركة: المس أي زر",15);
        sample=label("ب",30);sample.setGravity(Gravity.CENTER);
        sample.setBackground(bg(0xff233448,0xff42536a,8));root.addView(sample,new LinearLayout.LayoutParams(-1,dp(64)));
        addLabel(root,"المقاسات بوحدات Android sp و dp. يمكن تمرير صف الأزرار أفقياً. لا يتم تعديل أي ترجمة أو ملف.",12);
        refresh();
    }
    private interface Change {void apply(int v);}
    private SeekBar.OnSeekBarChangeListener listener(Change c){
        return new SeekBar.OnSeekBarChangeListener(){
            public void onProgressChanged(SeekBar b,int v,boolean user){c.apply(v);}
            public void onStartTrackingTouch(SeekBar b){}
            public void onStopTrackingTouch(SeekBar b){}
        };
    }
    private void addStrip(String title,int w,int h,boolean adjustable){
        addLabel(root,title,15);
        HorizontalScrollView sc=new HorizontalScrollView(this);sc.setHorizontalScrollBarEnabled(true);sc.setLayoutDirection(android.view.View.LAYOUT_DIRECTION_RTL);
        LinearLayout r=row();sc.addView(r);root.addView(sc);
        for(int k=0;k<MARKS.length;k++){
            final int at=k;LinearLayout col=vertical();col.setGravity(Gravity.CENTER);
            LinearLayout.LayoutParams cp=new LinearLayout.LayoutParams(-2,-2);cp.setMargins(dp(2),0,dp(2),0);r.addView(col,cp);
            TextView chip;
            if(k==2||k==7){
                LowerMarkChip lower=new LowerMarkChip(k,false);
                lowerTests.add(lower);chip=lower;
            }else chip=label("ـ"+MARKS[k],30);
            chip.setContentDescription(NAMES[k]);chip.setGravity(Gravity.CENTER);chip.setTextDirection(android.view.View.TEXT_DIRECTION_RTL);
            chip.setBackground(bg(0xff233448,0xff42536a,8));
            chip.setMinWidth(0);chip.setMinimumWidth(0);chip.setMinHeight(0);chip.setMinimumHeight(0);
            chip.setAutoSizeTextTypeWithDefaults(TextView.AUTO_SIZE_TEXT_TYPE_NONE);
            col.addView(chip,new LinearLayout.LayoutParams(dp(w),dp(h)));
            chip.setOnClickListener(v->{if(sample!=null)sample.setText("ب"+MARKS[at]);});
            chips.add(chip);if(adjustable)custom.add(chip);
            TextView name=label(NAMES[k],9);name.setGravity(Gravity.CENTER);
            col.addView(name,new LinearLayout.LayoutParams(-2,dp(23)));
        }
    }
    private void addLowerComparison(){
        for(int k:new int[]{2,7}){
            final int at=k;
            LinearLayout line=row();root.addView(line);
            TextView name=label(NAMES[k],13);
            line.addView(name,new LinearLayout.LayoutParams(0,dp(42),1));
            LinearLayout oldCol=vertical();oldCol.setGravity(Gravity.CENTER);
            line.addView(oldCol,new LinearLayout.LayoutParams(dp(84),-2));
            TextView old=label("ـ"+MARKS[k],30);old.setGravity(Gravity.CENTER);
            old.setTextDirection(android.view.View.TEXT_DIRECTION_RTL);
            old.setBackground(bg(0xff233448,0xff42536a,8));
            old.setAutoSizeTextTypeWithDefaults(TextView.AUTO_SIZE_TEXT_TYPE_NONE);
            oldCol.addView(old,new LinearLayout.LayoutParams(dp(48),dp(height)));
            oldCol.addView(label("الأصل",11));chips.add(old);custom.add(old);
            old.setOnClickListener(v->{if(sample!=null)sample.setText("ب"+MARKS[at]);});
            LinearLayout newCol=vertical();newCol.setGravity(Gravity.CENTER);
            line.addView(newCol,new LinearLayout.LayoutParams(dp(84),-2));
            LowerMarkChip experiment=new LowerMarkChip(k,true);
            newCol.addView(experiment,new LinearLayout.LayoutParams(dp(48),dp(height)));
            newCol.addView(label("التجربة",11));
            lowerTests.add(experiment);custom.add(experiment);chips.add(experiment);
            experiment.setOnClickListener(v->{if(sample!=null)sample.setText("ب"+MARKS[at]);});
        }
    }

    // Experimental display only: both components are native font text,
    // not invented glyph outlines. Only the original combining mark is inserted.
    private final class LowerMarkChip extends TextView {
        private final String isolated;
        private final boolean alwaysSeparate;
        private final Rect lineBounds=new Rect(), markBounds=new Rect();
        private final Paint drawInk=new Paint(Paint.ANTI_ALIAS_FLAG|Paint.SUBPIXEL_TEXT_FLAG);
        LowerMarkChip(int kind,boolean alwaysSeparate){
            super(MainActivity.this);
            isolated=kind==2?"ﹺ":"ﹴ";
            this.alwaysSeparate=alwaysSeparate;
            setText("ـ"+MARKS[kind]);
            setTextDirection(android.view.View.TEXT_DIRECTION_RTL);
            setContentDescription(NAMES[kind]+" — تجربة");
            setTextColor(0xffe8eff8);
            setGravity(Gravity.CENTER);
            setBackground(bg(0xff233448,0xff42536a,8));
        }
        @Override protected void onDraw(Canvas canvas){
            if(!alwaysSeparate&&!mixed){super.onDraw(canvas);return;}
            drawInk.set(getPaint());
            drawInk.setColor(getCurrentTextColor());
            drawInk.setTextAlign(Paint.Align.LEFT);
            if(!drawInk.hasGlyph(isolated)){super.onDraw(canvas);return;}
            String base="ـ";
            drawInk.getTextBounds(base,0,base.length(),lineBounds);
            drawInk.getTextBounds(isolated,0,isolated.length(),markBounds);
            if(lineBounds.isEmpty()||markBounds.isEmpty()){super.onDraw(canvas);return;}
            float left=getPaddingLeft()+dp(1), right=getWidth()-getPaddingRight()-dp(1);
            float top=getPaddingTop()+dp(1), bottom=getHeight()-getPaddingBottom()-dp(1);
            float groupH=lineBounds.height()+dp(lowerGap)+markBounds.height();
            float cx=(left+right)/2f;
            float lineTop=(top+bottom-groupH)/2f;
            if(alignBaseline&&getBaseline()>=0)lineTop=getBaseline()+lineBounds.top;
            float lineY=lineTop-lineBounds.top;
            float markY=lineTop+lineBounds.height()+dp(lowerGap)-markBounds.top;
            canvas.save();
            canvas.clipRect(left,top,right,bottom);
            canvas.drawText(base,cx-lineBounds.exactCenterX(),lineY,drawInk);
            canvas.drawText(isolated,cx+dp(lowerX)-markBounds.exactCenterX(),markY,drawInk);
            canvas.restore();
        }
        boolean supportsMark(){return getPaint().hasGlyph(isolated);}
    }

    private void refresh(){
        if(sizeLabel==null||heightLabel==null||padLabel==null)return;
        sizeLabel.setText("حجم التشكيل: "+Math.round(size)+" sp");
        heightLabel.setText("ارتفاع الزر القابل للتعديل: "+height+" dp");
        padLabel.setText("الحشوة العمودية: "+pad+" dp");
        if(info!=null)info.setText("Android "+android.os.Build.VERSION.RELEASE+" • كثافة "+getResources().getDisplayMetrics().densityDpi+" dpi • تكبير الخط "+getResources().getConfiguration().fontScale);
        Typeface face=font==1?Typeface.create("sans-serif",Typeface.NORMAL):font==2?Typeface.SERIF:Typeface.DEFAULT;
        for(TextView chip:chips){
            chip.setTypeface(face,Typeface.NORMAL);
            chip.setTextSize(TypedValue.COMPLEX_UNIT_SP,size);
            chip.setSingleLine(single);chip.setMaxLines(1);chip.setHorizontallyScrolling(false);
            chip.setIncludeFontPadding(fontPadding);chip.setEllipsize(null);
            chip.setPadding(0,dp(pad),0,dp(pad));
        }
        if(xLabel!=null)xLabel.setText("المحاذاة الأفقية: "+lowerX+" dp (− يسار / + يمين)");
        if(gapLabel!=null)gapLabel.setText("المسافة أسفل التطويل: "+lowerGap+" dp");
        boolean supported=true;
        for(LowerMarkChip chip:lowerTests){supported &= chip.supportsMark();chip.invalidate();}
        if(lowerStatus!=null)lowerStatus.setText(supported?"الخط يعلن دعم الشكلين المنفصلين؛ افحص ظهور الحركة فعلياً.":"الخط لا يدعم أحد الشكلين المنفصلين؛ سيظهر النص الأصلي بدلاً منه.");
        for(TextView chip:custom){
            android.view.ViewGroup.LayoutParams p=chip.getLayoutParams();
            if(p.height!=dp(height)){p.height=dp(height);chip.setLayoutParams(p);}
        }
    }
}
