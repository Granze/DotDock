package it.granze.duetto;

import android.content.Context;
import android.os.LocaleList;
import java.util.Locale;

final class UiLanguage {
    private UiLanguage() {}

    // Keep regional date formats when the UI language matches.
    static Locale locale(Context context) {
        String language=context.getString(R.string.language_code);
        LocaleList preferred=context.getResources().getConfiguration().getLocales();
        for(int i=0;i<preferred.size();i++){
            Locale locale=preferred.get(i);
            if(language.equals(locale.getLanguage()))return locale;
        }
        return "it".equals(language)?Locale.ITALY:Locale.US;
    }
}
