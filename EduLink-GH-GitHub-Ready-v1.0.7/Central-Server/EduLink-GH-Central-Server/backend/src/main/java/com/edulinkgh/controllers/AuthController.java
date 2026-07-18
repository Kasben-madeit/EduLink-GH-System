package com.edulinkgh.controllers;

import com.edulinkgh.dto.AuthDTOs;
import com.edulinkgh.services.AuthService;
import com.edulinkgh.services.UserService;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

@RestController
@RequestMapping("/api/auth")
public class AuthController {

    private final AuthService authService;
    private final UserService userService;

    public AuthController(
        AuthService authService,
        UserService userService
    ) {
        this.authService = authService;
        this.userService = userService;
    }

    @PostMapping("/register")
    public ResponseEntity<?> register(
        @Valid
        @RequestBody
        AuthDTOs.RegisterRequest request
    ) {
        return ResponseEntity.ok(
            authService.register(request)
        );
    }

    @PostMapping(
        value = "/registration-certificate/{challengeId}",
        consumes = MediaType.MULTIPART_FORM_DATA_VALUE
    )
    public ResponseEntity<?> uploadRegistrationCertificate(
        @PathVariable String challengeId,
        @RequestParam("file") MultipartFile file
    ) {
        try {
            return ResponseEntity.ok(
                userService
                    .uploadPendingRegistrationCertificate(
                        challengeId,
                        file
                    )
            );
        } catch (Exception exception) {
            return ResponseEntity.badRequest()
                .body(
                    Map.of(
                        "error",
                        exception.getMessage()
                    )
                );
        }
    }

    @PostMapping("/verify-registration")
    public ResponseEntity<?> verifyRegistration(
        @Valid
        @RequestBody
        AuthDTOs.VerifyRegistrationRequest request
    ) {
        return ResponseEntity.ok(
            authService.verifyRegistration(
                request
            )
        );
    }

    @PostMapping("/resend-registration-code")
    public ResponseEntity<?> resendRegistrationCode(
        @Valid
        @RequestBody
        AuthDTOs.ResendCodeRequest request
    ) {
        return ResponseEntity.ok(
            authService.resendRegistrationCode(
                request
            )
        );
    }

    @PostMapping("/login")
    public ResponseEntity<?> login(
        @Valid
        @RequestBody
        AuthDTOs.LoginRequest request
    ) {
        return ResponseEntity.ok(
            authService.login(request)
        );
    }

    @PostMapping("/resend-device-code")
    public ResponseEntity<?> resendDeviceCode(
        @Valid
        @RequestBody
        AuthDTOs.ResendCodeRequest request
    ) {
        return ResponseEntity.ok(
            authService.resendDeviceCode(
                request
            )
        );
    }

    @PostMapping("/verify-device")
    public ResponseEntity<?> verifyDevice(
        @Valid
        @RequestBody
        AuthDTOs.VerifyDeviceRequest request
    ) {
        return ResponseEntity.ok(
            authService.verifyDevice(request)
        );
    }

    @PostMapping("/forgot-password")
    public ResponseEntity<?> forgotPassword(
        @RequestBody
        Map<String, String> body
    ) {
        return ResponseEntity.ok(
            authService.forgotPassword(
                body.get("email")
            )
        );
    }

    @PostMapping("/reset-password")
    public ResponseEntity<?> resetPassword(
        @RequestBody
        Map<String, String> body
    ) {
        return ResponseEntity.ok(
            authService.resetPassword(
                body.get("email"),
                body.get("otp"),
                body.get("newPassword")
            )
        );
    }
}
