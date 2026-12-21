
package com.novaai.launcher;

import android.app.Activity;
import android.os.Bundle;
import android.content.Intent;
import android.content.pm.ResolveInfo;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.view.Gravity;
import android.view.View;
import android.view.inputmethod.EditorInfo;
import android.widget.*;
import java.text.SimpleDateFormat;
import java.util.*;

public class MainActivity extends Activity {
    private final int INK = Color.rgb(35,38,34);
    private final int MUTED = Color.rgb(119,122,112);
    private final int PAPER = Color.rgb(246,245,239);
    private final int CARD = Color.rgb(255,255,252);
    private final int SAGE = Color.rgb(221,229,211);
    private final int SAND = Color.rgb(235,226,210);
    private EditText assistantInput;
    private final List<ResolveInfo> apps = new ArrayList<>();

    private int dp(int v) {
        return (int)(v * getResources().getDisplayMetrics().density + .5f);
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
        getWindow().setStatusBarColor(PAPER);
        getWindow().setNavigationBarColor(PAPER);
        getWindow().getDecorView().setSystemUiVisibility(
            View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR |
            View.SYSTEM_UI_FLAG_LIGHT_NAVIGATION_BAR);
        loadApps();
        showHome();
    }

    private void showHome() {
        LinearLayout root=column();
        root.setBackgroundColor(PAPER);
        root.setPadding(dp(22),dp(18),dp(22),dp(12));

        ScrollView scroll=new ScrollView(this);
        LinearLayout page=column();

        LinearLayout top=new LinearLayout(this);
        top.setGravity(Gravity.CENTER_VERTICAL);
        top.addView(text("nova",20,INK,true));
        top.addView(text("  •  AI",13,MUTED,false));
        top.addView(new View(this),
            new LinearLayout.LayoutParams(0,1,1));
        top.addView(text("○",28,INK,false),lp(42,42));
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
        TextView question=text(
            "Šta želiš da\nuradimo danas?",27,INK,true);
        hero.addView(question);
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
                    "Nova AI: uskoro ćemo obraditi „"+q+"“",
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
        dock.setPadding(0,dp(10),0,0);

        TextView home=dockButton("⌂","Početak");
        home.setOnClickListener(v->showHome());
        dock.addView(home,new LinearLayout.LayoutParams(0,dp(48),1));

        TextView all=dockButton("▦","Aplikacije");
        all.setOnClickListener(v->showApps());
        dock.addView(all,new LinearLayout.LayoutParams(0,dp(48),1));

        TextView ai=dockButton("✳","Asistent");
        ai.setOnClickListener(v->{
            assistantInput.requestFocus();
            ((android.view.inputmethod.InputMethodManager)
                getSystemService(INPUT_METHOD_SERVICE))
                .showSoftInput(assistantInput,
                android.view.inputmethod.InputMethodManager.SHOW_IMPLICIT);
        });
        dock.addView(ai,new LinearLayout.LayoutParams(0,dp(48),1));

        root.addView(dock);
        setContentView(root);
    }

    private LinearLayout suggestion(
        String icon,String title,String detail,int bg) {
        LinearLayout c=card(bg,21,14);
        TextView i=text(icon,22,INK,false);
        c.addView(i);
        gap(c,7);
        c.addView(text(title,14,INK,true));
        c.addView(text(detail,11,MUTED,false));
        c.setOnClickListener(v->{
            if(title.equals("Otvori aplikacije"))showApps();
            else Toast.makeText(this,
                title+" — funkcija stiže uskoro.",
                Toast.LENGTH_SHORT).show();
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
        apps.addAll(getPackageManager()
            .queryIntentActivities(intent,0));
        Collections.sort(apps,(a,b)->
            a.loadLabel(getPackageManager()).toString()
            .compareToIgnoreCase(
            b.loadLabel(getPackageManager()).toString()));
    }

    private void showApps() {
        LinearLayout page=column();
        page.setBackgroundColor(PAPER);
        page.setPadding(dp(22),dp(22),dp(22),dp(12));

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
            String q=search.getText().toString()
                .toLowerCase(Locale.ROOT);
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
        search.addTextChangedListener(new android.text.TextWatcher(){
            public void beforeTextChanged(CharSequence s,int st,int c,int a){}
            public void onTextChanged(CharSequence s,int st,int b,int count){
                fill.run();
            }
            public void afterTextChanged(android.text.Editable e){}
        });
        setContentView(page);
    }
}
