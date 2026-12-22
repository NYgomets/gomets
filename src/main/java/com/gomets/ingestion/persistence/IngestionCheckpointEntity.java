package com.gomets.ingestion.persistence;

import java.time.Instant;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

@Entity
@Table(name = "ingestion_checkpoints")
public class IngestionCheckpointEntity {

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	private Long id;

	@Column(name = "job_name", nullable = false, length = 64)
	private String jobName;

	@Column(name = "chunk_key", nullable = false, length = 64)
	private String chunkKey;

	@Column(name = "status", nullable = false, length = 16)
	private String status;

	@Column(name = "row_count", nullable = false)
	private int rowCount;

	@Column(name = "attempt_count", nullable = false)
	private int attemptCount;

	@Column(name = "last_error", length = 500)
	private String lastError;

	@Column(name = "started_at")
	private Instant startedAt;

	@Column(name = "completed_at")
	private Instant completedAt;

	@Column(name = "updated_at", insertable = false, updatable = false)
	private Instant updatedAt;

	protected IngestionCheckpointEntity() {
	}

	public IngestionCheckpointEntity(String jobName, String chunkKey) {
		this.jobName = jobName;
		this.chunkKey = chunkKey;
		this.status = "PENDING";
		this.rowCount = 0;
		this.attemptCount = 0;
	}

	public void markRunning() {
		this.status = "RUNNING";
		this.attemptCount += 1;
		this.startedAt = Instant.now();
		this.lastError = null;
	}

	public void markCompleted(int rowCount) {
		this.status = "COMPLETED";
		this.rowCount = rowCount;
		this.completedAt = Instant.now();
		this.lastError = null;
	}

	public void markFailed(String error) {
		this.status = "FAILED";
		this.lastError = error != null && error.length() > 500 ? error.substring(0, 500) : error;
	}

	public Long getId() {
		return id;
	}

	public String getJobName() {
		return jobName;
	}

	public String getChunkKey() {
		return chunkKey;
	}

	public String getStatus() {
		return status;
	}

	public int getRowCount() {
		return rowCount;
	}

	public int getAttemptCount() {
		return attemptCount;
	}

	public String getLastError() {
		return lastError;
	}
}
