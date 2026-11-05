package dev.hrutishaa.nfctapgifts.gift;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class ShortCodeGeneratorConfig {

    @Bean
    ShortCodeGenerator shortCodeGenerator() {
        return new ShortCodeGenerator();
    }
}
