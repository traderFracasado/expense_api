package com.expense.service;

import com.expense.api.model.AuditLogResponse;
import com.expense.api.model.ClaimResponse;
import com.expense.api.model.CreateClaimRequest;
import org.jooq.Configuration;
import org.jooq.DSLContext;
import org.jooq.Record;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.List;
import java.util.UUID;

import static com.expense.jooq.tables.AuditLog.AUDIT_LOG;
import static com.expense.jooq.tables.ExpenseClaims.EXPENSE_CLAIMS;
import static com.expense.jooq.tables.Users.USERS;

@Service
public class ExpenseClaimService {

    private final DSLContext dsl;

    public ExpenseClaimService(DSLContext dsl) {
        this.dsl = dsl;
    }

    public ClaimResponse createClaim(CreateClaimRequest request, String uuid) {
        LocalDateTime now = LocalDateTime.now();

        UUID claimId = UUID.randomUUID();

        Record[] record = new Record[1];

        dsl.transaction((Configuration trx) -> {
            record[0] = trx.dsl().insertInto(EXPENSE_CLAIMS)
                    .set(EXPENSE_CLAIMS.ID, claimId)
                    .set(EXPENSE_CLAIMS.DESCRIPTION, request.getDescription())
                    .set(EXPENSE_CLAIMS.AMOUNT, BigDecimal.valueOf(request.getAmount()))
                    .set(EXPENSE_CLAIMS.EXPENSE_DATE, request.getExpenseDate())
                    .set(EXPENSE_CLAIMS.CATEGORY, request.getCategory().getValue())
                    .set(EXPENSE_CLAIMS.STATUS, "PENDING")
                    .set(EXPENSE_CLAIMS.USER_ID, UUID.fromString(uuid))
                    .set(EXPENSE_CLAIMS.CREATED_AT, now)
                    .set(EXPENSE_CLAIMS.UPDATED_AT, now)
                    .returningResult(EXPENSE_CLAIMS.asterisk())
                    .fetchOne();

            writeAuditLog(claimId, "SUBMITTED", uuid, "");

        });

        return toClaimResponse(record[0], uuid, null);
    }

    public List<ClaimResponse> getMyClaims(String uuid) {
        return dsl.selectFrom(EXPENSE_CLAIMS)
                .where(EXPENSE_CLAIMS.USER_ID.eq(UUID.fromString(uuid)))
                .orderBy(EXPENSE_CLAIMS.CREATED_AT.desc())
                .fetch()
                .map(r -> toClaimResponse(r, uuid, null));
    }

    public List<ClaimResponse> getPendingClaims() {
        return dsl.select(EXPENSE_CLAIMS.asterisk(), USERS.USERNAME)
                .from(EXPENSE_CLAIMS)
                .join(USERS).on(EXPENSE_CLAIMS.USER_ID.eq(USERS.ID))
                .where(EXPENSE_CLAIMS.STATUS.eq("PENDING"))
                .orderBy(EXPENSE_CLAIMS.CREATED_AT.asc())
                .fetch()
                .map(r -> {
                    ClaimResponse resp = new ClaimResponse();
                    resp.setId(r.get(EXPENSE_CLAIMS.ID));
                    resp.setDescription(r.get(EXPENSE_CLAIMS.DESCRIPTION));
                    resp.setAmount(r.get(EXPENSE_CLAIMS.AMOUNT) != null
                            ? r.get(EXPENSE_CLAIMS.AMOUNT).doubleValue() : null);
                    resp.setExpenseDate(r.get(EXPENSE_CLAIMS.EXPENSE_DATE));
                    resp.setCategory(r.get(EXPENSE_CLAIMS.CATEGORY));
                    resp.setStatus(r.get(EXPENSE_CLAIMS.STATUS));
                    resp.setRejectionReason(r.get(EXPENSE_CLAIMS.REJECTION_REASON));
                    resp.setSubmittedByUsername(r.get(USERS.USERNAME));
                    resp.setCreatedAt(toOffset(r.get(EXPENSE_CLAIMS.CREATED_AT)));
                    resp.setUpdatedAt(toOffset(r.get(EXPENSE_CLAIMS.UPDATED_AT)));
                    return resp;
                });
    }

    @Transactional
    public ClaimResponse approveClaim(UUID claimId, String approverUuid) {
        var claim = dsl.selectFrom(EXPENSE_CLAIMS)
                .where(EXPENSE_CLAIMS.ID.eq(claimId))
                .fetchOne();

        if (claim == null) {
            throw new com.expense.exception.ResourceNotFoundException(
                    "Claim not found: " + claimId);
        }
        if (!"PENDING".equals(claim.getStatus())) {
            throw new IllegalStateException(
                    "Claim " + claimId + " has already been " + claim.getStatus().toLowerCase());
        }

        dsl.transaction((Configuration trx) -> {
            trx.dsl().update(EXPENSE_CLAIMS)
                    .set(EXPENSE_CLAIMS.STATUS, "APPROVED")
                    .set(EXPENSE_CLAIMS.UPDATED_AT, LocalDateTime.now())
                    .where(EXPENSE_CLAIMS.ID.eq(claimId))
                    .execute();

            writeAuditLog(claimId, "APPROVED", approverUuid, "");

        });

        return toClaimResponse(claim, approverUuid, "APPROVED");
    }

    @Transactional
    public ClaimResponse rejectClaim(UUID claimId, String reason, String approverUuid) {
        var claim = dsl.selectFrom(EXPENSE_CLAIMS)
                .where(EXPENSE_CLAIMS.ID.eq(claimId))
                .fetchOne();

        if (claim == null) {
            throw new com.expense.exception.ResourceNotFoundException(
                    "Claim not found: " + claimId);
        }
        if (!"PENDING".equals(claim.getStatus())) {
            throw new IllegalStateException(
                    "Claim " + claimId + " has already been " + claim.getStatus().toLowerCase());
        }

        dsl.transaction((Configuration trx) -> {
            trx.dsl().update(EXPENSE_CLAIMS)
                    .set(EXPENSE_CLAIMS.STATUS, "REJECTED")
                    .set(EXPENSE_CLAIMS.UPDATED_AT, LocalDateTime.now())
                    .where(EXPENSE_CLAIMS.ID.eq(claimId))
                    .execute();

            writeAuditLog(claimId, "REJECTED", approverUuid, "Reason: " + reason);

        });

        return toClaimResponse(claim, approverUuid, "REJECTED");
    }


    public List<AuditLogResponse> getAuditLog(UUID claimId) {
        // Verify the claim exists
        boolean exists = dsl.fetchExists(
                dsl.selectFrom(EXPENSE_CLAIMS).where(EXPENSE_CLAIMS.ID.eq(claimId)));
        if (!exists) {
            throw new com.expense.exception.ResourceNotFoundException(
                    "Claim not found: " + claimId);
        }

        return dsl.selectFrom(AUDIT_LOG)
                .where(AUDIT_LOG.CLAIM_ID.eq(claimId))
                .orderBy(AUDIT_LOG.TIMESTAMP.asc())
                .fetch()
                .map(r -> {
                    AuditLogResponse resp = new AuditLogResponse();
                    resp.setAction(r.getAction());
                    resp.setPerformedBy(r.getPerformedBy());
                    resp.setTimestamp(toOffset(r.getTimestamp()));
                    resp.setDetails(r.getDetails());
                    return resp;
                });
    }

    private void writeAuditLog(UUID claimId, String action,
                               String performedBy, String details) {
        dsl.insertInto(AUDIT_LOG)
                .set(AUDIT_LOG.ID, UUID.randomUUID())
                .set(AUDIT_LOG.CLAIM_ID, claimId)
                .set(AUDIT_LOG.ACTION, action)
                .set(AUDIT_LOG.PERFORMED_BY, performedBy)
                .set(AUDIT_LOG.TIMESTAMP, LocalDateTime.now())
                .set(AUDIT_LOG.DETAILS, details)
                .execute();
    }

    private Long getUserId(String username) {
        Long id = dsl.select(USERS.ID)
                .from(USERS)
                .where(USERS.USERNAME.eq(username))
                .fetchOneInto(Long.class);
        if (id == null) {
            throw new com.expense.exception.ResourceNotFoundException(
                    "User not found: " + username);
        }
        return id;
    }

    private String getUsername(UUID userId) {
//        return dsl.select(USERS.USERNAME)
//                .from(USERS)
//                .where(USERS.ID.eq(userId))
//                .fetchOneInto(String.class);
        return null;
    }

    private ClaimResponse toClaimResponse(org.jooq.Record r, String submittedByUsername, String status) {
        ClaimResponse resp = new ClaimResponse();
        resp.setId(r.get(EXPENSE_CLAIMS.ID));
        resp.setDescription(r.get(EXPENSE_CLAIMS.DESCRIPTION));
        BigDecimal amount = r.get(EXPENSE_CLAIMS.AMOUNT);
        resp.setAmount(amount != null ? amount.doubleValue() : null);
        resp.setExpenseDate(r.get(EXPENSE_CLAIMS.EXPENSE_DATE));
        resp.setCategory(r.get(EXPENSE_CLAIMS.CATEGORY));
        resp.setStatus(status!=null?status:r.get(EXPENSE_CLAIMS.STATUS));
        resp.setRejectionReason(r.get(EXPENSE_CLAIMS.REJECTION_REASON));
        resp.setSubmittedByUsername(submittedByUsername);
        resp.setCreatedAt(toOffset(r.get(EXPENSE_CLAIMS.CREATED_AT)));
        resp.setUpdatedAt(toOffset(r.get(EXPENSE_CLAIMS.UPDATED_AT)));
        return resp;
    }

    private OffsetDateTime toOffset(LocalDateTime ldt) {
        return ldt != null ? ldt.atOffset(ZoneOffset.UTC) : null;
    }
}
