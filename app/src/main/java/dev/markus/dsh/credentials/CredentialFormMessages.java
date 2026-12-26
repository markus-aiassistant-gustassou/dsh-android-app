package dev.markus.dsh.credentials;

import android.content.Context;
import java.util.Locale;
import dev.markus.dsh.R;
import dev.markus.dsh.connection.ServerAddresses;
import dev.markus.dsh.connection.UrlRules;

/**
 * Mensagens de erro e aviso dos formulários de conexão e de endereços
 * alternativos, compartilhadas entre Credenciais, o editor de perfil de
 * acesso e a tela Configurar.
 */
public final class CredentialFormMessages {

    private CredentialFormMessages() {
    }

    public static int errorMessage(UrlRules.Error error) {
        switch (error) {
            case EMPTY:
                return R.string.address_error_empty;
            case INVALID:
                return R.string.address_error_invalid;
            case SCHEME:
                return R.string.address_error_scheme;
            case HOST:
            default:
                return R.string.address_error_host;
        }
    }

    public static String httpWarning(Context context, String url) {
        if (url == null || !url.toLowerCase(Locale.ROOT).startsWith("http://")) {
            return null;
        }
        return UrlRules.isPrivateOrLocalHost(url)
                ? null : context.getString(R.string.credentials_http_warning);
    }

    public static String addressesError(Context context, ServerAddresses.SaveResult result) {
        String message;
        switch (result.error) {
            case INVALID_FORMAT:
                message = context.getString(R.string.addresses_error_invalid);
                break;
            case DUPLICATE_PRIMARY:
                message = context.getString(R.string.addresses_error_duplicate_primary);
                break;
            case DUPLICATE:
                message = context.getString(R.string.addresses_error_duplicate);
                break;
            case TOO_MANY:
                message = context.getString(R.string.addresses_error_too_many);
                break;
            default:
                return "";
        }
        return context.getString(R.string.addresses_error_line, message, result.line);
    }
}
