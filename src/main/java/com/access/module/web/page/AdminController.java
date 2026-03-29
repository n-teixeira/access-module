package com.access.module.web.page;

import com.access.module.integration.keycloak.KeycloakAdminService;

import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;

@Controller
@RequestMapping("/admin")
public class AdminController {

    private final KeycloakAdminService keycloakAdmin;

    public AdminController(KeycloakAdminService keycloakAdmin) {
        this.keycloakAdmin = keycloakAdmin;
    }

    @GetMapping("/roles")
    public String roles(Model model) {
        var realmRoles = keycloakAdmin.listRealmRoles();
        model.addAttribute("realmRoles", realmRoles);
        model.addAttribute("roleCount", realmRoles.size());
        model.addAttribute("activePage", "admin-roles");
        return "admin/roles";
    }

    @GetMapping
    public String adminHome(Model model) {
        var realmRoles = keycloakAdmin.listRealmRoles();
        model.addAttribute("realmRoles", realmRoles);
        model.addAttribute("roleCount", realmRoles.size());
        model.addAttribute("activePage", "admin-home");
        return "admin/dashboard";
    }
}
