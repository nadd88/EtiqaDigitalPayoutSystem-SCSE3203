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
                .dispatcherTypeMatchers(jakarta.servlet.DispatcherType.ERROR).permitAll()
                .requestMatchers("/", "/error", "/error/**", "/actuator/health", "/wallets/login", "/login/**", "/css/**", "/js/**", "/images/**", "/vendor/**").permitAll()
                .requestMatchers("/wallets/new", "/wallets/save", "/wallets/*/edit", "/wallets/*/deactivate", "/demo/payout-credit").hasRole("STAFF")
                .requestMatchers("/transactions/admin/**", "/payouts/admin/**", "/banking-admin/**").hasRole("STAFF")
                .requestMatchers("/transactions/customer/**", "/payouts/customer/**", "/banking/**").hasRole("CUSTOMER")
                .requestMatchers("/wallets/**", "/wallets").authenticated()
                .anyRequest().denyAll())
            .headers(headers -> headers.contentSecurityPolicy(csp -> csp.policyDirectives(
                "default-src 'self'; script-src 'self'; style-src 'self' 'unsafe-inline'; img-src 'self' data: blob:; font-src 'self' data:; connect-src 'self'; object-src 'none'; base-uri 'self'; form-action 'self'; frame-ancestors 'none'"))
                .referrerPolicy(referrer -> referrer.policy(org.springframework.security.web.header.writers.ReferrerPolicyHeaderWriter.ReferrerPolicy.SAME_ORIGIN)))
            .exceptionHandling(errors -> errors.authenticationEntryPoint((request, response, exception) -> {
                String path = request.getServletPath();
                boolean staffPath = under(path, "/transactions/admin") || under(path, "/payouts/admin") || under(path, "/banking-admin");
                new org.springframework.security.web.authentication.LoginUrlAuthenticationEntryPoint(staffPath ? "/login/admin" : "/login/customer")
                    .commence(request, response, exception);
            }))
            .formLogin(form -> form.loginPage("/login/customer")
                .loginProcessingUrl("/wallets/login")
                .successHandler((request, response, authentication) -> {
                    boolean staff = authentication.getAuthorities().stream().anyMatch(a -> a.getAuthority().equals("ROLE_STAFF"));
                    request.getSession().removeAttribute("bankingReview");
                    var cache = new org.springframework.security.web.savedrequest.HttpSessionRequestCache();
                    var saved = cache.getRequest(request, response);
                    String destination = staff ? "/transactions/admin" : "/transactions/customer";
                    if (saved != null && "GET".equals(saved.getMethod())) {
                        java.net.URI uri;
                        try { uri = java.net.URI.create(saved.getRedirectUrl()); }
                        catch (IllegalArgumentException malformed) { uri = java.net.URI.create("/"); }
                        String path = uri.getRawPath();
                        String context = request.getContextPath();
                        if (path != null && path.startsWith(context)) {
                            String localPath = path.substring(context.length());
                            boolean allowed = staff
                                ? under(localPath, "/transactions/admin") || under(localPath, "/payouts/admin") || under(localPath, "/banking-admin") || under(localPath, "/wallets")
                                : under(localPath, "/transactions/customer") || under(localPath, "/payouts/customer") || under(localPath, "/banking") || localPath.equals("/wallets/balance");
                            if (allowed) {
                                String query = uri.getRawQuery();
                                if (query != null) query = java.util.Arrays.stream(query.split("&"))
                                    .filter(part -> !part.equals("continue") && !part.startsWith("continue="))
                                    .collect(java.util.stream.Collectors.joining("&"));
                                destination = localPath + (query == null || query.isEmpty() ? "" : "?" + query);
                            }
                        }
                    }
                    cache.removeRequest(request, response);
                    response.sendRedirect(request.getContextPath() + destination);
                })
                .failureHandler((request, response, exception) -> response.sendRedirect(request.getContextPath() + ("admin".equals(request.getParameter("portal")) ? "/login/admin?error" : "/login/customer?error"))))
            .logout(logout -> logout.logoutUrl("/wallets/logout").logoutSuccessUrl("/"))
            .build();
    }
    private static boolean under(String path, String root) { return path.equals(root) || path.startsWith(root + "/"); }
}
