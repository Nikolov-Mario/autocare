package mk.ukim.finki.autocare.model.enumerations;

import org.springframework.security.core.GrantedAuthority;

/**
 * Each user has exactly one role. There is exactly one admin; every other user is a mechanic.
 */
public enum Role implements GrantedAuthority {

    ROLE_ADMIN,
    ROLE_MECHANIC;

    @Override
    public String getAuthority() {
        return name();
    }
}
