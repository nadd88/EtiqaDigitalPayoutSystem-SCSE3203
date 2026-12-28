package com.example.demo;

import java.net.*;
import java.net.http.*;
import java.nio.charset.StandardCharsets;
import java.util.*;
import java.util.regex.Pattern;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.web.bind.annotation.RequestMethod;
import org.springframework.web.servlet.mvc.method.annotation.RequestMappingHandlerMapping;
import org.springframework.web.util.HtmlUtils;
import org.springframework.web.util.pattern.PathPatternParser;
import org.springframework.http.server.PathContainer;
import static org.junit.jupiter.api.Assertions.*;

/** Crawls real rendered pages; does not submit business forms or modify customer records. */
@SpringBootTest(webEnvironment=SpringBootTest.WebEnvironment.RANDOM_PORT)
class PortalNavigationTests {
    @LocalServerPort int port;
    @Autowired @org.springframework.beans.factory.annotation.Qualifier("requestMappingHandlerMapping") RequestMappingHandlerMapping mappings;
    URI base() { return URI.create("http://127.0.0.1:"+port+"/"); }
    @Test void customerLinksAssetsFragmentsAndFormDestinationsAreConnected() throws Exception { crawl("alex.morgan@example.test", "EtiqaCustomer123!", "/transactions/customer"); }
    @Test void staffLinksAssetsFragmentsAndFormDestinationsAreConnected() throws Exception { crawl("staff", "EtiqaStaff123!", "/transactions/admin"); }
    void crawl(String username, String password, String start) throws Exception {
        var client=HttpClient.newBuilder().cookieHandler(new CookieManager(null,CookiePolicy.ACCEPT_ALL)).followRedirects(HttpClient.Redirect.NORMAL).build();
        var login=client.send(HttpRequest.newBuilder(base().resolve("/login/customer")).GET().build(),HttpResponse.BodyHandlers.ofString());
        var csrf=Pattern.compile("name=\"_csrf\"[^>]*value=\"([^\"]+)\"").matcher(login.body()); assertTrue(csrf.find());
        String form="username="+URLEncoder.encode(username,StandardCharsets.UTF_8)+"&password="+URLEncoder.encode(password,StandardCharsets.UTF_8)+"&_csrf="+URLEncoder.encode(csrf.group(1),StandardCharsets.UTF_8);
        var authenticated=client.send(HttpRequest.newBuilder(base().resolve("/wallets/login")).header("Content-Type","application/x-www-form-urlencoded").POST(HttpRequest.BodyPublishers.ofString(form)).build(),HttpResponse.BodyHandlers.ofString());
        assertEquals(200, authenticated.statusCode());
        var queue=new ArrayDeque<URI>(); queue.add(base().resolve(start));
        var visited=new HashSet<URI>(); int forms=0;
        while (!queue.isEmpty()) {
            URI target=queue.remove();
            URI network=new URI(target.getScheme(),target.getAuthority(),target.getPath(),target.getQuery(),null);
            if (!visited.add(network)) continue;
            assertTrue(visited.size()<=150,"Unexpected navigation loop");
            var page=client.send(HttpRequest.newBuilder(network).GET().build(),HttpResponse.BodyHandlers.ofString());
            assertEquals(200,page.statusCode(),username+": broken link "+network);
            String type=page.headers().firstValue("content-type").orElse("");
            if (type.contains("text/css")) {
                var assets=Pattern.compile("url\\([\"']?([^\"')]+)").matcher(page.body());
                while (assets.find()) { String asset=assets.group(1); if(!asset.startsWith("data:")) queue.add(page.uri().resolve(asset)); }
            }
            if (!type.contains("text/html")) continue;
            var links=Pattern.compile("(?<![-\\w])(?:href|src)=\"([^\"]*)\"").matcher(page.body());
            while(links.find()) {
                String value=HtmlUtils.htmlUnescape(links.group(1));
                assertFalse(value.isBlank() || value.equals("#"),"Placeholder link on "+network);
                URI link=page.uri().resolve(value).normalize();
                if (Set.of("mailto","tel").contains(link.getScheme())) continue;
                assertEquals(base().getAuthority(),link.getAuthority(),"Unexpected external page dependency: "+link);
                if (link.getFragment()!=null && link.getPath().equals(page.uri().getPath()) && Objects.equals(link.getQuery(),page.uri().getQuery())) {
                    assertTrue(page.body().contains("id=\""+link.getFragment()+"\""),"Missing anchor "+link);
                }
                queue.add(link);
            }
            var tags=Pattern.compile("<form\\b([^>]*)>").matcher(page.body());
            while(tags.find()) {
                var action=Pattern.compile("(?<![-\\w])action=\"([^\"]+)\"").matcher(tags.group(1));
                if (!action.find()) continue; // Existing browser-store forms intentionally use external JavaScript handlers.
                String path=page.uri().resolve(HtmlUtils.htmlUnescape(action.group(1))).getPath();
                String method=tags.group(1).contains("method=\"post\"") ? "POST" : "GET";
                if(path.equals("/wallets/login") || path.equals("/wallets/logout")) { forms++; continue; }
                boolean mapped=mappings.getHandlerMethods().keySet().stream().anyMatch(info ->
                    (info.getMethodsCondition().getMethods().isEmpty() || info.getMethodsCondition().getMethods().contains(RequestMethod.valueOf(method))) &&
                    info.getPatternValues().stream().anyMatch(pattern -> new PathPatternParser().parse(pattern).matches(PathContainer.parsePath(path))));
                assertTrue(mapped,"Unlinked "+method+" form "+path+" on "+network);
                forms++;
            }
        }
        System.out.println(username+": checked "+visited.size()+" GET destinations and "+forms+" native form destinations.");
    }
}
