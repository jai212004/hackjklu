package com.hackjklu.hackjklu.controller;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.hackjklu.hackjklu.entity.UserCred;
import com.hackjklu.hackjklu.entity.PasswordResetOtp;
import com.hackjklu.hackjklu.service.JwtService;
import com.hackjklu.hackjklu.service.UserService;
import jakarta.mail.MessagingException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;
import org.apache.tika.exception.TikaException;

import java.io.IOException;
import java.io.PrintWriter;
import java.io.Writer;
import java.net.HttpURLConnection;
import java.net.URL;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.security.Principal;
import java.util.Scanner;

@RestController
@RequestMapping("/user")
public class UserController {
    private static final Logger log = LoggerFactory.getLogger(UserController.class);

    private final UserService userService;
    private final JwtService jwtService;

    @Autowired
    public UserController(UserService userService, JwtService jwtService) {
        this.userService = userService;
        this.jwtService = jwtService;
    }

    @GetMapping("/hello")
    public String hello(){
        return "hello";
    }


    @PostMapping("/addUser")
    public Boolean addUser(@RequestParam String username, @RequestParam String email, @RequestParam String DOB, @RequestParam String phone, @RequestParam String password) {
        UserCred user = new UserCred(username, email, DOB, password , phone);
        return userService.addUser(user);
    }

    @PostMapping("/validate")
    public void verifyUser(@RequestParam String username , @RequestParam String password , HttpServletResponse response){
        Boolean validation = userService.authenticate(username , password);
        if (validation){
            // One token per login, put in an HttpOnly cookie that JwtAuthFilter checks later.
            String token = jwtService.generateToken(username);
            response.addCookie(jwtService.createLoginCookie(token));
            try {
                response.sendRedirect("/uploadresume.html");
            } catch (IOException e) {
                log.error("Request failed", e);
            }
        }
    }

    @GetMapping("/logout")
    public void logout(HttpServletRequest request, HttpServletResponse response) {
        HttpSession session = request.getSession(false);
        if (session != null) {
            session.invalidate(); // Invalidate session
        }

        // Delete the login cookie (it used to clear "AUTH_COOKIE", which was never set)
        response.addCookie(jwtService.createLogoutCookie());
        try {
            response.sendRedirect("/login.html"); // Redirect to login page
        } catch (IOException e) {
            log.error("Request failed", e);
        }
    }

    @GetMapping("/checkMail/{email}")
    public Boolean checkEmail(@PathVariable String email){
       return userService.checkEmail(email);
    }

    @PostMapping("/sendMail")
    public void sendEmail(@RequestBody PasswordResetOtp otpRequest ) throws MessagingException {
        userService.sendHtmlEmail(otpRequest.getEmailid() , otpRequest.getOtp());
    }

    @PostMapping("/checkOtp")
    public void checkOtp(@RequestParam String email , Integer otp , HttpServletResponse response) throws IOException {
        if (userService.otpValidate(email , otp)){
            response.sendRedirect("/updatePass.html");
        }else {
            response.sendRedirect("/verifyOtp.html");
        }
    }

    @GetMapping("getUserByEmail/{email}")
    public ResponseEntity<?> getUser(@PathVariable String email){
       return userService.findUserByEmail(email);
    }

    @PostMapping("/updatePass")
    public void updatePass(@RequestParam String email , @RequestParam String newpass , HttpServletResponse response) throws IOException {
        if(userService.updatePassword(email , newpass)){
            response.sendRedirect("/login.html");
        }
    }

    @PostMapping("/checkMail")
    public void verifyMail(@RequestParam String email, HttpServletResponse response) throws IOException, MessagingException {
        if (checkEmail(email)) {
            // Generate OTP and send email
            Integer otp = userService.generateRandomFiveDigitNumber();
            userService.sendHtmlEmail(email, otp);

            // Store the OTP in a session or database for later verification
            // session.setAttribute("otp", otp);  // Example for storing in session

            // Redirect to the next step (probably OTP input form)
            response.sendRedirect("/verifyOtp.html");  // Update URL as necessary
        } else {
            // Return an error message if the email is invalid
            response.setStatus(HttpServletResponse.SC_BAD_REQUEST);  // Set appropriate error status
            response.getWriter().write("Email not valid");
        }
    }



//    @PostMapping("updatePass")
//    public void checkPassword(@RequestParam String Otp , @RequestParam String)
}