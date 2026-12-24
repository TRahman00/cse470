package com.mfsfraudgraph.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.Customizer;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.core.userdetails.User;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.provisioning.InMemoryUserDetailsManager;
import org.springframework.security.web.SecurityFilterChain;

@Configuration
public class SecurityConfig {

    @Bean
    public PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }

    // Development-only demo accounts for project testing.
    @Bean
    public UserDetailsService userDetailsService(
            PasswordEncoder passwordEncoder) {

        UserDetails admin = User.withUsername("admin")
                .password(passwordEncoder.encode("admin123"))
                .roles("ADMIN")
                .build();

        UserDetails analyst = User.withUsername("analyst")
                .password(passwordEncoder.encode("analyst123"))
                .roles("ANALYST")
                .build();

        UserDetails investigator = User.withUsername("investigator")
                .password(passwordEncoder.encode("investigator123"))
                .roles("INVESTIGATOR")
                .build();

        UserDetails tester = User.withUsername("tester")
                .password(passwordEncoder.encode("tester123"))
                .roles("TESTER")
                .build();

        return new InMemoryUserDetailsManager(
                admin,
                analyst,
                investigator,
                tester);
    }

    @Bean
    public SecurityFilterChain securityFilterChain(
            HttpSecurity http) throws Exception {

        http
                .csrf(csrf -> csrf
                        .ignoringRequestMatchers("/api/**"))

                .authorizeHttpRequests(auth -> auth

                        .requestMatchers(
                                "/login",
                                "/css/**",
                                "/js/**",
                                "/error")
                        .permitAll()

                        .requestMatchers(
                                HttpMethod.POST,
                                "/rules/**")
                        .hasRole("ADMIN")

                        .requestMatchers(
                                HttpMethod.POST,
                                "/imports")
                        .hasAnyRole("ADMIN", "ANALYST")

                        .requestMatchers(
                                HttpMethod.POST,
                                "/analysis/*/save",
                                "/alerts/groups",
                                "/cases",
                                "/api/analysis-runs/**")
                        .hasAnyRole(
                                "ADMIN", "ANALYST", "INVESTIGATOR")

                        .requestMatchers(
                                HttpMethod.POST,
                                "/cases/*/assign",
                                "/cases/*/status")
                        .hasAnyRole("ADMIN", "INVESTIGATOR")

                        .requestMatchers(
                                HttpMethod.POST,
                                "/cases/*/decisions")
                        .hasRole("INVESTIGATOR")

                        .requestMatchers(
                                "/export",
                                "/export/**")
                        .hasRole("INVESTIGATOR")

                        .anyRequest().authenticated())

                .formLogin(form -> form
                        .loginPage("/login")
                        .defaultSuccessUrl("/dashboard", true)
                        .permitAll())

                .httpBasic(Customizer.withDefaults())

                .logout(logout -> logout
                        .logoutSuccessUrl("/login?logout")
                        .permitAll());

        return http.build();
    }
}