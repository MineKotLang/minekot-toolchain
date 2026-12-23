package org.minekot.lang

import de.comahe.i18n4k.Locale
import de.comahe.i18n4k.i18n4k
import de.comahe.i18n4k.messages.MessageBundle
import de.comahe.i18n4k.messages.providers.MessagesProvider
import de.comahe.i18n4k.strings.LocalizedString
import de.comahe.i18n4k.strings.LocalizedStringFactory1
import de.comahe.i18n4k.strings.LocalizedStringFactory2
import de.comahe.i18n4k.strings.LocalizedStringFactory3
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import java.nio.file.Files
import java.nio.file.Path
import java.util.*
import java.util.concurrent.atomic.AtomicReference
import kotlin.io.path.*

/**
 * Handle for a registered external translation override directory.
 */
class MineKotTranslationOverride internal constructor(
    private val providers: List<ReloadableMessagesProvider>,
) {
    /** Reloads all external override files from disk into memory. */
    fun reload() {
        providers.forEach(ReloadableMessagesProvider::reload)
    }
}

/**
 * Reloadable [MessagesProvider] backed by `<bundle>_<locale>.properties` and `<bundle>_<locale>.json` files.
 */
class ReloadableMessagesProvider(
    private val bundle: MessageBundle,
    override val locale: Locale,
    private val directory: Path,
    private val fallbackValues: List<String?> = emptyList(),
) : MessagesProvider {
    private val keysByIndex: List<String> = generateSequence(0) { index -> index + 1 }
        .map { index -> bundle.getEntryByIndex(index)?.messageKey }
        .takeWhile { key -> key != null }
        .filterNotNull()
        .toList()

    private val overrides = AtomicReference<Map<String, String>>(emptyMap())

    init {
        reload()
    }

    override val size: Int get() = keysByIndex.size

    override fun get(index: Int): String? =
        keysByIndex.getOrNull(index)?.let { key -> overrides.get()[key] } ?: fallbackValues.getOrNull(index)

    /** Reloads override entries for [bundle] and [locale] from [directory]. */
    fun reload() {
        val loaded = linkedMapOf<String, String>()
        val tag = locale.toLanguageTag().takeIf { value -> value.isNotBlank() && value != "und" }
        val baseName = bundle.messageBundleName
        val candidates = buildList {
            add(directory.resolve("${baseName}.properties"))
            add(directory.resolve("${baseName}.json"))
            if (tag != null) {
                add(directory.resolve("${baseName}_${tag}.properties"))
                add(directory.resolve("${baseName}_${tag.replace('-', '_')}.properties"))
                add(directory.resolve("${baseName}_${tag}.json"))
                add(directory.resolve("${baseName}_${tag.replace('-', '_')}.json"))
            }
        }
        candidates.filter { path -> path.exists() && path.isRegularFile() }.forEach { path ->
            if (path.name.endsWith(".properties")) {
                loadProperties(path, loaded)
            } else if (path.name.endsWith(".json")) {
                loadJson(path, loaded)
            }
        }
        overrides.set(loaded.toMap())
    }

    private fun loadProperties(path: Path, target: MutableMap<String, String>) {
        val properties = Properties()
        path.reader(Charsets.UTF_8).use(properties::load)
        properties.stringPropertyNames().forEach { key ->
            properties.getProperty(key)?.let { value -> target[key] = value }
        }
    }

    private fun loadJson(path: Path, target: MutableMap<String, String>) {
        val element = Json.parseToJsonElement(path.readText(Charsets.UTF_8))
        if (element is JsonObject) {
            element.forEach { (key, value) ->
                if (value is JsonPrimitive && value.isString) {
                    target[key] = value.content
                }
            }
        }
    }
}

/**
 * Helpers for dynamic key lookup, external override registration, and template export on `i18n4k` bundles.
 */
object MineKotDictionary {
    /**
     * Resolves [key] in [bundle] for [locale] with up to 3 positional [parameters], or returns `null`.
     */
    fun resolve(
        bundle: MessageBundle,
        key: String,
        locale: Locale? = null,
        vararg parameters: Any?,
    ): String? {
        val entry = bundle.getEntryByKey(key) ?: return null
        return when {
            parameters.isEmpty() && entry is LocalizedString -> entry(locale)
            parameters.size == 1 && entry is LocalizedStringFactory1 -> entry(parameters[0] ?: "", locale)
            parameters.size == 2 && entry is LocalizedStringFactory2 ->
                entry(parameters[0] ?: "", parameters[1] ?: "", locale)

            parameters.size == THREE_PARAMETERS && entry is LocalizedStringFactory3 ->
                entry(parameters[0] ?: "", parameters[1] ?: "", parameters[2] ?: "", locale)

            else -> null
        }
    }

    /**
     * Registers reloadable override providers for [bundle] reading from [directory] for each [locales] entry
     * (plus any `<bundle>_<locale>.properties` or `.json` files already present in [directory]).
     */
    fun registerOverrides(
        bundle: MessageBundle,
        directory: Path,
        locales: Collection<Locale> = bundle.locales,
    ): MineKotTranslationOverride {
        val discoveredLocales = discoverLocales(bundle.messageBundleName, directory)
        val allLocales = buildList {
            addAll(locales)
            addAll(discoveredLocales)
            add(i18n4k.locale)
        }.distinct()
        val providers = allLocales.map { locale ->
            val fallbackValues = snapshotTemplates(bundle, locale)
            ReloadableMessagesProvider(bundle, locale, directory, fallbackValues).also(bundle::registerTranslation)
        }
        return MineKotTranslationOverride(providers)
    }

    private fun snapshotTemplates(bundle: MessageBundle, locale: Locale): List<String?> =
        generateSequence(0) { index -> index + 1 }
            .map { index -> bundle.getEntryByIndex(index) }
            .takeWhile { entry -> entry != null }
            .map { entry ->
                when (entry) {
                    is LocalizedString -> entry(locale)
                    is LocalizedStringFactory1 -> entry("{0}", locale)
                    is LocalizedStringFactory2 -> entry("{0}", "{1}", locale)
                    is LocalizedStringFactory3 -> entry("{0}", "{1}", "{2}", locale)
                    else -> null
                }
            }
            .toList()

    private fun discoverLocales(bundleName: String, directory: Path): List<Locale> {
        if (!Files.isDirectory(directory)) {
            return emptyList()
        }
        val prefix = "${bundleName}_"
        return Files.list(directory).use { stream ->
            stream
                .filter { path -> path.isRegularFile() }
                .map { path -> path.name }
                .filter { name ->
                    name.startsWith(prefix) && (name.endsWith(".properties") || name.endsWith(".json"))
                }
                .map { name -> name.removePrefix(prefix).substringBeforeLast('.') }
                .map(::parseLocaleOrNull)
                .toList()
                .filterNotNull()
        }
    }

    private const val THREE_PARAMETERS = 3
}
