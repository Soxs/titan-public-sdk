package net.titan.dev

import org.gradle.api.provider.Property

/**
 * Configuration for the {@code net.titan.dev} convention plugin.
 *
 * All values are optional. When unset the plugin falls back to the same
 * Gradle properties / environment variables the legacy inline dev block used,
 * so existing {@code gradle.properties} setups keep working unchanged:
 *
 * <pre>
 * titanDev {
 *     // Folder that directly contains controller.exe, or the TitanLauncher
 *     // repository root containing state.json. Falls back to -PtitanClientRoot /
 *     // TITAN_CLIENT_ROOT, then the launcher repository, common install, and
 *     // local source-build locations.
 *     clientRoot = '%USERPROFILE%/.titanclient/repository'
 *
 *     // Dev-session slug. Falls back to -PtitanDevSessionSlug /
 *     // TITAN_DEV_SESSION_SLUG (then the legacy titanPluginSlug), else the
 *     // Gradle project name. Need not match any @PluginDescriptor id.
 *     sessionSlug = 'my-plugin'
 *
 *     // Default JDWP port for runViaTitanDebug. Falls back to
 *     // -PtitanJavaDebugPort / TITAN_JAVA_DEBUG_PORT, else 5005.
 *     javaDebugPort = 5005
 * }
 * </pre>
 */
abstract class TitanDevExtension {
    abstract Property<String> getClientRoot()
    /** macOS application bundle; falls back to titanClientApp / TITAN_CLIENT_APP. */
    abstract Property<String> getClientApp()
    abstract Property<String> getSessionSlug()
    abstract Property<Integer> getJavaDebugPort()

    /** Finds controller.exe, or fails saying how to set it. For this plugin's own tasks. */
    Closure<File> locateController
}
