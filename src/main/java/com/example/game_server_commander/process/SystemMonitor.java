package com.example.game_server_commander.process;

import com.example.game_server_commander.dto.ServerStatusDTO;
import com.example.game_server_commander.websocket.ConsoleWebSocketHandler;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import oshi.SystemInfo;
import oshi.software.os.OSProcess;
import oshi.software.os.OperatingSystem;
import tools.jackson.databind.ObjectMapper;

@Service
public class SystemMonitor {

    private final ProcessManager processManager;
    private final OperatingSystem os;
    private final ConsoleWebSocketHandler webSocketHandler;
    ObjectMapper objectMapper = new ObjectMapper();

    public SystemMonitor(ProcessManager processManager, ConsoleWebSocketHandler webSocketHandler) {
        this.processManager = processManager;
        this.webSocketHandler = webSocketHandler;
        SystemInfo si = new SystemInfo();
        this.os = si.getOperatingSystem();
    }

    @Scheduled(fixedRate = 2000)
    public void monitorGameServer() {
        ServerStatusDTO status;
        if (!processManager.isServerAlive()) {
            status = new ServerStatusDTO(false, -1, 0.0, 0.0);
            System.out.println("[MONITOR] Servidor Offline");
            broadcastStatus(status);
            return;
        }
        long pid = processManager.getServerPid();
        OSProcess processInfo = os.getProcess((int) pid);
        if (processInfo != null) {
            double cpu = processInfo.getProcessCpuLoadCumulative() * 100;
            double ramMb = processInfo.getResidentMemory() / (1024.0 * 1024.0);
            status = new ServerStatusDTO(true, pid, formatDouble(cpu), formatDouble(ramMb));
            broadcastStatus(status);
            try {
                String jsonStatus = objectMapper.writeValueAsString(status);
                webSocketHandler.broadcastMessage(jsonStatus);
            } catch (Exception e) {
                System.err.println("Erro ao converter status para JSON: " + e.getMessage());
            }
        }
    }

    private double formatDouble(double value) {
        return Math.round(value * 100.0) / 100.0;
    }

    private void broadcastStatus(ServerStatusDTO status) {
        try {
            String jsonStatus = objectMapper.writeValueAsString(status);
            webSocketHandler.broadcastMessage(jsonStatus);
        } catch (Exception e) {
            System.err.println("Erro ao converter status para JSON: " + e.getMessage());
        }
    }
}
