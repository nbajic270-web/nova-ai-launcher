package com.novaai.launcher;

import android.app.Activity;
import android.os.Bundle;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.content.pm.ResolveInfo;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.view.Gravity;
import android.view.View;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.text.TextWatcher;
import android.text.Editable;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

public class MainActivity extends Activity {

    LinearLayout appList;
    EditText search;
    List<ResolveInfo> apps = new ArrayList<>();

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding(24, 45, 24, 20);
        root.setBackgroundColor(Color.rgb(15, 18, 30));

        TextView title = new TextView(this);
        title.setText("Nova AI");
        title.setTextSize(34);
        title.setTextColor(Color.WHITE);
        title.setTypeface(null, Typeface.BOLD);
        root.addView(title);

        TextView subtitle = new TextView(this);
        subtitle.setText("Your space. Your world.");
        subtitle.setTextColor(Color.LTGRAY);
        subtitle.setTextSize(14);
        root.addView(subtitle);

        search = new EditText(this);
        search.setSingleLine(true);
        search.setHint("Pretraži aplikacije...");
        search.setHintTextColor(Color.LTGRAY);
        search.setTextColor(Color.WHITE);
        search.setPadding(20, 12, 20, 12);

        GradientDrawable shape = new GradientDrawable();
        shape.setColor(Color.rgb(38, 43, 60));
        shape.setCornerRadius(30);
        search.setBackground(shape);

        LinearLayout.LayoutParams searchParams =
            new LinearLayout.LayoutParams(-1, -2);
        searchParams.setMargins(0, 30, 0, 25);
        root.addView(search, searchParams);

        TextView heading = new TextView(this);
        heading.setText("Tvoje aplikacije");
        heading.setTextColor(Color.WHITE);
        heading.setTextSize(19);
        heading.setTypeface(null, Typeface.BOLD);
        root.addView(heading);

        android.widget.ScrollView scroll =
            new android.widget.ScrollView(this);

        appList = new LinearLayout(this);
        appList.setOrientation(LinearLayout.VERTICAL);
        scroll.addView(appList);

        root.addView(scroll, new LinearLayout.LayoutParams(
            -1, 0, 1));

        setContentView(root);

        loadApps();

        search.addTextChangedListener(new TextWatcher() {
            public void beforeTextChanged(CharSequence s, int a, int c, int f) {}
            public void onTextChanged(CharSequence s, int start, int before, int count) {
                showApps(s.toString());
            }
            public void afterTextChanged(Editable e) {}
        });
    }

    private void loadApps() {
        Intent intent = new Intent(Intent.ACTION_MAIN, null);
        intent.addCategory(Intent.CATEGORY_LAUNCHER);

        apps = getPackageManager().queryIntentActivities(intent, 0);

        Collections.sort(apps, (a, b) ->
            a.loadLabel(getPackageManager()).toString()
            .compareToIgnoreCase(
                b.loadLabel(getPackageManager()).toString()));

        showApps("");
    }

    private void showApps(String filter) {
        appList.removeAllViews();

        for (ResolveInfo app : apps) {
            String name = app.loadLabel(getPackageManager()).toString();

            if (!name.toLowerCase().contains(filter.toLowerCase()))
                continue;

            LinearLayout row = new LinearLayout(this);
            row.setGravity(Gravity.CENTER_VERTICAL);
            row.setPadding(12, 12, 12, 12);

            TextView icon = new TextView(this);
            icon.setText(app.loadIcon(getPackageManager()) != null ? "●" : "•");
            icon.setTextColor(Color.rgb(130, 170, 255));
            icon.setTextSize(25);
            row.addView(icon);

            TextView label = new TextView(this);
            label.setText("   " + name);
            label.setTextColor(Color.WHITE);
            label.setTextSize(17);
            row.addView(label);

            row.setOnClickListener(v -> {
                Intent launch = getPackageManager()
                    .getLaunchIntentForPackage(
                        app.activityInfo.packageName);
                if (launch != null) startActivity(launch);
            });

            appList.addView(row);
        }
    }
}
