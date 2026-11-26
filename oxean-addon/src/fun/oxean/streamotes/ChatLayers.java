package fun.oxean.streamotes;

import java.lang.invoke.MethodHandles;
import java.lang.invoke.VarHandle;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import net.minecraft.client.ComponentCollector;
import net.minecraft.network.chat.FormattedText;
import net.minecraft.network.chat.Style;
import xeed.mc.streamotes.Compat;
import xeed.mc.streamotes.emoticon.Emoticon;

public final class ChatLayers {
    private static final VarHandle ZERO_WIDTH = zeroWidthField();

    private ChatLayers() {
    }

    private static VarHandle zeroWidthField() {
        try {
            return MethodHandles.privateLookupIn(Emoticon.class, MethodHandles.lookup())
                .findVarHandle(Emoticon.class, "zeroWidth", boolean.class);
        } catch (ReflectiveOperationException error) {
            throw new ExceptionInInitializerError(error);
        }
    }

    public static boolean isOverlay(Emoticon icon) {
        return (boolean) ZERO_WIDTH.get(icon);
    }

    public static FormattedText joinOverlays(FormattedText text) {
        var stack = new Stack();
        text.visit(stack::append, Style.EMPTY);
        stack.flushGap();
        return stack.changed ? stack.output.getResultOrEmpty() : text;
    }

    private static final class Stack {
        private final ComponentCollector output = new ComponentCollector();
        private final List<FormattedText> gap = new ArrayList<>();
        private boolean hasBase;
        private boolean changed;

        private Optional<Void> append(Style style, String value) {
            if (value.isEmpty()) return Optional.empty();
            var span = FormattedText.of(value, style);
            var emote = Compat.getEmote(style);
            if (emote == null && hasBase && value.codePoints().allMatch(Stack::isHorizontalSpace)) {
                gap.add(span);
                return Optional.empty();
            }
            boolean overlay = emote != null && isOverlay(emote);
            if (overlay && hasBase && !gap.isEmpty()) {
                gap.clear();
                changed = true;
            } else {
                flushGap();
            }
            output.append(span);
            hasBase = emote != null && (!overlay || hasBase);
            return Optional.empty();
        }

        private void flushGap() {
            gap.forEach(output::append);
            gap.clear();
        }

        private static boolean isHorizontalSpace(int code) {
            return code == ' ' || code == '\t' || Character.getType(code) == Character.SPACE_SEPARATOR;
        }
    }
}
