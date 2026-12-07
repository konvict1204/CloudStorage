package org.malvo.cloudstorage.service;

import org.springframework.security.core.userdetails.UserDetailsService;

public interface UserService extends UserDetailsService {

    void registerNewUser(String username, String password);
}
