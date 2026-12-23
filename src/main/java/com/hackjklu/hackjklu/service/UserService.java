package com.hackjklu.hackjklu.service;

import com.hackjklu.hackjklu.entity.UserCred;
import com.hackjklu.hackjklu.entity.PasswordResetOtp;
import com.hackjklu.hackjklu.repository.UserRepository;
import com.hackjklu.hackjklu.repository.PasswordResetOtpRepository;
import jakarta.mail.MessagingException;
import jakarta.mail.internet.MimeMessage;
import org.apache.james.mime4j.dom.Multipart;
import org.apache.tika.Tika;
import org.apache.tika.exception.TikaException;
import org.bouncycastle.math.ec.rfc8032.Ed25519;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.web.servlet.server.Session;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.mail.javamail.MimeMessageHelper;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.io.InputStream;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.*;

@Service
public class UserService {
    public UserRepository userRepository;
    private final ChatClient client;
    public PasswordResetOtpRepository otpRepository;
    @Autowired
    private JavaMailSender mailSender;
    @Value("${spring.mail.username}")
    private String mailFrom;

    private final PasswordEncoder passwordEncoder;

    @Autowired
    public UserService(UserRepository userRepository, ChatClient.Builder client , PasswordResetOtpRepository otpRepository,
                       PasswordEncoder passwordEncoder) {
        this.userRepository = userRepository;
        this.otpRepository = otpRepository;
        this.client = client.build();
        this.passwordEncoder = passwordEncoder;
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
        Tika tika = new Tika();
        InputStream inputStream = multipart.getInputStream();
        String out = tika.parseToString(inputStream);
        return out;
    }

    public Boolean checkEmail(String email){
        return emailExists(email);
    }


    public void sendHtmlEmail(String to, Integer subject) throws MessagingException {
        MimeMessage message = mailSender.createMimeMessage();
        MimeMessageHelper helper = new MimeMessageHelper(message, true, "UTF-8");
        helper.setTo(to);
        helper.setSubject("hello");
        helper.setText(String.valueOf(subject));// `true` enables HTML
        helper.setFrom(mailFrom);

        mailSender.send(message);
        PasswordResetOtp res = new PasswordResetOtp(to , subject);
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
        Random random = new Random();
        return 10000 + random.nextInt(90000); // Generates a number between 10000 and 99999
    }

}
