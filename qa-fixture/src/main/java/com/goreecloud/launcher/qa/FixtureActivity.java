package com.goreecloud.launcher.qa;
import android.app.Activity;
import android.os.Bundle;
import android.widget.TextView;
public final class FixtureActivity extends Activity {
    @Override public void onCreate(Bundle state) {
        super.onCreate(state);
        TextView text = new TextView(this);
        text.setText("Disposable launcher test application");
        setContentView(text);
    }
}
