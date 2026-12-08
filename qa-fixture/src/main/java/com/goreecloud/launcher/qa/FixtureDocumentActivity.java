package com.goreecloud.launcher.qa;

import android.app.Activity;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.net.Uri;
import android.os.Bundle;
import android.os.Process;
import android.provider.DocumentsContract;
import android.widget.TextView;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** QA APK only. Accepts only the exact synthetic nested document shape; never reads other files. */
public final class FixtureDocumentActivity extends Activity {
    private static final Pattern ID = Pattern.compile("primary:Documents/GCQA-([0-9a-f]{8})/nested/gc-qa-\\1-nested\\.txt");
    @Override public void onCreate(Bundle state) {
        super.onCreate(state);
        TextView text = new TextView(this);
        setContentView(text);
        text.setText("QA document rejected");
        try {
            Intent intent = getIntent();
            Uri uri = intent.getData();
            if (!Intent.ACTION_VIEW.equals(intent.getAction()) || uri == null
                || !"content".equals(uri.getScheme())
                || !"com.android.externalstorage.documents".equals(uri.getAuthority())
                || !"text/plain".equals(intent.getType())
                || !DocumentsContract.isTreeUri(uri)) return;
            Matcher id = ID.matcher(DocumentsContract.getDocumentId(uri));
            if (!id.matches() || !("primary:Documents/GCQA-" + id.group(1)).equals(DocumentsContract.getTreeDocumentId(uri))) return;
            if ((intent.getFlags() & Intent.FLAG_GRANT_READ_URI_PERMISSION) == 0
                || (intent.getFlags() & (Intent.FLAG_GRANT_WRITE_URI_PERMISSION | Intent.FLAG_GRANT_PERSISTABLE_URI_PERMISSION | Intent.FLAG_GRANT_PREFIX_URI_PERMISSION)) != 0
                || checkUriPermission(uri, Process.myPid(), Process.myUid(), Intent.FLAG_GRANT_READ_URI_PERMISSION) != PackageManager.PERMISSION_GRANTED
                || checkUriPermission(uri, Process.myPid(), Process.myUid(), Intent.FLAG_GRANT_WRITE_URI_PERMISSION) == PackageManager.PERMISSION_GRANTED) return;
            // The bounded read checks only a generated marker; never display provider contents.
            String expected = "gc-qa-" + id.group(1) + "\n";
            try (InputStream in = getContentResolver().openInputStream(uri)) {
                if (in == null) return;
                byte[] bytes = new byte[expected.length()+1];
                int used=0;
                while (used<bytes.length) {
                    int n=in.read(bytes,used,bytes.length-used);
                    if (n<=0) break;
                    used+=n;
                }
                if (expected.equals(new String(bytes,0,used,StandardCharsets.UTF_8))) {
                    text.setText("QA document read-only marker verified");
                }
            }
        } catch (Exception ignored) {
            // Generic failure only; never log document names, paths or content.
        }
    }
}
