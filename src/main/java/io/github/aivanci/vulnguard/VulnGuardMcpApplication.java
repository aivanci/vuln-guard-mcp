package io.github.aivanci.vulnguard;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.ConfigurationPropertiesScan;

@SpringBootApplication
@ConfigurationPropertiesScan
public class VulnGuardMcpApplication {

    public static void main(String[] args) {
        SpringApplication.run(VulnGuardMcpApplication.class, args);
    }
}
