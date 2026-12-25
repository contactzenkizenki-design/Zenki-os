package com.zenki.zenkios;

import android.app.Activity;
import android.app.AlertDialog;
import android.app.WallpaperManager;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.content.pm.ResolveInfo;
import android.graphics.Color;
import android.graphics.drawable.Drawable;
import android.os.Bundle;
import android.provider.Settings;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.webkit.JavascriptInterface;
import android.webkit.WebChromeClient;
import android.webkit.WebView;
import android.webkit.WebViewClient;
import android.widget.BaseAdapter;
import android.widget.GridView;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;

public class MainActivity extends Activity {
    private WebView web;
    private final ArrayList<AppEntry> apps = new ArrayList<>();
    static class AppEntry { String label, pkg; Drawable icon; AppEntry(String l,String p,Drawable i){label=l;pkg=p;icon=i;} }

    @Override public void onCreate(Bundle b) {
        super.onCreate(b);
        getWindow().setStatusBarColor(Color.rgb(17,24,39));
        getWindow().setNavigationBarColor(Color.rgb(17,24,39));
        web = new WebView(this);
        web.setBackgroundColor(Color.rgb(22,30,48));
        web.getSettings().setJavaScriptEnabled(true);
        web.getSettings().setDomStorageEnabled(true);
        web.setWebChromeClient(new WebChromeClient());
        web.setWebViewClient(new WebViewClient());
        web.addJavascriptInterface(new Bridge(), "Zenki");
        setContentView(web);
        web.loadUrl("file:///android_asset/index.html");
        loadApps();
    }

    private void loadApps() {
        apps.clear();
        Intent intent = new Intent(Intent.ACTION_MAIN, null);
        intent.addCategory(Intent.CATEGORY_LAUNCHER);
        PackageManager pm = getPackageManager();
        List<ResolveInfo> found = pm.queryIntentActivities(intent, 0);
        for (ResolveInfo r : found) {
            String pkg = r.activityInfo.packageName;
            if (pkg.equals(getPackageName())) continue;
            apps.add(new AppEntry(r.loadLabel(pm).toString(), pkg, r.loadIcon(pm)));
        }
        Collections.sort(apps, Comparator.comparing(a -> a.label.toLowerCase()));
    }

    private String esc(String s) { return s.replace("\\", "\\\\").replace("'", "\\'").replace("\n", " "); }
    public class Bridge {
        @JavascriptInterface public String getApps() {
            StringBuilder out = new StringBuilder("[");
            for (int i=0;i<apps.size();i++) {
                AppEntry a=apps.get(i); if(i>0) out.append(',');
                out.append("{\"name\":\"").append(esc(a.label)).append("\",\"pkg\":\"").append(esc(a.pkg)).append("\"}");
            }
            return out.append(']').toString();
        }
        @JavascriptInterface public void launch(String pkg) {
            runOnUiThread(() -> { try { Intent i=getPackageManager().getLaunchIntentForPackage(pkg); if(i!=null) startActivity(i); } catch(Exception ignored){} });
        }
        @JavascriptInterface public void showApps() { runOnUiThread(() -> showAppDrawer()); }
        @JavascriptInterface public void settings() { runOnUiThread(() -> startActivity(new Intent(Settings.ACTION_SETTINGS))); }
        @JavascriptInterface public void wallpaper() { runOnUiThread(() -> { Intent i=new Intent(WallpaperManager.ACTION_CHANGE_LIVE_WALLPAPER); try { startActivity(i); } catch(Exception e) { startActivity(new Intent(WallpaperManager.ACTION_CROP_AND_SET_WALLPAPER)); } }); }
        @JavascriptInterface public void notifications() { runOnUiThread(() -> { try { Object svc=getSystemService("statusbar"); java.lang.reflect.Method m=svc.getClass().getMethod("expandNotificationsPanel"); m.invoke(svc); } catch(Exception ignored){} }); }
        @JavascriptInterface public void controlCenter() { runOnUiThread(() -> startActivity(new Intent(Settings.ACTION_SETTINGS))); }
        @JavascriptInterface public void refreshApps() { loadApps(); }
    }

    private void showAppDrawer() {
        GridView grid = new GridView(this); grid.setNumColumns(4); grid.setPadding(12,12,12,12); grid.setBackgroundColor(Color.rgb(22,30,48));
        grid.setAdapter(new BaseAdapter() {
            public int getCount(){return apps.size();} public Object getItem(int p){return apps.get(p);} public long getItemId(int p){return p;}
            public View getView(int p,View v,ViewGroup parent){
                AppEntry a=apps.get(p); LinearLayout cell=new LinearLayout(MainActivity.this); cell.setOrientation(LinearLayout.VERTICAL); cell.setGravity(Gravity.CENTER); cell.setPadding(4,12,4,12);
                ImageView icon=new ImageView(MainActivity.this); icon.setImageDrawable(a.icon); cell.addView(icon,new LinearLayout.LayoutParams(54,54));
                TextView label=new TextView(MainActivity.this); label.setText(a.label); label.setTextColor(Color.WHITE); label.setTextSize(11); label.setGravity(Gravity.CENTER); label.setMaxLines(2); cell.addView(label);
                cell.setOnClickListener(view -> { Intent i=getPackageManager().getLaunchIntentForPackage(a.pkg); if(i!=null) startActivity(i); }); return cell;
            }
        });
        new AlertDialog.Builder(this).setTitle("All apps").setView(grid).setNegativeButton("Close",null).show();
    }

    @Override public void onBackPressed() { if(web!=null) web.evaluateJavascript("goHome()",null); else super.onBackPressed(); }
}
