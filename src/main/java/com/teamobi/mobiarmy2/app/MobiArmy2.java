package com.teamobi.mobiarmy2.app;

import com.teamobi.mobiarmy2.server.ServerManager;
import com.teamobi.mobiarmy2.service.MaintenanceService;

public class MobiArmy2 {
    public static void main(String[] args) {
        BeanRegistry.registerBeans();
        ApplicationContext context = ApplicationContext.getInstance();
        ServerManager serverManager = context.getBean(ServerManager.class);
        MaintenanceService maintenanceService = context.getBean(MaintenanceService.class);

        Runtime.getRuntime().addShutdownHook(new Thread(() -> {
            maintenanceService.shutdown();
            serverManager.stop();
        }, "ServerShutdownHook"));

        new ConsoleCommandRunner(serverManager, maintenanceService).start();

        serverManager.init();
        serverManager.start();
    }
}
