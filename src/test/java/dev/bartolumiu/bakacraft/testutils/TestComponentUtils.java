package dev.bartolumiu.bakacraft.testutils;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.event.ClickEvent;
import net.kyori.adventure.text.serializer.legacy.LegacyComponentSerializer;

import java.util.ArrayDeque;
import java.util.Deque;
import java.util.Optional;
import java.util.function.Predicate;

/**
 * Test helpers for working with Adventure Components in unit tests.
 */
public final class TestComponentUtils {
    private TestComponentUtils() {}

    /**
     * Recursively searches a component tree for a component that has a ClickEvent with the given action
     * and whose click value matches the provided predicate.
     */
    public static Optional<Component> findComponentWithClickAction(Component root, ClickEvent.Action action, Predicate<String> valuePredicate) {
        if (root == null) return Optional.empty();
        Deque<Component> dq = new ArrayDeque<>();
        dq.add(root);
        while (!dq.isEmpty()) {
            Component c = dq.poll();
            if (c.clickEvent() != null) {
                ClickEvent ce = c.clickEvent();
                assert ce != null;
                if (ce.action() == action && valuePredicate.test(ce.value())) return Optional.of(c);
            }
            dq.addAll(c.children());
        }
        return Optional.empty();
    }

    /**
     * Serializes the hover event value of the given component to a legacy string.
     * Returns empty string if no hover event or if hover value is not a Component.
     */
    public static String serializeHover(Component component) {
        if (component == null || component.hoverEvent() == null) return "";
        Object hv = component.hoverEvent().value();
        if (!(hv instanceof Component)) return "";
        return LegacyComponentSerializer.legacySection().serialize((Component) hv);
    }

    /**
     * Helper to serialize any component to legacy text
     */
    public static String serialize(Component c) {
        return c == null ? "" : LegacyComponentSerializer.legacySection().serialize(c);
    }
}
