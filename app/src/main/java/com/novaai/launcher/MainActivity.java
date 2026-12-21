
package com.novaai.launcher;

import android.app.Activity;
import android.os.Bundle;
import android.content.*;
import android.content.pm.ResolveInfo;
import android.graphics.*;
import android.graphics.drawable.Drawable;
import android.graphics.drawable.GradientDrawable;
import android.net.Uri;
import android.view.*;
import android.view.inputmethod.EditorInfo;
import android.view.inputmethod.InputMethodManager;
import android.widget.*;
import android.text.*;
import org.json.JSONObject;
import org.json.JSONArray;
import java.io.*;
import java.net.*;
import java.text.*;
import java.util.*;

public class MainActivity extends Activity {

    private final int BG = Color.rgb(9,11,16);
    private final int CARD = Color.rgb(27,32,44);
    private final int CARD2 = Color.rgb(23,29,41);
    private final int WHITE = Color.rgb(242,244,250);
    private final int MUTED = Color.rgb(151,160,177);
    private final int ACCENT = Color.rgb(185,201,255);

    private LinearLayout root;
    private EditText assistantInput;
    private TextView weatherTemp, weatherDesc, weatherDetails;
    private TextView forecast;
    private SharedPreferences prefs;
    private final List<ResolveInfo> apps = new ArrayList<>();

    private int dp(int v) {
        return (int)(v * getResources().getDisplayMetrics().density + .5f);
    }

    private GradientDrawable shape(int color, int radius) {
        GradientDrawable d = new GradientDrawable();
        d.setColor(color);
        d.setCornerRadius(dp(radius));
        return d;
    }

    private LinearLayout column() {
        LinearLayout l = new LinearLayout(this);
        l.setOrientation(LinearLayout.VERTICAL);
        return l;
    }

    private LinearLayout.LayoutParams lp(int w, int h) {
        return new LinearLayout.LayoutParams(
            w < 0 ? w : dp(w),
            h < 0 ? h : dp(h)
        );
    }

    private TextView text(String value, int size, int color, boolean bold) {
        TextView t = new TextView(this);
        t.setText(value);
        t.setTextSize(size);
        t.setTextColor(color);
        if (bold) t.setTypeface(null, Typeface.BOLD);
        return t;
    }

    private void gap(LinearLayout box, int h) {
        box.addView(new View(this), lp(1,h));
    }

    private LinearLayout card(int color, int radius, int padding) {
        LinearLayout c = column();
        c.setPadding(dp(padding),dp(padding),dp(padding),dp(padding));
        c.setBackground(shape(color,radius));
        return c;
    }

    @Override
    public void onCreate(Bundle state) {
        super.onCreate(state);

        getWindow().setStatusBarColor(BG);
        getWindow().setNavigationBarColor(BG);
        getWindow().getDecorView().setSystemUiVisibility(0);

        prefs = getSharedPreferences("nova_settings",MODE_PRIVATE);
        loadApps();
        showHome();
        loadWeather();
    }

    // POZADINA BEZ RAZVLACENJA

    private class WallpaperDrawable extends Drawable {
        private final Bitmap bitmap;
        private final Paint paint = new Paint(3);
        private final Matrix matrix = new Matrix();
        private final BitmapShader shader;

        WallpaperDrawable(Bitmap b) {
            bitmap = b;
            shader = new BitmapShader(
                bitmap,
                Shader.TileMode.CLAMP,
                Shader.TileMode.CLAMP
            );
            paint.setShader(shader);
        }

        @Override
        protected void onBoundsChange(Rect bounds) {
            float scale = Math.max(
                (float)bounds.width()/bitmap.getWidth(),
                (float)bounds.height()/bitmap.getHeight()
            );
            float x = (bounds.width()-bitmap.getWidth()*scale)/2f;
            float y = (bounds.height()-bitmap.getHeight()*scale)/2f;
            matrix.setScale(scale,scale);
            matrix.postTranslate(x,y);
            shader.setLocalMatrix(matrix);
        }

        @Override
        public void draw(Canvas canvas) {
            canvas.drawRect(getBounds(),paint);
        }

        @Override
        public void setAlpha(int alpha) {
            paint.setAlpha(alpha);
        }

        @Override
        public void setColorFilter(ColorFilter filter) {
            paint.setColorFilter(filter);
        }

        @Override
        public int getOpacity() {
            return PixelFormat.OPAQUE;
        }
    }

    private void setWallpaper() {
        String saved = prefs.getString("wallpaper","");
        if (saved.isEmpty()) {
            root.setBackgroundColor(BG);
            return;
        }

        try {
            InputStream in = getContentResolver().openInputStream(
                Uri.parse(saved)
            );
            Bitmap bitmap = BitmapFactory.decodeStream(in);
            if (in != null) in.close();

            if (bitmap != null) {
                root.setBackground(new WallpaperDrawable(bitmap));
            } else {
                root.setBackgroundColor(BG);
            }
        } catch (Exception e) {
            root.setBackgroundColor(BG);
        }
    }

    private void chooseWallpaper() {
        Intent i = new Intent(Intent.ACTION_OPEN_DOCUMENT);
        i.addCategory(Intent.CATEGORY_OPENABLE);
        i.setType("image/*");
        startActivityForResult(i,101);
    }

    @Override
    protected void onActivityResult(int requestCode,int resultCode,Intent data) {
        super.onActivityResult(requestCode,resultCode,data);

        if (requestCode == 101 && resultCode == RESULT_OK && data != null) {
            Uri uri = data.getData();
            if (uri != null) {
                try {
                    getContentResolver().takePersistableUriPermission(
                        uri,
                        data.getFlags() & Intent.FLAG_GRANT_READ_URI_PERMISSION
                    );
                } catch(Exception ignored) {}

                prefs.edit().putString("wallpaper",uri.toString()).apply();
                setWallpaper();
            }
        }
    }

    // DATUM

    private String currentDate() {
        return new SimpleDateFormat(
            "EEEE, d. MMMM",
            new Locale("sr","RS")
        ).format(new Date());
    }

    // VREMENSKA PROGNOZA - OPEN METEO

    private void loadWeather() {
        new Thread(() -> {
            HttpURLConnection connection = null;

            try {
                URL url = new URL(
                    "https://api.open-meteo.com/v1/forecast" +
                    "?latitude=44.88&longitude=20.53" +
                    "&current=temperature_2m,apparent_temperature," +
                    "relative_humidity_2m,weather_code,wind_speed_10m" +
                    "&daily=temperature_2m_max,temperature_2m_min,weather_code" +
                    "&forecast_days=7&timezone=Europe%2FBelgrade"
                );

                connection = (HttpURLConnection)url.openConnection();
                connection.setRequestMethod("GET");
                connection.setConnectTimeout(10000);
                connection.setReadTimeout(10000);

                BufferedReader reader = new BufferedReader(
                    new InputStreamReader(connection.getInputStream())
                );

                StringBuilder result = new StringBuilder();
                String line;
                while ((line = reader.readLine()) != null) {
                    result.append(line);
                }
                reader.close();

                JSONObject data = new JSONObject(result.toString());
                JSONObject current = data.getJSONObject("current");

                double temp = current.getDouble("temperature_2m");
                double feels = current.getDouble("apparent_temperature");
                double wind = current.getDouble("wind_speed_10m");
                int humidity = current.getInt("relative_humidity_2m");
                int code = current.getInt("weather_code");

                JSONObject daily = data.getJSONObject("daily");
                JSONArray dates = daily.getJSONArray("time");
                JSONArray max = daily.getJSONArray("temperature_2m_max");
                JSONArray min = daily.getJSONArray("temperature_2m_min");
                JSONArray codes = daily.getJSONArray("weather_code");

                StringBuilder week = new StringBuilder();

                for (int i=0; i<dates.length(); i++) {
                    String day = dayName(dates.getString(i));
                    week.append(day)
                        .append("   ")
                        .append(Math.round(max.getDouble(i)))
                        .append("° / ")
                        .append(Math.round(min.getDouble(i)))
                        .append("°")
                        .append("\n");
                }

                String description = weatherName(code);
                String icon = weatherIcon(code);

                runOnUiThread(() -> {
                    weatherTemp.setText(Math.round(temp)+"°");
                    weatherDesc.setText(icon+"  "+description);
                    weatherDetails.setText(
                        "Osećaj "+Math.round(feels)+"°  ·  " +
                        "Vetar "+Math.round(wind)+" km/h  ·  " +
                        "Vlažnost "+humidity+"%"
                    );
                    forecast.setText(week.toString());
                });

            } catch(Exception e) {
                runOnUiThread(() -> {
                    weatherDesc.setText("Prognoza trenutno nije dostupna");
                    weatherDetails.setText("Proveri internet vezu.");
                });
            } finally {
                if (connection != null) connection.disconnect();
            }
        }).start();
    }

    private String dayName(String date) {
        try {
            Date d = new SimpleDateFormat("yyyy-MM-dd",Locale.US).parse(date);
            return new SimpleDateFormat("EEE",new Locale("sr","RS"))
                .format(d);
        } catch(Exception e) {
            return date;
        }
    }

    private String weatherName(int code) {
        if(code==0) return "Vedro";
        if(code<=3) return "Delimično oblačno";
        if(code<=48) return "Magla";
        if(code<=57) return "Rosulja";
        if(code<=67) return "Kiša";
        if(code<=77) return "Sneg";
        if(code<=82) return "Pljuskovi";
        if(code<=86) return "Snežni pljuskovi";
        if(code>=95) return "Grmljavina";
        return "Promenljivo";
    }

    private String weatherIcon(int code) {
        if(code==0) return "☀";
        if(code<=3) return "☁";
        if(code<=48) return "〰";
        if(code<=67) return "🌧";
        if(code<=86) return "❄";
        return "⛈";
    }

    // POCETNI EKRAN

    private void showHome() {
        root = column();
        root.setBackgroundColor(BG);
        setWallpaper();

        ScrollView scroll = new ScrollView(this);
        scroll.setFillViewport(false);

        LinearLayout page = column();
        page.setPadding(dp(22),dp(20),dp(22),dp(20));

        LinearLayout top = new LinearLayout(this);
        top.setGravity(Gravity.CENTER_VERTICAL);

        top.addView(text("NOVA",20,WHITE,true));
        top.addView(text("  AI",13,ACCENT,true));

        top.addView(new View(this),
            new LinearLayout.LayoutParams(0,1,1));

        TextView wallpaper = text("▧",25,WHITE,true);
        wallpaper.setGravity(Gravity.CENTER);
        wallpaper.setOnClickListener(v -> chooseWallpaper());
        wallpaper.setOnLongClickListener(v -> {
            prefs.edit().remove("wallpaper").apply();
            root.setBackgroundColor(BG);
            Toast.makeText(this,"Pozadina je vraćena.",Toast.LENGTH_SHORT).show();
            return true;
        });
        top.addView(wallpaper,lp(45,45));
        page.addView(top);

        gap(page,22);
        page.addView(text(
            currentDate().toUpperCase(new Locale("sr","RS")),
            12,MUTED,true
        ));

        gap(page,7);
        page.addView(text("Dobro veče.",34,WHITE,false));
        page.addView(text(
            "Tvoj telefon. Tvoj svet.",
            15,MUTED,false
        ));

        // VREMENSKA KARTICA

        gap(page,23);
        LinearLayout weather = card(CARD,27,19);

        LinearLayout weatherHead = new LinearLayout(this);
        weatherHead.setGravity(Gravity.CENTER_VERTICAL);
        weatherHead.addView(text("OVČA · BEOGRAD",12,MUTED,true));
        weatherHead.addView(new View(this),
            new LinearLayout.LayoutParams(0,1,1));
        weatherHead.addView(text("◉",25,ACCENT,true));
        weather.addView(weatherHead);

        gap(weather,16);

        LinearLayout tempRow = new LinearLayout(this);
        tempRow.setGravity(Gravity.CENTER_VERTICAL);

        weatherTemp = text("--°",42,WHITE,false);
        tempRow.addView(weatherTemp);

        LinearLayout weatherWords = column();
        weatherWords.setPadding(dp(12),0,0,0);
        weatherDesc = text("Učitavanje prognoze...",17,WHITE,true);
        weatherDetails = text("Preuzimanje podataka...",12,MUTED,false);
        weatherWords.addView(weatherDesc);
        weatherWords.addView(weatherDetails);
        tempRow.addView(weatherWords);

        weather.addView(tempRow);

        gap(weather,18);
        View line = new View(this);
        line.setBackgroundColor(Color.rgb(62,70,88));
        weather.addView(line,lp(-1,1));

        gap(weather,14);
        weather.addView(text("PROGNOZA ZA 7 DANA",10,MUTED,true));
        gap(weather,8);

        forecast = text("Preuzimanje prognoze...",13,WHITE,false);
        forecast.setLineSpacing(dp(5),1f);
        weather.addView(forecast);

        page.addView(weather);

        // AI KARTICA

        gap(page,17);
        LinearLayout ai = card(CARD,27,19);

        LinearLayout aiHead = new LinearLayout(this);
        aiHead.setGravity(Gravity.CENTER_VERTICAL);

        aiHead.addView(text("✧",32,ACCENT,true));
        TextView aiTitle = text("  Nova AI",21,WHITE,true);
        aiHead.addView(aiTitle);

        aiHead.addView(new View(this),
            new LinearLayout.LayoutParams(0,1,1));

        TextView online = text("ChatGPT",12,Color.rgb(140,220,180),true);
        aiHead.addView(online);

        ai.addView(aiHead);
        gap(ai,14);

        assistantInput = new EditText(this);
        assistantInput.setSingleLine(true);
        assistantInput.setTextSize(15);
        assistantInput.setTextColor(WHITE);
        assistantInput.setHintTextColor(MUTED);
        assistantInput.setHint("Pitaj me bilo šta...");
        assistantInput.setPadding(dp(15),dp(12),dp(15),dp(12));
        assistantInput.setBackground(shape(CARD2,17));
        assistantInput.setImeOptions(EditorInfo.IME_ACTION_SEND);
        ai.addView(assistantInput,lp(-1,52));

        assistantInput.setOnEditorActionListener((v,action,event) -> {
            openChatGPT();
            return true;
        });

        gap(ai,12);
        TextView ask = text("✧  Razgovaraj sa svojim AI asistentom     →",
            13,ACCENT,true);
        ask.setOnClickListener(v -> openChatGPT());
        ai.addView(ask);

        page.addView(ai);

        // PRECICE

        gap(page,22);

        LinearLayout shortcuts = new LinearLayout(this);
        shortcuts.setGravity(Gravity.CENTER);

        shortcuts.addView(shortcut("☎","Telefon",() ->
            openIntent(new Intent(Intent.ACTION_DIAL))));

        shortcuts.addView(shortcut("◯","Poruke",() -> {
            Intent i = new Intent(Intent.ACTION_MAIN);
            i.addCategory(Intent.CATEGORY_APP_MESSAGING);
            openIntent(i);
        }));

        shortcuts.addView(shortcut("▣","Kamera",() -> {
            Intent i = new Intent("android.media.action.IMAGE_CAPTURE");
            openIntent(i);
        }));

        shortcuts.addView(shortcut("⚙","Aplikacije",() -> showApps()));

        page.addView(shortcuts);

        gap(page,20);
        TextView reset = text(
            "Drži ikonicu pozadine za vraćanje originalne.",
            11,MUTED,false
        );
        reset.setGravity(Gravity.CENTER);
        page.addView(reset);

        scroll.addView(page);
        root.addView(scroll,new LinearLayout.LayoutParams(-1,0,1));

        // DONJA NAVIGACIJA

        LinearLayout dock = new LinearLayout(this);
        dock.setGravity(Gravity.CENTER);
        dock.setBackgroundColor(CARD);

        TextView home = dockButton("⌂","Početak");
        home.setOnClickListener(v -> showHome());
        dock.addView(home,new LinearLayout.LayoutParams(0,dp(58),1));

        TextView appsButton = dockButton("▦","Aplikacije");
        appsButton.setOnClickListener(v -> showApps());
        dock.addView(appsButton,new LinearLayout.LayoutParams(0,dp(58),1));

        TextView aiButton = dockButton("✧","AI");
        aiButton.setOnClickListener(v -> openChatGPT());
        dock.addView(aiButton,new LinearLayout.LayoutParams(0,dp(58),1));

        root.addView(dock);
        setContentView(root);
    }

    private LinearLayout shortcut(String symbol,String name,Runnable action) {
        LinearLayout item = column();
        item.setGravity(Gravity.CENTER);
        item.setPadding(dp(3),dp(4),dp(3),dp(4));

        TextView icon = text(symbol,25,WHITE,true);
        icon.setGravity(Gravity.CENTER);
        icon.setBackground(shape(CARD,19));
        item.addView(icon,lp(58,58));

        gap(item,7);
        TextView label = text(name,12,MUTED,false);
        label.setGravity(Gravity.CENTER);
        item.addView(label);

        item.setOnClickListener(v -> action.run());

        LinearLayout.LayoutParams p =
            new LinearLayout.LayoutParams(0,-2,1);
        return item;
    }

    private void openIntent(Intent intent) {
        try {
            startActivity(intent);
        } catch(Exception e) {
            Toast.makeText(this,"Aplikacija nije pronađena.",
                Toast.LENGTH_SHORT).show();
        }
    }

    // CHATGPT

    private void openChatGPT() {
        String question = assistantInput == null ? "" :
            assistantInput.getText().toString().trim();

        try {
            if (!question.isEmpty()) {
                Intent share = new Intent(Intent.ACTION_SEND);
                share.setType("text/plain");
                share.putExtra(Intent.EXTRA_TEXT,question);
                share.setPackage("com.openai.chatgpt");
                startActivity(share);
                return;
            }

            Intent launch = getPackageManager()
                .getLaunchIntentForPackage("com.openai.chatgpt");

            if (launch != null) {
                startActivity(launch);
            } else {
                startActivity(new Intent(Intent.ACTION_VIEW,
                    Uri.parse("https://chatgpt.com")));
            }
        } catch(Exception e) {
            startActivity(new Intent(Intent.ACTION_VIEW,
                Uri.parse("https://chatgpt.com")));
        }
    }

    private TextView dockButton(String symbol,String label) {
        TextView t = text(symbol+"\n"+label,13,WHITE,true);
        t.setGravity(Gravity.CENTER);
        return t;
    }

    // APLIKACIJE

    private void loadApps() {
        Intent intent = new Intent(Intent.ACTION_MAIN,null);
        intent.addCategory(Intent.CATEGORY_LAUNCHER);

        apps.clear();
        apps.addAll(getPackageManager().queryIntentActivities(intent,0));

        Collections.sort(apps,(a,b) ->
            a.loadLabel(getPackageManager()).toString()
            .compareToIgnoreCase(
                b.loadLabel(getPackageManager()).toString()
            )
        );
    }

    private void showApps() {
        LinearLayout page = column();
        page.setBackgroundColor(BG);
        page.setPadding(dp(22),dp(20),dp(22),dp(10));

        LinearLayout head = new LinearLayout(this);
        head.setGravity(Gravity.CENTER_VERTICAL);

        TextView back = text("‹",35,WHITE,false);
        back.setOnClickListener(v -> showHome());
        head.addView(back,lp(42,48));
        head.addView(text("Aplikacije",25,WHITE,true));
        page.addView(head);

        EditText search = new EditText(this);
        search.setSingleLine(true);
        search.setHint("Pretraži aplikacije...");
        search.setTextColor(WHITE);
        search.setHintTextColor(MUTED);
        search.setPadding(dp(16),dp(10),dp(16),dp(10));
        search.setBackground(shape(CARD,18));

        LinearLayout.LayoutParams sp = lp(-1,52);
        sp.topMargin = dp(15);
        sp.bottomMargin = dp(12);
        page.addView(search,sp);

        ScrollView scroll = new ScrollView(this);
        LinearLayout list = column();
        scroll.addView(list);
        page.addView(scroll,new LinearLayout.LayoutParams(-1,0,1));

        Runnable fill = () -> {
            list.removeAllViews();
            String q = search.getText().toString()
                .toLowerCase(Locale.ROOT);

            for(ResolveInfo app : apps) {
                String name = app.loadLabel(getPackageManager()).toString();
                if(!name.toLowerCase(Locale.ROOT).contains(q)) continue;

                LinearLayout item = new LinearLayout(this);
                item.setGravity(Gravity.CENTER_VERTICAL);
                item.setPadding(dp(9),dp(10),dp(9),dp(10));

                ImageView icon = new ImageView(this);
                icon.setImageDrawable(app.loadIcon(getPackageManager()));
                item.addView(icon,lp(40,40));

                TextView label = text(name,16,WHITE,false);
                label.setPadding(dp(14),0,0,0);
                item.addView(label);

                item.setOnClickListener(v -> {
                    Intent launch = getPackageManager()
                        .getLaunchIntentForPackage(
                            app.activityInfo.packageName
                        );
                    if(launch != null) startActivity(launch);
                });

                list.addView(item);
            }
        };

        fill.run();

        search.addTextChangedListener(new TextWatcher() {
            public void beforeTextChanged(CharSequence s,int st,int c,int a) {}
            public void onTextChanged(CharSequence s,int st,int before,int count) {
                fill.run();
            }
            public void afterTextChanged(Editable e) {}
        });

        setContentView(page);
    }

    @Override
    public void onBackPressed() {
        showHome();
    }
}
