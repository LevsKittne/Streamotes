package fun.oxean.streamotes;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.StringJoiner;
import java.util.WeakHashMap;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.inventory.tooltip.ClientTooltipComponent;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.FontDescription;
import net.minecraft.network.chat.HoverEvent;
import net.minecraft.network.chat.Style;
import net.minecraft.resources.Identifier;
import net.minecraft.util.FormattedCharSequence;

public final class EmoteTooltip {
    private static final Map<Component, EmoteTooltip> TOOLTIPS = new WeakHashMap<>();
    private static final int TITLE = 0xE6EEF8;
    private static final int SECONDARY = 0x8A9BB8;
    private static final int EFFECT = 0x7FD8FF;
    private static final Identifier OXEAN_FONT_FILE = Identifier.fromNamespaceAndPath("oxean", "font/tiny.json");
    private static final FontDescription OXEAN_FONT = new FontDescription.Resource(Identifier.fromNamespaceAndPath("oxean", "tiny"));
    private final FormattedCharSequence preview;

    private EmoteTooltip(List<ChatLayers.Layer> group) {
        preview = FormattedCharSequence.composite(group.stream()
            .map(layer -> FormattedCharSequence.codepoint(ChatLayers.PLACEHOLDER, layer.style().withHoverEvent(null)))
            .toList());
    }

    static HoverEvent.ShowText hover(List<ChatLayers.Layer> group) {
        var title = new StringJoiner(" + ");
        var syntax = new StringBuilder();
        var effects = new ArrayList<String>();
        var sourceLines = new ArrayList<String>();
        for (var layer : group) {
            title.add(layer.emote().getName());
            String details = layer.emote().getTooltip().getString();
            int newline = details.indexOf('\n');
            String source = newline < 0 ? layer.emote().getSource() : details.substring(newline + 1).strip();
            sourceLines.add(group.size() == 1 ? source : layer.emote().getName() + " · " + source);
            if (!syntax.isEmpty()) {
                syntax.append(layer.explicit() ? " + " : " ");
            }
            for (String token : layer.prefixes()) {
                syntax.append(token).append(' ');
                addEffect(effects, token);
            }
            syntax.append(layer.emote().getName());
            for (String token : layer.suffixes()) {
                syntax.append(' ').append(token);
                addEffect(effects, token);
            }
        }

        var text = Component.literal(title.toString()).withColor(TITLE).withStyle(ChatFormatting.BOLD);
        for (String sourceLine : sourceLines) {
            text.append("\n").append(Component.literal(sourceLine).withStyle(Style.EMPTY.withColor(SECONDARY).withBold(false)));
        }
        if (!effects.isEmpty()) {
            text.append("\n").append(Component.literal(String.join(" · ", effects))
                .withStyle(Style.EMPTY.withColor(EFFECT).withBold(false)));
        }
        if (!effects.isEmpty() || group.size() > 1) {
            text.append("\n").append(Component.literal(syntax.toString()).withColor(TITLE));
        }
        TOOLTIPS.put(text, new EmoteTooltip(group));
        return new HoverEvent.ShowText(text);
    }

    public static List<ClientTooltipComponent> layout(Component text, Font font, int maxWidth) {
        var tooltip = TOOLTIPS.get(text);
        if (tooltip == null) {
            return List.of();
        }
        List<ClientTooltipComponent> parts = new ArrayList<>();
        int naturalWidth = font.width(tooltip.preview);
        if (naturalWidth > 0) {
            float height = ChatLayers.lineHeight(Minecraft.getInstance());
            float scale = Math.min(2.8f, (float) maxWidth / naturalWidth);
            parts.add(new Preview(tooltip.preview, (int) Math.ceil(naturalWidth * scale),
                (int) Math.ceil(height * scale) + 6, scale, 1 + (int) Math.ceil((height - font.lineHeight) * .5)));
        }
        Component labels = Minecraft.getInstance().getResourceManager().getResource(OXEAN_FONT_FILE).isPresent()
            ? text.copy().withStyle(style -> style.withFont(OXEAN_FONT)) : text;
        var lines = font.split(labels, maxWidth);
        int top = 0;
        int bottom = font.lineHeight;
        for (var line : lines) {
            var bounds = font.prepareText(line, 0, 0, 0xFFFFFFFF, false, false, 0).bounds();
            top = Math.min(top, bounds.top());
            bottom = Math.max(bottom, bounds.bottom());
        }
        for (var line : lines) {
            parts.add(new CenteredText(line, -top, bottom - top + 1));
        }
        return parts;
    }

    private static void addEffect(List<String> effects, String token) {
        String label = switch (token) {
            case "w!", "ffzW" -> "Шире";
            case "h!", "ffzX" -> "Отражение по горизонтали";
            case "v!", "ffzY" -> "Отражение по вертикали";
            case "l!" -> "Поворот влево";
            case "r!" -> "Поворот вправо";
            case "z!" -> "Без пробела";
            case "p!" -> "Вечеринка";
            case "c!", "ffzCursed" -> "Проклятый";
            case "s!" -> "Дрожание";
            default -> token;
        };
        if (!effects.contains(label)) {
            effects.add(label);
        }
    }

    private record CenteredText(FormattedCharSequence line, int baselineOffset, int rowHeight) implements ClientTooltipComponent {
        @Override
        public int getWidth(Font font) {
            return font.width(line);
        }

        @Override
        public int getHeight(Font font) {
            return rowHeight;
        }

        @Override
        public void extractImage(Font font, int x, int y, int width, int height, GuiGraphicsExtractor graphics) {
            graphics.text(font, line, x + (width - getWidth(font)) / 2, y + baselineOffset, 0xFFFFFFFF, false);
        }
    }

    private record Preview(FormattedCharSequence image, int width, int height, float scale, int baseline) implements ClientTooltipComponent {
        @Override
        public int getWidth(Font font) {
            return width;
        }

        @Override
        public int getHeight(Font font) {
            return height;
        }

        @Override
        public void extractImage(Font font, int x, int y, int width, int height, GuiGraphicsExtractor graphics) {
            var pose = graphics.pose();
            pose.pushMatrix();
            try {
                pose.translate(x + (width - this.width) * .5f, y + 2);
                pose.scale(scale, scale);
                graphics.text(font, image, 0, baseline, 0xFFFFFFFF, false);
            } finally {
                pose.popMatrix();
            }
        }
    }
}
