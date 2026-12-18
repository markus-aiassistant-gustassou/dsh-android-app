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
        ArrayList<Uri> streams = new ArrayList<>();
        if (Intent.ACTION_SEND_MULTIPLE.equals(action)) {
            ArrayList<Uri> receivedStreams = received.getParcelableArrayListExtra(
                    Intent.EXTRA_STREAM, Uri.class);
            if (receivedStreams != null) {
                streams.addAll(receivedStreams);
            }
        } else {
            Uri stream = received.getParcelableExtra(Intent.EXTRA_STREAM, Uri.class);
            if (stream != null) {
                streams.add(stream);
            }
        }
        if (Intent.ACTION_SEND_MULTIPLE.equals(action) && !streams.isEmpty()) {
            forward.putParcelableArrayListExtra(Intent.EXTRA_STREAM, streams);
        } else if (!streams.isEmpty()) {
            forward.putExtra(Intent.EXTRA_STREAM, streams.get(0));
        }
        ClipData clip = received.getClipData();
        if (clip == null) {
            if (text != null) {
                clip = ClipData.newPlainText("DSH", text);
            } else if (!streams.isEmpty()) {
                clip = ClipData.newUri(getContentResolver(), "DSH", streams.get(0));
            }
        }
        if (clip != null) {
            for (Uri stream : streams) {
                if (stream != null && !clipHasUri(clip, stream)) {
                    clip.addItem(new ClipData.Item(stream));
                }
            }
            forward.setClipData(clip);
        }
        forward.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK
                | Intent.FLAG_ACTIVITY_SINGLE_TOP
                | Intent.FLAG_ACTIVITY_CLEAR_TOP
                | Intent.FLAG_GRANT_READ_URI_PERMISSION);
        try {
            startActivity(forward);
        } catch (RuntimeException ignored) {
            // O URI pode ter sido revogado ou não haver destino para a atividade.
        }
        finish();
    }

    private static boolean clipHasUri(ClipData clip, Uri uri) {
        for (int index = 0; index < clip.getItemCount(); index++) {
            ClipData.Item item = clip.getItemAt(index);
            if (item != null && uri.equals(item.getUri())) {
                return true;
            }
        }
        return false;
    }
}
