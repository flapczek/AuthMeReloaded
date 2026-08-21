package fr.xephi.authme.task;

import org.bukkit.entity.Player;
import org.bukkit.scheduler.BukkitRunnable;

/**
 * Message shown to a player in a regular interval as long as he is not logged in.
 */
public class MessageTask extends BukkitRunnable {

    private final Runnable messageSender;
    private boolean isMuted;

    /*
     * Constructor.
     */
    public MessageTask(Player player, String[] lines) {
        this(() -> player.sendMessage(lines));
    }

    /**
     * Constructor for messages that need platform-specific rendering.
     *
     * @param messageSender action that sends the translated message
     */
    public MessageTask(Runnable messageSender) {
        this.messageSender = messageSender;
        isMuted = false;
    }

    public void setMuted(boolean isMuted) {
        this.isMuted = isMuted;
    }

    @Override
    public void run() {
        if (!isMuted) {
            messageSender.run();
        }
    }
}
