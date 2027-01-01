
package pt.yunextpt.vip;

import org.bukkit.plugin.java.JavaPlugin;

public class YuNextPTVIP extends JavaPlugin {

    private static YuNextPTVIP instance;

    private OrderManager orderManager;

    @Override
    public void onEnable() {

        instance = this;

        saveDefaultConfig();

        getLogger().info("================================");
        getLogger().info(" YuNextPTVIP v1.3.0");
        getLogger().info(" A iniciar plugin...");
        getLogger().info("================================");

        if (getCommand("vipinfo") != null) {
            getCommand("vipinfo").setExecutor(
                    new VipCommand(this)
            );
        } else {
            getLogger().severe(
                    "Comando vipinfo não encontrado!"
            );
        }

        orderManager = new OrderManager(this);
        orderManager.start();

        getLogger().info(
                "Sistema automático de pagamentos iniciado!"
        );

        getLogger().info(
                "YuNextPTVIP iniciado com sucesso!"
        );
    }

    @Override
    public void onDisable() {

        if (orderManager != null) {
            orderManager.stop();
        }

        getLogger().info("YuNextPTVIP desligado.");
    }

    public static YuNextPTVIP getInstance() {
        return instance;
    }

    public OrderManager getOrderManager() {
        return orderManager;
    }
}
