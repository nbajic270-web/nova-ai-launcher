
package com.novaai.launcher;

import android.app.Activity;
import android.os.Bundle;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.pm.ResolveInfo;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.BitmapFactory;
import android.graphics.drawable.GradientDrawable;
import android.graphics.drawable.BitmapDrawable;
import android.net.Uri;
import android.view.Gravity;
import android.view.View;
import android.view.WindowInsets;
import android.view.inputmethod.EditorInfo;
import android.view.inputmethod.InputMethodManager;
import android.content.Context;
import android.widget.*;
import android.text.TextWatcher;
import android.text.Editable;
import java.io.InputStream;
import java.text.SimpleDateFormat;
import java.util.*;

public class MainActivity extends Activity {
    private final int INK=Color.rgb(35,38,34);
    private final int MUTED=Color.rgb(119,122,112);
    private final int PAPER=Color.rgb(246,245,239);
    private final int CARD=Color.rgb(255,255,252);
    private final int SAGE=Color.rgb(221,229,211);
    private final int SAND=Color.rgb(235,226,210);

    private EditText assistantInput;
    private final List<ResolveInfo> apps=new ArrayList<>();
    private SharedPreferences prefs;
    private LinearLayout root;

    private int dp(int v) {
        return (int)(v*getResources().getDisplayMetrics().density+.5f);
    }

    private GradientDrawable shape(int color,int radius) {
        GradientDrawable d=new GradientDrawable();
        d.setColor(color);
        d.setCornerRadius(dp(radius));
        return d;
    }

    private LinearLayout column() {
        LinearLayout l=new LinearLayout(this);
        l.setOrientation(LinearLayout.VERTICAL);
        return l;
    }

    private LinearLayout.LayoutParams lp(int w,int h) {
        return new LinearLayout.LayoutParams(
            w<0?w:dp(w),h<0?h:dp(h));
    }

    private TextView text(String value,int size,int color,boolean bold) {
        TextView t=new TextView(this);
        t.setText(value);
        t.setTextSize(size);
        t.setTextColor(color);
        if(bold)t.setTypeface(Typeface.DEFAULT,Typeface.BOLD);
        return t;
    }

    private void gap(LinearLayout box,int h) {
        box.addView(new View(this),lp(1,h));
    }

    private LinearLayout card(int color,int radius,int pad) {
        LinearLayout c=column();
        c.setPadding(dp(pad),dp(pad),dp(pad),dp(pad));
        c.setBackground(shape(color,radius));
        return c;
    }

    @Override
    public void onCreate(Bundle state) {
        super.onCreate(state);

        if(android.os.Build.VERSION.SDK_INT>=30) {
            getWindow().setDecorFitsSystemWindows(false);
        }

        getWindow().setStatusBarColor(PAPER);
        getWindow().setNavigationBarColor(PAPER);
        getWindow().getDecorView().setSystemUiVisibility(
            View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR |
            View.SYSTEM_UI_FLAG_LIGHT_NAVIGATION_BAR);

        prefs=getSharedPreferences("nova_settings",MODE_PRIVATE);
        loadApps();
        showHome();
    }

    private void applyInsets(LinearLayout view) {
        view.setOnApplyWindowInsetsListener((v,insets)->{
            int top=0,bottom=0,left=0,right=0;
            if(android.os.Build.VERSION.SDK_INT>=30) {
                android.graphics.Insets i=insets.getInsets(
                    WindowInsets.Type.systemBars());
                top=i.top;
                bottom=i.bottom;
                left=i.left;
                right=i.right;
            } else {
                top=insets.getSystemWindowInsetTop();
                bottom=insets.getSystemWindowInsetBottom();
            }
            v.setPadding(dp(22)+left,dp(18)+top,
                dp(22)+right,dp(10)+bottom);
            return insets;
        });
        view.requestApplyInsets();
    }

    private void setWallpaper() {
        String saved=prefs.getString("wallpaper","");
        if(saved.isEmpty()) {
            root.setBackgroundColor(PAPER);
            return;
        }
        try {
            InputStream in=getContentResolver().openInputStream(Uri.parse(saved));
            android.graphics.Bitmap bitmap=BitmapFactory.decodeStream(in);
            if(in!=null)in.close();
            if(bitmap!=null) {
                BitmapDrawable bg=new BitmapDrawable(getResources(),bitmap);
                bg.setGravity(Gravity.FILL);
                root.setBackground(bg);
            }
        } catch(Exception e) {
            root.setBackgroundColor(PAPER);
        }
    }

    private void chooseWallpaper() {
        Intent i=new Intent(Intent.ACTION_OPEN_DOCUMENT);
        i.addCategory(Intent.CATEGORY_OPENABLE);
        i.setType("image/*");
        startActivityForResult(i,101);
    }

    @Override
    protected void onActivityResult(int requestCode,int resultCode,Intent data) {
        super.onActivityResult(requestCode,resultCode,data);
        if(requestCode==101 && resultCode==RESULT_OK && data!=null) {
            Uri uri=data.getData();
            if(uri!=null) {
                try {
                    getContentResolver().takePersistableUriPermission(
                        uri,data.getFlags() &
                        (Intent.FLAG_GRANT_READ_URI_PERMISSION));
                } catch(Exception ignored) {}
                prefs.edit().putString("wallpaper",uri.toString()).apply();
                setWallpaper();
            }
        }
    }

    private void resetWallpaper() {
        prefs.edit().remove("wallpaper").apply();
        root.setBackgroundColor(PAPER);
        Toast.makeText(this,"Originalna pozadina je vraćena.",
            Toast.LENGTH_SHORT).show();
    }

    private void showHome() {
        root=column();
        root.setBackgroundColor(PAPER);
        applyInsets(root);
        setWallpaper();

        ScrollView scroll=new ScrollView(this);
        LinearLayout page=column();

        LinearLayout top=new LinearLayout(this);
        top.setGravity(Gravity.CENTER_VERTICAL);
        top.addView(text("nova",20,INK,true));
        top.addView(text("  •  AI",13,MUTED,false));
        top.addView(new View(this),
            new LinearLayout.LayoutParams(0,1,1));

        TextView wallpaper=text("◉",25,INK,true);
        wallpaper.setGravity(Gravity.CENTER);
        wallpaper.setOnClickListener(v->chooseWallpaper());
        wallpaper.setOnLongClickListener(v->{
            resetWallpaper();
            return true;
        });
        top.addView(wallpaper,lp(44,44));
        page.addView(top);

        gap(page,25);
        String date=new SimpleDateFormat(
            "EEEE, d. MMMM",new Locale("sr","RS"))
            .format(new Date());
        page.addView(text(date.toUpperCase(new Locale("sr","RS")),
            11,MUTED,true));
        gap(page,5);
        page.addView(text("Dobro došao.",34,INK,false));
        page.addView(text(
            "Hajde da pojednostavimo tvoj dan.",14,MUTED,false));

        gap(page,20);
        LinearLayout hero=card(SAND,28,20);
        hero.addView(text("TVOJ LIČNI ASISTENT",10,MUTED,true));
        gap(hero,12);
        hero.addView(text("Šta želiš da\nuradimo danas?",27,INK,true));
        gap(hero,16);

        assistantInput=new EditText(this);
        assistantInput.setSingleLine(true);
        assistantInput.setTextSize(14);
        assistantInput.setTextColor(INK);
        assistantInput.setHintTextColor(MUTED);
        assistantInput.setHint("Pitaj Nova AI bilo šta…");
        assistantInput.setPadding(dp(16),dp(13),dp(16),dp(13));
        assistantInput.setBackground(shape(CARD,18));
        assistantInput.setImeOptions(EditorInfo.IME_ACTION_SEND);
        hero.addView(assistantInput,lp(-1,52));

        assistantInput.setOnEditorActionListener((v,a,e)->{
            String q=assistantInput.getText().toString().trim();
            if(!q.isEmpty())
                Toast.makeText(this,
                    "AI povezivanje ćemo dodati naknadno.",
                    Toast.LENGTH_LONG).show();
            return true;
        });
        page.addView(hero);

        gap(page,22);
        page.addView(text("Brze ideje",19,INK,true));
        gap(page,11);

        LinearLayout row1=new LinearLayout(this);
        row1.addView(suggestion("☼","Organizuj moj dan",
            "Planovi i obaveze",SAGE),
            new LinearLayout.LayoutParams(0,dp(112),1));
        row1.addView(new View(this),lp(10,1));
        row1.addView(suggestion("⌖","Pronađi mesto",
            "U blizini i na putu",CARD),
            new LinearLayout.LayoutParams(0,dp(112),1));
        page.addView(row1);

        gap(page,10);
        LinearLayout row2=new LinearLayout(this);
        row2.addView(suggestion("↗","Pošalji poruku",
            "Brzo do razgovora",CARD),
            new LinearLayout.LayoutParams(0,dp(112),1));
        row2.addView(new View(this),lp(10,1));
        row2.addView(suggestion("▦","Otvori aplikacije",
            "Sve na jednom mestu",SAGE),
            new LinearLayout.LayoutParams(0,dp(112),1));
        page.addView(row2);

        gap(page,22);
        LinearLayout today=card(CARD,24,17);
        today.addView(text("TVOJ DAN",10,MUTED,true));
        gap(today,13);
        LinearLayout weather=new LinearLayout(this);
        weather.setGravity(Gravity.CENTER_VERTICAL);
        weather.addView(text("☀",31,
            Color.rgb(194,151,76),false));
        LinearLayout words=column();
        words.setPadding(dp(12),0,0,0);
        words.addView(text("Lep dan za nove planove",15,INK,true));
        words.addView(text("Tvoj prostor, tvoj tempo.",12,MUTED,false));
        weather.addView(words);
        today.addView(weather);
        page.addView(today);

        gap(page,20);
        TextView footer=text(
            "Manje aplikacija. Više života.",12,MUTED,false);
        footer.setGravity(Gravity.CENTER);
        page.addView(footer);

        scroll.addView(page);
        root.addView(scroll,new LinearLayout.LayoutParams(-1,0,1));

        LinearLayout dock=new LinearLayout(this);
        dock.setGravity(Gravity.CENTER);
        dock.setBackgroundColor(CARD);

        TextView home=dockButton("⌂","Početak");
        home.setOnClickListener(v->showHome());
        dock.addView(home,new LinearLayout.LayoutParams(0,dp(55),1));

        TextView all=dockButton("▦","Aplikacije");
        all.setOnClickListener(v->showApps());
        dock.addView(all,new LinearLayout.LayoutParams(0,dp(55),1));

        TextView ai=dockButton("✳","Asistent");
        ai.setOnClickListener(v->{
            assistantInput.requestFocus();
            ((InputMethodManager)getSystemService(
                INPUT_METHOD_SERVICE)).showSoftInput(
                assistantInput,InputMethodManager.SHOW_IMPLICIT);
        });
        dock.addView(ai,new LinearLayout.LayoutParams(0,dp(55),1));

        root.addView(dock);
        setContentView(root);
    }

    private LinearLayout suggestion(
        String icon,String title,String detail,int bg) {
        LinearLayout c=card(bg,21,14);
        c.addView(text(icon,22,INK,false));
        gap(c,7);
        c.addView(text(title,14,INK,true));
        c.addView(text(detail,11,MUTED,false));

        c.setOnClickListener(v->{
            if(title.equals("Otvori aplikacije")) {
                showApps();
            } else if(title.equals("Organizuj moj dan")) {
                try {
                    startActivity(new Intent(Intent.ACTION_VIEW,
                        Uri.parse("content://com.android.calendar/time/")));
                } catch(Exception e) {
                    Toast.makeText(this,"Kalendar nije pronađen.",
                        Toast.LENGTH_SHORT).show();
                }
            } else if(title.equals("Pronađi mesto")) {
                try {
                    startActivity(new Intent(Intent.ACTION_VIEW,
                        Uri.parse("geo:0,0?q=")));
                } catch(Exception e) {
                    Toast.makeText(this,"Mape nisu pronađene.",
                        Toast.LENGTH_SHORT).show();
                }
            } else if(title.equals("Pošalji poruku")) {
                try {
                    startActivity(new Intent(Intent.ACTION_SENDTO,
                        Uri.parse("smsto:")));
                } catch(Exception e) {
                    Toast.makeText(this,"Poruke nisu pronađene.",
                        Toast.LENGTH_SHORT).show();
                }
            }
        });
        return c;
    }

    private TextView dockButton(String icon,String label) {
        TextView t=text(icon+"\n"+label,12,INK,true);
        t.setGravity(Gravity.CENTER);
        return t;
    }

    private void loadApps() {
        Intent intent=new Intent(Intent.ACTION_MAIN,null);
        intent.addCategory(Intent.CATEGORY_LAUNCHER);
        apps.clear();
        apps.addAll(getPackageManager().queryIntentActivities(intent,0));
        Collections.sort(apps,(a,b)->
            a.loadLabel(getPackageManager()).toString()
            .compareToIgnoreCase(
            b.loadLabel(getPackageManager()).toString()));
    }

    private void showApps() {
        LinearLayout page=column();
        page.setBackgroundColor(PAPER);
        applyInsets(page);

        LinearLayout head=new LinearLayout(this);
        head.setGravity(Gravity.CENTER_VERTICAL);
        TextView back=text("‹",34,INK,false);
        back.setOnClickListener(v->showHome());
        head.addView(back,lp(42,48));
        head.addView(text("Aplikacije",25,INK,true));
        page.addView(head);

        EditText search=new EditText(this);
        search.setSingleLine(true);
        search.setHint("Pretraži aplikacije…");
        search.setTextColor(INK);
        search.setHintTextColor(MUTED);
        search.setPadding(dp(16),dp(10),dp(16),dp(10));
        search.setBackground(shape(CARD,18));
        LinearLayout.LayoutParams sp=lp(-1,50);
        sp.topMargin=dp(14);
        sp.bottomMargin=dp(12);
        page.addView(search,sp);

        ScrollView scroll=new ScrollView(this);
        LinearLayout list=column();
        scroll.addView(list);
        page.addView(scroll,new LinearLayout.LayoutParams(-1,0,1));

        Runnable fill=()->{
            list.removeAllViews();
            String q=search.getText().toString().toLowerCase(Locale.ROOT);
            for(ResolveInfo app:apps) {
                String name=app.loadLabel(getPackageManager()).toString();
                if(!name.toLowerCase(Locale.ROOT).contains(q))continue;

                LinearLayout item=new LinearLayout(this);
                item.setGravity(Gravity.CENTER_VERTICAL);
                item.setPadding(dp(8),dp(8),dp(8),dp(8));

                ImageView icon=new ImageView(this);
                icon.setImageDrawable(app.loadIcon(getPackageManager()));
                item.addView(icon,lp(38,38));

                TextView label=text(name,16,INK,false);
                label.setPadding(dp(14),0,0,0);
                item.addView(label);

                item.setOnClickListener(v->{
                    Intent launch=getPackageManager()
                        .getLaunchIntentForPackage(
                            app.activityInfo.packageName);
                    if(launch!=null)startActivity(launch);
                });
                list.addView(item);
            }
        };

        fill.run();
        search.addTextChangedListener(new TextWatcher(){
            public void beforeTextChanged(CharSequence s,int st,int c,int a){}
            public void onTextChanged(CharSequence s,int st,int b,int count){
                fill.run();
            }
            public void afterTextChanged(Editable e){}
        });
        setContentView(page);
    }
}
