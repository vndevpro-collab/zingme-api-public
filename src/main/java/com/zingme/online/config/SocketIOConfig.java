package com.zingme.online.config;

import com.corundumstudio.socketio.Configuration;
import com.corundumstudio.socketio.SocketIOServer;
import org.springframework.context.annotation.Bean;

@org.springframework.context.annotation.Configuration
public class SocketIOConfig {

    @Bean
    public SocketIOServer socketIOServer() {

        Configuration config = new Configuration();

        config.setHostname("0.0.0.0");
        config.setPort(9092);

        config.setMaxHttpContentLength(20480);

        config.setPingInterval(25000);
        config.setPingTimeout(60000);

        return new SocketIOServer(config);
    }
}