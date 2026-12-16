package com.backend.admin;

import com.backend.admin.dto.AcceptAdminInvitationRequest;
import com.backend.admin.dto.VerifyAdminInvitationRequest;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequestMapping("/api/v1/admin-invitations")
public class AdminInvitationController {

    private final AdminInvitationService invitationService;

    public AdminInvitationController(
            AdminInvitationService invitationService) {
        this.invitationService = invitationService;
    }

    @GetMapping("/{token}")
    public ResponseEntity<Map<String, Object>> details(
            @PathVariable String token) {
        return ResponseEntity.ok(invitationService.details(token));
    }

    @PostMapping("/accept")
    public ResponseEntity<Map<String, Object>> accept(
            @Valid @RequestBody AcceptAdminInvitationRequest request) {
        return ResponseEntity.ok(invitationService.accept(request));
    }

    @PostMapping("/verify")
    public ResponseEntity<Map<String, Object>> verify(
            @Valid @RequestBody VerifyAdminInvitationRequest request) {
        return ResponseEntity.ok(invitationService.verify(request));
    }
}
