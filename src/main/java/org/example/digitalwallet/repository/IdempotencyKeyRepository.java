package org.example.digitalwallet.repository;

import org.example.digitalwallet.entity.IdempotencyKey;
import org.springframework.data.repository.CrudRepository;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

@Repository
public interface IdempotencyKeyRepository extends CrudRepository<IdempotencyKey, String> {

    List<IdempotencyKey> findByUsernameAndCreatedAtAfter(String username, LocalDateTime since);

    List<IdempotencyKey> findByProcessingStatus(String status);

    Optional<IdempotencyKey> findByKeyValueAndUsername(String keyValue, String username);

    void deleteByCreatedAtBefore(LocalDateTime before);

    long countByUsernameAndCreatedAtAfter(String username, LocalDateTime since);
}