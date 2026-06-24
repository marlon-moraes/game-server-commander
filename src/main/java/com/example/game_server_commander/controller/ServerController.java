package com.example.game_server_commander.controller;

import com.example.game_server_commander.dto.CommandRequestDTO;
import com.example.game_server_commander.process.ProcessManager;
import com.example.game_server_commander.rcon.RconClient;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.io.IOException;

@RestController
@RequestMapping("/api/server")
@CrossOrigin(origins = "*")
@Tag(name = "Game Server Control", description = "Endpoints para gerenciamento do ciclo de vida e envio de comandos ao servidor de jogo")
public class ServerController {

    private final ProcessManager processManager;
    private final RconClient rconClient;

    @Value("${game.rcon.host}")
    private String rconHost;

    @Value("${game.rcon.port}")
    private int rconPort;

    @Value("${game.rcon.password}")
    private String rconPassword;

    public ServerController(ProcessManager processManager, RconClient rconClient) {
        this.processManager = processManager;
        this.rconClient = rconClient;
    }

    @PostMapping("/start")
    @Operation(summary = "Inicia o servidor de jogo", description = "Executa o script do servidor local para iniciar o processo do jogo.")
    @ApiResponses({
        @ApiResponse(responseCode = "200", description = "Comando de inicialização enviado com sucesso."),
        @ApiResponse(responseCode = "400", description = "O servidor já está ativo."),
        @ApiResponse(responseCode = "500", description = "Falha crítica ao iniciar o processo do servidor.")
    })
    public ResponseEntity<String> startServer() {
        try {
            processManager.startServer();
            return ResponseEntity.ok("Comando de inicialização enviado com sucesso para o SO.");
        } catch (IllegalStateException e) {
            return ResponseEntity.badRequest().body(e.getMessage());
        } catch (IOException e) {
            return ResponseEntity.internalServerError().body("Erro crítico ao abrir o processo: " + e.getMessage());
        }
    }

    @PostMapping("/stop")
    @Operation(summary = "Para o servidor de jogo", description = "Encerra o processo ativo do servidor de jogo de forma forçada.")
    @ApiResponses({
        @ApiResponse(responseCode = "200", description = "Processo do jogo finalizado com sucesso."),
        @ApiResponse(responseCode = "400", description = "O servidor já está desligado.")
    })
    public ResponseEntity<String> stopServer() {
        try {
            processManager.stopServerForcibly();
            return ResponseEntity.ok("Processo do jogo finalizado com sucesso (Kill realizado).");
        } catch (IllegalStateException e) {
            return ResponseEntity.badRequest().body(e.getMessage());
        }
    }

    @PostMapping("/command")
    @Operation(summary = "Envia um comando RCON", description = "Transmite um comando administrativo ao console do jogo ativo através de protocolo RCON TCP.")
    @ApiResponses({
        @ApiResponse(responseCode = "200", description = "Comando executado com sucesso e resposta retornada."),
        @ApiResponse(responseCode = "400", description = "O servidor está offline."),
        @ApiResponse(responseCode = "401", description = "Falha na autenticação RCON (senha incorreta)."),
        @ApiResponse(responseCode = "500", description = "Falha na comunicação TCP com o RCON.")
    })
    public ResponseEntity<String> sendCommand(@RequestBody CommandRequestDTO dto) {
        if (!processManager.isServerAlive()) {
            return ResponseEntity.badRequest().body("Não é possível enviar comandos: O servidor está offline.");
        }
        try {
            String response = rconClient.sendCommand(rconHost, rconPort, rconPassword, dto.command());
            return ResponseEntity.ok(response);
        } catch (SecurityException e) {
            return ResponseEntity.status(401).body(e.getMessage());
        } catch (IOException e) {
            return ResponseEntity.internalServerError().body("Falha na comunicação TCP com o jogo: " + e.getMessage());
        }
    }
}
