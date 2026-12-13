package com.airline.config;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.context.annotation.Profile;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import com.airline.entity.AuthUser;
import com.airline.repository.AuthUserRepository;

@Component @Profile("demo")
public class DemoAdminSeeder implements ApplicationRunner {
    private final AuthUserRepository users; private final PasswordEncoder encoder;
    @Value("${demo.admin.email:}") private String email;
    @Value("${demo.admin.password:}") private String password;
    @Value("${demo.admin.name:Demo Administrator}") private String name;
    public DemoAdminSeeder(AuthUserRepository users, PasswordEncoder encoder){this.users=users;this.encoder=encoder;}
    @Override public void run(ApplicationArguments args){
        if(email.isBlank()||password.isBlank()) return;
        if(users.existsByEmailIgnoreCase(email)) return;
        AuthUser admin=new AuthUser(); admin.fullName=name; admin.email=email.trim().toLowerCase(); admin.phoneNumber="0000000000";
        admin.passwordHash=encoder.encode(password); admin.role="ADMIN"; users.save(admin);
    }
}
