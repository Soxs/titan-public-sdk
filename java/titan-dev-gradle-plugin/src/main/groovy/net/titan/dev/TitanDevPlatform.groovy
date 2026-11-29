package net.titan.dev

import groovy.json.JsonSlurper
import org.gradle.api.GradleException
import org.w3c.dom.Element
import org.xml.sax.InputSource

import javax.xml.parsers.DocumentBuilderFactory

import java.util.concurrent.TimeUnit

/** Host paths stay native; only manifest paths cross Wine's Z: mount. */
final class TitanDevPlatform {
    static String winePath(String path) {
        if (!path?.startsWith('/') || path.contains('\\') || path.contains(':') ||
            (path =~ /[\x00-\x1f]/).find() || path.tokenize('/').any { it == '.' || it == '..' }) {
            throw new GradleException('A Mac dev manifest requires normalized absolute paths on the Wine Z: mount.')
        }
        'Z:' + path
    }

    static File activeRelease(File repository) {
        def state = new File(repository, 'state.json')
        if (!state.isFile()) return null
        try {
            def version = new JsonSlurper().parse(state)?.current_version
            if (!(version instanceof String) || !(version ==~ /[A-Za-z0-9._-]{1,64}/) ||
                version == '.' || version == '..') return null
            def release = new File(repository, "releases/${version}")
            return new File(release, 'controller.exe').isFile() &&
                new File(release, 'manifest.json').isFile() ? release : null
        } catch (Exception ignored) {
            return null
        }
    }

    static File macApp(String configured, File home) {
        def candidates = configured ? [new File(configured)] :
            [new File(home, 'Applications/TitanClient.app'), new File('/Applications/TitanClient.app')]
        def app = candidates.find { new File(it, 'Contents/MacOS/TitanClient').isFile() &&
            new File(it, 'Contents/Info.plist').isFile() }
        if (app == null) throw new GradleException(
            'TitanClient.app was not found. Set titanDev { clientApp = "/path/to/TitanClient.app" }, ' +
            '-PtitanClientApp=/path/to/TitanClient.app, or TITAN_CLIENT_APP. Use a Mac build with dev-action support.')
        app.canonicalFile
    }

    static Map appMetadata(File app) {
        // plutil handles both XML and binary plists. XML retains the precise
        // plist types, including integer versus an integral-valued real.
        def process
        try {
            process = new ProcessBuilder('/usr/bin/plutil', '-convert', 'xml1',
                '-o', '-', new File(app, 'Contents/Info.plist').path).redirectErrorStream(true).start()
        } catch (IOException ex) {
            throw new GradleException('Could not read TitanClient.app metadata with plutil.', ex)
        }
        if (!process.waitFor(5, TimeUnit.SECONDS)) {
            process.destroyForcibly()
            throw new GradleException('Timed out reading TitanClient.app metadata.')
        }
        if (process.exitValue() != 0)
            throw new GradleException('TitanClient.app has no readable Info.plist; select a current Mac wrapper.')
        parseAppMetadata(process.inputStream.getText('UTF-8'))
    }

    static Map parseAppMetadata(String xml) {
        def info = [:]
        try {
            def factory = DocumentBuilderFactory.newInstance()
            // Apple XML plists include a DOCTYPE. Never fetch its DTD or resolve entities.
            factory.setFeature('http://apache.org/xml/features/nonvalidating/load-external-dtd', false)
            factory.setFeature('http://xml.org/sax/features/external-general-entities', false)
            factory.setFeature('http://xml.org/sax/features/external-parameter-entities', false)
            factory.setXIncludeAware(false)
            factory.setExpandEntityReferences(false)
            def root = factory.newDocumentBuilder().parse(new InputSource(new StringReader(xml))).documentElement
            def dict = root.getElementsByTagName('dict').item(0)
            if (root.tagName != 'plist' || dict == null || dict.parentNode != root)
                throw new IllegalArgumentException('Expected a plist dictionary')
            def entries = []
            for (def node = dict.firstChild; node != null; node = node.nextSibling)
                if (node instanceof Element) entries << node
            if (entries.size() % 2 != 0) throw new IllegalArgumentException('Incomplete plist dictionary')
            for (int i = 0; i < entries.size(); i += 2) {
                if (entries[i].tagName != 'key') throw new IllegalArgumentException('Expected a plist key')
                def key = entries[i].textContent
                if (!(key in ['TitanExperimentalMemoryLoader', 'TitanDevelopmentBuild', 'TitanManualDistribution',
                              'TitanDevelopmentFocusTrace', 'TitanDevelopmentLauncherOrigin',
                              'TitanStorageBackend', 'TitanRuntimeVersion'])) continue
                def value = entries[i + 1]
                switch (value.tagName) {
                    case 'true': info[key] = true; break
                    case 'false': info[key] = false; break
                    case 'string': info[key] = value.textContent; break
                    case 'integer': info[key] = new BigInteger(value.textContent); break
                    default: info[key] = [unsupportedPlistType: value.tagName]
                }
            }
        } catch (Exception ex) {
            throw new GradleException('TitanClient.app has invalid Info.plist metadata.', ex)
        }
        selectedAppPrefixLeaf(info)
        info
    }

    /** Keep profile selection aligned with scripts/macos_profile.py app_prefix_leaf. */
    static String appPrefixLeaf(Map info) {
        ['TitanExperimentalMemoryLoader', 'TitanDevelopmentBuild', 'TitanManualDistribution'].each { flag ->
            if (info.containsKey(flag) && !(info[flag] instanceof Boolean))
                throw new GradleException("${flag} must be a boolean in TitanClient.app metadata.")
        }
        boolean memory = info.TitanExperimentalMemoryLoader == true
        boolean manual = info.TitanManualDistribution == true
        if (manual && (info.TitanDevelopmentBuild != false || !memory ||
            info.TitanDevelopmentFocusTrace != false || info.TitanDevelopmentLauncherOrigin != ''))
            throw new GradleException('The manual memory app requires production origin and no development flags.')
        if (memory) {
            if (!manual && info.TitanDevelopmentBuild != true)
                throw new GradleException('The memory-loader app requires a development build or explicit manual distribution.')
            if (info.TitanStorageBackend != 'persistent-file-v1')
                throw new GradleException('The memory-loader app requires TitanStorageBackend=persistent-file-v1.')
            if (!(info.TitanRuntimeVersion instanceof Integer || info.TitanRuntimeVersion instanceof Long ||
                info.TitanRuntimeVersion instanceof BigInteger) || info.TitanRuntimeVersion != 7)
                throw new GradleException('The persistent-storage memory app requires TitanRuntimeVersion 7.')
            return 'mac-memory-file-v1'
        }
        if (!(info.TitanStorageBackend in [null, '']))
            throw new GradleException('A storage backend requires the experimental memory app.')
        'mac-temp-v1'
    }

    private static String selectedAppPrefixLeaf(Map info) {
        if (!(info.TitanDevelopmentBuild instanceof Boolean))
            throw new GradleException('TitanClient.app has no valid TitanDevelopmentBuild metadata; select a current Mac wrapper.')
        appPrefixLeaf(info)
    }

    static List<File> macRepositories(File home, Map info) {
        def prefix = selectedAppPrefixLeaf(info)
        boolean development = info.TitanDevelopmentBuild == true
        def support = new File(home, 'Library/Application Support/TitanClient' + (development ? '/DevelopmentApp' : ''))
        def users = new File(support, "prefixes/${prefix}/drive_c/users")
        (users.listFiles() ?: []).findAll { it.isDirectory() }
            .collect { new File(it, '.titanclient/repository') }
            .findAll { new File(it, 'state.json').isFile() }
    }

    static File macRelease(File home, Map info) {
        def releases = macRepositories(home, info).collect { activeRelease(it) }.findAll { it != null }
        if (releases.size() > 1) throw new GradleException(
            'Multiple Wine users have active Titan releases. Set titanClientRoot to the intended native repository path.')
        releases ? releases[0] : null
    }

    static List<String> macCommand(File app, File manifest, String action) {
        if (!(action in ['run', 'reload'])) throw new IllegalArgumentException('Invalid dev action')
        [new File(app, 'Contents/MacOS/TitanClient').absolutePath, '--dev-manifest',
         manifest.absolutePath, '--dev-action', action]
    }
}
