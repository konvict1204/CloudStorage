package org.malvo.cloudstorage.service;

import lombok.AllArgsConstructor;
import org.jspecify.annotations.NullMarked;
import org.malvo.cloudstorage.entity.AppUserDetails;
import org.malvo.cloudstorage.entity.UserEntity;
import org.malvo.cloudstorage.exception.ErrorMessages;
import org.malvo.cloudstorage.exception.UserAlreadyExistException;
import org.malvo.cloudstorage.repostitory.UserRepository;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Collections;

import static org.malvo.cloudstorage.entity.Role.USER;

@Service
@NullMarked
@AllArgsConstructor
@Transactional
public class UserServiceImpl implements UserService {

    UserRepository userRepository;
    DataStorageService dataStorageService;
    PasswordEncoder passwordEncoder;



    public void registerNewUser(String username, String password) {
        if (userAlreadyExists(username)) {
            throw new UserAlreadyExistException(ErrorMessages.USERNAME_ALREADY_EXISTS);
        }
        UserEntity saved = userRepository.save(new UserEntity(
                username,
                passwordEncoder.encode(password),
                USER
        ));
        dataStorageService.createEmptyDirectory(saved.getId(),"");
    }

    @Override
    public UserDetails loadUserByUsername(String username) {
        return userRepository.findUserByUsername(username)
                .map(user -> new AppUserDetails(
                                user.getId(),
                                user.getUsername(),
                                user.getPassword(),
                                Collections.singleton(user.getRole())
                        )
                ).orElseThrow(() -> new UsernameNotFoundException("User: %s has not found".formatted(username)));
    }

    private boolean userAlreadyExists(String username) {
        return userRepository.findUserByUsername(username).isPresent();
    }
}
