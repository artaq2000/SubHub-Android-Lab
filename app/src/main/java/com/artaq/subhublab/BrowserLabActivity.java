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
                if(!valid(u)){notice("تم منع رابط غير HTTPS");return true;}
                if(sameHost(currentHost,u.getHost()))return false;
                // The operator decides whether a cross-site top-level navigation is intended.
                if(req.hasGesture()){
                    if(navigationPrompt!=null)navigationPrompt.dismiss();
                    navigationPrompt=new AlertDialog.Builder(BrowserLabActivity.this)
                        .setTitle("فتح موقع آخر؟").setMessage(u.getHost())
                        .setNegativeButton("إلغاء",null).setPositiveButton("فتح",(d,w)->load(u)).create();
                    navigationPrompt.show();
                }else notice("تم منع انتقال تلقائي إلى موقع آخر");
                return true;
            }
            @Override public void onPageFinished(WebView v,String url){
                if(destroyed||v!=web||!url.equals(v.getUrl()))return;
                address.setText(url);notice("الصفحة جاهزة — النوافذ الممنوعة: "+blockedWindows);
            }
            @Override public void onReceivedError(WebView v,WebResourceRequest req,WebResourceError err){
                if(req.isForMainFrame())notice("تعذر فتح الصفحة: "+err.getDescription());
            }
        });
        String previous=getPreferences(MODE_PRIVATE).getString("address","");
        address.setText(previous);notice("ألصق عنوان HTTPS ثم اضغط فتح");
        if(saved!=null){
            currentHost=saved.getString("host","");
            blockedWindows=saved.getInt("blocked",0);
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
        currentHost=u.getHost();address.setText(u.toString());
        getPreferences(MODE_PRIVATE).edit().putString("address",u.toString()).apply();
        notice("جارٍ فتح الصفحة");web.loadUrl(u.toString());
    }
    // Read-only diagnostic: explicitly named controls only. Never follow,
    // activate, resolve, or export links. Navigation menus are not candidates.
    private void inspectButtons(){
        if(web==null||web.getUrl()==null){notice("افتح صفحة أولاً");return;}
        final String page=web.getUrl();
        web.evaluateJavascript("(function(){var out=[],seen=new Set();document.querySelectorAll('button,[role=button],[data-server]').forEach(function(e){if(e.closest('nav,header,footer,[role=navigation]'))return;var r=e.getBoundingClientRect(),s=getComputedStyle(e);if(!r.width||!r.height||s.visibility==='hidden'||s.display==='none')return;var t=String(e.innerText||e.getAttribute('aria-label')||'').replace(/\\s+/g,' ').trim();if(!t||t.length>120||(!e.hasAttribute('data-server')&&!/^(?:\\d{1,3}\\s+)?(?:server\\s+\\d{1,3}\\b|vip server\\b)/i.test(t)))return;if(!seen.has(t)&&out.length<50){seen.add(t);out.push(t);}});return out;})()",raw->{
            if(destroyed||web==null||!page.equals(web.getUrl()))return;
            try{
                JSONArray arr=new JSONArray(raw);StringBuilder b=new StringBuilder();
                for(int i=0;i<arr.length();i++)b.append(i==0?"":"\n").append(arr.getString(i));
                new AlertDialog.Builder(this).setTitle("عناصر واضحة في الصفحة")
                    .setMessage(arr.length()==0?"لم أجد أزراراً مؤكدة. استخدم الصفحة مباشرةً.":b.toString())
                    .setPositiveButton("إغلاق",null).show();
            }catch(Exception ex){notice("تعذر قراءة الأزرار");}
        });
    }
    private void backPage(){
        if(web!=null&&web.canGoBack()){
            android.webkit.WebBackForwardList history=web.copyBackForwardList();
            int n=history.getCurrentIndex();
            if(n>0){String u=history.getItemAtIndex(n-1).getUrl();Uri uri=Uri.parse(u);if(valid(uri))currentHost=uri.getHost();}
            web.goBack();
        }else finish();
    }
    @Override public void onBackPressed(){backPage();}
    @Override protected void onSaveInstanceState(Bundle out){
        super.onSaveInstanceState(out);out.putString("host",currentHost);out.putInt("blocked",blockedWindows);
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
