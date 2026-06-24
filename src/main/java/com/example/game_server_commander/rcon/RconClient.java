package com.example.game_server_commander.rcon;

import org.springframework.stereotype.Component;

import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.Socket;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.charset.StandardCharsets;

@Component
public class RconClient {

    public String sendCommand(String host, int port, String password, String command) throws IOException {
        try (Socket socket = new Socket(host, port)) {
            socket.setSoTimeout(5000);
            OutputStream out = socket.getOutputStream();
            InputStream in = socket.getInputStream();
            int requestId = 1234;
            writePacket(out, requestId, 3, password);
            RconResponse authResponse = readPacket(in);
            if (authResponse.id == -1) {
                throw new SecurityException("Falha na autenticação RCON: Senha incorreta.");
            }
            writePacket(out, requestId, 2, command);
            RconResponse commandResponse = readPacket(in);
            return commandResponse.payload;
        }
    }

    private void writePacket(OutputStream out, int id, int type, String payload) throws IOException {
        byte[] body = payload.getBytes(StandardCharsets.US_ASCII);
        int length = 4 + 4 + body.length + 2;
        ByteBuffer buffer = ByteBuffer.allocate(4 + length);
        buffer.order(ByteOrder.LITTLE_ENDIAN);
        buffer.putInt(length);
        buffer.putInt(id);
        buffer.putInt(type);
        buffer.put(body);
        buffer.put((byte) 0x00);
        buffer.put((byte) 0x00);
        out.write(buffer.array());
        out.flush();
    }

    private RconResponse readPacket(InputStream in) throws IOException {
        byte[] header = in.readNBytes(12);
        if (header.length < 12) {
            throw new IOException("Pacote RCON corrompido: Cabeçalho incompleto.");
        }
        ByteBuffer buffer = ByteBuffer.wrap(header);
        buffer.order(ByteOrder.LITTLE_ENDIAN);
        int length = buffer.getInt();
        int id = buffer.getInt();
        int type = buffer.getInt();
        int bodyLength = length - 4 - 4;
        byte[] body = new byte[bodyLength];
        int totalRead = 0;
        while (totalRead < bodyLength) {
            int currentRead = in.read(body, totalRead, bodyLength - totalRead);
            if (currentRead == -1) {
                throw new IOException("Fim de stream inesperado ao ler payload RCON.");
            }
            totalRead += currentRead;
        }
        String payload = new String(body, 0, bodyLength - 2, StandardCharsets.UTF_8);
        return new RconResponse(id, type, payload);
    }

    private record RconResponse(int id, int type, String payload) {
    }
}
