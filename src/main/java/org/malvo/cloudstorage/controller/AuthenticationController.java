package org.malvo.cloudstorage.controller;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.validation.Valid;
import lombok.AllArgsConstructor;
import org.malvo.cloudstorage.dto.RequestUserDto;
import org.malvo.cloudstorage.dto.UsernameResponseDto;
import org.malvo.cloudstorage.exception.ErrorMessages;
import org.malvo.cloudstorage.exception.UserNotAuthenticated;
import org.malvo.cloudstorage.service.UserService;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContext;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.web.authentication.logout.SecurityContextLogoutHandler;
import org.springframework.security.web.context.SecurityContextRepository;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@AllArgsConstructor
@RestController
@RequestMapping("/auth")
public class AuthenticationController {

    private final UserService userService;
    private final AuthenticationManager authenticationManager;
    private final SecurityContextRepository securityContextRepository;

    @PostMapping("/sign-up")
    public ResponseEntity<UsernameResponseDto> signUp(@RequestBody @Valid RequestUserDto userDto,
                                                      HttpServletRequest request,
                                                      HttpServletResponse response) {
        String username = userDto.username();
        String password = userDto.password();

        userService.registerNewUser(username, password);
        createSession(username, password, request, response);

        return ResponseEntity
                .status(HttpStatus.CREATED)
                .body(new UsernameResponseDto(username));
    }

    @PostMapping("/sign-in")
    public ResponseEntity<UsernameResponseDto> signIn(@RequestBody @Valid RequestUserDto userDto,
                                                      HttpServletRequest request,
                                                      HttpServletResponse response) {
        String username = userDto.username();
        String password = userDto.password();

        createSession(username, password, request, response);

        return ResponseEntity.ok(new UsernameResponseDto(username));
    }
    @PostMapping("/sign-out")
    public ResponseEntity<Void> signOut(HttpServletRequest request,
                                        HttpServletResponse response,
                                        Authentication authentication) {

        if(authentication == null)
            throw new UserNotAuthenticated(ErrorMessages.USER_NOT_AUTHENTICATED);

        new SecurityContextLogoutHandler().logout(request, response, authentication);
        return ResponseEntity.noContent().build();
    }


    private void createSession(String username, String password,
                               HttpServletRequest request, HttpServletResponse response) {
        Authentication authentication = authenticationManager.authenticate(
                UsernamePasswordAuthenticationToken.unauthenticated(username, password));

        SecurityContext context = SecurityContextHolder.createEmptyContext();

        context.setAuthentication(authentication);
        SecurityContextHolder.setContext(context);
        securityContextRepository.saveContext(context, request, response);
    }

}
