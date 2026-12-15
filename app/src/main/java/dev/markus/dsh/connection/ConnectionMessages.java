package dev.markus.dsh.connection;

import android.content.Context;

import org.json.JSONObject;

import dev.markus.dsh.R;

/**
 * Traduz o resultado de CredentialsProbe em texto. Credenciais e Diagnóstico
 * usam as mesmas regras para não mostrarem mensagens diferentes para o mesmo
 * estado da conexão.
 */
public final class ConnectionMessages {

    private ConnectionMessages() {
    }

    public static String versionFrom(String body) {
        try {
            return new JSONObject(body).optString("dsh", "");
        } catch (Exception ignored) {
            // resposta sem JSON: versão desconhecida
            return "";
        }
    }

    public static String credentialsMessage(Context context, CredentialsProbe.Result result) {
        if (result.outcome == CredentialsProbe.Outcome.STATUS_OK) {
            String version = versionFrom(result.body);
            return context.getString(R.string.test_ok,
                    version.isEmpty() ? "?" : version);
        }
        if (result.outcome == CredentialsProbe.Outcome.ROOT_OK) {
            return context.getString(R.string.test_ok_unknown);
        }
        if (result.outcome == CredentialsProbe.Outcome.UNAUTHORIZED) {
            return context.getString(R.string.test_unauthorized);
        }
        if (result.outcome == CredentialsProbe.Outcome.HTTP_ERROR) {
            return context.getString(R.string.test_http, result.code);
        }
        return context.getString(R.string.test_unreachable);
    }

    public static String diagnosticsMessage(Context context, CredentialsProbe.Result result) {
        if (result.outcome == CredentialsProbe.Outcome.STATUS_OK) {
            String version = versionFrom(result.body);
            return context.getString(R.string.diagnostics_connect_ok,
                    version.isEmpty() ? "?" : version);
        }
        if (result.outcome == CredentialsProbe.Outcome.ROOT_OK) {
            return context.getString(R.string.diagnostics_connect_ok_unknown);
        }
        if (result.outcome == CredentialsProbe.Outcome.UNAUTHORIZED) {
            return context.getString(R.string.diagnostics_connect_unauthorized);
        }
        if (result.outcome == CredentialsProbe.Outcome.HTTP_ERROR) {
            return context.getString(R.string.diagnostics_connect_http, result.code);
        }
        return context.getString(R.string.diagnostics_connect_unreachable);
    }
}
