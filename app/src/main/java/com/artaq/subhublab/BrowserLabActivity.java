package com.artaq.subhublab;

import android.app.Activity;
import android.app.AlertDialog;
import android.graphics.Color;
import android.net.Uri;
import android.os.Bundle;
import android.os.Message;
import android.text.InputType;
import android.view.Gravity;
import android.view.View;
import android.view.inputmethod.EditorInfo;
import android.view.inputmethod.InputMethodManager;
import android.webkit.CookieManager;
import android.webkit.WebChromeClient;
import android.webkit.WebResourceError;
import android.webkit.WebResourceRequest;
import android.webkit.WebSettings;
import android.webkit.WebView;
import android.webkit.WebViewClient;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;
import org.json.JSONArray;

/** Isolated, ordinary HTTPS WebView. No production integrations or injected
 * click, search, scroll, media capture, sandbox, or player scripts. */
public final class BrowserLabActivity extends Activity {
    private WebView web;
    private EditText address;
    private TextView status;
    private int blockedWindows;
    private String currentHost="";
    private AlertDialog navigationPrompt;
    private boolean destroyed;
    private int pageGeneration;
    private boolean pageLoading;
    private boolean pageFailed;
    private int blockedNavigations;
    private int diagnosisGeneration;
    private int resourceNotices, resourceErrors, httpErrors;
    private boolean diagnosticSample;
    private String chosenLabel="", chosenPage="";
    private int dp(float n){return Math.round(n*getResources().getDisplayMetrics().density);}
    private Button button(String label,Runnable action){
        Button b=new Button(this);b.setText(label);b.setAllCaps(false);b.setTextSize(13);
        b.setMinWidth(0);b.setMinimumWidth(0);b.setPadding(dp(6),0,dp(6),0);
        b.setOnClickListener(v->action.run());return b;
    }
    private LinearLayout row(){
        LinearLayout r=new LinearLayout(this);r.setOrientation(LinearLayout.HORIZONTAL);
        r.setGravity(Gravity.CENTER_VERTICAL);return r;
    }
    @Override public void onCreate(Bundle saved){
        super.onCreate(saved);
        LinearLayout root=new LinearLayout(this);root.setOrientation(LinearLayout.VERTICAL);
        root.setBackgroundColor(0xff111922);root.setPadding(dp(4),dp(3),dp(4),dp(3));
        setContentView(root);
        LinearLayout bar=row();root.addView(bar);
        address=new EditText(this);address.setSingleLine(true);address.setTextSize(14);
        address.setHint("https://...");address.setLayoutDirection(View.LAYOUT_DIRECTION_LTR);
        address.setInputType(InputType.TYPE_CLASS_TEXT|InputType.TYPE_TEXT_VARIATION_URI);
        address.setImeOptions(EditorInfo.IME_ACTION_GO);
        bar.addView(address,new LinearLayout.LayoutParams(0,dp(48),1));
        bar.addView(button("فتح",this::openAddress),new LinearLayout.LayoutParams(-2,dp(48)));
        address.setOnEditorActionListener((v,id,event)->{
            if(id==EditorInfo.IME_ACTION_GO){openAddress();return true;}return false;
        });
        LinearLayout controls=row();root.addView(controls);
        for(Button b:new Button[]{button("رجوع",this::backPage),button("تحديث",()->{if(web!=null)web.reload();}),button("فحص الأزرار",this::inspectButtons),button("إغلاق",this::finish)})
            controls.addView(b,new LinearLayout.LayoutParams(0,dp(42),1));
        LinearLayout bookmarks=row();root.addView(bookmarks);
        for(Button b:new Button[]{button("حفظ الصفحة",this::savePage),button("المحفوظات",this::savedPages),button("فحص التشغيل",this::inspectPlayback)})
            bookmarks.addView(b,new LinearLayout.LayoutParams(0,dp(42),1));
        LinearLayout samples=row();root.addView(samples);
        for(Button b:new Button[]{button("فيديو المتصفح",this::openDiagnosticSample),button("اختبار مشغّل التطبيق",()->startActivity(new android.content.Intent(this,NativePlaybackLabActivity.class)))})
            samples.addView(b,new LinearLayout.LayoutParams(0,dp(42),1));
        status=new TextView(this);status.setTextColor(0xff9bd6d8);status.setTextSize(12);
        status.setGravity(Gravity.END);status.setPadding(dp(6),dp(4),dp(6),dp(4));
        root.addView(status,new LinearLayout.LayoutParams(-1,-2));
        web=new WebView(this);web.setBackgroundColor(Color.BLACK);
        root.addView(web,new LinearLayout.LayoutParams(-1,0,1));
        WebSettings s=web.getSettings();
        s.setJavaScriptEnabled(true);s.setDomStorageEnabled(true);
        s.setAllowFileAccess(false);s.setAllowContentAccess(false);
        s.setMixedContentMode(WebSettings.MIXED_CONTENT_NEVER_ALLOW);
        s.setMediaPlaybackRequiresUserGesture(true);
        s.setSupportMultipleWindows(true);s.setJavaScriptCanOpenWindowsAutomatically(false);
        CookieManager.getInstance().setAcceptThirdPartyCookies(web,true);
        web.setWebChromeClient(new WebChromeClient(){
            @Override public boolean onCreateWindow(WebView view,boolean dialog,boolean gesture,Message result){
                blockedWindows++;notice("مُنعت نافذة إضافية ("+blockedWindows+")");return false;
            }
        });
        web.setWebViewClient(new WebViewClient(){
            @Override public boolean shouldOverrideUrlLoading(WebView v,WebResourceRequest req){
                Uri u=req.getUrl();
                if(!req.isForMainFrame())return false;
                if(!valid(u)){blockedNavigations++;notice("تم منع رابط غير HTTPS");return true;}
                if(sameHost(currentHost,u.getHost()))return false;
                // The operator decides whether a cross-site top-level navigation is intended.
                if(req.hasGesture()){
                    if(navigationPrompt!=null)navigationPrompt.dismiss();
                    navigationPrompt=new AlertDialog.Builder(BrowserLabActivity.this)
                        .setTitle("فتح موقع آخر؟").setMessage(u.getHost())
                        .setNegativeButton("إلغاء",null).setPositiveButton("فتح",(d,w)->load(u)).create();
                    navigationPrompt.show();
                }else {blockedNavigations++;notice("تم منع انتقال تلقائي إلى موقع آخر");}
                return true;
            }
            @Override public void onPageStarted(WebView v,String url,android.graphics.Bitmap icon){
                pageGeneration++;pageLoading=true;pageFailed=false;chosenLabel="";chosenPage="";
                resourceNotices=0;resourceErrors=0;httpErrors=0;
            }
            @Override public void onPageFinished(WebView v,String url){
                if(destroyed||v!=web||!url.equals(v.getUrl()))return;
                pageLoading=false;address.setText(url);
                if(!pageFailed)notice("الصفحة جاهزة — النوافذ الممنوعة: "+blockedWindows);
            }
            // Aggregate callbacks only, no request addresses, headers or response bodies.
            @Override public void onLoadResource(WebView v,String ignored){
                if(!destroyed&&v==web&&resourceNotices<Integer.MAX_VALUE)resourceNotices++;
            }
            @Override public void onReceivedHttpError(WebView v,WebResourceRequest req,android.webkit.WebResourceResponse response){
                if(!destroyed&&v==web&&httpErrors<Integer.MAX_VALUE)httpErrors++;
            }
            @Override public void onReceivedError(WebView v,WebResourceRequest req,WebResourceError err){
                if(!destroyed&&v==web&&resourceErrors<Integer.MAX_VALUE)resourceErrors++;
                if(req.isForMainFrame()&&v==web){pageFailed=true;pageLoading=false;notice("تعذر فتح الصفحة: "+err.getDescription());}
            }
        });
        String previous=getPreferences(MODE_PRIVATE).getString("address","");
        address.setText(previous);notice("ألصق عنوان HTTPS ثم اضغط فتح");
        if(saved!=null){
            currentHost=saved.getString("host","");
            diagnosticSample=saved.getBoolean("sample",false);
            blockedWindows=saved.getInt("blocked",0);blockedNavigations=saved.getInt("blockedNav",0);
            if(web.restoreState(saved)!=null&&web.getUrl()!=null)address.setText(web.getUrl());
        }
    }
    private void notice(String text){if(!destroyed)status.setText(text);}
    static boolean valid(Uri u){return u!=null&&"https".equalsIgnoreCase(u.getScheme())&&u.getHost()!=null&&!u.getHost().isEmpty()&&u.getUserInfo()==null;}
    static boolean sameHost(String a,String b){
        if(a==null||b==null)return false;
        if(a.startsWith("www."))a=a.substring(4);
        if(b.startsWith("www."))b=b.substring(4);
        return a.equalsIgnoreCase(b);
    }
    private void openAddress(){
        String raw=address.getText().toString().trim();
        if(raw.isEmpty())return;
        if(!raw.contains("://"))raw="https://"+raw;
        Uri u=Uri.parse(raw);
        if(!valid(u)){notice("أدخل عنوان HTTPS صالحاً");return;}
        ((InputMethodManager)getSystemService(INPUT_METHOD_SERVICE)).hideSoftInputFromWindow(address.getWindowToken(),0);
        address.clearFocus();load(u);
    }
    private void load(Uri u){
        if(destroyed||web==null||!valid(u))return;
        diagnosticSample=false;currentHost=u.getHost();address.setText(u.toString());
        getPreferences(MODE_PRIVATE).edit().putString("address",u.toString()).apply();
        notice("جارٍ فتح الصفحة");web.loadUrl(u.toString());
    }
    private String readDiagnosticAsset(String name) throws java.io.IOException {
        try(java.io.InputStream in=getAssets().open(name)){
            java.io.ByteArrayOutputStream bytes=new java.io.ByteArrayOutputStream();
            byte[] buffer=new byte[4096];int n;
            while((n=in.read(buffer))!=-1)bytes.write(buffer,0,n);
            return bytes.toString("UTF-8");
        }
    }
    private void openDiagnosticSample(){
        if(destroyed||web==null)return;
        // Self-contained synthetic animation, never downloads a video.
        diagnosticSample=true;currentHost="lab.invalid";address.setText("https://lab.invalid/watch/sample");notice("عينة محلية للمتصفح");
        web.loadDataWithBaseURL("https://lab.invalid/watch/sample",
            "<!doctype html><html><meta name='viewport' content='width=device-width,initial-scale=1'><body style='background:#101820;color:white;font-family:sans-serif'><h3>Local playback test</h3><canvas id='c' width='320' height='180' style='display:none'></canvas><video id='v' muted playsinline controls style='width:100%;background:black'></video><p><button id='go'>Play test animation</button></p><p id='msg'>Generated locally; no remote media.</p><script>const c=document.getElementById('c'),v=document.getElementById('v'),g=c.getContext('2d');let n=0;function draw(){g.fillStyle='#16324a';g.fillRect(0,0,320,180);g.fillStyle='#40cfad';g.fillRect(n++%280,70,40,40);requestAnimationFrame(draw)}draw();document.getElementById('go').onclick=async()=>{try{if(!v.srcObject)v.srcObject=c.captureStream(15);await v.play();}catch(e){document.getElementById('msg').textContent='Sample unavailable on this WebView';}};</script></body></html>",
            "text/html","UTF-8",null);
    }
    // One user-initiated snapshot, no polling, no injection of click handlers.
    private void inspectPlayback(){
        if(web==null||web.getUrl()==null){notice("افتح صفحة أولاً");return;}
        final String page=web.getUrl();final int generation=pageGeneration,request=++diagnosisGeneration;
        final String source;
        try{source=readDiagnosticAsset("browser_lab_status.js");}
        catch(java.io.IOException e){notice("تعذر تحميل الفحص");return;}
        web.evaluateJavascript(source,raw->{
            if(destroyed||web==null||request!=diagnosisGeneration||generation!=pageGeneration||!page.equals(web.getUrl()))return;
            try{
                org.json.JSONObject info=new org.json.JSONObject(raw);
                org.json.JSONObject media=info.getJSONObject("media");
                String kind=info.optString("kind");
                String phase="catalog".equals(kind)?"الرئيسية أو قائمة تصفح":"detail".equals(kind)?"صفحة تفاصيل":"نوع غير محدد";
                StringBuilder report=new StringBuilder();
                report.append("نوع الصفحة: ").append(phase).append('\n');
                report.append("تحميل الصفحة: ").append(pageFailed?"خطأ":pageLoading?"جارٍ التحميل":"complete".equals(info.optString("ready"))?"اكتمل":"لم يكتمل").append('\n');
                report.append("النوافذ الإضافية الممنوعة: ").append(blockedWindows).append('\n');
                report.append("الانتقالات التلقائية الممنوعة: ").append(blockedNavigations).append('\n');
                report.append("إشعارات تحميل الموارد: ").append(resourceNotices).append('\n');
                report.append("أخطاء تحميل الموارد: ").append(resourceErrors).append('\n');
                report.append("استجابات HTTP غير الناجحة: ").append(httpErrors).append('\n');
                report.append("عناصر الفيديو في الصفحة: ").append(media.optInt("total")).append('\n');
                if(media.optInt("total")==0&&info.optInt("frames")>0){
                    report.append("إطارات مضمّنة موجودة؛ حالة تشغيلها غير معروفة.").append('\n');
                }else{
                report.append("تشغيل محتمل: ").append(media.optInt("active")).append('\n');
                report.append("متوقف مؤقتاً: ").append(media.optInt("paused")).append('\n');
                report.append("تحميل أو انتظار بيانات: ").append(media.optInt("loading")).append('\n');
                report.append("أخطاء الفيديو: ").append(media.optInt("error")).append('\n');
                report.append("انتهى: ").append(media.optInt("ended")).append('\n');
                }
                report.append("إطارات مضمّنة ظاهرة: ").append(info.optInt("frames")).append('\n');
                report.append("العدادات تخص جميع الموارد المرصودة، وليست دليلاً على وصول بث الفيديو. الحالة لقطة لحظية ولا تفحص محتوى الإطارات الخارجية.");
                new AlertDialog.Builder(this).setTitle("تشخيص التشغيل").setMessage(report.toString())
                    .setPositiveButton("إغلاق",null).show();
            }catch(Exception e){notice("تعذر قراءة حالة الصفحة");}
        });
    }

    // Read-only diagnostic: explicitly named controls only. Never follow,
    // activate, resolve, or export links. Navigation menus are not candidates.
    private void inspectButtons(){
        if(web==null||web.getUrl()==null){notice("افتح صفحة أولاً");return;}
        final String page=web.getUrl();
        final int generation=pageGeneration;
        final String source;
        try(java.io.InputStream in=getAssets().open("browser_lab_inspect.js")){
            java.io.ByteArrayOutputStream bytes=new java.io.ByteArrayOutputStream();
            byte[] buffer=new byte[4096];int n;
            while((n=in.read(buffer))!=-1)bytes.write(buffer,0,n);
            source=bytes.toString("UTF-8");
        }catch(java.io.IOException e){notice("تعذر تحميل الفحص");return;}
        web.evaluateJavascript(source,raw->{
            if(destroyed||web==null||generation!=pageGeneration||!page.equals(web.getUrl()))return;
            try{
                JSONArray arr=new JSONArray(raw);
                if(arr.length()==0){
                    new AlertDialog.Builder(this).setTitle("فحص الأزرار")
                        .setMessage("لم أجد أزراراً مؤكدة. استخدم الصفحة مباشرةً.")
                        .setPositiveButton("إغلاق",null).show();return;
                }
                String[] items=new String[arr.length()];
                for(int i=0;i<arr.length();i++)items[i]=arr.getString(i);
                new AlertDialog.Builder(this).setTitle("عناصر واضحة — اختر اسماً فقط")
                    .setItems(items,(dialog,which)->{
                        if(destroyed||web==null||generation!=pageGeneration||!page.equals(web.getUrl()))return;
                        chosenLabel=items[which];chosenPage=page;
                        notice("الاسم المختار: "+chosenLabel+" — استخدم الصفحة يدوياً");
                    }).setNegativeButton("إغلاق",null).show();
            }catch(Exception ex){notice("تعذر قراءة الأزرار");}
        });
    }
    // Local ordinary bookmarks, not video or iframe URLs. No extraction or automatic clicks.
    private JSONArray bookmarks(){
        try{return new JSONArray(getPreferences(MODE_PRIVATE).getString("bookmarks","[]"));}
        catch(Exception ignored){return new JSONArray();}
    }
    private void savePage(){
        if(diagnosticSample){notice("العينة محلية ولا تحتاج إلى حفظ");return;}
        if(web==null||web.getUrl()==null||!valid(Uri.parse(web.getUrl()))){notice("افتح صفحة أولاً");return;}
        final String page=web.getUrl();final int generation=pageGeneration;
        EditText name=new EditText(this);name.setSingleLine(true);
        name.setFilters(new android.text.InputFilter[]{new android.text.InputFilter.LengthFilter(120)});
        name.setText(page.equals(chosenPage)&&!chosenLabel.isEmpty()?chosenLabel:web.getTitle());
        new AlertDialog.Builder(this).setTitle("حفظ عنوان الصفحة محلياً").setView(name)
            .setMessage("يحفظ عنوان الصفحة فقط، وليس رابط الفيديو.")
            .setNegativeButton("إلغاء",null).setPositiveButton("حفظ",(d,w)->{
                if(destroyed||web==null||generation!=pageGeneration||!page.equals(web.getUrl())){notice("تغيرت الصفحة، أعد المحاولة");return;}
                String label=name.getText().toString().trim();if(label.isEmpty())label="صفحة محفوظة";
                try{
                    JSONArray old=bookmarks(),next=new JSONArray();
                    org.json.JSONObject entry=new org.json.JSONObject();entry.put("title",label);entry.put("url",page);next.put(entry);
                    for(int i=0;i<old.length()&&next.length()<40;i++){
                        org.json.JSONObject obj=old.optJSONObject(i);
                        if(obj!=null&&!(page.equals(obj.optString("url"))&&label.equals(obj.optString("title"))))next.put(obj);
                    }
                    getPreferences(MODE_PRIVATE).edit().putString("bookmarks",next.toString()).apply();
                    notice("تم حفظ عنوان الصفحة");
                }catch(Exception e){notice("تعذر الحفظ");}
            }).show();
    }
    private void savedPages(){
        JSONArray data=bookmarks();java.util.ArrayList<String> names=new java.util.ArrayList<>(),urls=new java.util.ArrayList<>();
        for(int i=0;i<data.length();i++){
            org.json.JSONObject obj=data.optJSONObject(i);if(obj==null)continue;
            String url=obj.optString("url");if(!valid(Uri.parse(url)))continue;
            names.add(obj.optString("title","صفحة محفوظة")+"\n"+Uri.parse(url).getHost());urls.add(url);
        }
        if(names.isEmpty()){notice("لا توجد صفحات محفوظة");return;}
        new AlertDialog.Builder(this).setTitle("الصفحات المحفوظة")
            .setItems(names.toArray(new String[0]),(d,w)->load(Uri.parse(urls.get(w))))
            .setNegativeButton("إغلاق",null).show();
    }

    private void backPage(){
        if(web!=null&&web.canGoBack()){
            diagnosticSample=false;
            android.webkit.WebBackForwardList history=web.copyBackForwardList();
            int n=history.getCurrentIndex();
            if(n>0){String u=history.getItemAtIndex(n-1).getUrl();Uri uri=Uri.parse(u);if(valid(uri))currentHost=uri.getHost();}
            web.goBack();
        }else finish();
    }
    @Override public void onBackPressed(){backPage();}
    @Override protected void onSaveInstanceState(Bundle out){
        super.onSaveInstanceState(out);out.putString("host",currentHost);out.putInt("blocked",blockedWindows);out.putInt("blockedNav",blockedNavigations);out.putBoolean("sample",diagnosticSample);
        if(web!=null)web.saveState(out);
    }
    @Override protected void onPause(){if(web!=null)web.onPause();super.onPause();}
    @Override protected void onResume(){super.onResume();if(web!=null)web.onResume();}
    @Override protected void onDestroy(){
        destroyed=true;if(navigationPrompt!=null)navigationPrompt.dismiss();
        if(web!=null){web.stopLoading();android.view.ViewParent parent=web.getParent();
            if(parent instanceof android.view.ViewGroup)((android.view.ViewGroup)parent).removeView(web);
            web.destroy();web=null;}
        super.onDestroy();
    }
}
