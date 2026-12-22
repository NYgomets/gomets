/**
 * External MLB Stats API and Baseball Savant CSV ingestion pipelines with checkpointing.
 * DB access: JPA for {@code ingestion_checkpoints}; JdbcTemplate batchUpdate/JdbcClient for bulk facts and stats.
 */
package com.gomets.ingestion;
