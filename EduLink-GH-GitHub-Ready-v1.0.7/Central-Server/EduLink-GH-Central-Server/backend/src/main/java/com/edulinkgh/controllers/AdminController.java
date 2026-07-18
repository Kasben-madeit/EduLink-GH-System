package com.edulinkgh.controllers;

import com.edulinkgh.services.AdminService;
import com.edulinkgh.services.PaymentService;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequestMapping("/api/admin")
@PreAuthorize("hasRole('ADMIN')")
public class AdminController {

    private final AdminService adminService;
    private final PaymentService paymentService;

    public AdminController(
        AdminService adminService,
        PaymentService paymentService
    ) {
        this.adminService = adminService;
        this.paymentService = paymentService;
    }

    @GetMapping("/stats")
    public ResponseEntity<?> getStats() {
        return ResponseEntity.ok(
            adminService.getPlatformStats()
        );
    }

    @GetMapping("/teachers")
    public ResponseEntity<?> getAllTeachers() {
        return ResponseEntity.ok(
            adminService.getAllTeachers()
        );
    }

    @GetMapping("/students")
    public ResponseEntity<?> getAllStudents() {
        return ResponseEntity.ok(
            adminService.getAllStudents()
        );
    }

    @GetMapping("/sessions")
    public ResponseEntity<?> getAllSessions() {
        return ResponseEntity.ok(
            adminService.getAllSessions()
        );
    }

    @GetMapping("/ratings")
    public ResponseEntity<?> getAllRatings() {
        return ResponseEntity.ok(
            adminService.getAllRatings()
        );
    }

    @PostMapping("/users")
    public ResponseEntity<?> createUser(
        @RequestBody Map<String, Object> body
    ) {
        try {
            return ResponseEntity.ok(
                adminService.createUser(body)
            );
        } catch (RuntimeException exception) {
            return ResponseEntity.badRequest().body(
                Map.of(
                    "error",
                    exception.getMessage()
                )
            );
        }
    }

    @PostMapping("/teachers/{id}/verify")
    public ResponseEntity<?> verifyTeacher(
        @PathVariable Long id
    ) {
        try {
            return ResponseEntity.ok(
                adminService.verifyTeacher(id)
            );
        } catch (RuntimeException exception) {
            return ResponseEntity.badRequest().body(
                Map.of("error", exception.getMessage())
            );
        }
    }

    @PostMapping("/users/{id}/suspend")
    public ResponseEntity<?> suspendUser(
        @PathVariable Long id
    ) {
        try {
            return ResponseEntity.ok(
                adminService.suspendUser(id)
            );
        } catch (RuntimeException exception) {
            return ResponseEntity.badRequest().body(
                Map.of("error", exception.getMessage())
            );
        }
    }

    @PostMapping("/users/{id}/reactivate")
    public ResponseEntity<?> reactivateUser(
        @PathVariable Long id
    ) {
        try {
            return ResponseEntity.ok(
                adminService.reactivateUser(id)
            );
        } catch (RuntimeException exception) {
            return ResponseEntity.badRequest().body(
                Map.of("error", exception.getMessage())
            );
        }
    }

    @DeleteMapping("/users/{id}")
    public ResponseEntity<?> deleteUser(
        @PathVariable Long id
    ) {
        try {
            return ResponseEntity.ok(
                adminService.deleteUser(id)
            );
        } catch (RuntimeException exception) {
            return ResponseEntity.badRequest().body(
                Map.of("error", exception.getMessage())
            );
        }
    }

    @DeleteMapping("/ratings/{id}")
    public ResponseEntity<?> deleteRating(
        @PathVariable Long id
    ) {
        try {
            return ResponseEntity.ok(
                adminService.deleteRating(id)
            );
        } catch (RuntimeException exception) {
            return ResponseEntity.badRequest().body(
                Map.of("error", exception.getMessage())
            );
        }
    }

    @DeleteMapping("/sessions/{id}")
    public ResponseEntity<?> cancelSession(
        @PathVariable Long id
    ) {
        try {
            return ResponseEntity.ok(
                adminService.cancelSession(id)
            );
        } catch (RuntimeException exception) {
            return ResponseEntity.badRequest().body(
                Map.of("error", exception.getMessage())
            );
        }
    }

    @PostMapping("/teachers/{id}/pay")
    public ResponseEntity<?> payTeacher(
        @PathVariable Long id,
        @RequestBody Map<String, Object> body
    ) {
        try {
            Object amountValue = body.get("amount");

            if (!(amountValue instanceof Number number)) {
                throw new RuntimeException(
                    "Payment amount is required."
                );
            }

            double amount = number.doubleValue();
            String notes = String.valueOf(
                body.getOrDefault("notes", "")
            );

            return ResponseEntity.ok(
                paymentService.adminPayTeacher(
                    id,
                    amount,
                    notes
                )
            );
        } catch (RuntimeException exception) {
            return ResponseEntity.badRequest().body(
                Map.of("error", exception.getMessage())
            );
        }
    }

    @GetMapping("/revenue")
    public ResponseEntity<?> getRevenue() {
        return ResponseEntity.ok(
            paymentService.getPlatformRevenue()
        );
    }
}
