package net.titan.api;

import net.titan.api.plugins.Plugin;
import org.junit.jupiter.api.Test;

import java.lang.invoke.MethodHandles;
import java.lang.reflect.Proxy;
import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class PassiveMouseApiTest {
    @Test void frequenciesUseTheHostsStableValues() {
        assertEquals(1, PassiveMouseFrequency.LOW.value());
        assertEquals(2, PassiveMouseFrequency.NORMAL.value());
        assertEquals(3, PassiveMouseFrequency.HIGH.value());
        assertEquals(3, PassiveMouseFrequency.values().length);
    }

    @Test void olderClientImplementationsKeepTheRequestShapeAndRejection() {
        List<Object[]> calls = new ArrayList<>();
        Client client = (Client) Proxy.newProxyInstance(Client.class.getClassLoader(),
            new Class<?>[]{Client.class}, (proxy, method, args) -> {
                if (method.getName().equals("requestPassiveMouse") &&
                        method.getParameterTypes()[args.length - 1] == int.class) {
                    calls.add(args);
                    return args.length == 3; // This older implementation only accepts untargeted waits.
                }
                return MethodHandles.privateLookupIn(Client.class, MethodHandles.lookup())
                    .unreflectSpecial(method, Client.class).bindTo(proxy).invokeWithArguments(args);
            });
        Plugin plugin = new Plugin() {};
        ScreenPoint target = new ScreenPoint(30, 50);
        assertTrue(client.requestPassiveMouse(plugin, "Fishing", 1800, PassiveMouseFrequency.LOW));
        assertFalse(client.requestPassiveMouse(plugin, target, "Combat", 950, PassiveMouseFrequency.HIGH));
        assertEquals(2, calls.size());
        assertArrayEquals(new Object[]{plugin, "Fishing", 1800}, calls.get(0));
        assertArrayEquals(new Object[]{plugin, target, "Combat", 950}, calls.get(1));

        assertFalse(client.requestPassiveMouse(plugin, "Fishing", 1800, null));
        assertFalse(client.requestPassiveMouse(plugin, target, "Combat", 950, null));
        assertFalse(client.requestPassiveMouse(plugin, null, "Combat", 950, PassiveMouseFrequency.NORMAL));
        assertEquals(2, calls.size());
    }
}
