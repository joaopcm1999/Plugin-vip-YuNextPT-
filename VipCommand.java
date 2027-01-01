
package pt.yunextpt.vip;

import org.bukkit.Bukkit;
import org.bukkit.OfflinePlayer;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

public class VipCommand implements CommandExecutor {

    private final YuNextPTVIP plugin;
    private final VipManager vipManager;

    public VipCommand(YuNextPTVIP plugin) {
        this.plugin = plugin;
        this.vipManager = new VipManager(plugin);
    }

    @Override
    public boolean onCommand(
            CommandSender sender,
            Command command,
            String label,
            String[] args
    ) {

        OfflinePlayer target;

        if (args.length == 0) {

            if (!(sender instanceof Player)) {
                sender.sendMessage(
                        "§cUsa /vipinfo <jogador>."
                );
                return true;
            }

            target = (Player) sender;

        } else {

            if (!sender.hasPermission("yunextptvip.admin")) {
                sender.sendMessage(
                        "§cNão tens permissão para consultar outros jogadores."
                );
                return true;
            }

            target = Bukkit.getOfflinePlayer(args[0]);
        }

        sender.sendMessage(
                "§6§lYuNextPT §8» §7A consultar informações VIP..."
        );

        vipManager.getVipInfo(target)
                .whenComplete((info, error) -> {

                    Bukkit.getScheduler().runTask(plugin, () -> {

                        if (error != null) {
                            sender.sendMessage(
                                    "§cNão foi possível consultar o VIP."
                            );

                            plugin.getLogger().warning(
                                    "Erro ao consultar VIP: "
                                            + error.getMessage()
                            );
                            return;
                        }

                        sender.sendMessage("");
                        sender.sendMessage(
                                "§6§lYuNextPT"
                        );
                        sender.sendMessage(
                                "§7Informações VIP"
                        );
                        sender.sendMessage(
                                "§eJogador: §f"
                                        + (target.getName() == null
                                        ? args.length > 0
                                        ? args[0] : "Desconhecido"
                                        : target.getName())
                        );

                        if (!info.isActive()) {

                            sender.sendMessage(
                                    "§cEstado: Sem VIP ativo"
                            );

                        } else {

                            sender.sendMessage(
                                    "§aEstado: VIP ativo"
                            );

                            if (info.getDaysRemaining() < 0) {

                                sender.sendMessage(
                                        "§eExpiração: §fPermanente"
                                );

                            } else {

                                sender.sendMessage(
                                        "§eDias restantes: §f"
                                                + info.getDaysRemaining()
                                );
                            }
                        }

                        sender.sendMessage("");
                    });
                });

        return true;
    }
}
