package com.quotelock;

import android.accessibilityservice.AccessibilityService;
import android.content.Intent;
import android.view.accessibility.AccessibilityEvent;

/** 화면에 새 앱이 뜰 때마다 확인해서, 막힌 앱이면 명언 화면을 띄운다. */
public class GateService extends AccessibilityService {

    @Override
    public void onAccessibilityEvent(AccessibilityEvent event) {
        if (event.getEventType() != AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED) return;
        CharSequence p = event.getPackageName();
        if (p == null) return;
        String pkg = p.toString();

        if (pkg.equals(getPackageName())) return;      // 우리 앱 자신은 무시
        if (!Prefs.isBlocked(this, pkg)) return;       // 막을 앱이 아니면 통과
        if (Prefs.isUnlocked(this, pkg)) return;       // 방금 명언 통과했으면 통과

        Intent i = new Intent(this, GateActivity.class);
        i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
        i.putExtra(GateActivity.EXTRA_PKG, pkg);
        startActivity(i);
    }

    @Override
    public void onInterrupt() {}
}
