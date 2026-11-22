package dev.hrutishaa.nfctapgifts.gift;

import dev.hrutishaa.nfctapgifts.config.AppProperties;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

@Component
@ConditionalOnProperty(prefix = "app", name = "seed-sample", havingValue = "true")
public class SampleGiftSeeder implements ApplicationRunner {

    public static final String CODE = "KEEPSAKE";
    public static final String PASSPHRASE = "open-me";

    private static final Logger log = LoggerFactory.getLogger(SampleGiftSeeder.class);

    private final GiftService gifts;
    private final GiftRepository repository;
    private final AppProperties properties;

    public SampleGiftSeeder(GiftService gifts, GiftRepository repository, AppProperties properties) {
        this.gifts = gifts;
        this.repository = repository;
        this.properties = properties;
    }

    @Override
    public void run(ApplicationArguments args) {
        if (repository.existsByShortCode(CODE)) {
            return;
        }
        gifts.createWithCode(
                new CreateGiftCommand(
                        "Asha",
                        "R.",
                        "Open me when you are home",
                        "I left this on your keys so the day would tap you on the shoulder.\n\n"
                                + "Come home. I saved you the corner slice.",
                        null,
                        null,
                        PASSPHRASE,
                        GiftKind.NOTE,
                        null),
                CODE);
        log.info(
                "Sample gift ready at {}/g/{} (passphrase {})",
                properties.publicBaseUrl(),
                CODE,
                PASSPHRASE);
    }
}
