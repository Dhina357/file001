package com.dhina.smartfile;

import com.dhina.smartfile.desktop.DesktopLauncher;
import javafx.application.Platform;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.context.ConfigurableApplicationContext;

@SpringBootApplication
public class SmartFileApplication {
    public static void main(String[] args) {
        ConfigurableApplicationContext context = SpringApplication.run(SmartFileApplication.class, args);
        Platform.startup(() -> context.getBean(DesktopLauncher.class).show());
    }
}
