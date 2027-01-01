
package pt.yunextpt.vip;

import net.luckperms.api.LuckPerms;
import net.luckperms.api.model.user.User;
import net.luckperms.api.node.NodeType;
import net.luckperms.api.node.types.InheritanceNode;

import org.bukkit.Bukkit;
import org.bukkit.OfflinePlayer;

import java.time.Duration;
import java.time.Instant;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;

public class VipManager {

    private final YuNextPTVIP plugin;

    public VipManager(YuNextPTVIP plugin) {
        this.plugin = plugin;
    }

    private LuckPerms getLuckPerms() {

        LuckPerms luckPerms =
                Bukkit.getServicesManager().load(LuckPerms.class);

        if (luckPerms == null) {
            throw new IllegalStateException(
                    "LuckPerms não está disponível."
            );
        }

        return luckPerms;
    }

    public CompletableFuture<VipInfo> getVipInfo(
            OfflinePlayer player
    ) {

        if (player == null) {
            return CompletableFuture.completedFuture(
                    new VipInfo(false, 0)
            );
        }

        UUID uuid = player.getUniqueId();

        return getLuckPerms()
                .getUserManager()
                .loadUser(uuid)
                .thenApply(this::readVipInfo);
    }

    private VipInfo readVipInfo(User user) {

        Instant now = Instant.now();
        Instant latestExpiry = null;

        String vipGroup = plugin.getConfig()
                .getString("vip-group", "vip");

        for (InheritanceNode node :
                user.getNodes(NodeType.INHERITANCE)) {

            if (!node.getGroupName().equalsIgnoreCase(vipGroup)) {
                continue;
            }

            if (!node.hasExpiry()) {
                return new VipInfo(true, -1);
            }

            Instant expiry = node.getExpiry().orElse(null);

            if (expiry != null && expiry.isAfter(now)) {

                if (latestExpiry == null
                        || expiry.isAfter(latestExpiry)) {

                    latestExpiry = expiry;
                }
            }
        }

        if (latestExpiry == null) {
            return new VipInfo(false, 0);
        }

        long seconds = Duration.between(
                now,
                latestExpiry
        ).getSeconds();

        long days = (seconds + 86399L) / 86400L;

        return new VipInfo(true, days);
    }

    public CompletableFuture<Boolean> activateVip(
            UUID uuid,
            long days
    ) {

        if (uuid == null || days <= 0) {
            return CompletableFuture.completedFuture(false);
        }

        String vipGroup = plugin.getConfig()
                .getString("vip-group", "vip");

        return getLuckPerms()
                .getUserManager()
                .loadUser(uuid)
                .thenCompose(user -> {

                    InheritanceNode node =
                            InheritanceNode.builder(vipGroup)
                                    .expiry(Duration.ofDays(days))
                                    .build();

                    user.data().add(node);

                    return getLuckPerms()
                            .getUserManager()
                            .saveUser(user);
                })
                .thenApply(result -> true);
    }

    public CompletableFuture<Boolean> removeVip(UUID uuid) {

        if (uuid == null) {
            return CompletableFuture.completedFuture(false);
        }

        String vipGroup = plugin.getConfig()
                .getString("vip-group", "vip");

        return getLuckPerms()
                .getUserManager()
                .loadUser(uuid)
                .thenCompose(user -> {

                    user.data().clear(node ->
                            node.getType() == NodeType.INHERITANCE
                            && node.getGroupName()
                                    .equalsIgnoreCase(vipGroup)
                    );

                    return getLuckPerms()
                            .getUserManager()
                            .saveUser(user);
                })
                .thenApply(result -> true);
    }

    public static class VipInfo {

        private final boolean active;
        private final long daysRemaining;

        public VipInfo(boolean active, long daysRemaining) {
            this.active = active;
            this.daysRemaining = daysRemaining;
        }

        public boolean isActive() {
            return active;
        }

        public long getDaysRemaining() {
            return daysRemaining;
        }
    }
}
