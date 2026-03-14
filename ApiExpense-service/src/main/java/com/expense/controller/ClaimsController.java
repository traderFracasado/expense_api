package com.expense.controller;

import com.expense.api.model.AuditLogResponse;
import com.expense.api.model.ClaimResponse;
import com.expense.api.model.CreateClaimRequest;
import com.expense.api.model.RejectClaimRequest;
import com.expense.model.CustomUserDetails;
import com.expense.model.ExpenseType;
import com.expense.service.ExpenseClaimService;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

/**
 * REST Controller for expense claim management endpoints.
 */
@RestController
@RequestMapping("/api/claims")
public class ClaimsController {

    private final ExpenseClaimService claimService;

    public ClaimsController(ExpenseClaimService claimService) {
        this.claimService = claimService;
    }

    /**
     * Submit a new expense claim (employee only).
     */
    @PostMapping
    @PreAuthorize("hasRole('EMPLOYEE')")
    public ResponseEntity<ClaimResponse> createClaim(@RequestBody CreateClaimRequest expenseClaim) {
        String uuid = currentUuid();
        //validateClaim(expenseClaim);
        ClaimResponse response = claimService.createClaim(expenseClaim, uuid);
        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }

    /**
     * Get the authenticated employee's own claims.
     */
    @GetMapping
    @PreAuthorize("hasRole('EMPLOYEE')")
    public ResponseEntity<List<ClaimResponse>> getMyClaims() {
        String uuid = currentUuid();
        List<ClaimResponse> claims = claimService.getMyClaims(uuid);
        return ResponseEntity.ok(claims);
    }

    /**
     * Get all pending claims across all employees (approver only).
     */
    @GetMapping("/pending")
    @PreAuthorize("hasRole('APPROVER')")
    public ResponseEntity<List<ClaimResponse>> getPendingClaims() {
        List<ClaimResponse> claims = claimService.getPendingClaims();
        return ResponseEntity.ok(claims);
    }

    /**
     * Approve a pending claim (approver only).
     */
    @PutMapping("/{id}/approve")
    @PreAuthorize("hasRole('APPROVER')")
    public ResponseEntity<ClaimResponse> approveClaim(@PathVariable UUID id) {
        String uuid = currentUuid();
        ClaimResponse response = claimService.approveClaim(id, uuid);
        return ResponseEntity.ok(response);
    }

    /**
     * Reject a pending claim with a reason (approver only).
     */
    @PutMapping("/{id}/reject")
    @PreAuthorize("hasRole('APPROVER')")
    public ResponseEntity<ClaimResponse> rejectClaim(@PathVariable UUID id,
                                                      @RequestBody RejectClaimRequest request) {
        String uuid = currentUuid();
        ClaimResponse response = claimService.rejectClaim(id, request.getReason(), uuid);
        return ResponseEntity.ok(response);
    }

    /**
     * Get the audit trail for a specific claim (approver only).
     */
    @GetMapping("/{id}/audit")
    @PreAuthorize("hasRole('APPROVER')")
    public ResponseEntity<List<AuditLogResponse>> getClaimAudit(@PathVariable UUID id) {
        List<AuditLogResponse> audit = claimService.getAuditLog(id);
        return ResponseEntity.ok(audit);
    }

    private String currentUsername() {
        return SecurityContextHolder.getContext().getAuthentication().getName();
    }

    private String currentUuid() {
        CustomUserDetails details = getCurrentUserDetails();
        return details != null && details.getUuid() != null ? details.getUuid().toString() : null;
    }

    private CustomUserDetails getCurrentUserDetails() {
        return (CustomUserDetails) SecurityContextHolder.getContext()
                .getAuthentication()
                .getPrincipal();
    }
}

