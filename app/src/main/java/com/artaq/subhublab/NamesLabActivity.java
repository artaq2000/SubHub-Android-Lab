package com.artaq.subhublab;

import android.app.*;
import android.os.Bundle;
import android.graphics.Color;
import android.graphics.drawable.GradientDrawable;
import android.view.*;
import android.widget.*;
import java.util.*;

public final class NamesLabActivity extends Activity {
    private static final int BACK=0xff111922,PANEL=0xff192737,CHIP=0xff233448,EDGE=0xff42536a,INK=0xffe8eff8,ACTIVE=0xff155e63,ACCENT=0xff83cbd3;
    private String[] cues=NamesLabModel.SAMPLE.clone(),previous;
    private final Set<String> selected=new LinkedHashSet<>();
    private LinearLayout root,items;
    private EditText target;
    private Spinner styles;
    private CheckBox plain;
    private TextView summary;
    private boolean similarOnly=false;
    int dp(int x){return Math.round(x*getResources().getDisplayMetrics().density);}
    GradientDrawable bg(int c,int e){GradientDrawable d=new GradientDrawable();d.setColor(c);d.setStroke(dp(1),e);d.setCornerRadius(dp(9));return d;}
    TextView text(String s,int size){TextView t=new TextView(this);t.setText(s);t.setTextSize(size);t.setTextColor(INK);t.setGravity(Gravity.RIGHT|Gravity.CENTER_VERTICAL);t.setPadding(dp(8),dp(5),dp(8),dp(5));return t;}
    TextView button(String s,Runnable action){TextView t=text(s,14);t.setGravity(Gravity.CENTER);t.setBackground(bg(CHIP,EDGE));t.setOnClickListener(v->action.run());return t;}
    LinearLayout row(){LinearLayout l=new LinearLayout(this);l.setOrientation(LinearLayout.HORIZONTAL);l.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);return l;}
    void fill(LinearLayout r,View v){LinearLayout.LayoutParams p=new LinearLayout.LayoutParams(0,dp(42),1);p.setMargins(dp(2),dp(2),dp(2),dp(2));r.addView(v,p);}
    @Override public void onCreate(Bundle b){
        super.onCreate(b);
        if(b!=null){String[] old=b.getStringArray("cues");if(old!=null)cues=old;previous=b.getStringArray("previous");ArrayList<String> checked=b.getStringArrayList("selected");if(checked!=null)selected.addAll(checked);similarOnly=b.getBoolean("similar");}
        ScrollView page=new ScrollView(this);root=new LinearLayout(this);root.setOrientation(LinearLayout.VERTICAL);root.setPadding(dp(8),dp(6),dp(8),dp(8));root.setBackgroundColor(BACK);page.setFillViewport(true);page.addView(root);setContentView(page);
        LinearLayout top=row();fill(top,button("فحص الأسماء — 1.13",()->{}));fill(top,button("رجوع",this::finish));root.addView(top);
        root.addView(text("الأسماء المحتملة بين الأقواس والتنصيص؛ التشابه ليس خطأً مؤكداً.",13));
        target=new EditText(this);target.setSingleLine(true);target.setTextColor(INK);target.setHintTextColor(ACCENT);target.setHint("الاسم المعتمد");target.setTextDirection(View.TEXT_DIRECTION_FIRST_STRONG);
        target.setText(b==null?"جوناثان":b.getString("target","جوناثان"));target.setBackground(bg(PANEL,EDGE));root.addView(target,new LinearLayout.LayoutParams(-1,dp(46)));
        LinearLayout filters=row();fill(filters,button("جميع الأسماء",()->{similarOnly=false;render();}));fill(filters,button("المتشابهة",()->{similarOnly=true;render();}));root.addView(filters);
        summary=text("",13);root.addView(summary);
        items=new LinearLayout(this);items.setOrientation(LinearLayout.VERTICAL);root.addView(items);
        root.addView(text("تنسيق الاسم بعد التوحيد",14));styles=new Spinner(this);
        ArrayAdapter<String> options=new ArrayAdapter<>(this,android.R.layout.simple_spinner_dropdown_item,new String[]{"المحافظة على العلامات","(أقواس)","\"تنصيص\"","«تنصيص عربي»","دون علامات"});
        styles.setAdapter(options);styles.setSelection(b==null?1:b.getInt("style",1));root.addView(styles,new LinearLayout.LayoutParams(-1,dp(44)));
        plain=new CheckBox(this);plain.setText("ابحث أيضاً عن الاسم المعتمد دون علامات");plain.setTextColor(INK);plain.setChecked(b!=null&&b.getBoolean("plain"));root.addView(plain);
        LinearLayout actions=row();fill(actions,button("معاينة التصحيح",this::preview));fill(actions,button("تراجع",()->{if(previous!=null){cues=previous;previous=null;selected.clear();render();}}));root.addView(actions);
        root.addView(button("استعادة عينة المختبر",()->{cues=NamesLabModel.SAMPLE.clone();previous=null;selected.clear();render();}),new LinearLayout.LayoutParams(-1,dp(42)));
        root.addView(button("عرض ملف الترجمة التجريبي",()->new AlertDialog.Builder(this).setTitle("الأسطر").setMessage(String.join("\n\n",cues)).setPositiveButton("إغلاق",null).show()),new LinearLayout.LayoutParams(-1,dp(42)));
        root.setFocusableInTouchMode(true);root.requestFocus();render();
    }
    private void render(){
        if(items==null)return;items.removeAllViews();Map<String,Integer> counts=NamesLabModel.counts(cues);selected.retainAll(counts.keySet());
        String adopted=target.getText().toString().trim();int shown=0;
        for(Map.Entry<String,Integer> e:counts.entrySet()){
            String raw=e.getKey(),name=NamesLabModel.name(raw);if(similarOnly&&!NamesLabModel.similar(adopted,name))continue;shown++;
            LinearLayout line=row();line.setBackground(bg(PANEL,EDGE));
            CheckBox cb=new CheckBox(this);cb.setButtonTintList(android.content.res.ColorStateList.valueOf(ACCENT));cb.setChecked(selected.contains(raw));line.addView(cb,new LinearLayout.LayoutParams(dp(42),dp(44)));
            TextView label=text(raw+"  •  "+e.getValue()+" مرة",16);label.setTextDirection(View.TEXT_DIRECTION_FIRST_STRONG);line.addView(label,new LinearLayout.LayoutParams(0,dp(44),1));
            TextView adopt=button("اعتماد",()->{target.setText(name);selected.add(raw);render();});line.addView(adopt,new LinearLayout.LayoutParams(dp(66),dp(40)));
            cb.setOnCheckedChangeListener((v,on)->{if(on)selected.add(raw);else selected.remove(raw);updateSummary();});
            label.setOnClickListener(v->cb.setChecked(!cb.isChecked()));
            LinearLayout.LayoutParams p=new LinearLayout.LayoutParams(-1,-2);p.bottomMargin=dp(4);items.addView(line,p);
        }
        if(shown==0)items.addView(text("لا توجد اقتراحات لهذا الاسم.",14));updateSummary();
    }
    private void updateSummary(){summary.setText("الصيغ المكتشفة: "+NamesLabModel.counts(cues).size()+"  •  المحددة: "+selected.size());}
    private void preview(){
        String name=target.getText().toString().trim();if(!NamesLabModel.candidate(name)){Toast.makeText(this,"اكتب اسماً صالحاً",Toast.LENGTH_SHORT).show();return;}
        int style=styles.getSelectedItemPosition();
        if(plain.isChecked()&&(style==0||style==4)){Toast.makeText(this,"اختر تنسيقاً بعلامات للبحث عن الأسماء دون علامات",Toast.LENGTH_LONG).show();return;}
        if(selected.isEmpty()&&!plain.isChecked()){Toast.makeText(this,"حدد الصيغ المراد توحيدها أولاً",Toast.LENGTH_SHORT).show();return;}
        String[] next=cues.clone();StringBuilder diff=new StringBuilder();int n=0;
        for(int i=0;i<cues.length;i++){
            next[i]=NamesLabModel.replace(cues[i],selected,name,style,plain.isChecked());
            if(!cues[i].equals(next[i])){n++;diff.append("السطر ").append(i+1).append("\nقبل: ").append(cues[i]).append("\nبعد: ").append(next[i]).append("\n\n");}
        }
        if(n==0){Toast.makeText(this,"لا توجد تغييرات",Toast.LENGTH_SHORT).show();return;}
        new AlertDialog.Builder(this).setTitle("معاينة "+n+" أسطر").setMessage(diff.toString()).setNegativeButton("إلغاء",null)
            .setPositiveButton("اعتماد التغييرات",(d,k)->{previous=cues.clone();cues=next;selected.clear();render();Toast.makeText(this,"تم التوحيد في عينة المختبر فقط",Toast.LENGTH_SHORT).show();}).show();
    }
    @Override protected void onSaveInstanceState(Bundle b){
        super.onSaveInstanceState(b);b.putStringArray("cues",cues);b.putStringArray("previous",previous);b.putStringArrayList("selected",new ArrayList<>(selected));
        b.putBoolean("similar",similarOnly);b.putString("target",target.getText().toString());b.putInt("style",styles.getSelectedItemPosition());b.putBoolean("plain",plain.isChecked());
    }
}
