package com.caco.sitedocaco.shared.config.local.auth;

import com.caco.sitedocaco.shared.entity.Role;

/** Usuários de teste criados no banco local e oferecidos na tela de login local. */
public enum LocalUser {
    SUPER_ADMIN("superadmin", "Super admin", Role.SUPER_ADMIN),
    ADMIN("admin", "Admin", Role.ADMIN),
    EDITOR("editor", "Editor", Role.EDITOR),
    STUDENT("estudante", "Estudante", Role.STUDENT);

    final String alias;
    final String label;
    final Role role;

    LocalUser(String alias, String label, Role role) {
        this.alias = alias;
        this.label = label;
        this.role = role;
    }

    public String email() {
        return email(alias);
    }

    public String label() {
        return label;
    }

    public Role role() {
        return role;
    }

    static String email(String alias) {
        return alias + "@dac.unicamp.br";
    }

    static String nameOf(String alias) {
        for (LocalUser user : values()) {
            if (user.alias.equals(alias)) return user.label;
        }
        return "Usuário novo";
    }
}
