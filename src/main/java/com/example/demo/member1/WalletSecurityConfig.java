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
                .requestMatchers("/wallets/login", "/login/**", "/css/**", "/js/**", "/images/**").permitAll()
                .requestMatchers("/wallets/new", "/wallets/save", "/wallets/*/edit", "/wallets/*/deactivate", "/demo/payout-credit").hasRole("STAFF")
                .requestMatchers("/transactions/admin/**", "/payouts/admin/**", "/banking-admin/**").hasRole("STAFF")
                .requestMatchers("/transactions/customer/**", "/payouts/customer/**", "/banking/**").hasRole("CUSTOMER")
                .requestMatchers("/wallets/**", "/wallets").authenticated()
                .anyRequest().permitAll())
            .formLogin(form -> form.loginPage("/login/customer")
                .loginProcessingUrl("/wallets/login")
                .successHandler((request, response, authentication) -> {
                    boolean staff = authentication.getAuthorities().stream().anyMatch(a -> a.getAuthority().equals("ROLE_STAFF"));
                    response.sendRedirect(request.getContextPath() + (staff ? "/transactions/admin" : "/transactions/customer"));
                })
                .failureHandler((request, response, exception) -> response.sendRedirect(request.getContextPath() + ("admin".equals(request.getParameter("portal")) ? "/login/admin?error" : "/login/customer?error"))))
            .logout(logout -> logout.logoutUrl("/wallets/logout").logoutSuccessUrl("/"))
            .build();
    }
}
