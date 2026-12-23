package com.hackjklu.hackjklu.repository;

import com.hackjklu.hackjklu.entity.UserCred;
import org.springframework.data.mongodb.repository.MongoRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

/**
 * Spring Data builds each query from the method name, so MongoDB does the
 * filtering instead of the app loading every user and looping over them.
 * "IgnoreCase" keeps the old equalsIgnoreCase() behaviour.
 */
@Repository
public interface UserRepository extends MongoRepository<UserCred, String> {

    boolean existsByEmailIgnoreCase(String email);

    boolean existsByPhoneNumberIgnoreCase(String phoneNumber);

    Optional<UserCred> findFirstByEmailIgnoreCase(String email);

    // A list, because nothing stops two accounts from sharing a username.
    List<UserCred> findByUsernameIgnoreCase(String username);
}
