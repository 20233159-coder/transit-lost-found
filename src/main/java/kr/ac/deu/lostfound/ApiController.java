package kr.ac.deu.lostfound;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import org.springframework.security.authentication.AnonymousAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.web.csrf.CsrfToken;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

@RestController
@RequestMapping("/api")
public class ApiController {
    private final TransitService service;
    private final QueryService queries;
    public ApiController(TransitService service,QueryService queries) { this.service=service; this.queries=queries; }

    @GetMapping("/session")
    Map<String,Object> session(Authentication authentication,HttpServletRequest request) {
        CsrfToken token=(CsrfToken) request.getAttribute(CsrfToken.class.getName());
        boolean logged=authentication!=null && authentication.isAuthenticated() && !(authentication instanceof AnonymousAuthenticationToken);
        return service.session(logged ? authentication.getName() : null,admin(authentication),token.getToken());
    }
    @GetMapping("/lookups") Map<String,Object> lookups() { return service.lookups(); }
    @GetMapping("/dashboard") Map<String,Object> dashboard() { return service.dashboard(); }
    @GetMapping("/items") Map<String,Object> items(@RequestParam Map<String,String> params) { return service.items(params); }
    @GetMapping("/items/{id}") Map<String,Object> item(@PathVariable String id,Authentication auth) { return service.item(id,admin(auth)); }
    @PostMapping("/items") Map<String,Object> createItem(@Valid @RequestBody Requests.Item body,Authentication auth) { return service.createItem(body,auth.getName()); }
    @PutMapping("/items/{id}") Map<String,Object> updateItem(@PathVariable String id,@Valid @RequestBody Requests.Item body,Authentication auth) { return service.updateItem(id,body,auth.getName()); }
    @DeleteMapping("/items/{id}") Map<String,Object> deleteItem(@PathVariable String id,Authentication auth) { return service.deleteItem(id,auth.getName()); }
    @PostMapping("/items/{id}/transfer") Map<String,Object> transfer(@PathVariable String id,@Valid @RequestBody Requests.Transfer body,Authentication auth) { return service.transfer(id,body,auth.getName()); }
    @PostMapping("/items/{id}/return") Map<String,Object> returnItem(@PathVariable String id,@Valid @RequestBody Requests.Return body,Authentication auth) { return service.returnItem(id,body,auth.getName()); }
    @PostMapping("/items/{id}/dispose") Map<String,Object> dispose(@PathVariable String id,Authentication auth) { return service.dispose(id,auth.getName()); }
    @GetMapping("/reports") Map<String,Object> reports(Authentication auth) { return service.reports(auth.getName(),admin(auth)); }
    @PostMapping("/reports") Map<String,Object> createReport(@Valid @RequestBody Requests.Report body,Authentication auth) { return service.createReport(body,auth.getName()); }
    @PostMapping("/reports/{id}/cancel") Map<String,Object> cancel(@PathVariable String id,Authentication auth) { return service.cancelReport(id,auth.getName(),admin(auth)); }
    @GetMapping("/matches") Map<String,Object> matches(Authentication auth) { return service.matches(auth.getName(),admin(auth)); }
    @GetMapping("/me") Map<String,Object> me(Authentication auth) { return service.me(auth.getName()); }
    @GetMapping("/storages") Map<String,Object> storages() { return service.storages(); }
    @GetMapping("/admin/audit") Map<String,Object> audit() { return service.audit(); }
    @GetMapping("/admin/database") Map<String,Object> database() { return service.database(); }
    @PostMapping("/admin/rebuild-inventory") Map<String,Object> rebuild(Authentication auth) { return service.rebuildInventory(auth.getName()); }
    @PostMapping("/admin/members/{id}/no-show") Map<String,Object> noShow(@PathVariable String id,Authentication auth) { return service.noShow(id,auth.getName()); }
    @GetMapping("/admin/queries/{number}") Map<String,Object> query(@PathVariable int number,@RequestParam Map<String,String> params) { return queries.run(number,params); }

    private static boolean admin(Authentication auth) {
        return auth!=null && auth.getAuthorities().stream().anyMatch(authority -> authority.getAuthority().equals("ROLE_ADMIN"));
    }
}
