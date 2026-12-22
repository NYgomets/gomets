package com.gomets.ingestion.persistence;

import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;

public interface IngestionCheckpointJpaRepository extends JpaRepository<IngestionCheckpointEntity, Long> {

	Optional<IngestionCheckpointEntity> findByJobNameAndChunkKey(String jobName, String chunkKey);
}
