package com.akasha.security;

import com.akasha.entity.SysUser;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class UserPrincipalTest {

    @Test
    void shouldExposeAdminAuthorityWhenUserIsAdmin() {
        SysUser user = new SysUser();
        user.setId(1L);
        user.setUsername("admin");
        user.setPassword("x");
        user.setIsAdmin(1);
        user.setStatus(1);

        UserPrincipal principal = new UserPrincipal(user);
        assertThat(principal.getAuthorities())
                .extracting("authority")
                .contains("ROLE_ADMIN");
    }

    @Test
    void shouldNotExposeAdminAuthorityWhenUserIsNotAdmin() {
        SysUser user = new SysUser();
        user.setId(2L);
        user.setUsername("user");
        user.setPassword("x");
        user.setIsAdmin(0);
        user.setStatus(1);

        UserPrincipal principal = new UserPrincipal(user);
        assertThat(principal.getAuthorities())
                .extracting("authority")
                .doesNotContain("ROLE_ADMIN");
    }
}

