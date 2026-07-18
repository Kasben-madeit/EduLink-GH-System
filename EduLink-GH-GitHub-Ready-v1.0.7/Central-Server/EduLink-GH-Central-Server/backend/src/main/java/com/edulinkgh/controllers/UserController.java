package com.edulinkgh.controllers;

import com.edulinkgh.services.UserService;

import org.springframework.http.ResponseEntity;
import org.springframework.http.MediaType;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.util.Map;

@RestController
@RequestMapping("/api/users")

public class UserController {

    private final UserService userService;

    public UserController(UserService userService) {
        this.userService = userService;
    }

    @GetMapping("/me")
    public ResponseEntity<?> getMyProfile(@AuthenticationPrincipal UserDetails userDetails) {
        try {
            return ResponseEntity.ok(userService.getProfile(userDetails.getUsername()));
        } catch (RuntimeException e) {
            return ResponseEntity.badRequest().body(Map.of("error", e.getMessage()));
        }
    }

    @PutMapping("/me")
    public ResponseEntity<?> updateProfile(
        @AuthenticationPrincipal UserDetails userDetails,
        @RequestBody Map<String, String> updates
    ) {
        try {
            return ResponseEntity.ok(userService.updateProfile(userDetails.getUsername(), updates));
        } catch (RuntimeException e) {
            return ResponseEntity.badRequest().body(Map.of("error", e.getMessage()));
        }
    }

    @PostMapping("/me/change-password")
    public ResponseEntity<?> changePassword(
        @AuthenticationPrincipal UserDetails userDetails,
        @RequestBody Map<String, String> body
    ) {
        try {
            return ResponseEntity.ok(userService.changePassword(
                userDetails.getUsername(),
                body.get("currentPassword"),
                body.get("newPassword")
            ));
        } catch (RuntimeException e) {
            return ResponseEntity.badRequest().body(Map.of("error", e.getMessage()));
        }
    }

    @PostMapping("/me/certificate")
    public ResponseEntity<?> uploadCertificate(
        @AuthenticationPrincipal UserDetails userDetails,
        @RequestParam("file") MultipartFile file
    ) {
        try {
            return ResponseEntity.ok(userService.uploadCertificate(userDetails.getUsername(), file));
        } catch (Exception e) {
            return ResponseEntity.badRequest().body(Map.of("error", e.getMessage()));
        }
    }

    @PostMapping("/me/photo")
    public ResponseEntity<?> uploadPhoto(
        @AuthenticationPrincipal UserDetails userDetails,
        @RequestParam("file") MultipartFile file
    ) {
        try {
            return ResponseEntity.ok(userService.uploadProfilePhoto(userDetails.getUsername(), file));
        } catch (Exception e) {
            return ResponseEntity.badRequest().body(Map.of("error", e.getMessage()));
        }
    }

    @DeleteMapping("/me/photo")
    public ResponseEntity<?> deletePhoto(
        @AuthenticationPrincipal UserDetails userDetails
    ) {
        try {
            return ResponseEntity.ok(
                userService.deleteProfilePhoto(
                    userDetails.getUsername()
                )
            );
        } catch (Exception exception) {
            return ResponseEntity.badRequest().body(
                Map.of("error", exception.getMessage())
            );
        }
    }

    @GetMapping("/me/preferences")
    public ResponseEntity<?> getPreferences(
        @AuthenticationPrincipal UserDetails userDetails
    ) {
        return ResponseEntity.ok(
            userService.getPreferences(userDetails.getUsername())
        );
    }

    @PutMapping("/me/preferences")
    public ResponseEntity<?> updatePreferences(
        @AuthenticationPrincipal UserDetails userDetails,
        @RequestBody Map<String, String> body
    ) {
        return ResponseEntity.ok(
            userService.updatePreferences(userDetails.getUsername(), body)
        );
    }

    @PostMapping("/me/two-factor/request")
    public ResponseEntity<?> requestTwoFactor(
        @AuthenticationPrincipal UserDetails userDetails,
        @RequestBody Map<String, String> body
    ) {
        return ResponseEntity.ok(
            userService.requestTwoFactorChange(
                userDetails.getUsername(),
                Boolean.parseBoolean(body.get("enabled"))
            )
        );
    }

    @PostMapping("/me/two-factor/confirm")
    public ResponseEntity<?> confirmTwoFactor(
        @AuthenticationPrincipal UserDetails userDetails,
        @RequestBody Map<String, String> body
    ) {
        return ResponseEntity.ok(
            userService.confirmTwoFactorChange(
                userDetails.getUsername(),
                body.get("challengeId"),
                body.get("otp")
            )
        );
    }

    @PostMapping("/me/password-code")
    public ResponseEntity<?> requestPasswordCode(
        @AuthenticationPrincipal UserDetails userDetails
    ) {
        return ResponseEntity.ok(
            userService.requestPasswordChangeCode(userDetails.getUsername())
        );
    }

    @PostMapping("/me/password-code/confirm")
    public ResponseEntity<?> confirmPasswordCode(
        @AuthenticationPrincipal UserDetails userDetails,
        @RequestBody Map<String, String> body
    ) {
        return ResponseEntity.ok(
            userService.confirmPasswordChangeCode(
                userDetails.getUsername(),
                body.get("challengeId"),
                body.get("otp"),
                body.get("newPassword")
            )
        );
    }

    @GetMapping("/me/photo")
    public ResponseEntity<?> getPhoto(
        @AuthenticationPrincipal UserDetails userDetails
    ) {
        try {
            UserService.ProfilePhoto photo =
                userService.getProfilePhoto(userDetails.getUsername());
            return ResponseEntity.ok()
                .contentType(MediaType.parseMediaType(photo.contentType()))
                .body(photo.bytes());
        } catch (Exception exception) {
            return ResponseEntity.notFound().build();
        }
    }

}
