package com.example.game_server_commander.process;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.io.BufferedReader;
import java.io.File;
import java.io.IOException;
import java.io.InputStreamReader;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

@Service
public class ProcessManager {

    private Process gameProcess;

    private final ExecutorService logExecutor = Executors.newSingleThreadExecutor();

    @Value("${game.server.path}")
    private String serverPath;

    @Value("${game.server.command}")
    private String serverCommand;

    public synchronized void startServer() throws IOException {
        if (gameProcess != null && gameProcess.isAlive()) {
            throw new IllegalStateException("O servidor já está rodando de forma ativa!");
        }
        String[] commandArgs = serverCommand.split(" ");
        ProcessBuilder pb = new ProcessBuilder(commandArgs);
        pb.directory(new File(serverPath));
        pb.redirectErrorStream(true);
        this.gameProcess = pb.start();
        logExecutor.submit(this::readConsoleLogs);
    }

    public synchronized void stopServerForcibly() {
        if (gameProcess == null || !gameProcess.isAlive()) {
            throw new IllegalStateException("O servidor já está desligado.");
        }
        gameProcess.destroyForcibly();
    }

    public boolean isServerAlive() {
        return gameProcess != null && gameProcess.isAlive();
    }

    public long getServerPid() {
        if (isServerAlive()) {
            return gameProcess.pid();
        }
        return -1;
    }

    private void readConsoleLogs() {
        try (BufferedReader reader = new BufferedReader(new InputStreamReader(gameProcess.getInputStream()))) {
            String line;
            while ((line = reader.readLine()) != null) {
                System.out.println("[GAME CONSOLE] " + line);
            }
        } catch (IOException e) {
            System.err.println("Erro ao ler os logs do console: " + e.getMessage());
        }
    }
}
