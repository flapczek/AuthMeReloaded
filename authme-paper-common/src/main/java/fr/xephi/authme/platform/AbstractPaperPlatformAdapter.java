package fr.xephi.authme.platform;

import fr.xephi.authme.AuthMe;
import fr.xephi.authme.command.CommandDescription;
import fr.xephi.authme.command.CommandHandler;
import fr.xephi.authme.process.register.RegisterSecondaryArgument;
import fr.xephi.authme.process.register.RegistrationType;
import net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer;
import org.bukkit.Location;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerKickEvent;

import java.util.Collection;
import java.util.List;
import java.util.Map;

/**
 * Shared platform adapter behavior for Paper-derived servers.
 */
public abstract class AbstractPaperPlatformAdapter extends AbstractSpigotPlatformAdapter {

    private static final boolean DIALOG_AVAILABLE = hasDialogApi();
    private final PaperMessageRenderer messageRenderer = new PaperMessageRenderer();

    @Override
    public MessageFormat detectMessageFormat(String message) {
        return messageRenderer.detectFormat(message);
    }

    @Override
    public void sendMessage(CommandSender sender, String message, MessageFormat format) {
        if (format == MessageFormat.MINIMESSAGE) {
            sender.sendMessage(messageRenderer.render(message));
        } else {
            sender.sendMessage(message);
        }
    }

    @Override
    public void sendMessage(CommandSender sender, String message, MessageFormat format,
                            Map<String, String> placeholders) {
        if (format == MessageFormat.MINIMESSAGE) {
            sender.sendMessage(messageRenderer.render(message, placeholders));
        } else {
            String resolvedMessage = message;
            for (Map.Entry<String, String> entry : placeholders.entrySet()) {
                resolvedMessage = resolvedMessage.replace(entry.getKey(), entry.getValue());
            }
            sender.sendMessage(resolvedMessage);
        }
    }

    @Override
    public void teleportPlayer(Player player, Location location) {
        player.teleportAsync(location);
    }

    @Override
    public Location getPlayerRespawnLocation(Player player) {
        return player.getRespawnLocation();
    }

    @Override
    public String getKickReason(PlayerKickEvent event) {
        return PlainTextComponentSerializer.plainText().serialize(event.reason());
    }

    @Override
    public boolean isDialogSupported() {
        return DIALOG_AVAILABLE;
    }

    @Override
    public void showLoginDialog(Player player, DialogWindowSpec dialog) {
        PaperDialogHelper.showLoginDialog(player, dialog);
    }

    @Override
    public void showTotpDialog(Player player, DialogWindowSpec dialog) {
        PaperDialogHelper.showTotpDialog(player, dialog);
    }

    @Override
    public void showRegisterDialog(Player player, RegistrationType type,
                                   RegisterSecondaryArgument secondArg, DialogWindowSpec dialog) {
        PaperDialogHelper.showRegisterDialog(player, type, secondArg, dialog);
    }

    @Override
    public void closeDialog(Player player) {
        if (DIALOG_AVAILABLE) {
            PaperDialogHelper.closeDialog(player);
        }
    }

    @Override
    public void registerCommands(AuthMe plugin, CommandHandler commandHandler, Collection<CommandDescription> commands) {
        new PaperBrigadierCommandRegistrar(commandHandler::processCommand).registerCommands(plugin, commands);
    }

    @Override
    public List<Class<? extends Listener>> getListeners() {
        return EventRegistrationAdapter.getCommonListeners();
    }

    @Override
    public boolean isProxyForwardingEnabled() {
        if (super.isProxyForwardingEnabled()) {
            return true;
        }
        return isPaperVelocityForwardingEnabled();
    }

    private static boolean hasDialogApi() {
        try {
            Class.forName("io.papermc.paper.dialog.Dialog", false, AbstractPaperPlatformAdapter.class.getClassLoader());
            return true;
        } catch (ClassNotFoundException ignored) {
            return false;
        }
    }

    private static boolean isPaperVelocityForwardingEnabled() {
        try {
            // io.papermc.paper.configuration.GlobalConfiguration is Paper 1.18+
            Class<?> cfg = Class.forName(
                "io.papermc.paper.configuration.GlobalConfiguration",
                false, AbstractPaperPlatformAdapter.class.getClassLoader());
            Object instance = cfg.getMethod("get").invoke(null);
            Object proxies = cfg.getField("proxies").get(instance);
            Object velocity = proxies.getClass().getField("velocity").get(proxies);
            Object enabled = velocity.getClass().getField("enabled").get(velocity);
            return Boolean.TRUE.equals(enabled);
        } catch (Exception ignored) {
            return false;
        }
    }
}
