package fun.oxean.streamotes;

import java.lang.invoke.MethodHandles;
import java.lang.invoke.VarHandle;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.regex.Pattern;
import net.minecraft.client.ComponentCollector;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.FormattedText;
import net.minecraft.network.chat.Style;
import xeed.mc.streamotes.Compat;
import xeed.mc.streamotes.emoticon.Emoticon;

public final class ChatLayers {
    public static final int PLACEHOLDER = 0xFFFC;
    public static final int WIDE = 1;
    public static final int FLIP_X = 2;
    public static final int FLIP_Y = 4;
    public static final int LEFT = 8;
    public static final int RIGHT = 16;
    public static final int ROTATED = LEFT | RIGHT;
    private static final int NO_SPACE = 32;
    private static final int OVERLAY = 64;
    public static final int PARTY = 128;
    public static final int CURSED = 256;
    public static final int SHAKE = 512;
    private static final String MARKER = "oxean_streamotes:";
    private static final String[] MARKS = new String[1024];
    private static final Pattern PARTS = Pattern.compile("\\h+|\\S+|\\s", Pattern.UNICODE_CHARACTER_CLASS);
    private static final VarHandle ZERO_WIDTH = zeroWidthField();

    static {
        for (int i = 0; i < MARKS.length; i++) {
            MARKS[i] = MARKER + (char) (0x100 + i);
        }
    }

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

    public static int flags(Style style) {
        String marker = style.getInsertion();
        if (marker == null || marker.length() != MARKER.length() + 1 || !marker.startsWith(MARKER)) {
            return -1;
        }
        int flags = marker.charAt(MARKER.length()) - 0x100;
        return flags >= 0 && flags < MARKS.length ? flags : -1;
    }

    public static boolean isOverlay(int flags) {
        return (flags & OVERLAY) != 0;
    }

    public static float lineHeight(Minecraft client) {
        return client.font.lineHeight + (float) (client.options.chatLineSpacing().get() * 8);
    }

    public static Size size(Emoticon icon, int flags, float height) {
        float width = icon.getRenderWidth(height);
        if (width <= 0) {
            return new Size(0, height);
        }
        if ((flags & ROTATED) != 0) {
            if ((flags & WIDE) != 0) {
                return new Size(height, height);
            }
            float scale = Math.min(1, height / width);
            return new Size(Math.max(height * .65f, height * scale), width * scale);
        }
        return new Size((flags & WIDE) == 0 ? width : Math.max(width, height * 4), height);
    }

    public static float advance(Emoticon icon, int flags) {
        return isOverlay(flags) ? 0 : size(icon, flags, lineHeight(Minecraft.getInstance())).width();
    }

    public static FormattedText joinOverlays(FormattedText text) {
        var stack = new Stack();
        text.visit(stack::append, Style.EMPTY);
        stack.flushGroup();
        stack.flushPending();
        return stack.changed ? stack.output.getResultOrEmpty() : text;
    }

    public record Size(float width, float height) {
    }

    record Layer(Emoticon emote, Style style, List<String> prefixes, List<String> suffixes, boolean explicit) {
        Layer appendSuffix(String token) {
            var tokens = new ArrayList<>(suffixes);
            if (!tokens.contains(token)) {
                tokens.add(token);
            }
            return new Layer(emote, style.withInsertion(MARKS[flags(style) | suffix(token)]), prefixes, List.copyOf(tokens), explicit);
        }
    }

    private static int modifier(String token) {
        return switch (token) {
            case "w!" -> WIDE;
            case "h!" -> FLIP_X;
            case "v!" -> FLIP_Y;
            case "l!" -> LEFT;
            case "r!" -> RIGHT;
            case "z!" -> NO_SPACE;
            case "p!" -> PARTY;
            case "c!" -> CURSED;
            case "s!" -> SHAKE;
            default -> 0;
        };
    }

    private static int suffix(String token) {
        return switch (token) {
            case "ffzW" -> WIDE;
            case "ffzX" -> FLIP_X;
            case "ffzY" -> FLIP_Y;
            case "ffzCursed" -> CURSED;
            default -> 0;
        };
    }

    private static final class Stack {
        private final ComponentCollector output = new ComponentCollector();
        private final List<FormattedText> pending = new ArrayList<>();
        private final List<Layer> group = new ArrayList<>();
        private final List<String> modifierTokens = new ArrayList<>();
        private boolean explicitOverlay;
        private int modifiers;
        private int prefixStart;
        private boolean changed;

        private Optional<Void> append(Style style, String value) {
            var emote = Compat.getEmote(style);
            if (emote != null && value.equals(emote.getName())) {
                appendToken(value, style, emote);
            } else {
                var parts = PARTS.matcher(value);
                while (parts.find()) {
                    appendToken(parts.group(), style, null);
                }
            }
            return Optional.empty();
        }

        private void appendToken(String value, Style style, Emoticon emote) {
            var span = FormattedText.of(value, style);
            if (value.codePoints().allMatch(Stack::isHorizontalSpace)) {
                pending.add(span);
                return;
            }
            boolean emoteText = emote != null || style.getFont().equals(Compat.getDefaultFont());
            int flag = emoteText ? modifier(value) : 0;
            if (flag != 0) {
                if (modifiers == 0) {
                    prefixStart = pending.size();
                }
                if ((flag & ROTATED) != 0) {
                    modifiers &= ~ROTATED;
                    modifierTokens.removeIf(token -> (modifier(token) & ROTATED) != 0);
                }
                modifiers |= flag;
                if (!modifierTokens.contains(value)) {
                    modifierTokens.add(value);
                }
                pending.add(span);
                return;
            }
            boolean hasBase = !group.isEmpty();
            if (hasBase && modifiers == 0 && !explicitOverlay && emoteText && suffix(value) != 0) {
                group.set(group.size() - 1, group.getLast().appendSuffix(value));
                pending.clear();
                changed = true;
                return;
            }
            if (value.equals("+") && hasBase && modifiers == 0 && !explicitOverlay) {
                explicitOverlay = true;
                pending.add(span);
                return;
            }
            if (emote == null) {
                flushGroup();
                flushPending();
                output.append(span);
                return;
            }
            boolean overlay = hasBase && (explicitOverlay || isOverlay(emote));
            if (!overlay) {
                flushGroup();
            }
            if (overlay || (hasBase && (modifiers & NO_SPACE) != 0)) {
                pending.clear();
            } else if (modifiers != 0) {
                pending.subList(prefixStart, pending.size()).clear();
            }
            int flags = modifiers | (overlay ? OVERLAY : 0);
            group.add(new Layer(emote, style.withInsertion(MARKS[flags]), List.copyOf(modifierTokens), List.of(), explicitOverlay));
            flushPending();
            changed = true;
        }

        private void flushGroup() {
            if (group.isEmpty()) {
                return;
            }
            var hover = EmoteTooltip.hover(group);
            for (var layer : group) {
                output.append(FormattedText.of(Character.toString(PLACEHOLDER), layer.style().withHoverEvent(hover)));
            }
            group.clear();
        }

        private void flushPending() {
            pending.forEach(output::append);
            pending.clear();
            explicitOverlay = false;
            modifiers = 0;
            modifierTokens.clear();
        }

        private static boolean isHorizontalSpace(int code) {
            return code == ' ' || code == '\t' || Character.getType(code) == Character.SPACE_SEPARATOR;
        }
    }
}
