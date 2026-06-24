package com.example.game_server_commander.process;

import com.example.game_server_commander.dto.ServerStatusDTO;
import com.example.game_server_commander.websocket.ConsoleWebSocketHandler;
import org.junit.jupiter.api.Test;
import org.mockito.MockedConstruction;
import oshi.SystemInfo;
import oshi.software.os.OSProcess;
import oshi.software.os.OperatingSystem;
import tools.jackson.databind.ObjectMapper;

import static org.mockito.Mockito.*;

public class SystemMonitorTest {

    private final ProcessManager processManager = mock(ProcessManager.class);
    private final ConsoleWebSocketHandler webSocketHandler = mock(ConsoleWebSocketHandler.class);
    private final OperatingSystem os = mock(OperatingSystem.class);
    private final OSProcess osProcess = mock(OSProcess.class);
    private final ObjectMapper objectMapper = new ObjectMapper();

    @Test
    public void monitorGameServerOffline() throws Exception {
        when(processManager.isServerAlive()).thenReturn(false);

        try (MockedConstruction<SystemInfo> mockedSystemInfo = mockConstruction(SystemInfo.class, (mock, context) -> {
            when(mock.getOperatingSystem()).thenReturn(os);
        })) {
            SystemMonitor monitor = new SystemMonitor(processManager, webSocketHandler);
            monitor.monitorGameServer();

            ServerStatusDTO expectedStatus = new ServerStatusDTO(false, -1, 0.0, 0.0);
            String expectedJson = objectMapper.writeValueAsString(expectedStatus);

            verify(webSocketHandler, times(1)).broadcastMessage(expectedJson);
        }
    }

    @Test
    public void monitorGameServerOnline() throws Exception {
        long testPid = 12345;
        when(processManager.isServerAlive()).thenReturn(true);
        when(processManager.getServerPid()).thenReturn(testPid);
        when(os.getProcess((int) testPid)).thenReturn(osProcess);
        when(osProcess.getProcessCpuLoadCumulative()).thenReturn(0.2555); // 25.55% CPU
        when(osProcess.getResidentMemory()).thenReturn(104857600L); // 100 MB (104857600 bytes)

        try (MockedConstruction<SystemInfo> mockedSystemInfo = mockConstruction(SystemInfo.class, (mock, context) -> {
            when(mock.getOperatingSystem()).thenReturn(os);
        })) {
            SystemMonitor monitor = new SystemMonitor(processManager, webSocketHandler);
            monitor.monitorGameServer();

            ServerStatusDTO expectedStatus = new ServerStatusDTO(true, testPid, 25.55, 100.0);
            String expectedJson = objectMapper.writeValueAsString(expectedStatus);

            // Because of double broadcast logic in monitorGameServer() when online, verify
            // it is called twice
            verify(webSocketHandler, times(2)).broadcastMessage(expectedJson);
        }
    }
}
