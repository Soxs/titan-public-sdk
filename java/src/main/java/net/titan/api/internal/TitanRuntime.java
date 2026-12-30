package net.titan.api.internal;

import com.google.inject.Injector;
import com.google.inject.Provider;
import net.titan.api.Actor;
import net.titan.api.overlay.OverlayPanel;

import java.lang.reflect.Constructor;
import java.lang.reflect.Field;
import java.lang.reflect.Modifier;
import java.util.ArrayList;
import java.util.ArrayDeque;
import java.util.Collections;
import java.util.Deque;
import java.util.IdentityHashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.OptionalLong;

public final class TitanRuntime {
    private static volatile RecordingBackend recordingBackend;
    public static RecordingBackend getRecordingBackend() { return recordingBackend; }
    public static void setRecordingBackend(RecordingBackend backend) { recordingBackend = backend; }
    public static void clearRecordingBackend(RecordingBackend backend) {
        if (recordingBackend == backend) recordingBackend = null;
    }

    private static volatile AuthorizationBackend authorizationBackend;
    public static AuthorizationBackend getAuthorizationBackend() {
        return authorizationBackend;
    }
    public static void setAuthorizationBackend(AuthorizationBackend backend) {
        authorizationBackend = backend;
    }
    public static void clearAuthorizationBackend(AuthorizationBackend backend) {
        if (authorizationBackend == backend) authorizationBackend = null;
    }
    private static volatile InjectorState injectorState;

    private static final class InjectorState {
        final Injector root;
        final Map<String, Provider<Injector>> plugins;

        InjectorState(Injector root, Map<String, Provider<Injector>> plugins) {
            this.root = root;
            this.plugins = Collections.unmodifiableMap(new LinkedHashMap<>(plugins));
        }
    }
    private static volatile OverlayBackend overlayBackend;
    private static volatile Graphics2DBackend graphics2DBackend;

    public static Graphics2DBackend getGraphics2DBackend() {
        Graphics2DBackend value = graphics2DBackend;
        if (value == null) throw new IllegalStateException("Titan Graphics2D overlays are unavailable in this host");
        return value;
    }

    public static void setGraphics2DBackend(Graphics2DBackend backend) { graphics2DBackend = backend; }
    public static void clearGraphics2DBackend(Graphics2DBackend backend) {
        if (graphics2DBackend == backend) graphics2DBackend = null;
    }
    private static volatile ActorResolver actorResolver;
    private static volatile InteractionBackend interactionBackend;
    private static volatile MouseBackend mouseBackend;
    private static volatile SchedulerBackend schedulerBackend;
    private static volatile BreakHandlerBackend breakHandlerBackend;
    private static volatile LiveStateBackend liveStateBackend;
    private static volatile WebWalkerBackend webWalkerBackend;
    private static volatile WorldMapBackend worldMapBackend;
    private static volatile ScreenshotBackend screenshotBackend;
    private static volatile ItemPricesBackend itemPricesBackend;
    private static volatile ItemSpritesBackend itemSpritesBackend;
    private static volatile UiAssetsBackend uiAssetsBackend;
    private static volatile CacheFilesBackend cacheFilesBackend;
    private static volatile GameDataBackend gameDataBackend;
    private static volatile CrossTabBackend crossTabBackend;
    private static volatile PreviewPillBackend previewPillBackend;
    private static volatile HtmlUiBackend htmlUiBackend;
    private static volatile PanelBackend panelBackend;
    private static volatile SwingPanelBackend swingPanelBackend;

    public static SwingPanelBackend getSwingPanelBackend() {
        SwingPanelBackend value = swingPanelBackend;
        return value == null ? SwingPanelBackend.UNAVAILABLE : value;
    }
    public static void setSwingPanelBackend(SwingPanelBackend backend) { swingPanelBackend = backend; }
    public static void clearSwingPanelBackend(SwingPanelBackend backend) {
        if (swingPanelBackend == backend) swingPanelBackend = null;
    }
    private static final ThreadLocal<Deque<String>> CURRENT_PLUGIN_IDS =
        ThreadLocal.withInitial(ArrayDeque::new);
    private static final Object OVERLAY_PANEL_LOCK = new Object();
    private static final Map<String, List<OverlayPanel>> OVERLAY_PANELS =
        new LinkedHashMap<>();

    private TitanRuntime() {}

    public static PanelBackend getPanelBackend() {
        PanelBackend value = panelBackend;
        return value == null ? PanelBackend.UNAVAILABLE : value;
    }

    public static void setPanelBackend(PanelBackend backend) { panelBackend = backend; }
    public static void clearPanelBackend(PanelBackend backend) {
        if (panelBackend == backend) panelBackend = null;
    }

    public static HtmlUiBackend getHtmlUiBackend() {
        HtmlUiBackend value = htmlUiBackend;
        return value == null ? HtmlUiBackend.UNAVAILABLE : value;
    }

    public static void setHtmlUiBackend(HtmlUiBackend backend) { htmlUiBackend = backend; }
    public static void clearHtmlUiBackend(HtmlUiBackend backend) {
        if (htmlUiBackend == backend) htmlUiBackend = null;
    }

    public static Injector getInjector() {
        InjectorState value = injectorState;
        if (value == null) {
            throw new IllegalStateException(
                "Titan Java plugin injector is not available for this client tab yet.");
        }
        String owner = CURRENT_PLUGIN_IDS.get().peek();
        Provider<Injector> scoped = owner == null ? null : value.plugins.get(owner);
        if (owner != null && scoped == null && value.plugins.containsKey(owner)) {
            throw new IllegalStateException("Plugin injector is not ready during module construction/configuration: " + owner);
        }
        return scoped == null ? value.root : scoped.get();
    }

    public static void setInjector(Injector injector) {
        setInjector(injector, Collections.emptyMap());
    }

    /** Publish the aggregate bindings and stable plugin scopes together. */
    public static synchronized void setInjector(Injector injector, Map<String, Provider<Injector>> plugins) {
        injectorState = injector == null ? null : new InjectorState(injector, plugins);
    }

    public static synchronized void clearInjector(Injector injector) {
        InjectorState current = injectorState;
        if (current != null && current.root == injector) {
            injectorState = null;
        }
    }

    public static OverlayBackend getOverlayBackend() {
        OverlayBackend value = overlayBackend;
        if (value == null) {
            throw new IllegalStateException(
                "Titan Java overlay backend is not available for this client tab yet.");
        }
        return value;
    }

    public static void setOverlayBackend(OverlayBackend backend) {
        overlayBackend = backend;
    }

    public static void clearOverlayBackend(OverlayBackend backend) {
        if (overlayBackend == backend) {
            overlayBackend = null;
        }
    }

    /** The host-packed target tag, or empty without an overlay backend that can pack. */
    public static OptionalLong packTargetTag(int tileX, int tileY, int plane, int kind,
                                             int index, int worldViewId) {
        OverlayBackend backend = overlayBackend;
        OptionalLong packed = backend == null
            ? null
            : backend.packTargetTag(tileX, tileY, plane, kind, index, worldViewId);
        return packed == null ? OptionalLong.empty() : packed;
    }

    public static void setActorResolver(ActorResolver resolver) {
        actorResolver = resolver;
    }

    public static void clearActorResolver(ActorResolver resolver) {
        if (actorResolver == resolver) {
            actorResolver = null;
        }
    }

    public static void setLiveStateBackend(LiveStateBackend backend) {
        liveStateBackend = backend;
    }

    public static void clearLiveStateBackend(LiveStateBackend backend) {
        if (liveStateBackend == backend) {
            liveStateBackend = null;
        }
    }

    public static WebWalkerBackend getWebWalkerBackend() {
        WebWalkerBackend value = webWalkerBackend;
        if (value == null) {
            throw new IllegalStateException(
                "Titan Java web walker backend is not available for this client tab yet.");
        }
        return value;
    }

    public static void setWebWalkerBackend(WebWalkerBackend backend) {
        webWalkerBackend = backend;
    }

    public static void clearWebWalkerBackend(WebWalkerBackend backend) {
        if (webWalkerBackend == backend) {
            webWalkerBackend = null;
        }
    }

    public static WorldMapBackend getWorldMapBackend() {
        WorldMapBackend value = worldMapBackend;
        if (value == null) {
            throw new IllegalStateException(
                "Titan Java world-map backend is not available for this client tab yet.");
        }
        return value;
    }

    public static void setWorldMapBackend(WorldMapBackend backend) {
        worldMapBackend = backend;
    }

    public static void clearWorldMapBackend(WorldMapBackend backend) {
        if (worldMapBackend == backend) {
            worldMapBackend = null;
        }
    }

    public static ItemPricesBackend getItemPricesBackend() {
        ItemPricesBackend value = itemPricesBackend;
        return value == null ? ItemPricesBackend.UNAVAILABLE : value;
    }

    public static ItemSpritesBackend getItemSpritesBackend() {
        ItemSpritesBackend value = itemSpritesBackend;
        return value == null ? ItemSpritesBackend.UNAVAILABLE : value;
    }
    public static void setItemSpritesBackend(ItemSpritesBackend backend) { itemSpritesBackend = backend; }
    public static void clearItemSpritesBackend(ItemSpritesBackend backend) {
        if (itemSpritesBackend == backend) itemSpritesBackend = null;
    }
    public static CacheFilesBackend getCacheFilesBackend() {
        CacheFilesBackend value = cacheFilesBackend;
        return value == null ? CacheFilesBackend.UNAVAILABLE : value;
    }
    public static void setCacheFilesBackend(CacheFilesBackend backend) { cacheFilesBackend = backend; }
    public static void clearCacheFilesBackend(CacheFilesBackend backend) {
        if (cacheFilesBackend == backend) cacheFilesBackend = null;
    }
    public static GameDataBackend getGameDataBackend() {
        GameDataBackend value = gameDataBackend;
        return value == null ? GameDataBackend.UNAVAILABLE : value;
    }
    public static void setGameDataBackend(GameDataBackend backend) { gameDataBackend = backend; }
    public static void clearGameDataBackend(GameDataBackend backend) {
        if (gameDataBackend == backend) gameDataBackend = null;
    }
    public static UiAssetsBackend getUiAssetsBackend() {
        UiAssetsBackend value = uiAssetsBackend;
        return value == null ? UiAssetsBackend.UNAVAILABLE : value;
    }
    public static void setUiAssetsBackend(UiAssetsBackend backend) { uiAssetsBackend = backend; }
    public static void clearUiAssetsBackend(UiAssetsBackend backend) {
        if (uiAssetsBackend == backend) uiAssetsBackend = null;
    }
    public static void setItemPricesBackend(ItemPricesBackend backend) { itemPricesBackend = backend; }
    public static void clearItemPricesBackend(ItemPricesBackend backend) {
        if (itemPricesBackend == backend) itemPricesBackend = null;
    }

    public static ScreenshotBackend getScreenshotBackend() {
        ScreenshotBackend value = screenshotBackend;
        if (value == null) {
            throw new IllegalStateException(
                "Titan Java screenshot backend is not available for this client tab yet.");
        }
        return value;
    }

    public static void setScreenshotBackend(ScreenshotBackend backend) {
        screenshotBackend = backend;
    }

    public static void clearScreenshotBackend(ScreenshotBackend backend) {
        if (screenshotBackend == backend) {
            screenshotBackend = null;
        }
    }

    public static boolean liveExists(Object value) {
        LiveStateBackend backend = liveStateBackend;
        if (isDetachedSnapshot(value)) return true;
        return backend == null || value == null || backend.exists(value);
    }

    /** Widget reads are by address, so detached snapshots read the live widget too. */
    public static String widgetName(net.titan.api.WidgetAddress address) {
        LiveStateBackend backend = liveStateBackend;
        return backend == null || address == null ? null : backend.widgetName(address);
    }
    public static String widgetPrimaryText(net.titan.api.WidgetAddress address) {
        LiveStateBackend backend = liveStateBackend;
        return backend == null || address == null ? null : backend.widgetPrimaryText(address);
    }
    public static String[] widgetActions(net.titan.api.WidgetAddress address) {
        LiveStateBackend backend = liveStateBackend;
        return backend == null || address == null ? null : backend.widgetActions(address);
    }
    public static java.util.OptionalInt widgetScrollHeight(net.titan.api.WidgetAddress address) {
        LiveStateBackend backend = liveStateBackend;
        return backend == null || address == null ? java.util.OptionalInt.empty() : backend.widgetScrollHeight(address);
    }
    public static Object[] widgetInventoryTransmitListener(net.titan.api.WidgetAddress address) {
        LiveStateBackend backend = liveStateBackend;
        if (backend == null || address == null)
            throw new UnsupportedOperationException("Widget inventory-transmit reads require an active host and widget address");
        return backend.widgetInventoryTransmitListener(address);
    }
    public static Object[] widgetKeyListener(net.titan.api.WidgetAddress address) {
        LiveStateBackend backend = liveStateBackend;
        if (backend == null || address == null)
            throw new UnsupportedOperationException("Widget key reads require an active host and widget address");
        return backend.widgetKeyListener(address);
    }

    /** SDK 162 camera controls live on the Client, so snapshots read them live too. */
    public static Boolean cameraPitchUnlocked() {
        LiveStateBackend backend = liveStateBackend;
        return backend == null ? null : backend.cameraPitchUnlocked();
    }
    public static boolean setCameraPitchUnlocked(boolean unlocked) {
        LiveStateBackend backend = liveStateBackend;
        return backend != null && backend.setCameraPitchUnlocked(unlocked);
    }
    public static Integer cameraPitchTarget() {
        LiveStateBackend backend = liveStateBackend;
        return backend == null ? null : backend.cameraPitchTarget();
    }
    public static boolean setCameraPitchTarget(int pitch) {
        LiveStateBackend backend = liveStateBackend;
        return backend != null && backend.setCameraPitchTarget(pitch);
    }
    public static int[] viewportFov() {
        LiveStateBackend backend = liveStateBackend;
        int[] values = backend == null ? null : backend.viewportFov();
        return values != null && values.length == 2 ? values : null;
    }
    public static boolean setViewportFov(int smallViewport, int largeViewport) {
        LiveStateBackend backend = liveStateBackend;
        return backend != null && backend.setViewportFov(smallViewport, largeViewport);
    }
    public static int[] viewportFovClamp() {
        LiveStateBackend backend = liveStateBackend;
        int[] values = backend == null ? null : backend.viewportFovClamp();
        return values != null && values.length == 4 ? values : null;
    }
    public static boolean setViewportFovClamp(int fovMin, int fovMax, int zoomMin, int zoomMax) {
        LiveStateBackend backend = liveStateBackend;
        return backend != null && backend.setViewportFovClamp(fovMin, fovMax, zoomMin, zoomMax);
    }

    public static String actorOverheadText(Actor actor) {
        LiveStateBackend backend = liveStateBackend;
        return backend == null || actor == null || isDetachedSnapshot(actor) ? null : backend.actorOverheadText(actor.entityPtr());
    }
    public static net.titan.api.ActorAnimationProgress actorAnimationProgress(Actor actor) {
        LiveStateBackend backend = liveStateBackend;
        if (backend == null) return net.titan.api.ActorAnimationProgress.failure(net.titan.api.ActorDataStatus.UNAVAILABLE);
        if (actor == null || isDetachedSnapshot(actor))
            return net.titan.api.ActorAnimationProgress.failure(net.titan.api.ActorDataStatus.INVALID_ACTOR);
        return backend.actorAnimationProgress(actor);
    }
    public static net.titan.api.NpcModelOverrides npcModelOverrides(net.titan.api.NPC npc) {
        LiveStateBackend backend = liveStateBackend;
        if (backend == null) return net.titan.api.NpcModelOverrides.failure(net.titan.api.ActorDataStatus.UNAVAILABLE);
        if (npc == null || isDetachedSnapshot(npc))
            return net.titan.api.NpcModelOverrides.failure(net.titan.api.ActorDataStatus.INVALID_ACTOR);
        return backend.npcModelOverrides(npc);
    }
    public static Integer actorOverheadTextCycles(Actor actor) {
        LiveStateBackend backend = liveStateBackend;
        return backend == null || actor == null || isDetachedSnapshot(actor) ? null : backend.actorOverheadTextCycles(actor.entityPtr());
    }

    public static <T> T currentLive(T value) {
        LiveStateBackend backend = liveStateBackend;
        if (isDetachedSnapshot(value)) return value;
        return backend == null || value == null ? value : backend.current(value);
    }

    public static String liveIdentity(Object value) {
        LiveStateBackend backend = liveStateBackend;
        if (isDetachedSnapshot(value)) return null;
        return backend == null || value == null ? null : backend.identity(value);
    }

    public static boolean liveEquals(Object self, Object other) {
        if (self == other) return true;
        if (self == null || other == null || self.getClass() != other.getClass()) return false;
        String identity = liveIdentity(self);
        return identity != null && identity.equals(liveIdentity(other));
    }

    public static int liveHashCode(Object value) {
        String identity = liveIdentity(value);
        return identity != null ? identity.hashCode() : System.identityHashCode(value);
    }

    public static <T> T snapshotLive(T value) {
        LiveStateBackend backend = liveStateBackend;
        if (backend != null && value != null) return backend.snapshot(value);
        return detachedCopy(value);
    }

    @SuppressWarnings("unchecked")
    private static <T> T detachedCopy(T value) {
        return detachedCopy(value, new IdentityHashMap<>());
    }

    @SuppressWarnings("unchecked")
    private static <T> T detachedCopy(T value, IdentityHashMap<Object, Object> seen) {
        if (value == null) return null;
        Object existing = seen.get(value);
        if (existing != null) return (T) existing;
        try {
            Class<?> type = value.getClass();
            Constructor<?> ctor = type.getDeclaredConstructor();
            ctor.setAccessible(true);
            Object copy = ctor.newInstance();
            seen.put(value, copy);
            for (Class<?> cursor = type; cursor != null && cursor != Object.class;
                    cursor = cursor.getSuperclass()) {
                for (Field field : cursor.getDeclaredFields()) {
                    if (Modifier.isStatic(field.getModifiers())) continue;
                    field.setAccessible(true);
                    field.set(copy, detachedValue(field.get(value), seen));
                }
            }
            markDetachedSnapshot(copy);
            return (T) copy;
        } catch (ReflectiveOperationException | RuntimeException ignored) {
            return value;
        }
    }

    private static Object detachedValue(Object value, IdentityHashMap<Object, Object> seen) {
        if (value instanceof List<?>) {
            List<?> raw = (List<?>) value;
            List<Object> out = new ArrayList<>(raw.size());
            for (Object item : raw) out.add(detachedValue(item, seen));
            return out;
        }
        if (isSdkObject(value)) return detachedCopy(value, seen);
        return value;
    }

    private static boolean isSdkObject(Object value) {
        if (value == null) return false;
        Package pkg = value.getClass().getPackage();
        return pkg != null && pkg.getName().startsWith("net.titan.api");
    }

    // The "liveHandle" Field per class, resolved once. This ran uncached on
    // every SDK accessor (via currentLive/liveExists/liveIdentity). ClassValue
    // is keyed on the Class and collected with it, so plugin hot-reload does not
    // leak classes (unlike a ConcurrentMap<Class,..> would). A sentinel marks
    // classes that have no such field.
    private static final Field NO_LIVE_HANDLE;

    static {
        Field placeholder = null;
        try {
            placeholder = LiveHandleHolder.class.getDeclaredField("placeholder");
        } catch (NoSuchFieldException ignored) {
        }
        NO_LIVE_HANDLE = placeholder;
    }

    private static final class LiveHandleHolder {
        @SuppressWarnings("unused") private boolean placeholder;
    }

    private static final ClassValue<Field> LIVE_HANDLE_FIELD = new ClassValue<Field>() {
        @Override protected Field computeValue(Class<?> type) {
            try {
                Field f = type.getDeclaredField("liveHandle");
                f.setAccessible(true);
                return f;
            } catch (NoSuchFieldException | RuntimeException ex) {
                return NO_LIVE_HANDLE;
            }
        }
    };

    private static Field liveHandleField(Object value) {
        if (value == null) return null;
        Field f = LIVE_HANDLE_FIELD.get(value.getClass());
        return f == NO_LIVE_HANDLE ? null : f;
    }

    private static boolean isDetachedSnapshot(Object value) {
        Field field = liveHandleField(value);
        if (field == null) return false;
        try {
            return !field.getBoolean(value);
        } catch (IllegalAccessException | RuntimeException ignored) {
            return false;
        }
    }

    private static void markDetachedSnapshot(Object value) {
        Field field = liveHandleField(value);
        if (field == null) return;
        try {
            field.setBoolean(value, false);
        } catch (IllegalAccessException | RuntimeException ignored) {
        }
    }

    public static InteractionBackend getInteractionBackend() {
        InteractionBackend value = interactionBackend;
        if (value == null) {
            throw new IllegalStateException(
                "Titan Java interaction backend is not available for this client tab yet.");
        }
        return value;
    }

    public static void setInteractionBackend(InteractionBackend backend) {
        interactionBackend = backend;
    }

    public static void clearInteractionBackend(InteractionBackend backend) {
        if (interactionBackend == backend) {
            interactionBackend = null;
        }
    }

    public static MouseBackend getMouseBackend() {
        MouseBackend value = mouseBackend;
        if (value == null) {
            throw new IllegalStateException(
                "Titan Java mouse backend is not available for this client tab yet.");
        }
        return value;
    }

    public static void setMouseBackend(MouseBackend backend) {
        mouseBackend = backend;
    }

    public static void clearMouseBackend(MouseBackend backend) {
        if (mouseBackend == backend) {
            mouseBackend = null;
        }
    }

    public static SchedulerBackend getSchedulerBackend() {
        SchedulerBackend value = schedulerBackend;
        if (value == null) {
            throw new IllegalStateException(
                "Titan Java scheduler backend is not available for this client tab yet.");
        }
        return value;
    }

    public static void setSchedulerBackend(SchedulerBackend backend) {
        schedulerBackend = backend;
    }

    public static void clearSchedulerBackend(SchedulerBackend backend) {
        if (schedulerBackend == backend) {
            schedulerBackend = null;
        }
    }

    public static BreakHandlerBackend getBreakHandlerBackend() {
        BreakHandlerBackend value = breakHandlerBackend;
        if (value == null) {
            throw new IllegalStateException(
                "Titan Java Break Handler backend is not available for this client tab yet.");
        }
        return value;
    }

    public static void setBreakHandlerBackend(BreakHandlerBackend backend) {
        breakHandlerBackend = backend;
    }

    public static void clearBreakHandlerBackend(BreakHandlerBackend backend) {
        if (breakHandlerBackend == backend) {
            breakHandlerBackend = null;
        }
    }

    public static CrossTabBackend getCrossTabBackend() {
        CrossTabBackend value = crossTabBackend;
        if (value == null) {
            throw new IllegalStateException(
                "Titan Java Cross-Tab Store backend is not available for this client tab yet.");
        }
        return value;
    }

    public static void setCrossTabBackend(CrossTabBackend backend) {
        crossTabBackend = backend;
    }

    public static void clearCrossTabBackend(CrossTabBackend backend) {
        if (crossTabBackend == backend) {
            crossTabBackend = null;
        }
    }

    public static PreviewPillBackend getPreviewPillBackend() {
        PreviewPillBackend value = previewPillBackend;
        if (value == null) {
            throw new IllegalStateException(
                "Titan Java preview pill backend is not available for this client tab yet.");
        }
        return value;
    }

    public static void setPreviewPillBackend(PreviewPillBackend backend) {
        previewPillBackend = backend;
    }

    public static void clearPreviewPillBackend(PreviewPillBackend backend) {
        if (previewPillBackend == backend) {
            previewPillBackend = null;
        }
    }

    public static Optional<Actor> resolveInteracting(int interactingIndex, int interactingType) {
        return resolveInteracting(interactingIndex, interactingType, -1);
    }

    public static Optional<Actor> resolveInteracting(int interactingIndex,
                                                     int interactingType,
                                                     int worldViewId) {
        ActorResolver value = actorResolver;
        if (value == null) return Optional.empty();
        Optional<Actor> actor = value.resolveInteracting(interactingIndex, interactingType, worldViewId);
        return actor == null ? Optional.empty() : actor;
    }

    public static String currentPluginId() {
        Deque<String> stack = CURRENT_PLUGIN_IDS.get();
        String value = stack.peek();
        if (value == null || value.isEmpty()) {
            throw new IllegalStateException(
                "Titan Java plugin context is not active. Create overlay panels from plugin construction or callbacks.");
        }
        return value;
    }

    public static void enterPlugin(String pluginId) {
        CURRENT_PLUGIN_IDS.get().push(pluginId);
    }

    public static void leavePlugin() {
        Deque<String> stack = CURRENT_PLUGIN_IDS.get();
        if (!stack.isEmpty()) stack.pop();
        if (stack.isEmpty()) CURRENT_PLUGIN_IDS.remove();
    }

    public static void registerOverlayPanel(String pluginId, OverlayPanel panel) {
        if (pluginId == null || pluginId.isEmpty() || panel == null) return;
        synchronized (OVERLAY_PANEL_LOCK) {
            OVERLAY_PANELS.computeIfAbsent(pluginId, ignored -> new ArrayList<>()).add(panel);
        }
    }

    public static void unregisterOverlayPanel(String pluginId, OverlayPanel panel) {
        if (pluginId == null || pluginId.isEmpty() || panel == null) return;
        synchronized (OVERLAY_PANEL_LOCK) {
            List<OverlayPanel> panels = OVERLAY_PANELS.get(pluginId);
            if (panels == null) return;
            panels.remove(panel);
            if (panels.isEmpty()) OVERLAY_PANELS.remove(pluginId);
        }
    }

    public static void closeOverlayPanels(String pluginId) {
        List<OverlayPanel> panels;
        synchronized (OVERLAY_PANEL_LOCK) {
            panels = OVERLAY_PANELS.remove(pluginId);
            if (panels == null || panels.isEmpty()) return;
            panels = new ArrayList<>(panels);
        }
        closePanels(panels);
    }

    public static void closeAllOverlayPanels() {
        List<OverlayPanel> panels = new ArrayList<>();
        synchronized (OVERLAY_PANEL_LOCK) {
            for (List<OverlayPanel> value : OVERLAY_PANELS.values()) {
                panels.addAll(value);
            }
            OVERLAY_PANELS.clear();
        }
        closePanels(panels);
    }

    private static void closePanels(List<OverlayPanel> panels) {
        Throwable first = null;
        for (OverlayPanel panel : panels) {
            try {
                panel.close();
            } catch (RuntimeException | Error failure) {
                if (first == null) first = failure;
                else if (first != failure) first.addSuppressed(failure);
            }
        }
        if (first instanceof Error) throw (Error) first;
        if (first != null) throw (RuntimeException) first;
    }
}
