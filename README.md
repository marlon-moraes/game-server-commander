# Game Server Commander

O **Game Server Commander** é uma API REST e serviço de mensageria em tempo real desenvolvido com **Spring Boot 4.1.0** e **Java 21**. A aplicação foi projetada para atuar como uma camada de gerenciamento, orquestração e monitoramento de servidores de jogos locais (como Minecraft, Ark, Source engines, etc.) que suportem o protocolo RCON para administração remota.

---

## 🚀 Funcionalidades Principais

* **Gerenciamento do Ciclo de Vida do Servidor**: Inicializa e encerra de forma forçada o processo do servidor de jogo no sistema operacional hospedeiro.
* **Console Remoto via RCON**: Canal TCP de baixo nível totalmente implementado do zero para autenticação e envio de comandos administrativos direto no console do jogo.
* **Monitoramento de Hardware em Tempo Real**: Coleta de uso de CPU (%) e consumo de Memória RAM (MB) do processo do jogo em execução através da biblioteca OSHI (`oshi-core`).
* **Mensageria via WebSocket**: Transmissão em tempo real das métricas de monitoramento coletadas e logs do console para todos os clientes conectados.
* **Documentação Interativa (Swagger/OpenAPI)**: Interface interativa para visualização e execução de testes rápidos dos endpoints HTTP da aplicação.

---

## 🛠️ Tecnologias Utilizadas

* **Java 21**
* **Spring Boot 4.1.0** (com Spring MVC e Spring WebSocket)
* **Springdoc OpenAPI (Swagger UI) 2.5.0**
* **OSHI (Operating System and Hardware Information) 7.3.0**
* **Project Lombok**
* **Maven**

---

## 📂 Estrutura de Pacotes

* `config`: Configurações globais do projeto (Mapeador do WebSocket e Definições de metadados do Swagger).
* `controller`: Endpoints REST expostos para o controle do servidor de jogo.
* `dto`: Objetos de Transferência de Dados (como `ServerStatusDTO` e `CommandRequestDTO`).
* `process`: Orquestração de subprocessos no sistema operacional (`ProcessManager`) e o agendador de monitoramento (`SystemMonitor`).
* `rcon`: Implementação do protocolo TCP RCON.
* `websocket`: Handler responsável pela gerência e broadcast das sessões WebSocket ativas.

---

## ⚙️ Configurações (`application.properties`)

Antes de rodar a aplicação, ajuste os parâmetros no arquivo `src/main/resources/application.properties` conforme o ambiente local:

```properties
# Nome da aplicação
spring.application.name=game-server-commander

# Caminho para o diretório raiz do seu servidor de jogo
game.server.path=/home/merito/meu_servidor_de_jogo

# Comando/Script a ser executado para iniciar o servidor
game.server.command=./start_server.sh

# Configuração do protocolo RCON do servidor de jogo
game.rcon.host=127.0.0.1
game.rcon.port=25575
game.rcon.password=minha_senha_secreta_rcon
```

---

## 📖 Documentação da API (Swagger)

A API possui documentação interativa gerada automaticamente com Swagger UI. Após rodar a aplicação localmente, você pode acessá-la em:

* **Swagger UI HTML**: `http://localhost:8080/swagger-ui/index.html`
* **OpenAPI Spec JSON**: `http://localhost:8080/v3/api-docs`

### Endpoints Disponíveis

#### 🕹️ Controle do Servidor

* **`POST /api/server/start`**
  * **Descrição**: Inicia o processo do servidor de jogo no diretório configurado.
  * **Retornos**:
    * `200 OK`: Servidor iniciado com sucesso.
    * `400 Bad Request`: Servidor já está rodando.
    * `500 Internal Server Error`: Falha ao executar o comando no sistema operacional.

* **`POST /api/server/stop`**
  * **Descrição**: Encerra de forma imediata e forçada (kill) o processo ativo.
  * **Retornos**:
    * `200 OK`: Processo finalizado com sucesso.
    * `400 Bad Request`: O servidor não estava em execução.

* **`POST /api/server/command`**
  * **Descrição**: Envia um comando administrativo ao console do jogo usando RCON.
  * **Request Body**:

    ```json
    {
      "command": "list"
    }
    ```

  * **Retornos**:
    * `200 OK`: Comando executado, retorna a resposta textual do console do jogo.
    * `400 Bad Request`: O servidor está offline.
    * `401 Unauthorized`: Senha RCON incorreta.
    * `500 Internal Server Error`: Erro de rede na conexão TCP RCON.

---

## ⚡ Monitoramento via WebSocket

Para acompanhar as atualizações contínuas de consumo de hardware em tempo real, conecte um cliente WebSocket ao seguinte endereço:

`ws://localhost:8080/ws/console`

### Payload de Saída (Enviado a cada 2 segundos)

```json
{
  "online": true,
  "pid": 15432,
  "cpuUsagePercent": 4.85,
  "memoryUsageMb": 1245.2
}
```

Caso o servidor de jogo caia ou seja desligado, a aplicação enviará a seguinte notificação aos clientes:

```json
{
  "online": false,
  "pid": -1,
  "cpuUsagePercent": 0.0,
  "memoryUsageMb": 0.0
}
```

---

## 🚀 Como Executar o Projeto

1. Certifique-se de ter o **JDK 21** instalado no seu sistema.
2. Ajuste o arquivo `application.properties` com as rotas do seu servidor de jogo.
3. Compile e rode o projeto com o Maven Wrapper:

```bash
# Compilar o projeto
./mvnw clean package

# Executar a aplicação
./mvnw spring-boot:run
```
