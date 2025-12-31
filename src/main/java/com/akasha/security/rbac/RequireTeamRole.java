package com.akasha.security.rbac;

import java.lang.annotation.*;

@Target({ElementType.METHOD})
@Retention(RetentionPolicy.RUNTIME)
@Documented
public @interface RequireTeamRole {

    String[] value() default {};

    String teamIdParam() default "teamId";
}
