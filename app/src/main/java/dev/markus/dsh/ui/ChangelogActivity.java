package dev.markus.dsh.ui;

import dev.markus.dsh.R;

import android.app.Activity;
import android.os.Bundle;
import android.text.Html;
import android.widget.TextView;
import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;




/**
 * Mostra o histórico de versões do app, lido de res/raw/changelog.html.
 */
public class ChangelogActivity extends Activity {

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        ThemeUtil.apply(this);
        super.onCreate(savedInstanceState);
        ThemeUtil.applySystemBars(this);
        setContentView(R.layout.activity_changelog);
        TextView text = findViewById(R.id.changelogText);
        text.setText(Html.fromHtml(readRaw(R.raw.changelog), Html.FROM_HTML_MODE_LEGACY));
    }

    @Override
    protected void onResume() {
        super.onResume();
        ThemeUtil.applySystemBars(this);
    }

    private String readRaw(int resId) {
        try (InputStream in = getResources().openRawResource(resId)) {
            ByteArrayOutputStream out = new ByteArrayOutputStream();
            byte[] chunk = new byte[4096];
            int read;
            while ((read = in.read(chunk)) > 0) {
                out.write(chunk, 0, read);
            }
            return new String(out.toByteArray(), StandardCharsets.UTF_8);
        } catch (Exception error) {
            return "";
        }
    }
}
