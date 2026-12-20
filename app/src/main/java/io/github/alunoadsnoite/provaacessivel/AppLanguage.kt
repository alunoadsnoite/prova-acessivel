package io.github.alunoadsnoite.provaacessivel

import android.content.Context
import android.content.res.Configuration
import android.os.LocaleList
import java.util.Locale

/**
 * Idiomas do app. [SYSTEM] segue o idioma do aparelho; os demais fixam o
 * idioma escolhido nas configurações, independente do sistema.
 *
 * Mecanismo próprio, sem AppCompat: o contexto é envolvido com a
 * configuração do locale escolhido em `attachBaseContext` e a Activity é
 * recriada ao trocar. A escolha mora no DataStore (dono das preferências);
 * um espelho síncrono em SharedPreferences guarda só a tag para a abertura
 * do app já nascer no idioma certo, sem bloquear a thread principal
 * esperando o DataStore.
 */
enum class AppLanguage(val tag: String?) {
    SYSTEM(null),
    PORTUGUESE("pt-BR"),
    ENGLISH("en"),
    SPANISH("es"),
    FRENCH("fr");

    val locale: Locale?
        get() = tag?.let { Locale.forLanguageTag(it) }

    companion object {
        fun fromTag(tag: String?): AppLanguage =
            entries.firstOrNull { it.tag == tag } ?: SYSTEM
    }
}

object LanguageMirror {
    private const val PREFS_NAME = "language_mirror"
    private const val KEY_TAG = "language_tag"

    fun read(context: Context): AppLanguage {
        val tag = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .getString(KEY_TAG, null)
        return AppLanguage.fromTag(tag)
    }

    fun write(context: Context, language: AppLanguage) {
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .apply {
                if (language.tag == null) remove(KEY_TAG)
                else putString(KEY_TAG, language.tag)
            }
            .apply()
    }
}

/** Envolve [context] com o locale de [language]; SYSTEM devolve como está. */
fun Context.withAppLanguage(language: AppLanguage): Context {
    val locale = language.locale ?: return this
    Locale.setDefault(locale)
    val config = Configuration(resources.configuration)
    config.setLocales(LocaleList(locale))
    return createConfigurationContext(config)
}

/** Contexto já no idioma escolhido (para notificações fora da Activity). */
fun Context.inAppLanguage(): Context = withAppLanguage(LanguageMirror.read(this))
