package com.example.demo;

import java.math.BigDecimal;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextImpl;
import org.springframework.security.web.FilterChainProxy;
import org.springframework.security.web.context.HttpSessionSecurityContextRepository;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.context.WebApplicationContext;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest
class DemoPortalRenderingTests {
    @Autowired WebApplicationContext context;
    @Autowired FilterChainProxy springSecurityFilterChain;
    @Autowired DemoIntegration integration;
    MockMvc mvc;
    @BeforeEach void setup() { mvc = MockMvcBuilders.webAppContextSetup(context).addFilters(springSecurityFilterChain).build(); }
    MockHttpSession session(String username, String role) {
        var authentication = UsernamePasswordAuthenticationToken.authenticated(username, null, List.of(new SimpleGrantedAuthority(role)));
        var session = new MockHttpSession();
        session.setAttribute(HttpSessionSecurityContextRepository.SPRING_SECURITY_CONTEXT_KEY, new SecurityContextImpl(authentication));
        return session;
    }
    String page(String path, MockHttpSession session) throws Exception {
        return mvc.perform(get(path).session(session)).andExpect(status().isOk()).andReturn().getResponse().getContentAsString();
    }
    String sidebar(String body) { int a=body.indexOf("<aside"); return body.substring(a,body.indexOf("</aside>",a)+8); }
    @Test void adminNavigationRemainsStableAndBalanceHighlightIsCorrect() throws Exception {
        var staff = session("staff","ROLE_STAFF");
        String balance = sidebar(page("/wallets/balance",staff));
        assertTrue(balance.contains("Administrator navigation"));
        assertFalse(balance.contains("Bank accounts"));
        assertTrue(balance.contains("Wallet Management"));
        assertTrue(balance.contains("Wallet Balance Overview"));
        assertTrue(balance.contains("class=\"nav-link active\"") && balance.contains("href=\"/wallets/balance\""));
        for(String route : List.of("/wallets","/transactions/admin","/payouts/admin","/transactions/admin/manage")) {
            String nav = sidebar(page(route,staff));
            assertTrue(nav.contains("Administrator navigation") && nav.contains("Wallet Balance Overview") && nav.contains("Wallet Management"),route);
            assertFalse(nav.contains("Customer navigation"),route);
        }
    }
    @Test void customerNavigationIsStableAndCustomerCannotManageWallets() throws Exception {
        var customer = session("alex.morgan@example.test","ROLE_CUSTOMER");
        for(String route : List.of("/wallets/balance","/wallets/EMW-2048","/transactions/customer","/banking/accounts","/payouts/customer","/transactions/customer/history","/banking/withdrawals")) {
            String nav = sidebar(page(route,customer));
            assertTrue(nav.contains("Customer navigation") && nav.contains("My Wallet Balance") && nav.contains("Bank accounts"),route);
            assertFalse(nav.contains("Wallet Management"),route);
        }
        mvc.perform(get("/wallets/new").session(customer)).andExpect(status().isForbidden());
    }
    @Test void integratedEntryRendersInBothPortals() throws Exception {
        integration.credit("render-test","PAY9998","CUS1001",new BigDecimal("125.00"));
        var staff = session("staff","ROLE_STAFF");
        var customer = session("alex.morgan@example.test","ROLE_CUSTOMER");
        String history=page("/transactions/customer/history",customer);
        assertTrue(history.contains("PAYOUT-PAY9998"));
        assertTrue(history.contains("Download Receipt"));
        assertTrue(page("/transactions/admin/manage",staff).contains("PAYOUT-PAY9998"));
        assertTrue(page("/transactions/customer",customer).contains("PAYOUT-PAY9998"));
    }
}
