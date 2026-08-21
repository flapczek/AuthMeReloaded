package fr.xephi.authme.message;

import com.google.common.collect.ImmutableMap;
import fr.xephi.authme.ConsoleLogger;
import fr.xephi.authme.output.ConsoleLoggerFactory;
import fr.xephi.authme.mail.EmailService;
import fr.xephi.authme.platform.ChatAdapter;
import fr.xephi.authme.platform.MessageFormat;
import fr.xephi.authme.service.BukkitService;
import fr.xephi.authme.settings.Settings;
import fr.xephi.authme.util.expiring.Duration;
import org.bukkit.ChatColor;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

import javax.inject.Inject;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.concurrent.TimeUnit;

/**
 * Class for retrieving and sending translatable messages to players.
 */
public class Messages {

    // Custom Authme tag replaced to new line
    private static final String NEWLINE_TAG = "%nl%";

    // Global tag replacements
    private static final String USERNAME_TAG = "%username%";
    private static final String DISPLAYNAME_TAG = "%displayname%";

    /** Contains the keys of the singular messages for time units. */
    private static final Map<TimeUnit, MessageKey> TIME_UNIT_SINGULARS = ImmutableMap.<TimeUnit, MessageKey>builder()
        .put(TimeUnit.SECONDS, MessageKey.SECOND)
        .put(TimeUnit.MINUTES, MessageKey.MINUTE)
        .put(TimeUnit.HOURS, MessageKey.HOUR)
        .put(TimeUnit.DAYS, MessageKey.DAY).build();

    /** Contains the keys of the plural messages for time units. */
    private static final Map<TimeUnit, MessageKey> TIME_UNIT_PLURALS = ImmutableMap.<TimeUnit, MessageKey>builder()
        .put(TimeUnit.SECONDS, MessageKey.SECONDS)
        .put(TimeUnit.MINUTES, MessageKey.MINUTES)
        .put(TimeUnit.HOURS, MessageKey.HOURS)
        .put(TimeUnit.DAYS, MessageKey.DAYS).build();

    private final ConsoleLogger logger = ConsoleLoggerFactory.get(EmailService.class);

    private final BukkitService bukkitService;
    private final ChatAdapter chatAdapter;
    private final MessagesFileHandler messagesFileHandler;
    private final Settings settings;

    /*
     * Constructor.
     */
    @Inject
    Messages(MessagesFileHandler messagesFileHandler, BukkitService bukkitService, Settings settings,
             ChatAdapter chatAdapter) {
        this.messagesFileHandler = messagesFileHandler;
        this.bukkitService = bukkitService;
        this.settings = settings;
        this.chatAdapter = chatAdapter;
    }

    Messages(MessagesFileHandler messagesFileHandler, BukkitService bukkitService, Settings settings) {
        this(messagesFileHandler, bukkitService, settings, new ChatAdapter() { });
    }

    Messages(MessagesFileHandler messagesFileHandler) {
        this(messagesFileHandler, null, null);
    }

    /**
     * Send the given message code to the player.
     *
     * @param sender The entity to send the message to
     * @param key The key of the message to send
     */
    public void send(CommandSender sender, MessageKey key) {
        runOnSenderThread(sender, () -> {
            ResolvedMessage message = retrieveMessage(key, sender);
            sendResolvedMessage(sender, message);
        });
    }

    /**
     * Send the given message code to the player with the given tag replacements. Note that this method
     * logs an error if the number of supplied replacements doesn't correspond to the number of tags
     * the message key contains.
     *
     * @param sender The entity to send the message to
     * @param key The key of the message to send
     * @param replacements The replacements to apply for the tags
     */
    public void send(CommandSender sender, MessageKey key, String... replacements) {
        runOnSenderThread(sender, () -> {
            ResolvedMessage message = applyReplacements(retrieveMessage(key, sender), key, replacements);
            sendResolvedMessage(sender, message);
        });
    }

    /**
     * Retrieve the message from the text file and return it split by new line as an array.
     *
     * @param key The message key to retrieve
     * @param sender The entity to send the message to
     * @return The message split by new lines
     */
    public String[] retrieve(MessageKey key, CommandSender sender) {
        String message = retrieveMessage(key, sender).resolveText();
        if (message.isEmpty()) {
            // Return empty array instead of array with 1 empty string as entry
            return new String[0];
        }
        return message.split("\n");
    }

    /**
     * Returns the textual representation for the given duration.
     * Note that this class only supports the time units days, hour, minutes and seconds.
     *
     * @param duration the duration to build a text of
     * @return text of the duration
     */
    public String formatDuration(Duration duration) {
        long value = duration.getDuration();
        MessageKey timeUnitKey = value == 1
            ? TIME_UNIT_SINGULARS.get(duration.getTimeUnit())
            : TIME_UNIT_PLURALS.get(duration.getTimeUnit());

        return value + " " + retrieveMessage(timeUnitKey, "").resolveText();
    }

    /**
     * Retrieve the message from the text file.
     *
     * @param key The message key to retrieve
     * @param sender The entity to send the message to
     * @return The message from the file
     */
    private ResolvedMessage retrieveMessage(MessageKey key, CommandSender sender) {
        String language = PlayerLocaleResolver.resolveLanguage(settings, sender);
        String message = messagesFileHandler.getMessage(key.getKey(), language);
        String displayName = sender instanceof Player p ? p.getDisplayName() : sender.getName();
        return resolveMessage(message, sender.getName(), displayName);
    }

    /**
     * Retrieve the message from the text file.
     *
     * @param key The message key to retrieve
     * @param name The name of the entity to send the message to
     * @return The message from the file
     */
    private ResolvedMessage retrieveMessage(MessageKey key, String name) {
        String message = messagesFileHandler.getMessage(key.getKey());

        return resolveMessage(message, name, name);
    }

    /**
     * Retrieve the given message code with the given tag replacements. Note that this method
     * logs an error if the number of supplied replacements doesn't correspond to the number of tags
     * the message key contains.
     *
     * @param sender The entity to send the message to
     * @param key The key of the message to send
     * @param replacements The replacements to apply for the tags
     * @return The message from the file with replacements
     */
    public String retrieveSingle(CommandSender sender, MessageKey key, String... replacements) {
        return applyReplacements(retrieveMessage(key, sender), key, replacements).resolveText();
    }

    /**
     * Retrieve the given message code with the given tag replacements. Note that this method
     * logs an error if the number of supplied replacements doesn't correspond to the number of tags
     * the message key contains.
     *
     * @param name The name of the entity to send the message to
     * @param key The key of the message to send
     * @param replacements The replacements to apply for the tags
     * @return The message from the file with replacements
     */
    public String retrieveSingle(String name, MessageKey key, String... replacements) {
        return applyReplacements(retrieveMessage(key, name), key, replacements).resolveText();
    }

    private ResolvedMessage resolveMessage(String message, String name, String displayName) {
        MessageFormat format = chatAdapter.detectMessageFormat(message);
        String formattedMessage = format == MessageFormat.LEGACY
            ? ChatColor.translateAlternateColorCodes('&', message)
            : message;
        Map<String, String> placeholders = new LinkedHashMap<>();
        placeholders.put(USERNAME_TAG, name);
        placeholders.put(DISPLAYNAME_TAG, displayName);
        return new ResolvedMessage(formattedMessage.replace(NEWLINE_TAG, "\n"), format, placeholders);
    }

    private ResolvedMessage applyReplacements(ResolvedMessage resolvedMessage, MessageKey key,
                                              String... replacements) {
        Map<String, String> placeholders = new LinkedHashMap<>(resolvedMessage.placeholders());
        String[] tags = key.getTags();
        if (replacements.length == tags.length) {
            for (int i = 0; i < tags.length; ++i) {
                placeholders.put(tags[i], replacements[i]);
            }
        } else {
            logger.warning("Invalid number of replacements for message key '" + key + "'");
        }
        return new ResolvedMessage(resolvedMessage.template(), resolvedMessage.format(), placeholders);
    }

    private void sendResolvedMessage(CommandSender sender, ResolvedMessage message) {
        if (!message.template().isEmpty()) {
            if (message.format() == MessageFormat.MINIMESSAGE) {
                chatAdapter.sendMessage(sender, message.template(), message.format(), message.placeholders());
            } else {
                for (String line : message.resolveText().split("\n")) {
                    chatAdapter.sendMessage(sender, line, message.format());
                }
            }
        }
    }

    private void runOnSenderThread(CommandSender sender, Runnable action) {
        if (sender instanceof Player player && bukkitService != null) {
            bukkitService.scheduleSyncTaskFromOptionallyAsyncTask(player, action);
        } else {
            action.run();
        }
    }

    private record ResolvedMessage(String template, MessageFormat format, Map<String, String> placeholders) {

        private String resolveText() {
            String result = template;
            for (Map.Entry<String, String> entry : placeholders.entrySet()) {
                result = result.replace(entry.getKey(), entry.getValue());
            }
            return result;
        }
    }
}
