package com.example.game_server_commander;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.scheduling.annotation.EnableScheduling;

@SpringBootApplication
@EnableScheduling
public class GameServerCommanderApplication {

	public static void main(String[] args) {
		SpringApplication.run(GameServerCommanderApplication.class, args);
	}

}
