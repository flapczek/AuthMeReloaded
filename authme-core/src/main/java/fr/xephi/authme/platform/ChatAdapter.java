package fr.xephi.authme.platform;

import org.bukkit.command.CommandSender;
import org.bukkit.event.player.PlayerKickEvent;

import java.util.Map;

/**
 * Platform-specific chat and kick behavior.
 * Paper 1.21+ overrides {@link #getKickReason} to use the Adventure API.
 */
public interface ChatAdapter {

    /**
     * Detects the formatting syntax of a raw translated message.
     *
     * @param message the message before placeholder replacement
     * @return the formatting syntax to use
     */
    default MessageFormat detectMessageFormat(String message) {
        return MessageFormat.LEGACY;
    }

    /**
     * Sends a translated chat message using the selected formatting syntax.
     *
     * @param sender the message recipient
     * @param message the message after placeholder replacement
     * @param format the formatting syntax selected from the raw message
     */
    default void sendMessage(CommandSender sender, String message, MessageFormat format) {
        sender.sendMessage(message);
    }

    /**
     * Sends a translated chat message with literal placeholder values.
     *
     * @param sender the message recipient
     * @param message the message template
     * @param format the formatting syntax selected from the raw message
     * @param placeholders placeholder tokens mapped to their literal values
     */
    default void sendMessage(CommandSender sender, String message, MessageFormat format,
                             Map<String, String> placeholders) {
        String resolvedMessage = message;
        for (Map.Entry<String, String> entry : placeholders.entrySet()) {
            resolvedMessage = resolvedMessage.replace(entry.getKey(), entry.getValue());
        }
        sendMessage(sender, resolvedMessage, format);
    }

    default String getKickReason(PlayerKickEvent event) {
        return event.getReason();
    }
}
