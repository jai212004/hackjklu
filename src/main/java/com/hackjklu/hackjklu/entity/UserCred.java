package com.hackjklu.hackjklu.entity;

import com.fasterxml.jackson.annotation.JsonIgnore;
import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.mapping.Document;

@Document("usercred")
public class UserCred {
    // Without an @Id field, save() always inserted a NEW document, so a
    // password reset created a second copy of the user instead of updating it.
    @Id
    private String id;
    private String username;
    private String email;
    private String DOB;
    private String password;
    private String phoneNumber;

    public UserCred(String username, String email, String DOB, String password, String phoneNumber) {
        this.username = username;
        this.email = email;
        this.DOB = DOB;
        this.password = password;
        this.phoneNumber = phoneNumber;
    }

    public String getId() {
        return id;
    }

    public String getUsername() {
        return username;
    }

    public void setUsername(String username) {
        this.username = username;
    }

    public String getPhoneNumber() {
        return phoneNumber;
    }

    public void setPhoneNumber(String phoneNumber) {
        this.phoneNumber = phoneNumber;
    }

    public String getDOB() {
        return DOB;
    }

    public void setDOB(String DOB) {
        this.DOB = DOB;
    }

    // Never send the password hash back in JSON responses (e.g. getUserByEmail).
    @JsonIgnore
    public String getPassword() {
        return password;
    }

    public void setPassword(String password) {
        this.password = password;
    }


    public String getEmail() {
        return email;
    }

    public void setEmail(String email) {
        this.email = email;
    }
}
