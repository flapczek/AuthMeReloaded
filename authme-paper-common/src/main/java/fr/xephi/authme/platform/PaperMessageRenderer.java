package fr.xephi.authme.platform;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.minimessage.MiniMessage;
import net.kyori.adventure.text.minimessage.tag.resolver.Placeholder;
import net.kyori.adventure.text.minimessage.tag.resolver.TagResolver;
import net.kyori.adventure.text.minimessage.tag.standard.StandardTags;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.regex.Pattern;

/**
 * Detects and renders MiniMessage formatting supported by the Paper builds.
 */
final class PaperMessageRenderer {

    private static final String NAMED_COLOR = "(?:black|dark_blue|dark_green|dark_aqua|dark_red|dark_purple|gold|"
        + "gray|dark_gray|blue|green|aqua|red|light_purple|yellow|white)";
    private static final String HEX_COLOR = "#[0-9a-f]{6}";
    private static final String COLOR = "(?:" + NAMED_COLOR + '|' + HEX_COLOR + ')';
    private static final Pattern MINIMESSAGE_TAG = Pattern.compile(
        "(?i)<(?:" + COLOR
            + "|(?:color|c):" + COLOR
            + "|gradient:" + COLOR + ':' + COLOR + "(?::[^<>]+)*"
            + "|bold|b|italic|i|em|underlined|u|strikethrough|st|obfuscated|obf|reset)>"
    );

    private final MiniMessage miniMessage = MiniMessage.builder()
        .tags(TagResolver.resolver(
            StandardTags.color(),
            StandardTags.decorations(),
            StandardTags.gradient(),
            StandardTags.reset()))
        .build();

    MessageFormat detectFormat(String message) {
        return MINIMESSAGE_TAG.matcher(message).find()
            ? MessageFormat.MINIMESSAGE
            : MessageFormat.LEGACY;
    }

    Component render(String message) {
        return render(message, Map.of());
    }

    Component render(String message, Map<String, String> placeholders) {
        String resolvedTemplate = message;
        List<TagResolver> resolvers = new ArrayList<>();
        List<Map.Entry<String, String>> orderedPlaceholders = placeholders.entrySet().stream()
            .sorted(Map.Entry.<String, String>comparingByKey(Comparator.comparingInt(String::length).reversed()))
            .toList();
        for (int i = 0; i < orderedPlaceholders.size(); ++i) {
            Map.Entry<String, String> placeholder = orderedPlaceholders.get(i);
            String resolverName = "authme_placeholder_" + i;
            resolvedTemplate = resolvedTemplate.replace(placeholder.getKey(), '<' + resolverName + '>');
            resolvers.add(Placeholder.component(resolverName, Component.text(placeholder.getValue())));
        }
        return miniMessage.deserialize(resolvedTemplate, TagResolver.resolver(resolvers));
    }
}
