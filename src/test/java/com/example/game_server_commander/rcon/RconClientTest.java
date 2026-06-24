package com.example.game_server_commander.rcon;

import org.junit.jupiter.api.Test;
import org.mockito.MockedConstruction;
import org.mockito.Mockito;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.net.Socket;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.charset.StandardCharsets;

import static org.junit.jupiter.api.Assertions.*;

public class RconClientTest {

    private final RconClient rconClient = new RconClient();

    private byte[] createResponsePacket(int id, int type, String payload) {
        byte[] body = payload.getBytes(StandardCharsets.UTF_8);
        int length = 4 + 4 + body.length + 2;
        ByteBuffer buffer = ByteBuffer.allocate(4 + length);
        buffer.order(ByteOrder.LITTLE_ENDIAN);
        buffer.putInt(length);
        buffer.putInt(id);
        buffer.putInt(type);
        buffer.put(body);
        buffer.put((byte) 0x00);
        buffer.put((byte) 0x00);
        return buffer.array();
    }

    @Test
    public void sendCommandSuccess() throws Exception {
        byte[] authResponse = createResponsePacket(1234, 2, "");
        byte[] cmdResponse = createResponsePacket(1234, 0, "status: active");

        // Combine both packets into a single stream
        ByteBuffer combined = ByteBuffer.allocate(authResponse.length + cmdResponse.length);
        combined.put(authResponse);
        combined.put(cmdResponse);

        ByteArrayInputStream inStream = new ByteArrayInputStream(combined.array());
        ByteArrayOutputStream outStream = new ByteArrayOutputStream();

        try (MockedConstruction<Socket> mockedSocket = Mockito.mockConstruction(Socket.class, (mock, context) -> {
            Mockito.when(mock.getInputStream()).thenReturn(inStream);
            Mockito.when(mock.getOutputStream()).thenReturn(outStream);
        })) {
            String result = rconClient.sendCommand("localhost", 25575, "secret", "status");

            assertEquals("status: active", result);

            // Verify output stream contains sent data
            byte[] sentBytes = outStream.toByteArray();
            assertTrue(sentBytes.length > 0);

            // Verify first packet in output is auth packet (type 3)
            ByteBuffer buffer = ByteBuffer.wrap(sentBytes);
            buffer.order(ByteOrder.LITTLE_ENDIAN);
            int authLength = buffer.getInt();
            int authId = buffer.getInt();
            int authType = buffer.getInt();
            assertEquals(1234, authId);
            assertEquals(3, authType); // SERVERDATA_AUTH
        }
    }

    @Test
    public void sendCommandAuthFailed() throws Exception {
        byte[] authResponseFailed = createResponsePacket(-1, 2, "");

        ByteArrayInputStream inStream = new ByteArrayInputStream(authResponseFailed);
        ByteArrayOutputStream outStream = new ByteArrayOutputStream();

        try (MockedConstruction<Socket> mockedSocket = Mockito.mockConstruction(Socket.class, (mock, context) -> {
            Mockito.when(mock.getInputStream()).thenReturn(inStream);
            Mockito.when(mock.getOutputStream()).thenReturn(outStream);
        })) {
            SecurityException exception = assertThrows(SecurityException.class, () -> {
                rconClient.sendCommand("localhost", 25575, "wrong_password", "status");
            });

            assertEquals("Falha na autenticação RCON: Senha incorreta.", exception.getMessage());
        }
    }

    @Test
    public void sendCommandCorruptedHeader() throws Exception {
        // Less than 12 bytes
        byte[] corrupted = new byte[8];

        ByteArrayInputStream inStream = new ByteArrayInputStream(corrupted);
        ByteArrayOutputStream outStream = new ByteArrayOutputStream();

        try (MockedConstruction<Socket> mockedSocket = Mockito.mockConstruction(Socket.class, (mock, context) -> {
            Mockito.when(mock.getInputStream()).thenReturn(inStream);
            Mockito.when(mock.getOutputStream()).thenReturn(outStream);
        })) {
            IOException exception = assertThrows(IOException.class, () -> {
                rconClient.sendCommand("localhost", 25575, "secret", "status");
            });

            assertEquals("Pacote RCON corrompido: Cabeçalho incompleto.", exception.getMessage());
        }
    }

    @Test
    public void sendCommandUnexpectedEndOfStream() throws Exception {
        // Correct 12 bytes header specifying length of 20 bytes (body length 12)
        // But only 4 bytes of body are available in stream
        ByteBuffer buffer = ByteBuffer.allocate(16);
        buffer.order(ByteOrder.LITTLE_ENDIAN);
        buffer.putInt(20); // total body package length
        buffer.putInt(1234);
        buffer.putInt(2);
        buffer.putInt(999); // partial body

        ByteArrayInputStream inStream = new ByteArrayInputStream(buffer.array());
        ByteArrayOutputStream outStream = new ByteArrayOutputStream();

        try (MockedConstruction<Socket> mockedSocket = Mockito.mockConstruction(Socket.class, (mock, context) -> {
            Mockito.when(mock.getInputStream()).thenReturn(inStream);
            Mockito.when(mock.getOutputStream()).thenReturn(outStream);
        })) {
            IOException exception = assertThrows(IOException.class, () -> {
                rconClient.sendCommand("localhost", 25575, "secret", "status");
            });

            assertEquals("Fim de stream inesperado ao ler payload RCON.", exception.getMessage());
        }
    }
}
