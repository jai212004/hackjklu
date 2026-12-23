package com.hackjklu.hackjklu.service;

import com.hackjklu.hackjklu.entity.PasswordResetOtp;
import com.hackjklu.hackjklu.entity.UserCred;
import com.hackjklu.hackjklu.repository.PasswordResetOtpRepository;
import com.hackjklu.hackjklu.repository.UserRepository;
import jakarta.mail.MessagingException;
import jakarta.mail.internet.MimeMessage;
import org.apache.tika.Tika;
import org.apache.tika.exception.TikaException;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.mail.javamail.MimeMessageHelper;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.io.InputStream;
import java.security.SecureRandom;
import java.util.Optional;

@Service
public class UserService {
    private static final SecureRandom RANDOM = new SecureRandom();

    private final UserRepository userRepository;
    private final PasswordResetOtpRepository otpRepository;
    private final ChatClient client;
    private final JavaMailSender mailSender;
    private final PasswordEncoder passwordEncoder;
    private final String mailFrom;

    // One constructor, so Spring injects everything through it (no @Autowired fields needed).
    public UserService(UserRepository userRepository, PasswordResetOtpRepository otpRepository,
                       ChatClient.Builder chatClientBuilder, JavaMailSender mailSender,
                       PasswordEncoder passwordEncoder, @Value("${spring.mail.username}") String mailFrom) {
        this.userRepository = userRepository;
        this.otpRepository = otpRepository;
        this.client = chatClientBuilder.build();
        this.mailSender = mailSender;
        this.passwordEncoder = passwordEncoder;
        this.mailFrom = mailFrom;
    }

    public boolean emailExists(String email){
        return userRepository.existsByEmailIgnoreCase(email);
    }

    public boolean phoneExists(String phone){
        return userRepository.existsByPhoneNumberIgnoreCase(phone);
    }

    public Boolean authenticate(String username , String password){
        return userRepository.findByUsernameIgnoreCase(username).stream()
                // matches() hashes the typed password with the stored salt and compares the hashes
                .anyMatch(user -> passwordEncoder.matches(password, user.getPassword()));
    }

    public String askGemini(String message){
        return client.prompt(message)
                .call()
                .content();
    }

    public Boolean addUser(UserCred user){
        boolean res = false;
        String email = user.getEmail();
        if (email != null && !emailExists(email) && !phoneExists(user.getPhoneNumber())){
            res = true;
            user.setPassword(passwordEncoder.encode(user.getPassword()));
            userRepository.save(user);
        }
        return res;
    }

    public String extractText(MultipartFile multipart) throws TikaException, IOException {
        try (InputStream inputStream = multipart.getInputStream()) {
            return new Tika().parseToString(inputStream);
        }
    }

    public Boolean checkEmail(String email){
        return emailExists(email);
    }


    public void sendHtmlEmail(String to, Integer otp) throws MessagingException {
        MimeMessage message = mailSender.createMimeMessage();
        MimeMessageHelper helper = new MimeMessageHelper(message, true, "UTF-8");
        helper.setTo(to);
        helper.setSubject("hello");
        helper.setText(String.valueOf(otp));
        helper.setFrom(mailFrom);

        mailSender.send(message);
        PasswordResetOtp res = new PasswordResetOtp(to , otp);
        otpRepository.save(res);
    }

    public Boolean otpValidate(String emailId , int otp){
        return otpRepository.findByEmailidIgnoreCase(emailId).stream()
                .anyMatch(otpRecord -> otpRecord.getOtp() == otp);
    }

    public ResponseEntity<?> findUserByEmail(String email) {
        return userRepository.findFirstByEmailIgnoreCase(email)
                .<ResponseEntity<?>>map(ResponseEntity::ok)
                .orElseGet(() -> ResponseEntity.status(HttpStatus.NOT_FOUND).body("User not found"));
    }

    public Boolean updatePassword(String email, String pass) {
        Optional<UserCred> found = userRepository.findFirstByEmailIgnoreCase(email);
        if (found.isEmpty()) {
            return false;
        }
        UserCred userCred = found.get();
        userCred.setPassword(passwordEncoder.encode(pass));
        userRepository.save(userCred);
        return true;
    }

    public int generateRandomFiveDigitNumber() {
        // SecureRandom, because java.util.Random's next values can be predicted
        return 10000 + RANDOM.nextInt(90000); // 10000 to 99999
    }

}
