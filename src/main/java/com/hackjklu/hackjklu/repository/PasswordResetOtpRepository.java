package com.hackjklu.hackjklu.repository;

import com.hackjklu.hackjklu.entity.PasswordResetOtp;
import org.springframework.data.mongodb.repository.MongoRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface PasswordResetOtpRepository extends MongoRepository<PasswordResetOtp, String> {

    // Every OTP ever sent to this address (old ones are not deleted yet).
    List<PasswordResetOtp> findByEmailidIgnoreCase(String emailid);
}
