package dev.hrutishaa.nfctapgifts.gift;

import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface GiftRepository extends JpaRepository<Gift, UUID> {

    Optional<Gift> findByShortCode(String shortCode);

    Optional<Gift> findByNfcUid(String nfcUid);

    boolean existsByShortCode(String shortCode);

    boolean existsByNfcUid(String nfcUid);
}
