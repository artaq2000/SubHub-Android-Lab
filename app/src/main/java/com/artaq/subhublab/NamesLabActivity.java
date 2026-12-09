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
    private static final String[] STYLE_LABELS={"إبقاء","( )","\" \"","« »","دون"};
    private String[] cues=NamesLabModel.SAMPLE.clone(),previous;
    private String selected;
    private int style=1,reviewIndex=-1;
    private LinearLayout root,items,previewActions;
    private EditText target;
    private TextView summary,undo,allFilter,similarFilter,adoptedLabel;
    private boolean similarOnly=true,expanded=false,ready=false;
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
    String adopted(){return NamesLabModel.targetName(target.getText().toString());}
    boolean plainSelected(){return selected!=null&&NamesLabModel.candidate(selected);}
    Set<String> selection(){return selected==null||plainSelected()?Collections.emptySet():Collections.singleton(selected);}

    @Override public void onCreate(Bundle b){
        super.onCreate(b);
        if(b!=null){
            String[] old=b.getStringArray("cues");if(old!=null)cues=old;previous=b.getStringArray("previous");
            selected=b.getString("singleSelection");ArrayList<String> legacy=b.getStringArrayList("selected");
            if(selected==null&&legacy!=null&&legacy.size()==1)selected=legacy.get(0);
            similarOnly=b.getBoolean("similar",true);expanded=b.getBoolean("expanded");style=Math.max(0,Math.min(4,b.getInt("style",1)));
            reviewIndex=b.getInt("reviewIndex",-1);
        }
        LinearLayout screen=column();screen.setBackgroundColor(BACK);
        ScrollView page=new ScrollView(this);root=column();root.setPadding(dp(8),dp(6),dp(8),dp(8));root.setBackgroundColor(BACK);page.setFillViewport(true);page.addView(root);
        screen.addView(page,new LinearLayout.LayoutParams(-1,0,1));
        previewActions=row();previewActions.setPadding(dp(6),dp(5),dp(6),dp(5));previewActions.setBackground(bg(PANEL,EDGE));previewActions.setVisibility(View.GONE);
        screen.addView(previewActions,new LinearLayout.LayoutParams(-1,-2));
        setContentView(screen);
        LinearLayout top=row();TextView heading=text("فحص الأسماء — 1.16",16);heading.setTextColor(ACCENT);fill(top,heading);fill(top,button("رجوع",this::finish));root.addView(top);
        root.addView(text("١ — الاسم الصحيح",14));
        target=new EditText(this);target.setSingleLine(true);target.setTextColor(INK);target.setHintTextColor(ACCENT);target.setHint("اكتب الاسم الصحيح");target.setTextDirection(View.TEXT_DIRECTION_FIRST_STRONG);
        target.setText(b==null?"جوناثان":b.getString("target","جوناثان"));target.setBackground(bg(PANEL,EDGE));root.addView(target,new LinearLayout.LayoutParams(-1,dp(46)));
        adoptedLabel=text("",13);root.addView(adoptedLabel);
        root.addView(text("٢ — اختر الاسم المراد تصحيحه",14));
        LinearLayout filters=row();
        allFilter=button("جميع الأسماء",()->{similarOnly=false;selected=null;expanded=false;render();});similarFilter=button("المتشابهة",()->{similarOnly=true;selected=null;expanded=false;render();});
        fill(filters,allFilter);fill(filters,similarFilter);root.addView(filters);
        summary=text("",13);root.addView(summary);
        items=column();root.addView(items);
        undo=button("تراجع",()->{if(previous!=null){cues=previous;previous=null;selected=null;expanded=false;render();}});addCard(root,undo);
        addCard(root,button("استعادة عينة المختبر",()->{cues=NamesLabModel.SAMPLE.clone();previous=null;selected=null;expanded=false;render();}));
        addCard(root,button("عرض ملف الترجمة التجريبي",()->showReview(-1)));
        target.addTextChangedListener(new TextWatcher(){
            public void beforeTextChanged(CharSequence s,int start,int count,int after){}
            public void onTextChanged(CharSequence s,int start,int before,int count){if(ready){selected=null;expanded=false;render();}}
            public void afterTextChanged(Editable e){}
        });
        root.setFocusableInTouchMode(true);root.requestFocus();ready=true;render();
        if(b!=null&&b.getBoolean("reviewOpen"))root.post(()->{if(!isFinishing())showReview(reviewIndex);});
    }

    private void select(String raw){
        selected=Objects.equals(selected,raw)?null:raw;
        expanded=false;render();
    }

    private void render(){
        if(items==null)return;
        items.removeAllViews();previewActions.removeAllViews();previewActions.setVisibility(View.GONE);
        Map<String,Integer> counts=NamesLabModel.counts(cues);
        String name=adopted();
        boolean valid=NamesLabModel.candidate(name);
        adoptedLabel.setText(valid?"الاسم المعتمد: "+name:"اكتب اسماً صالحاً للمتابعة");
        adoptedLabel.setTextColor(valid?GREEN:ACCENT);
        int plainCount=valid?NamesLabModel.plainCount(cues,name):0;
        if(plainCount>0)counts.put(name,plainCount);
        if(selected!=null&&(!valid||!counts.containsKey(selected)||(similarOnly&&!NamesLabModel.related(name,NamesLabModel.name(selected))))){selected=null;expanded=false;}
        mark(allFilter,!similarOnly);mark(similarFilter,similarOnly);
        int shown=0;
        for(Map.Entry<String,Integer> e:counts.entrySet()){
            String raw=e.getKey(),candidate=NamesLabModel.name(raw);
            if(similarOnly&&(!valid||!NamesLabModel.related(name,candidate)))continue;
            shown++;
            boolean checked=Objects.equals(selected,raw);
            LinearLayout card=column();card.setPadding(dp(3),dp(2),dp(3),dp(3));card.setBackground(bg(PANEL,checked?ACCENT:EDGE));
            LinearLayout line=row();
            RadioButton cb=new RadioButton(this);cb.setButtonTintList(ColorStateList.valueOf(ACCENT));cb.setChecked(checked);cb.setEnabled(valid);
            cb.setContentDescription("تحديد "+raw);line.addView(cb,new LinearLayout.LayoutParams(dp(42),dp(44)));
            TextView label=text(raw+(NamesLabModel.compoundContains(candidate,name)?"  · اسم مركب":""),16);line.addView(label,new LinearLayout.LayoutParams(0,-2,1));
            String count=e.getValue()==1?"مرة واحدة":e.getValue()==2?"مرتان":e.getValue()+" مرات";
            TextView occurrences=text(count+(NamesLabModel.candidate(raw)?" · دون علامات":""),12);
            occurrences.setTextColor(ACCENT);line.addView(occurrences,new LinearLayout.LayoutParams(-2,-2));
            cb.setOnClickListener(v->{if(valid)select(raw);});label.setOnClickListener(v->{if(valid)select(raw);});occurrences.setOnClickListener(v->{if(valid)select(raw);});
            card.addView(line);addCard(items,card);
            if(checked){addStyle(card);addPreview(card);}
        }
        if(shown==0)items.addView(text("لا توجد اقتراحات لهذا الاسم.",14));
        summary.setText("الأسماء المعروضة: "+shown+"  •  المحددة: "+(selected==null?0:1));
        undo.setEnabled(previous!=null);undo.setAlpha(previous!=null?1f:.5f);
    }

    private void addStyle(LinearLayout parent){
        parent.addView(text("٣ — التنسيق المطلوب",13));
        LinearLayout styles=row();
        for(int i=0;i<STYLE_LABELS.length;i++){
            final int choice=i;
            TextView chip=button(STYLE_LABELS[i],()->{style=choice;render();});
            chip.setSingleLine(true);chip.setPadding(dp(2),dp(3),dp(2),dp(3));chip.setTextSize(13);
            chip.setContentDescription(new String[]{"إبقاء العلامات","أقواس","تنصيص","تنصيص عربي","دون علامات"}[i]);
            mark(chip,style==i);fill(styles,chip);
        }
        parent.addView(styles);
        TextView result=text("النتيجة: "+NamesLabModel.resultName(selected,adopted(),style),16);
        result.setTextColor(GREEN);result.setGravity(Gravity.CENTER);result.setBackground(bg(BACK,EDGE));addCard(parent,result);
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
            reviews[i]=NamesLabModel.review(cues[i],picked,name,style,plainSelected()&&style>=1&&style<=3);next[i]=reviews[i].text;
            if(!cues[i].equals(next[i]))changed.add(i);
        }
        panel.addView(text("الأسطر المتأثرة: "+changed.size(),13));
        if(changed.isEmpty()){panel.addView(text("لا توجد تغييرات.",14));return;}
        for(int index:changed){
            LinearLayout card=column();card.setPadding(dp(4),dp(3),dp(4),dp(4));card.setBackground(bg(PANEL,EDGE));
            LinearLayout header=row();TextView number=text("السطر "+(index+1),13);header.addView(number,new LinearLayout.LayoutParams(0,-2,1));
            header.addView(jumpButton(()->showReview(index)),new LinearLayout.LayoutParams(dp(48),dp(42)));card.addView(header);
            if(selected==null||!containsVariant(cues[index],selected)){TextView reason=text("مطابقة الاسم دون علامات",12);reason.setTextColor(ACCENT);card.addView(reason);}
            addComparison(card,"قبل",highlightEdits(cues[index],reviews[index],false,RED));
            addComparison(card,"بعد",highlightEdits(next[index],reviews[index],true,GREEN));
            addCard(panel,card);
        }
        // Fixed actions outside the scrolling preview. Re-render clears stale callbacks.
        final String[] source=cues;
        TextView apply=button("اعتماد ("+changed.size()+")",()->{
            if(cues!=source||!expanded||selected==null){render();return;}
            previous=cues.clone();cues=next;selected=null;expanded=false;render();
        });mark(apply,true);fill(previewActions,apply);
        fill(previewActions,button("إلغاء",()->{expanded=false;render();}));
        previewActions.setVisibility(View.VISIBLE);
    }

    private void addComparison(LinearLayout card,String label,CharSequence value){
        LinearLayout line=row();TextView tag=text(label,12);tag.setTextColor(ACCENT);
        line.addView(tag,new LinearLayout.LayoutParams(dp(42),-2));
        TextView sentence=text("",15);sentence.setPadding(dp(3),dp(4),dp(3),dp(4));sentence.setText(value);
        line.addView(sentence,new LinearLayout.LayoutParams(0,-2,1));card.addView(line);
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
            if(Objects.equals(selected,hit.raw)||NamesLabModel.related(name,hit.name))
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
        b.putBoolean("similar",similarOnly);b.putString("target",target.getText().toString());b.putInt("style",style);b.putBoolean("expanded",expanded);
        b.putBoolean("reviewOpen",reviewDialog!=null&&reviewDialog.isShowing());b.putInt("reviewIndex",reviewIndex);
    }
    @Override protected void onDestroy(){if(reviewDialog!=null)reviewDialog.dismiss();super.onDestroy();}
}
