package dev.markus.dsh.integrations;

import android.app.Activity;
import android.content.Intent;
import android.os.Bundle;
import dev.markus.dsh.config.AppModules;
import dev.markus.dsh.config.ModuleId;
import dev.markus.dsh.main.MainActivity;



/**
 * Activity ponte sem interface: recebe texto compartilhado por outro app e
 * entrega para a MainActivity. O componente é habilitado ou desabilitado pelo
 * módulo de compartilhamento.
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
        if (received != null
                && Intent.ACTION_SEND.equals(received.getAction())
                && "text/plain".equals(received.getType())) {
            Intent forward = new Intent(this, MainActivity.class);
            forward.setAction(Intent.ACTION_SEND);
            forward.setType("text/plain");
            CharSequence text = received.getCharSequenceExtra(Intent.EXTRA_TEXT);
            if (text != null) {
                forward.putExtra(Intent.EXTRA_TEXT, text);
            }
            forward.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK
                    | Intent.FLAG_ACTIVITY_SINGLE_TOP
                    | Intent.FLAG_ACTIVITY_CLEAR_TOP);
            startActivity(forward);
        }
        finish();
    }
}
