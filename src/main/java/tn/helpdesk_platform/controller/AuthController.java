package tn.helpdesk_platform.controller;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import tn.helpdesk_platform.dto.AuthenticationRequest;
import tn.helpdesk_platform.dto.AuthenticationResponse;
import tn.helpdesk_platform.service.AuthService;

@RestController
@RequestMapping("/v1/auth")
public class AuthController {
    @Autowired
    private  AuthService authService;

    @PostMapping("/authenticate")
    public ResponseEntity<AuthenticationResponse> authenticate(
            @RequestBody AuthenticationRequest request
    ) {
        return ResponseEntity.ok(authService.authenticate(request));
    }

}
