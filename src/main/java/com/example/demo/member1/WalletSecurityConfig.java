package com.example.demo.member1;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.core.userdetails.User;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.crypto.factory.PasswordEncoderFactories;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.provisioning.InMemoryUserDetailsManager;
import org.springframework.security.web.SecurityFilterChain;

@Configuration
@EnableMethodSecurity
public class WalletSecurityConfig {
    @Bean
    PasswordEncoder passwordEncoder() { return PasswordEncoderFactories.createDelegatingPasswordEncoder(); }

    @Bean
    UserDetailsService walletUsers(PasswordEncoder encoder) {
        return new InMemoryUserDetailsManager(
            User.withUsername("staff").password(encoder.encode("EtiqaStaff123!")).roles("STAFF").build(),
            User.withUsername("alex.morgan@example.test").password(encoder.encode("EtiqaCustomer123!")).roles("CUSTOMER").build()
        );
    }

    @Bean
    SecurityFilterChain walletSecurity(HttpSecurity http) throws Exception {
        return http
            .authorizeHttpRequests(auth -> auth
                .requestMatchers("/wallets/login", "/css/**", "/js/**", "/images/**").permitAll()
                .anyRequest().permitAll())
            .formLogin(form -> form.loginPage("/wallets/login")
                .loginProcessingUrl("/wallets/login")
                .defaultSuccessUrl("/wallets", true)
                .failureUrl("/wallets/login?error"))
            .logout(logout -> logout.logoutUrl("/wallets/logout").logoutSuccessUrl("/wallets/login?logout"))
            .build();
    }
}
