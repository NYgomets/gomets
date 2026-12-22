/**
 * Statcast pitch-level fact storage ({@code statcast_pitches}) and dynamic split engine queries.
 * DB access: JdbcClient/JdbcTemplate for transparent partition-pruned SQL and EXPLAIN verification.
 */
package com.gomets.analytics;
