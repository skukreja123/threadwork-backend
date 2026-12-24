package com.threadwork;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;
import org.springframework.boot.test.context.SpringBootTest;

/**
 * Starts the whole backend against a real PostgreSQL: every migration runs, and the entities must match the tables.
 * Runs where DB_URL is set (on GitHub, a test database is started for it); skipped on a computer without one.
 */
@SpringBootTest
@EnabledIfEnvironmentVariable(named = "DB_URL", matches = ".+")
class ApplicationStartsTest {
  @Test void starts() {}
}
