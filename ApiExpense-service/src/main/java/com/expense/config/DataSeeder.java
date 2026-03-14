package com.expense.config;

import org.jooq.DSLContext;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

import java.util.UUID;

import static com.expense.jooq.tables.Users.USERS;

/**
 * Seeds the database with the three required test users on startup.
 * Idempotent — skips if users already exist (e.g. from a persistent DB).
 */
@Component
public class DataSeeder implements ApplicationRunner {

    private final DSLContext dsl;
    private final PasswordEncoder passwordEncoder;

    public DataSeeder(DSLContext dsl, PasswordEncoder passwordEncoder) {
        this.dsl = dsl;
        this.passwordEncoder = passwordEncoder;
    }

    @Override
    public void run(ApplicationArguments args) {
        if (dsl.fetchCount(USERS) == 0) {
            dsl.insertInto(USERS,
                    USERS.ID,
                    USERS.USERNAME, USERS.PASSWORD, USERS.ROLE)
                    .values(UUID.randomUUID(), "john.smith", passwordEncoder.encode("Password123!"), "EMPLOYEE")
                    .values(UUID.randomUUID(), "jane.doe", passwordEncoder.encode("Password456!"), "EMPLOYEE")
                    .values(UUID.randomUUID(), "mike.approver", passwordEncoder.encode("ApproverPass1!"), "APPROVER")
                    .execute();
        }
    }
}
