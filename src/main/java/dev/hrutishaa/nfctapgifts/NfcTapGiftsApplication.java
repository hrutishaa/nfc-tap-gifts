package dev.hrutishaa.nfctapgifts;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.ConfigurationPropertiesScan;

@SpringBootApplication
@ConfigurationPropertiesScan
public class NfcTapGiftsApplication {

    public static void main(String[] args) {
        SpringApplication.run(NfcTapGiftsApplication.class, args);
    }
}
