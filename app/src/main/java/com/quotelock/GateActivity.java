package com.quotelock;

import android.app.Activity;
import android.content.Intent;
import android.content.pm.ApplicationInfo;
import android.content.pm.PackageManager;
import android.graphics.Color;
import android.graphics.Typeface;
import android.os.Bundle;
import android.text.Editable;
import android.text.InputType;
import android.text.SpannableStringBuilder;
import android.text.Spanned;
import android.text.TextWatcher;
import android.text.style.BackgroundColorSpan;
import android.text.style.ForegroundColorSpan;
import android.view.ActionMode;
import android.view.Gravity;
import android.view.Menu;
import android.view.MenuItem;
import android.view.inputmethod.EditorInfo;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

/** 막힌 앱 위를 덮는 화면. 명언을 끝까지 똑같이 쳐야 그 앱이 열린다. */
public class GateActivity extends Activity {
    public static final String EXTRA_PKG = "pkg";

    private static final int GREEN = Color.parseColor("#2E7D32");
    private static final int GREY = Color.parseColor("#9E9E9E");
    private static final int RED_BG = Color.parseColor("#FFCDD2");

    private String targetPkg;
    private String quote;
    private TextView titleView, quoteView, authorView, progressView;
    private EditText input;
    private boolean reverting = false;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        buildUi();
        load(getIntent());
    }

    @Override
    protected void onNewIntent(Intent intent) {
        super.onNewIntent(intent);
        setIntent(intent);
        load(intent);
    }

    private void load(Intent intent) {
        String pkg = intent.getStringExtra(EXTRA_PKG);
        boolean samePkg = pkg != null && pkg.equals(targetPkg);
        targetPkg = pkg;
        if (!samePkg || quote == null) {
            String[] q = Quotes.random();
            quote = normalize(q[1]);
            authorView.setText("— " + q[0]);
            reverting = true;
            input.setText("");
            reverting = false;
        }
        titleView.setText("🔒 " + appLabel(targetPkg) + " 열고 싶으면 이거 똑같이 따라 써");
        refresh();
    }

    private void buildUi() {
        int pad = dp(20);
        ScrollView scroll = new ScrollView(this);
        scroll.setFillViewport(true);
        scroll.setFitsSystemWindows(true);
        scroll.setBackgroundColor(Color.WHITE);

        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding(pad, pad, pad, pad);
        scroll.addView(root);

        titleView = new TextView(this);
        titleView.setTextSize(20);
        titleView.setTypeface(Typeface.DEFAULT_BOLD);
        titleView.setTextColor(Color.BLACK);
        root.addView(titleView);

        quoteView = new TextView(this);
        quoteView.setTextSize(18);
        quoteView.setLineSpacing(0, 1.35f);
        quoteView.setPadding(0, dp(16), 0, dp(4));
        quoteView.setTextIsSelectable(false);
        root.addView(quoteView);

        authorView = new TextView(this);
        authorView.setTextSize(14);
        authorView.setTextColor(GREY);
        authorView.setGravity(Gravity.END);
        root.addView(authorView);

        progressView = new TextView(this);
        progressView.setTextSize(14);
        progressView.setPadding(0, dp(12), 0, dp(4));
        root.addView(progressView);

        input = new EditText(this);
        input.setHint("여기에 똑같이 입력 (복붙 안 됨)");
        input.setMinLines(4);
        input.setGravity(Gravity.TOP | Gravity.START);
        input.setInputType(InputType.TYPE_CLASS_TEXT
                | InputType.TYPE_TEXT_FLAG_MULTI_LINE
                | InputType.TYPE_TEXT_FLAG_NO_SUGGESTIONS);
        input.setImeOptions(EditorInfo.IME_FLAG_NO_PERSONALIZED_LEARNING);
        blockPaste(input);
        input.addTextChangedListener(new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int st, int c, int a) {}
            @Override public void onTextChanged(CharSequence s, int start, int before, int count) {
                // 한 번에 너무 많은 글자가 들어오면 붙여넣기로 보고 되돌린다
                if (!reverting && count - before > 15) {
                    reverting = true;
                    Editable e = input.getText();
                    e.delete(start, start + count);
                    reverting = false;
                    Toast.makeText(GateActivity.this, "복붙 금지 ㅋㅋ 직접 쳐", Toast.LENGTH_SHORT).show();
                }
            }
            @Override public void afterTextChanged(Editable s) {
                if (!reverting) refresh();
            }
        });
        root.addView(input, new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT));

        Button giveUp = new Button(this);
        giveUp.setText("포기하고 홈으로");
        giveUp.setOnClickListener(v -> goHome());
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        lp.topMargin = dp(16);
        root.addView(giveUp, lp);

        setContentView(scroll);
    }

    /** 입력과 명언을 비교해서 맞은 부분은 초록, 틀린 글자는 빨간 배경으로 표시 */
    private void refresh() {
        String typed = normalize(input.getText().toString());
        int correct = 0;
        int n = Math.min(typed.length(), quote.length());
        while (correct < n && typed.charAt(correct) == quote.charAt(correct)) correct++;

        // 한글 조합 중인 마지막 글자는 아직 틀렸다고 치지 않는다
        boolean wrong = correct < typed.length() && correct < typed.length() - 1;

        SpannableStringBuilder sb = new SpannableStringBuilder(quote);
        sb.setSpan(new ForegroundColorSpan(GREY), 0, quote.length(), Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
        if (correct > 0) {
            sb.setSpan(new ForegroundColorSpan(GREEN), 0, correct, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
        }
        if (wrong && correct < quote.length()) {
            sb.setSpan(new BackgroundColorSpan(RED_BG), correct, correct + 1, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
        }
        quoteView.setText(sb);

        if (wrong) {
            progressView.setTextColor(Color.RED);
            progressView.setText("틀렸음! " + (correct + 1) + "번째 글자부터 다시 확인해");
        } else {
            progressView.setTextColor(Color.DKGRAY);
            progressView.setText(correct + " / " + quote.length() + "자");
        }

        if (typed.equals(quote)) pass();
    }

    private void pass() {
        if (targetPkg == null) { finish(); return; }
        Prefs.unlock(this, targetPkg);
        int min = Prefs.getMinutes(this);
        Toast.makeText(this, "통과 ✅ " + min + "분 동안 열려 있음", Toast.LENGTH_SHORT).show();
        Intent launch = getPackageManager().getLaunchIntentForPackage(targetPkg);
        if (launch != null) {
            launch.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
            startActivity(launch);
        }
        quote = null; // 다음엔 새 명언
        finish();
    }

    private void goHome() {
        Intent home = new Intent(Intent.ACTION_MAIN);
        home.addCategory(Intent.CATEGORY_HOME);
        home.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
        startActivity(home);
        finish();
    }

    @Override
    public void onBackPressed() {
        goHome(); // 뒤로가기로 빠져나가서 막힌 앱으로 돌아가는 꼼수 차단
    }

    /** 공백/줄바꿈 차이는 봐준다 */
    private static String normalize(String s) {
        return s.replaceAll("\\s+", " ").trim();
    }

    private void blockPaste(EditText e) {
        ActionMode.Callback noMenu = new ActionMode.Callback() {
            @Override public boolean onCreateActionMode(ActionMode m, Menu menu) { return false; }
            @Override public boolean onPrepareActionMode(ActionMode m, Menu menu) { return false; }
            @Override public boolean onActionItemClicked(ActionMode m, MenuItem item) { return false; }
            @Override public void onDestroyActionMode(ActionMode m) {}
        };
        e.setCustomSelectionActionModeCallback(noMenu);
        if (android.os.Build.VERSION.SDK_INT >= 23) e.setCustomInsertionActionModeCallback(noMenu);
        e.setLongClickable(false);
    }

    private String appLabel(String pkg) {
        if (pkg == null) return "앱";
        try {
            PackageManager pm = getPackageManager();
            ApplicationInfo ai = pm.getApplicationInfo(pkg, 0);
            return pm.getApplicationLabel(ai).toString();
        } catch (Exception ex) {
            return pkg;
        }
    }

    private int dp(int v) {
        return Math.round(v * getResources().getDisplayMetrics().density);
    }
}
