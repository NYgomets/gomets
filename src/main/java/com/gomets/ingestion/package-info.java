/**
 * External MLB Stats API and Baseball Savant CSV ingestion pipelines with checkpointing and local raw snapshots.
 * Acts as the batch write orchestrator calling public upsert services of domain modules.
 * DB access: JPA for {@code ingestion_checkpoints}.
 */
package com.gomets.ingestion;
