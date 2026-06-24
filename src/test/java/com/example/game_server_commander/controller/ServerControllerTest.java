package com.example.game_server_commander.controller;

import com.example.game_server_commander.dto.CommandRequestDTO;
import com.example.game_server_commander.process.ProcessManager;
import com.example.game_server_commander.rcon.RconClient;
import tools.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import com.example.game_server_commander.config.SecurityConfig;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.io.IOException;

import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(ServerController.class)
@Import(SecurityConfig.class)
public class ServerControllerTest {

        @Autowired
        private MockMvc mockMvc;

        @MockitoBean
        private ProcessManager processManager;

        @MockitoBean
        private RconClient rconClient;

        private final ObjectMapper objectMapper = new ObjectMapper();

        @Test
        public void startServerSuccess() throws Exception {
                doNothing().when(processManager).startServer();

                mockMvc.perform(post("/api/server/start"))
                                .andExpect(status().isOk())
                                .andExpect(content().string("Comando de inicialização enviado com sucesso para o SO."));
        }

        @Test
        public void startServerAlreadyRunning() throws Exception {
                doThrow(new IllegalStateException("O servidor já está rodando de forma ativa!"))
                                .when(processManager).startServer();

                mockMvc.perform(post("/api/server/start"))
                                .andExpect(status().isBadRequest())
                                .andExpect(content().string("O servidor já está rodando de forma ativa!"));
        }

        @Test
        public void startServerError() throws Exception {
                doThrow(new IOException("Erro ao abrir processo"))
                                .when(processManager).startServer();

                mockMvc.perform(post("/api/server/start"))
                                .andExpect(status().isInternalServerError())
                                .andExpect(content()
                                                .string("Erro crítico ao abrir o processo: Erro ao abrir processo"));
        }

        @Test
        public void stopServerSuccess() throws Exception {
                doNothing().when(processManager).stopServerForcibly();

                mockMvc.perform(post("/api/server/stop"))
                                .andExpect(status().isOk())
                                .andExpect(content()
                                                .string("Processo do jogo finalizado com sucesso (Kill realizado)."));
        }

        @Test
        public void stopServerAlreadyStopped() throws Exception {
                doThrow(new IllegalStateException("O servidor já está desligado."))
                                .when(processManager).stopServerForcibly();

                mockMvc.perform(post("/api/server/stop"))
                                .andExpect(status().isBadRequest())
                                .andExpect(content().string("O servidor já está desligado."));
        }

        @Test
        public void sendCommandSuccess() throws Exception {
                when(processManager.isServerAlive()).thenReturn(true);
                when(rconClient.sendCommand(anyString(), anyInt(), anyString(), eq("list")))
                                .thenReturn("There are 2 players online");

                CommandRequestDTO commandRequest = new CommandRequestDTO("list");

                mockMvc.perform(post("/api/server/command")
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(objectMapper.writeValueAsString(commandRequest)))
                                .andExpect(status().isOk())
                                .andExpect(content().string("There are 2 players online"));
        }

        @Test
        public void sendCommandServerOffline() throws Exception {
                when(processManager.isServerAlive()).thenReturn(false);

                CommandRequestDTO commandRequest = new CommandRequestDTO("list");

                mockMvc.perform(post("/api/server/command")
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(objectMapper.writeValueAsString(commandRequest)))
                                .andExpect(status().isBadRequest())
                                .andExpect(content()
                                                .string("Não é possível enviar comandos: O servidor está offline."));
        }

        @Test
        public void sendCommandUnauthorized() throws Exception {
                when(processManager.isServerAlive()).thenReturn(true);
                when(rconClient.sendCommand(anyString(), anyInt(), anyString(), eq("list")))
                                .thenThrow(new SecurityException("Falha na autenticação RCON: Senha incorreta."));

                CommandRequestDTO commandRequest = new CommandRequestDTO("list");

                mockMvc.perform(post("/api/server/command")
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(objectMapper.writeValueAsString(commandRequest)))
                                .andExpect(status().isUnauthorized())
                                .andExpect(content().string("Falha na autenticação RCON: Senha incorreta."));
        }

        @Test
        public void sendCommandError() throws Exception {
                when(processManager.isServerAlive()).thenReturn(true);
                when(rconClient.sendCommand(anyString(), anyInt(), anyString(), eq("list")))
                                .thenThrow(new IOException("Conexão perdida"));

                CommandRequestDTO commandRequest = new CommandRequestDTO("list");

                mockMvc.perform(post("/api/server/command")
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(objectMapper.writeValueAsString(commandRequest)))
                                .andExpect(status().isInternalServerError())
                                .andExpect(content().string("Falha na comunicação TCP com o jogo: Conexão perdida"));
        }
}
