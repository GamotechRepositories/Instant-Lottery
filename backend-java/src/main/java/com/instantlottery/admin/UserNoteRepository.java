package com.instantlottery.admin;

import org.springframework.data.mongodb.repository.MongoRepository;

import java.util.List;
import java.util.UUID;

public interface UserNoteRepository extends MongoRepository<UserNote, UUID> {
    List<UserNote> findByUserIdOrderByCreatedAtDesc(UUID userId);
}
