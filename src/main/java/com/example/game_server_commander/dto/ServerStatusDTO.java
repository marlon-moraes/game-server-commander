package com.example.game_server_commander.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
@AllArgsConstructor
@Schema(description = "Métricas de status e consumo de recursos do servidor de jogo")
public class ServerStatusDTO {
    @Schema(description = "Indica se o servidor está online", example = "true")
    private boolean online;

    @Schema(description = "ID do processo do servidor no sistema operacional (PID)", example = "1234")
    private long pid;

    @Schema(description = "Percentual acumulativo do uso de CPU pelo servidor", example = "12.5")
    private double cpuUsagePercent;

    @Schema(description = "Quantidade de memória RAM consumida em MB", example = "1024.5")
    private double memoryUsageMb;
}
