package net.titan.api.internal;

import net.titan.api.plugins.Plugin;

/** set carries a scalar, structured events a flat scalar map and configure immutable preferences. */
@FunctionalInterface
public interface RecordingBackend {
    boolean recordingSignal(Plugin owner, String operation, String key, Object value);
}
