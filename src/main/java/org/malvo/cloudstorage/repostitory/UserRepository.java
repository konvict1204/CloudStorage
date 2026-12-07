package org.malvo.cloudstorage.repostitory;

import org.malvo.cloudstorage.entity.UserEntity;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.transaction.annotation.Transactional;

import java.util.Optional;


@Transactional(readOnly = true)
public interface UserRepository extends JpaRepository<UserEntity, Long> {
    
    Optional<UserEntity> findUserByUsername(String username);

}
