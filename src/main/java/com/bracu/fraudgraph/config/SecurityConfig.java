package com.bracu.fraudgraph.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.config.Customizer;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.core.userdetails.User;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.provisioning.InMemoryUserDetailsManager;
import org.springframework.security.web.SecurityFilterChain;

/**
 * Login and role checks (R0), needed by F5 so that case export is blocked
 * for users who are not investigators.
 *
 * The four demo users and their roles are the same as in the team's
 * role list (Administrator, Analyst, Investigator, Development tester).
 * The passwords are for local project testing only.
 */
@Configuration
@EnableWebSecurity
public class SecurityConfig {

    @Bean
    public PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }

    @Bean
    public UserDetailsService userDetailsService(PasswordEncoder encoder) {
        UserDetails admin = User.withUsername("admin")
                .password(encoder.encode("admin123")).roles("ADMIN").build();
        UserDetails analyst = User.withUsername("analyst")
                .password(encoder.encode("analyst123")).roles("ANALYST").build();
        UserDetails investigator = User.withUsername("investigator")
                .password(encoder.encode("investigator123")).roles("INVESTIGATOR").build();
        UserDetails tester = User.withUsername("tester")
                .password(encoder.encode("tester123")).roles("TESTER").build();
        return new InMemoryUserDetailsManager(admin, analyst, investigator, tester);
    }

    @Bean
    public SecurityFilterChain securityFilterChain(HttpSecurity http) throws Exception {
        http
            .authorizeHttpRequests(auth -> auth
                .requestMatchers("/css/**", "/error").permitAll()
                // F5: only investigators may create, view or download case exports
                .requestMatchers("/export/**").hasRole("INVESTIGATOR")
                // every other page (F1-F4): any logged-in user
                .anyRequest().authenticated())
            .formLogin(Customizer.withDefaults())
            .logout(Customizer.withDefaults());
        return http.build();
    }
}
