
package pt.yunextpt.vip;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

import org.bukkit.Bukkit;
import org.bukkit.OfflinePlayer;
import org.bukkit.scheduler.BukkitTask;

import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicBoolean;

public class OrderManager {

    private final YuNextPTVIP plugin;
    private final ApiClient api;
    private final VipManager vipManager;

    private final AtomicBoolean checking = new AtomicBoolean(false);

    private final Set<String> processing =
            ConcurrentHashMap.newKeySet();

    private BukkitTask pollingTask;

    public OrderManager(YuNextPTVIP plugin) {
        this.plugin = plugin;
        this.api = new ApiClient(plugin);
        this.vipManager = new VipManager(plugin);
    }

    public void start() {

        long seconds = Math.max(
                10,
                plugin.getConfig().getLong("poll-seconds", 30)
        );

        pollingTask = Bukkit.getScheduler()
                .runTaskTimerAsynchronously(
                        plugin,
                        this::checkOrders,
                        20L,
                        seconds * 20L
                );

        plugin.getLogger().info(
                "Verificação automática de pagamentos iniciada."
        );
    }

    public void stop() {

        if (pollingTask != null) {
            pollingTask.cancel();
        }
    }

    private void checkOrders() {

        if (!checking.compareAndSet(false, true)) {
            return;
        }

        try {

            String response = api.get(
                    "/minecraft/pending-orders"
            );

            JsonObject json = JsonParser
                    .parseString(response)
                    .getAsJsonObject();

            if (!json.has("pedidos")
                    || !json.get("pedidos").isJsonArray()) {
                return;
            }

            JsonArray orders = json.getAsJsonArray("pedidos");

            for (JsonElement element : orders) {

                if (!element.isJsonObject()) {
                    continue;
                }

                JsonObject order = element.getAsJsonObject();

                String code = getString(order, "order_code");
                String player = getString(order, "player_name");
                String product = getString(order, "product");

                if (!isValidOrder(code, player, product)) {
                    plugin.getLogger().warning(
                            "Encomenda recebida com dados inválidos."
                    );
                    continue;
                }

                if (processing.add(code)) {
                    deliverVip(code, player);
                }
            }

        } catch (Exception exception) {

            plugin.getLogger().severe(
                    "Erro ao consultar encomendas: "
                            + exception.getMessage()
            );

        } finally {
            checking.set(false);
        }
    }

    private void deliverVip(String code, String playerName) {

        Bukkit.getScheduler().runTask(plugin, () -> {

            try {

                if (!Bukkit.getPluginManager()
                        .isPluginEnabled("LuckPerms")) {

                    throw new IllegalStateException(
                            "LuckPerms não está ativo."
                    );
                }

                OfflinePlayer player =
                        Bukkit.getOfflinePlayer(playerName);

                UUID uuid = player.getUniqueId();

                vipManager.activateVip(
                        uuid,
                        plugin.getConfig().getLong("vip-days", 30)
                ).whenComplete((success, error) -> {

                    boolean delivered =
                            error == null
                            && Boolean.TRUE.equals(success);

                    if (error != null) {
                        plugin.getLogger().severe(
                                "Erro ao entregar VIP a "
                                        + playerName + ": "
                                        + error.getMessage()
                        );
                    }

                    acknowledge(code, delivered);
                });

            } catch (Exception exception) {

                plugin.getLogger().severe(
                        "Erro ao processar VIP de "
                                + playerName + ": "
                                + exception.getMessage()
                );

                acknowledge(code, false);
            }
        });
    }

    private void acknowledge(String code, boolean success) {

        Bukkit.getScheduler().runTaskAsynchronously(
                plugin,
                () -> {

                    try {

                        JsonObject body = new JsonObject();

                        body.addProperty("codigo", code);
                        body.addProperty("sucesso", success);

                        api.post(
                                "/minecraft/ack-order",
                                body.toString()
                        );

                        if (success) {
                            plugin.getLogger().info(
                                    "VIP entregue e encomenda confirmada: "
                                            + code
                            );
                        } else {
                            plugin.getLogger().warning(
                                    "Entrega não concluída. "
                                            + "Encomenda mantida pendente: "
                                            + code
                            );
                        }

                    } catch (Exception exception) {

                        plugin.getLogger().severe(
                                "Erro ao confirmar encomenda "
                                        + code + ": "
                                        + exception.getMessage()
                        );

                    } finally {
                        processing.remove(code);
                    }
                }
        );
    }

    private String getString(JsonObject object, String key) {

        if (!object.has(key)
                || object.get(key).isJsonNull()) {
            return "";
        }

        return object.get(key).getAsString().trim();
    }

    private boolean isValidOrder(
            String code,
            String player,
            String product
    ) {

        return code.matches("YU[A-Z0-9]{10,18}")
                && player.matches("[a-zA-Z0-9_]{3,16}")
                && product.equalsIgnoreCase("VIP");
    }
}
