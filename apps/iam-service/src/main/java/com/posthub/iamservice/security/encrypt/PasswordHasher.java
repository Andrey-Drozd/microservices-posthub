package com.posthub.iamservice.security.encrypt;

import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;

public class PasswordHasher {

    public static void main(String[] args) {

        BCryptPasswordEncoder encoder = new BCryptPasswordEncoder();

        String first_password = encoder.encode("password1");
        String second_password = encoder.encode("password2");
        String third_password = encoder.encode("password3");

        System.out.println("Hashed first password: " + first_password);
        System.out.println("Hashed second password: " + second_password);
        System.out.println("Hashed third password: " + third_password);
    }
}
