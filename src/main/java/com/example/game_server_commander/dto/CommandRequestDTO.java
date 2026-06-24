package com.example.game_server_commander.dto;

import io.swagger.v3.oas.annotations.media.Schema;

@Schema(description = "DTO contendo o comando RCON a ser enviado ao servidor de jogo")
public record CommandRequestDTO(
        @Schema(description = "O comando a ser executado (ex: help, list, stop)", example = "list", requiredMode = Schema.RequiredMode.REQUIRED)
        String command
) {
}
