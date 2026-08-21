package fr.xephi.authme.platform;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.TextComponent;
import net.kyori.adventure.text.format.TextColor;
import net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import static org.hamcrest.MatcherAssert.assertThat;
import static org.hamcrest.Matchers.contains;
import static org.hamcrest.Matchers.equalTo;
import static org.hamcrest.Matchers.hasItem;

/**
 * Tests for {@link PaperMessageRenderer}.
 */
class PaperMessageRendererTest {

    private final PaperMessageRenderer renderer = new PaperMessageRenderer();

    @Test
    void shouldLeaveLegacyMessagesOnLegacyPath() {
        String message = "&c&lERROR &8» &7Incorrect password!";

        assertThat(renderer.detectFormat(message), equalTo(MessageFormat.LEGACY));
    }

    @Test
    void shouldRenderGradient() {
        Component result = renderer.render("<gradient:#ff0000:#00ff00>AB</gradient>");

        assertThat(plainText(result), equalTo("AB"));
        assertThat(textColors(result), contains(TextColor.color(0xff0000), TextColor.color(0x00ff00)));
    }

    @Test
    void shouldRenderHexColor() {
        Component result = renderer.render("<#12abef>Hex</#12abef>");

        assertThat(plainText(result), equalTo("Hex"));
        assertThat(textColors(result), hasItem(TextColor.color(0x12abef)));
    }

    @Test
    void shouldPreserveLiteralCommandArgumentsInFormattedMessage() {
        String message = "<green>/register <password> <confirmPassword></green>";

        assertThat(renderer.detectFormat(message), equalTo(MessageFormat.MINIMESSAGE));
        assertThat(plainText(renderer.render(message)), equalTo("/register <password> <confirmPassword>"));
    }

    @Test
    void shouldTreatPlaceholderValuesAsLiteralComponents() {
        String placeholderValue = "<red>text</red> <gradient:red:blue>text</gradient> &clegacy <password>";
        String template = "<gradient:#ff3b3b:#ffb347>Hello %username% / %displayname% / %valid_chars</gradient>";
        Map<String, String> placeholders = Map.of(
            "%username%", placeholderValue,
            "%displayname%", placeholderValue,
            "%valid_chars", placeholderValue);

        Component result = renderer.render(template, placeholders);

        assertThat(plainText(result), equalTo(
            "Hello " + placeholderValue + " / " + placeholderValue + " / " + placeholderValue));
    }

    @Test
    void shouldLeaveLegacyCodesLiteralInMiniMessageTemplate() {
        String message = "<red>MiniMessage</red> &aLegacy";

        assertThat(renderer.detectFormat(message), equalTo(MessageFormat.MINIMESSAGE));
        assertThat(plainText(renderer.render(message)), equalTo("MiniMessage &aLegacy"));
    }

    @Test
    void shouldTreatLegacyDisplayNameFormattingAsLiteralPlaceholderText() {
        String template = "<green>Hello %displayname%</green>";

        Component result = renderer.render(template, Map.of("%displayname%", "§cName"));

        assertThat(plainText(result), equalTo("Hello §cName"));
    }

    @Test
    void shouldNotDetectOrdinaryAngleBracketTextAsMiniMessage() {
        assertThat(renderer.detectFormat("Usage: /login <password>"), equalTo(MessageFormat.LEGACY));
        assertThat(renderer.detectFormat("Contact <server admin> for help"), equalTo(MessageFormat.LEGACY));
    }

    @Test
    void shouldRenderMultilineMessageWithinFormattingTag() {
        Component result = renderer.render("<green>First line\nSecond line</green>");

        assertThat(plainText(result), equalTo("First line\nSecond line"));
    }

    @Test
    void shouldSupportFormattingDecorationsAndReset() {
        String message = "<bold>b</bold><italic>i</italic><underlined>u</underlined>"
            + "<strikethrough>s</strikethrough><obfuscated>o</obfuscated><reset>r";

        assertThat(renderer.detectFormat(message), equalTo(MessageFormat.MINIMESSAGE));
        assertThat(plainText(renderer.render(message)), equalTo("biusor"));
    }

    private static String plainText(Component component) {
        return PlainTextComponentSerializer.plainText().serialize(component);
    }

    private static List<TextColor> textColors(Component component) {
        List<TextColor> colors = new ArrayList<>();
        collectTextColors(component, null, colors);
        return colors;
    }

    private static void collectTextColors(Component component, TextColor inheritedColor, List<TextColor> colors) {
        TextColor color = component.color() == null ? inheritedColor : component.color();
        if (component instanceof TextComponent textComponent && !textComponent.content().isEmpty() && color != null) {
            colors.add(color);
        }
        for (Component child : component.children()) {
            collectTextColors(child, color, colors);
        }
    }
}
