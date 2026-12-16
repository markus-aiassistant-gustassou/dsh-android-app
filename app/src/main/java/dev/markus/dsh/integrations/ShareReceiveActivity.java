package dev.markus.dsh.integrations;

import android.app.Activity;
import android.content.ClipData;
import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import java.util.ArrayList;
import dev.markus.dsh.config.AppModules;
import dev.markus.dsh.config.ModuleId;
import dev.markus.dsh.main.MainActivity;

/**
 * Activity ponte sem interface: recebe compartilhamentos de texto, imagens,
 * documentos e múltiplos arquivos e entrega para a MainActivity. O componente
 * é habilitado ou desabilitado pelo módulo de compartilhamento.
 */
public class ShareReceiveActivity extends Activity {

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        if (!AppModules.isEnabled(this, ModuleId.SHARE_TARGET)) {
            finish();
            return;
        }
        Intent received = getIntent();
        String action = received == null ? null : received.getAction();
        if (!Intent.ACTION_SEND.equals(action)
                && !Intent.ACTION_SEND_MULTIPLE.equals(action)) {
            finish();
            return;
        }
        Intent forward = new Intent(this, MainActivity.class);
        forward.setAction(action);
        String type = received.getType();
        if (type != null) {
            forward.setType(type);
        }
        CharSequence subject = received.getCharSequenceExtra(Intent.EXTRA_SUBJECT);
        if (subject != null) {
            forward.putExtra(Intent.EXTRA_SUBJECT, subject.toString());
        }
        CharSequence text = received.getCharSequenceExtra(Intent.EXTRA_TEXT);
        if (text != null) {
            forward.putExtra(Intent.EXTRA_TEXT, text.toString());
        }
        ClipData clip = received.getClipData();
        if (clip != null) {
            forward.setClipData(clip);
        }
        if (Intent.ACTION_SEND_MULTIPLE.equals(action)) {
            ArrayList<Uri> streams = received.getParcelableArrayListExtra(
                    Intent.EXTRA_STREAM, Uri.class);
            if (streams != null) {
                forward.putParcelableArrayListExtra(Intent.EXTRA_STREAM, streams);
            }
        } else {
            Uri stream = received.getParcelableExtra(Intent.EXTRA_STREAM, Uri.class);
            if (stream != null) {
                forward.putExtra(Intent.EXTRA_STREAM, stream);
            }
        }
        forward.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK
                | Intent.FLAG_ACTIVITY_SINGLE_TOP
                | Intent.FLAG_ACTIVITY_CLEAR_TOP
                | Intent.FLAG_GRANT_READ_URI_PERMISSION);
        startActivity(forward);
        finish();
    }
}
