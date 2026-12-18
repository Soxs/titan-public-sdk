package net.titan.api;

import com.google.inject.AbstractModule;
import com.google.inject.Guice;
import net.titan.api.internal.InteractionBackend;
import net.titan.api.internal.TitanRuntime;
import net.titan.gamevals.InterfaceID;
import java.lang.reflect.Proxy;
import java.util.List;
import java.util.Optional;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicReference;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class InventoryItemBankTest {
    @Test void anOptionNumberClicksTheBanksOwnBackpack() throws Exception {
        AtomicReference<Object[]> clicked = new AtomicReference<>();
        AtomicBoolean open = new AtomicBoolean();
        Widget bank = new Widget();
        set(bank, "packedId", InterfaceID.Bankmain.ITEMS);
        set(bank, "visible", true);
        Widget shown = new Widget();
        set(shown, "dynamicChildSlot", 4);
        set(shown, "dynamicParentPackedId", InterfaceID.Bankside.ITEMS);
        set(shown, "rootPackedId", InterfaceID.Bankside.ITEMS);
        set(shown, "itemId", 1265);
        set(shown, "visible", true);
        Client client = proxy(Client.class, (name, args) -> {
            if (name.equals("widget"))
                return open.get() && args[0].equals(InterfaceID.Bankmain.ITEMS) ? Optional.of(bank) : Optional.empty();
            if (name.equals("widgetChildren"))
                return args[0].equals(InterfaceID.Bankside.ITEMS) ? List.of(shown) : List.of();
            return null;
        });
        InteractionBackend actions = proxy(InteractionBackend.class, (name, args) -> {
            if (!name.equals("widgetInteractAtPath")) return null;
            clicked.set(args);
            return true;
        });
        var injector = Guice.createInjector(new AbstractModule() {
            @Override protected void configure() { bind(Client.class).toInstance(client); }
        });
        TitanRuntime.setInjector(injector);
        TitanRuntime.setInteractionBackend(actions);
        try {
            InventoryItem item = new InventoryItem();
            set(item, "slot", 4);
            set(item, "id", 1265);
            assertFalse(item.interactInBank(9), "the bank is closed");
            open.set(true);
            assertTrue(item.interactInBank(9));
            assertEquals(MenuAction.CC_OP, clicked.get()[1]);
            assertEquals(9, clicked.get()[2]);
            clicked.set(null);
            assertFalse(item.interactInBank(0));
            assertFalse(item.interactInBank("Wield"), "the menu can't be read");
            set(item, "id", 4151);
            assertFalse(item.interactInBank(9), "another item is in the slot");
            assertNull(clicked.get());
        } finally {
            TitanRuntime.setInteractionBackend(null);
            TitanRuntime.clearInjector(injector);
        }
    }

    private interface Answer { Object of(String name, Object[] args); }

    private static <T> T proxy(Class<T> type, Answer answer) {
        return type.cast(Proxy.newProxyInstance(type.getClassLoader(), new Class<?>[]{type}, (self, method, args) -> {
            if (method.getDeclaringClass() == Object.class)
                return method.getName().equals("hashCode") ? (Object) System.identityHashCode(self)
                    : method.getName().equals("equals") ? (Object) (self == args[0]) : type.getSimpleName();
            Object value = answer.of(method.getName(), args);
            Class<?> wanted = method.getReturnType();
            return value != null ? value : wanted == boolean.class ? (Object) false : wanted == int.class ? (Object) 0 : null;
        }));
    }

    private static void set(Object target, String name, Object value) throws Exception {
        var field = target.getClass().getDeclaredField(name);
        field.setAccessible(true);
        field.set(target, value);
    }
}
