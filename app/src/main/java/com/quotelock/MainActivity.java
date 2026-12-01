package com.quotelock;

import android.app.Activity;
import android.content.ComponentName;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.content.pm.ResolveInfo;
import android.graphics.Color;
import android.graphics.Typeface;
import android.os.Bundle;
import android.provider.Settings;
import android.text.Editable;
import android.text.InputType;
import android.text.TextUtils;
import android.text.TextWatcher;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ListView;
import android.widget.TextView;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/** 설정 화면: 접근성 켜기, 막을 앱 고르기, 통과 후 몇 분 열어둘지 */
public class MainActivity extends Activity {

    private TextView status;
    private final List<String> labels = new ArrayList<>();
    private final List<String> pkgs = new ArrayList<>();

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        int pad = dp(16);

        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding(pad, pad, pad, pad);
        root.setFitsSystemWindows(true);
        root.setBackgroundColor(Color.WHITE);

        TextView title = new TextView(this);
        title.setText("명언잠금");
        title.setTextSize(24);
        title.setTypeface(Typeface.DEFAULT_BOLD);
        title.setTextColor(Color.BLACK);
        root.addView(title);

        status = new TextView(this);
        status.setTextSize(15);
        status.setPadding(0, dp(8), 0, dp(8));
        root.addView(status);

        Button perm = new Button(this);
        perm.setText("1. 접근성 권한 켜기");
        perm.setOnClickListener(v ->
                startActivity(new Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS)));
        root.addView(perm);

        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setPadding(0, dp(8), 0, dp(8));
        TextView minLabel = new TextView(this);
        minLabel.setText("2. 통과하면 몇 분 동안 열어둘까:  ");
        minLabel.setTextSize(15);
        row.addView(minLabel);
        EditText minutes = new EditText(this);
        minutes.setInputType(InputType.TYPE_CLASS_NUMBER);
        minutes.setText(String.valueOf(Prefs.getMinutes(this)));
        minutes.setEms(3);
        minutes.addTextChangedListener(new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int a, int b, int c) {}
            @Override public void onTextChanged(CharSequence s, int a, int b, int c) {}
            @Override public void afterTextChanged(Editable s) {
                try { Prefs.setMinutes(MainActivity.this, Integer.parseInt(s.toString())); }
                catch (NumberFormatException ignored) {}
            }
        });
        row.addView(minutes);
        TextView unit = new TextView(this);
        unit.setText(" 분");
        row.addView(unit);
        root.addView(row);

        TextView listTitle = new TextView(this);
        listTitle.setText("3. 막을 앱 체크");
        listTitle.setTextSize(15);
        listTitle.setTypeface(Typeface.DEFAULT_BOLD);
        root.addView(listTitle);

        loadApps();
        ListView list = new ListView(this);
        list.setChoiceMode(ListView.CHOICE_MODE_MULTIPLE);
        list.setAdapter(new ArrayAdapter<>(this,
                android.R.layout.simple_list_item_multiple_choice, labels));
        Set<String> blocked = Prefs.getBlocked(this);
        for (int i = 0; i < pkgs.size(); i++) {
            list.setItemChecked(i, blocked.contains(pkgs.get(i)));
        }
        list.setOnItemClickListener((parent, view, position, id) ->
                Prefs.setBlocked(this, pkgs.get(position), list.isItemChecked(position)));
        root.addView(list, new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, 0, 1f));

        setContentView(root);
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (isServiceOn()) {
            status.setTextColor(Color.parseColor("#2E7D32"));
            status.setText("✅ 작동 중. 체크한 앱 열면 명언 나옴");
        } else {
            status.setTextColor(Color.RED);
            status.setText("❌ 아직 꺼져 있음. 아래 버튼 → 설치된 앱 → 명언잠금 켜기");
        }
    }

    private void loadApps() {
        PackageManager pm = getPackageManager();
        Intent i = new Intent(Intent.ACTION_MAIN);
        i.addCategory(Intent.CATEGORY_LAUNCHER);
        List<ResolveInfo> infos = pm.queryIntentActivities(i, 0);
        List<String[]> items = new ArrayList<>();
        Set<String> seen = new HashSet<>();
        for (ResolveInfo ri : infos) {
            String pkg = ri.activityInfo.packageName;
            if (pkg.equals(getPackageName()) || !seen.add(pkg)) continue;
            items.add(new String[]{ri.loadLabel(pm).toString(), pkg});
        }
        Collections.sort(items, (a, b) -> a[0].compareToIgnoreCase(b[0]));
        for (String[] it : items) {
            labels.add(it[0]);
            pkgs.add(it[1]);
        }
    }

    private boolean isServiceOn() {
        String enabled = Settings.Secure.getString(getContentResolver(),
                Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES);
        if (enabled == null) return false;
        String me = new ComponentName(this, GateService.class).flattenToString();
        TextUtils.SimpleStringSplitter sp = new TextUtils.SimpleStringSplitter(':');
        sp.setString(enabled);
        for (String s : sp) {
            if (s.equalsIgnoreCase(me)) return true;
        }
        return false;
    }

    private int dp(int v) {
        return Math.round(v * getResources().getDisplayMetrics().density);
    }
}
