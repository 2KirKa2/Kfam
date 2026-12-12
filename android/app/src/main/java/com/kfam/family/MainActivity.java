package com.kfam.family;
import android.Manifest;import android.app.*;import android.os.*;import android.content.*;import android.content.pm.PackageManager;import android.net.Uri;import android.webkit.*;import android.view.*;import java.io.*;import java.util.*;
public class MainActivity extends Activity {
 static final String ORIGIN="https://appassets.androidplatform.net"; static volatile boolean visible=false; WebView web; PermissionRequest pending; ValueCallback<Uri[]> chooser;
 @Override public void onCreate(Bundle b){super.onCreate(b);web=new WebView(this);setContentView(web);WebSettings s=web.getSettings();s.setJavaScriptEnabled(true);s.setDomStorageEnabled(true);s.setAllowFileAccess(false);s.setAllowContentAccess(true);s.setMixedContentMode(WebSettings.MIXED_CONTENT_NEVER_ALLOW);s.setMediaPlaybackRequiresUserGesture(false);web.addJavascriptInterface(new Bridge(),"KfamNative");
 web.setWebViewClient(new WebViewClient(){
 @Override public boolean shouldOverrideUrlLoading(WebView w,WebResourceRequest r){return !ORIGIN.equals(r.getUrl().getScheme()+"://"+r.getUrl().getHost());}
 @Override public WebResourceResponse shouldInterceptRequest(WebView w,WebResourceRequest r){Uri u=r.getUrl();if(!"https".equals(u.getScheme())||!"appassets.androidplatform.net".equals(u.getHost()))return null;String p=u.getPath();if(p==null||p.equals("/"))p="/index.html";String f=p.substring(1);if(!Arrays.asList("index.html","style.css","app.js","supabase.js","icon.svg","manifest.json","sw.js").contains(f))return new WebResourceResponse("text/plain","UTF-8",404,"Not found",Collections.emptyMap(),new ByteArrayInputStream(new byte[0]));try{String mime=f.endsWith(".js")?"application/javascript":f.endsWith(".css")?"text/css":f.endsWith(".svg")?"image/svg+xml":f.endsWith(".json")?"application/json":"text/html";return new WebResourceResponse(mime,"UTF-8",getAssets().open("web/"+f));}catch(IOException e){return null;}}
 });
 web.setWebChromeClient(new WebChromeClient(){
 @Override public void onPermissionRequest(PermissionRequest r){runOnUiThread(()->{if(!ORIGIN.equals(r.getOrigin().toString().replaceAll("/$",""))){r.deny();return;}if(pending!=null){r.deny();return;}ArrayList<String> need=new ArrayList<>();for(String x:r.getResources()){String perm=PermissionRequest.RESOURCE_AUDIO_CAPTURE.equals(x)?Manifest.permission.RECORD_AUDIO:PermissionRequest.RESOURCE_VIDEO_CAPTURE.equals(x)?Manifest.permission.CAMERA:null;if(perm==null){r.deny();return;}if(checkSelfPermission(perm)!=PackageManager.PERMISSION_GRANTED)need.add(perm);}if(need.isEmpty())r.grant(r.getResources());else{pending=r;requestPermissions(need.toArray(new String[0]),42);}});}
 @Override public void onPermissionRequestCanceled(PermissionRequest r){if(pending==r)pending=null;}
 @Override public boolean onShowFileChooser(WebView w,ValueCallback<Uri[]> cb,FileChooserParams p){if(chooser!=null)chooser.onReceiveValue(null);chooser=cb;Intent i=new Intent(Intent.ACTION_OPEN_DOCUMENT);i.setType("image/*");i.addCategory(Intent.CATEGORY_OPENABLE);try{startActivityForResult(i,43);return true;}catch(Exception e){chooser=null;cb.onReceiveValue(null);return true;}}
 });web.loadUrl(ORIGIN+"/index.html");if(Build.VERSION.SDK_INT>=33&&checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS)!=PackageManager.PERMISSION_GRANTED)requestPermissions(new String[]{Manifest.permission.POST_NOTIFICATIONS},44);
 }
 @Override public void onRequestPermissionsResult(int r,String[] p,int[] g){super.onRequestPermissionsResult(r,p,g);if(r==42&&pending!=null){PermissionRequest x=pending;pending=null;boolean ok=g.length>0;for(int z:g)ok&=z==PackageManager.PERMISSION_GRANTED;if(ok)x.grant(x.getResources());else x.deny();}}
 @Override protected void onActivityResult(int r,int c,Intent d){super.onActivityResult(r,c,d);if(r==43&&chooser!=null){chooser.onReceiveValue(c==RESULT_OK&&d!=null&&d.getData()!=null?new Uri[]{d.getData()}:null);chooser=null;}}
 @Override protected void onResume(){super.onResume();visible=true;if(web!=null)web.evaluateJavascript("window.dispatchEvent(new Event('kfam-resume'))",null);}
 @Override protected void onPause(){visible=false;super.onPause();}
 @Override protected void onNewIntent(Intent i){super.onNewIntent(i);setIntent(i);if(web!=null)web.evaluateJavascript("window.dispatchEvent(new Event('kfam-resume'))",null);}
 @Override public void onBackPressed(){web.evaluateJavascript("document.getElementById('back').hidden ? false : (document.getElementById('back').click(),true)",r->{if(!"true".equals(r))moveTaskToBack(true);});}
 class Bridge {
 @JavascriptInterface public void session(String token,String uid){if(token==null||token.length()>8192||uid==null||!uid.matches("[0-9a-fA-F-]{36}"))return;runOnUiThread(()->{NotifyService.token=token;NotifyService.uid=uid;if(visible){try{startForegroundService(new Intent(MainActivity.this,NotifyService.class));}catch(Exception e){}}});}
 @JavascriptInterface public void stop(){runOnUiThread(()->{NotifyService.token=null;NotifyService.uid=null;stopService(new Intent(MainActivity.this,NotifyService.class));});}
 }
}
