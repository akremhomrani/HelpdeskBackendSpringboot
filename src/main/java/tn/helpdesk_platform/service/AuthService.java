package tn.helpdesk_platform.service;

import lombok.AllArgsConstructor;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;

import org.springframework.stereotype.Service;
import tn.helpdesk_platform.config.JwtService;
import tn.helpdesk_platform.dto.AuthenticationRequest;
import tn.helpdesk_platform.dto.AuthenticationResponse;
import tn.helpdesk_platform.repository.UserRepository;
@Service
@AllArgsConstructor
public class AuthService {

    private final UserRepository userRepository;

    private final JwtService jwtService;


    private final AuthenticationManager authenticationManager;

    public AuthenticationResponse authenticate(AuthenticationRequest request) {
        authenticationManager.authenticate(
                new UsernamePasswordAuthenticationToken(
                        request.getEmail(),
                        request.getPassword()
                )
        );
        var user = userRepository.findByEmail(request.getEmail())
                .orElseThrow();
        String jwtToken = jwtService.generateToken(user);
        return AuthenticationResponse.builder().accessToken(jwtToken).build();

    }
}