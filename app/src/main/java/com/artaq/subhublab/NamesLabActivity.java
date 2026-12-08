package com.artaq.subhublab;

import android.app.Activity;
import android.app.Dialog;
import android.os.Bundle;
import android.graphics.Color;
import android.graphics.drawable.ColorDrawable;
import android.graphics.drawable.GradientDrawable;
import android.text.Editable;
import android.text.SpannableString;
import android.text.TextWatcher;
import android.text.style.ForegroundColorSpan;
import android.text.Spanned;
import android.view.*;
import android.widget.*;
import android.content.res.ColorStateList;
import java.util.*;

public final class NamesLabActivity extends Activity {
    private static final int BACK=0xff111922,PANEL=0xff192737,CHIP=0xff233448,EDGE=0xff42536a,INK=0xffe8eff8,ACTIVE=0xff176534,ACCENT=0xff83cbd3,GREEN=0xff69f08b,RED=0xffff8585;
    private static final String[] STYLE_LABELS={"إبقاء العلامات","(أقواس)","\"تنصيص\"","«تنصيص عربي»","دون علامات"};
    private String[] cues=NamesLabModel.SAMPLE.clone(),previous;
    private String selected;
    private int style=1,reviewIndex=-1;
    private LinearLayout root,items,plainPreview,styleRow;
    private EditText target;
    private CheckBox plain;
    private TextView summary,undo,allFilter,similarFilter;
    private boolean similarOnly=false,expanded=false,ready=false;
    private Dialog reviewDialog;

    int dp(int x){return Math.round(x*getResources().getDisplayMetrics().density);}
    GradientDrawable bg(int c,int e){GradientDrawable d=new GradientDrawable();d.setColor(c);d.setStroke(dp(1),e);d.setCornerRadius(dp(9));return d;}
    TextView text(String s,int size){TextView t=new TextView(this);t.setText(s);t.setTextSize(size);t.setTextColor(INK);t.setGravity(Gravity.RIGHT|Gravity.CENTER_VERTICAL);t.setTextDirection(View.TEXT_DIRECTION_FIRST_STRONG);t.setPadding(dp(8),dp(5),dp(8),dp(5));return t;}
    TextView button(String s,Runnable action){TextView t=text(s,14);t.setGravity(Gravity.CENTER);t.setBackground(bg(CHIP,EDGE));t.setMinHeight(dp(42));t.setFocusable(true);t.setOnClickListener(v->action.run());return t;}
    LinearLayout row(){LinearLayout l=new LinearLayout(this);l.setOrientation(LinearLayout.HORIZONTAL);l.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);l.setGravity(Gravity.CENTER_VERTICAL);return l;}
    LinearLayout column(){LinearLayout l=new LinearLayout(this);l.setOrientation(LinearLayout.VERTICAL);return l;}
    void fill(LinearLayout r,View v){LinearLayout.LayoutParams p=new LinearLayout.LayoutParams(0,-2,1);p.setMargins(dp(2),dp(2),dp(2),dp(2));r.addView(v,p);}
    void addCard(LinearLayout parent,View v){LinearLayout.LayoutParams p=new LinearLayout.LayoutParams(-1,-2);p.bottomMargin=dp(5);parent.addView(v,p);}
    void mark(TextView v,boolean active){v.setBackground(bg(active?ACTIVE:CHIP,active?GREEN:EDGE));v.setTextColor(active?Color.WHITE:INK);v.setSelected(active);}
    boolean supportsPlain(){return style>=1&&style<=3;}
    String adopted(){return target.getText().toString().trim();}
    Set<String> selection(){return selected==null?Collections.emptySet():Collections.singleton(selected);}

    @Override public void onCreate(Bundle b){
        super.onCreate(b);
        if(b!=null){
            String[] old=b.getStringArray("cues");if(old!=null)cues=old;previous=b.getStringArray("previous");
            selected=b.getString("singleSelection");ArrayList<String> legacy=b.getStringArrayList("selected");
            if(selected==null&&legacy!=null&&legacy.size()==1)selected=legacy.get(0);
            similarOnly=b.getBoolean("similar");expanded=b.getBoolean("expanded");style=Math.max(0,Math.min(4,b.getInt("style",1)));
            reviewIndex=b.getInt("reviewIndex",-1);
        }
        ScrollView page=new ScrollView(this);root=column();root.setPadding(dp(8),dp(6),dp(8),dp(8));root.setBackgroundColor(BACK);page.setFillViewport(true);page.addView(root);setContentView(page);
        LinearLayout top=row();TextView heading=text("فحص الأسماء — 1.13",16);heading.setTextColor(ACCENT);fill(top,heading);fill(top,button("رجوع",this::finish));root.addView(top);
        root.addView(text("الأسماء المحتملة بين الأقواس والتنصيص؛ التشابه ليس خطأً مؤكداً.",13));
        target=new EditText(this);target.setSingleLine(true);target.setTextColor(INK);target.setHintTextColor(ACCENT);target.setHint("الاسم المعتمد");target.setTextDirection(View.TEXT_DIRECTION_FIRST_STRONG);
        target.setText(b==null?"جوناثان":b.getString("target","جوناثان"));target.setBackground(bg(PANEL,EDGE));root.addView(target,new LinearLayout.LayoutParams(-1,dp(46)));
        LinearLayout filters=row();
        allFilter=button("جميع الأسماء",()->{similarOnly=false;render();});similarFilter=button("المتشابهة",()->{similarOnly=true;render();});
        fill(filters,allFilter);fill(filters,similarFilter);root.addView(filters);
        summary=text("",13);root.addView(summary);
        items=column();root.addView(items);
        root.addView(text("تنسيق الاسم بعد التوحيد",14));
        HorizontalScrollView styleScroll=new HorizontalScrollView(this);styleScroll.setFillViewport(true);styleScroll.setHorizontalScrollBarEnabled(true);styleScroll.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);
        styleRow=row();styleScroll.addView(styleRow,new HorizontalScrollView.LayoutParams(-2,-2));root.addView(styleScroll,new LinearLayout.LayoutParams(-1,-2));
        for(int i=0;i<STYLE_LABELS.length;i++){
            final int choice=i;
            TextView chip=button(STYLE_LABELS[i],()->{style=choice;refreshStyle();render();});
            chip.setSingleLine(true);chip.setPadding(dp(10),dp(4),dp(10),dp(4));
            LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(-2,dp(42));lp.setMargins(dp(2),dp(2),dp(2),dp(2));styleRow.addView(chip,lp);
        }
        plain=new CheckBox(this);plain.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);plain.setText("ابحث أيضاً عن الاسم المعتمد دون علامات");plain.setTextColor(INK);plain.setButtonTintList(ColorStateList.valueOf(ACCENT));plain.setChecked(b!=null&&b.getBoolean("plain")&&supportsPlain());root.addView(plain);
        plainPreview=column();root.addView(plainPreview);
        undo=button("تراجع",()->{if(previous!=null){cues=previous;previous=null;selected=null;expanded=false;render();}});addCard(root,undo);
        addCard(root,button("استعادة عينة المختبر",()->{cues=NamesLabModel.SAMPLE.clone();previous=null;selected=null;expanded=false;render();}));
        addCard(root,button("عرض ملف الترجمة التجريبي",()->showReview(-1)));
        target.addTextChangedListener(new TextWatcher(){
            public void beforeTextChanged(CharSequence s,int start,int count,int after){}
            public void onTextChanged(CharSequence s,int start,int before,int count){if(ready)render();}
            public void afterTextChanged(Editable e){}
        });
        plain.setOnCheckedChangeListener((v,on)->{if(ready)render();});
        root.setFocusableInTouchMode(true);root.requestFocus();refreshStyle();ready=true;render();
        if(b!=null&&b.getBoolean("reviewOpen"))root.post(()->{if(!isFinishing())showReview(reviewIndex);});
    }

    private void refreshStyle(){
        for(int i=0;i<styleRow.getChildCount();i++)mark((TextView)styleRow.getChildAt(i),style==i);
        if(!supportsPlain()&&plain.isChecked())plain.setChecked(false);
        plain.setEnabled(supportsPlain());plain.setAlpha(supportsPlain()?1f:.55f);
    }

    private void select(String raw){
        selected=Objects.equals(selected,raw)?null:raw;
        expanded=false;render();
    }

    private void render(){
        if(items==null)return;
        items.removeAllViews();plainPreview.removeAllViews();
        Map<String,Integer> counts=NamesLabModel.counts(cues);
        String name=adopted();
        if(selected!=null&&(!counts.containsKey(selected)||(similarOnly&&!NamesLabModel.similar(name,NamesLabModel.name(selected))))){selected=null;expanded=false;}
        mark(allFilter,!similarOnly);mark(similarFilter,similarOnly);
        int shown=0;
        for(Map.Entry<String,Integer> e:counts.entrySet()){
            String raw=e.getKey(),candidate=NamesLabModel.name(raw);
            if(similarOnly&&!NamesLabModel.similar(name,candidate))continue;
            shown++;
            boolean checked=Objects.equals(selected,raw);
            LinearLayout card=column();card.setPadding(dp(3),dp(2),dp(3),dp(3));card.setBackground(bg(PANEL,checked?ACCENT:EDGE));
            LinearLayout line=row();
            CheckBox cb=new CheckBox(this);cb.setButtonTintList(ColorStateList.valueOf(ACCENT));cb.setChecked(checked);
            cb.setContentDescription("تحديد "+raw);line.addView(cb,new LinearLayout.LayoutParams(dp(42),dp(44)));
            TextView label=text(raw+"  •  "+e.getValue()+" مرة",16);line.addView(label,new LinearLayout.LayoutParams(0,-2,1));
            TextView adopt=button("اعتماد",()->{target.setText(candidate);render();});
            adopt.setContentDescription("اعتماد "+candidate+" اسماً صحيحاً");line.addView(adopt,new LinearLayout.LayoutParams(dp(72),-2));
            cb.setOnClickListener(v->select(raw));label.setOnClickListener(v->select(raw));
            card.addView(line);addCard(items,card);
            if(checked)addPreview(card);
        }
        if(shown==0)items.addView(text("لا توجد اقتراحات لهذا الاسم.",14));
        if(selected==null&&plain.isChecked())addPreview(plainPreview);
        summary.setText("الصيغ المكتشفة: "+counts.size()+"  •  المعروضة: "+shown+"  •  المحددة: "+(selected==null?0:1));
        undo.setEnabled(previous!=null);undo.setAlpha(previous!=null?1f:.5f);
    }

    private void addPreview(LinearLayout parent){
        TextView toggle=button((expanded?"▾  ":"◂  ")+"معاينة التصحيح",()->{expanded=!expanded;render();});
        toggle.setGravity(Gravity.RIGHT|Gravity.CENTER_VERTICAL);addCard(parent,toggle);
        if(!expanded)return;
        LinearLayout panel=column();panel.setPadding(dp(5),dp(4),dp(5),dp(4));panel.setBackground(bg(BACK,EDGE));addCard(parent,panel);
        String name=adopted();
        if(!NamesLabModel.candidate(name)){panel.addView(text("اكتب اسماً صالحاً أولاً.",14));return;}
        String[] next=cues.clone();ArrayList<Integer> changed=new ArrayList<>();NamesLabModel.Review[] reviews=new NamesLabModel.Review[cues.length];
        Set<String> picked=selection();
        for(int i=0;i<cues.length;i++){
            reviews[i]=NamesLabModel.review(cues[i],picked,name,style,plain.isChecked()&&supportsPlain());next[i]=reviews[i].text;
            if(!cues[i].equals(next[i]))changed.add(i);
        }
        panel.addView(text("الأسطر المتأثرة: "+changed.size(),13));
        if(changed.isEmpty()){panel.addView(text("لا توجد تغييرات.",14));return;}
        for(int index:changed){
            LinearLayout card=column();card.setPadding(dp(4),dp(3),dp(4),dp(4));card.setBackground(bg(PANEL,EDGE));
            LinearLayout header=row();TextView number=text("السطر "+(index+1),13);header.addView(number,new LinearLayout.LayoutParams(0,-2,1));
            header.addView(jumpButton(()->showReview(index)),new LinearLayout.LayoutParams(dp(48),dp(42)));card.addView(header);
            if(selected==null||!containsVariant(cues[index],selected)){TextView reason=text("مطابقة الاسم دون علامات",12);reason.setTextColor(ACCENT);card.addView(reason);}
            card.addView(text("قبل",12));TextView before=text("",15);before.setText(highlightEdits(cues[index],reviews[index],false,RED));card.addView(before);
            card.addView(text("بعد",12));TextView after=text("",15);after.setText(highlightEdits(next[index],reviews[index],true,GREEN));card.addView(after);
            addCard(panel,card);
        }
        LinearLayout actions=row();
        TextView apply=button("اعتماد التغييرات ("+changed.size()+")",()->{
            previous=cues.clone();cues=next;selected=null;expanded=false;render();
        });mark(apply,true);fill(actions,apply);fill(actions,button("إلغاء",()->{expanded=false;render();}));panel.addView(actions);
    }

    private boolean containsVariant(String cue,String raw){
        for(NamesLabModel.Hit h:NamesLabModel.hits(cue))if(h.raw.equals(raw))return true;
        return false;
    }
    private CharSequence highlightEdits(String value,NamesLabModel.Review review,boolean after,int color){
        SpannableString out=new SpannableString(value);
        for(NamesLabModel.Edit e:review.edits){
            int start=after?e.afterStart:e.start,end=after?e.afterEnd:e.end;
            if(start<end)out.setSpan(new ForegroundColorSpan(color),start,end,Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
        }
        return out;
    }
    private CharSequence highlighted(String cue){
        SpannableString out=new SpannableString(cue);
        String name=adopted();
        for(NamesLabModel.Hit hit:NamesLabModel.hits(cue)){
            if(Objects.equals(selected,hit.raw)||NamesLabModel.similar(name,hit.name))
                out.setSpan(new ForegroundColorSpan(0xffffd65c),hit.start,hit.end,Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
        }
        return out;
    }
    private TextView jumpButton(Runnable action){
        TextView t=button("⊙",action);t.setTextSize(23);t.setContentDescription("انتقال إلى السطر");return t;
    }

    // The independent lab contains sample cues only; real seek is wired by the production editor.
    private void showReview(int index){
        if(reviewDialog!=null&&reviewDialog.isShowing())reviewDialog.dismiss();
        reviewIndex=index>=0&&index<cues.length?index:-1;
        Dialog dialog=new Dialog(this);reviewDialog=dialog;dialog.requestWindowFeature(Window.FEATURE_NO_TITLE);
        LinearLayout body=column();body.setPadding(dp(8),dp(8),dp(8),dp(8));body.setBackground(bg(BACK,EDGE));
        LinearLayout head=row();TextView title=text("مراجعة أسطر الترجمة",17);title.setTextColor(ACCENT);head.addView(title,new LinearLayout.LayoutParams(0,-2,1));
        TextView close=button("×",dialog::dismiss);close.setContentDescription("إغلاق");head.addView(close,new LinearLayout.LayoutParams(dp(48),dp(42)));body.addView(head);
        TextView status=text("مختبر الأسماء — لا يوجد فيديو فعلي في العينة.",13);status.setTextColor(ACCENT);body.addView(status);
        ScrollView scroll=new ScrollView(this);scroll.setFillViewport(true);LinearLayout list=column();scroll.addView(list);body.addView(scroll,new LinearLayout.LayoutParams(-1,0,1));
        ArrayList<LinearLayout> cards=new ArrayList<>();
        for(int i=0;i<cues.length;i++){
            final int cueIndex=i;
            LinearLayout card=column();card.setPadding(dp(4),dp(3),dp(4),dp(3));card.setBackground(bg(PANEL,EDGE));
            LinearLayout header=row();TextView number=text("السطر "+(i+1),13);header.addView(number,new LinearLayout.LayoutParams(0,-2,1));
            TextView jump=jumpButton(()->focusReview(cueIndex,cards,scroll,status));header.addView(jump,new LinearLayout.LayoutParams(dp(48),dp(42)));card.addView(header);
            TextView cue=text("",16);cue.setText(highlighted(cues[i]));card.addView(cue);cards.add(card);addCard(list,card);
        }
        LinearLayout nav=row();fill(nav,button("السابق",()->{int n=reviewIndex<0?0:Math.max(0,reviewIndex-1);focusReview(n,cards,scroll,status);}));
        fill(nav,button("التالي",()->{int n=reviewIndex<0?0:Math.min(cues.length-1,reviewIndex+1);focusReview(n,cards,scroll,status);}));body.addView(nav);
        dialog.setContentView(body);dialog.setOnDismissListener(d->{if(reviewDialog==dialog){reviewDialog=null;reviewIndex=-1;}});
        dialog.show();Window window=dialog.getWindow();
        if(window!=null){window.setBackgroundDrawable(new ColorDrawable(Color.TRANSPARENT));window.setLayout(Math.max(dp(240),getResources().getDisplayMetrics().widthPixels-dp(24)),Math.max(dp(200),getResources().getDisplayMetrics().heightPixels-dp(96)));}
        if(reviewIndex>=0){final int focus=reviewIndex;scroll.post(()->focusReview(focus,cards,scroll,status));}
    }
    private void focusReview(int index,List<LinearLayout> cards,ScrollView scroll,TextView status){
        if(index<0||index>=cards.size())return;
        reviewIndex=index;
        for(int i=0;i<cards.size();i++)cards.get(i).setBackground(bg(i==index?0xff143820:PANEL,i==index?GREEN:EDGE));
        status.setText("السطر "+(index+1)+" — انتقال تجريبي دون فيديو");
        scroll.smoothScrollTo(0,cards.get(index).getTop());
    }

    @Override protected void onSaveInstanceState(Bundle b){
        super.onSaveInstanceState(b);b.putStringArray("cues",cues);b.putStringArray("previous",previous);b.putString("singleSelection",selected);
        b.putBoolean("similar",similarOnly);b.putString("target",adopted());b.putInt("style",style);b.putBoolean("plain",plain.isChecked());b.putBoolean("expanded",expanded);
        b.putBoolean("reviewOpen",reviewDialog!=null&&reviewDialog.isShowing());b.putInt("reviewIndex",reviewIndex);
    }
    @Override protected void onDestroy(){if(reviewDialog!=null)reviewDialog.dismiss();super.onDestroy();}
}
