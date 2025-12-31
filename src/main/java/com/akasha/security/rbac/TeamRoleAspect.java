package com.akasha.security.rbac;

import com.akasha.common.exception.BusinessException;
import com.akasha.common.result.ResultCode;
import com.akasha.common.utils.SecurityUtils;
import com.akasha.entity.TeamMember;
import com.akasha.mapper.TeamMemberMapper;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import lombok.RequiredArgsConstructor;
import org.aspectj.lang.ProceedingJoinPoint;
import org.aspectj.lang.annotation.Around;
import org.aspectj.lang.annotation.Aspect;
import org.aspectj.lang.reflect.MethodSignature;
import org.springframework.stereotype.Component;

import java.lang.reflect.Method;
import java.lang.reflect.Parameter;
import java.util.Arrays;
import java.util.List;

@Aspect
@Component
@RequiredArgsConstructor
public class TeamRoleAspect {

    private final TeamMemberMapper teamMemberMapper;

    @Around("@annotation(requireTeamRole)")
    public Object checkTeamRole(ProceedingJoinPoint joinPoint, RequireTeamRole requireTeamRole) throws Throwable {
        Long teamId = extractTeamId(joinPoint, requireTeamRole.teamIdParam());
        Long currentUserId = SecurityUtils.getCurrentUserId();

        TeamMember member = teamMemberMapper.selectOne(
                new LambdaQueryWrapper<TeamMember>()
                        .eq(TeamMember::getTeamId, teamId)
                        .eq(TeamMember::getUserId, currentUserId)
        );

        if (member == null) {
            throw new BusinessException(ResultCode.NOT_TEAM_MEMBER);
        }

        String[] requiredRoles = requireTeamRole.value();
        if (requiredRoles.length > 0) {
            List<String> roleList = Arrays.asList(requiredRoles);
            if (!roleList.contains(member.getRole())) {
                // Check role hierarchy: owner > admin > member > guest
                boolean hasPermission = checkRoleHierarchy(member.getRole(), roleList);
                if (!hasPermission) {
                    throw new BusinessException(ResultCode.TEAM_PERMISSION_DENIED);
                }
            }
        }

        return joinPoint.proceed();
    }

    private Long extractTeamId(ProceedingJoinPoint joinPoint, String paramName) {
        MethodSignature signature = (MethodSignature) joinPoint.getSignature();
        Method method = signature.getMethod();
        Parameter[] parameters = method.getParameters();
        Object[] args = joinPoint.getArgs();

        for (int i = 0; i < parameters.length; i++) {
            if (parameters[i].getName().equals(paramName)) {
                Object arg = args[i];
                if (arg instanceof Long) {
                    return (Long) arg;
                }
                throw new BusinessException(ResultCode.PARAM_ERROR, "无法获取团队ID");
            }
        }

        throw new BusinessException(ResultCode.PARAM_ERROR, "无法获取团队ID参数");
    }

    private boolean checkRoleHierarchy(String userRole, List<String> requiredRoles) {
        // Role hierarchy: owner > admin > member > guest
        int userLevel = getRoleLevel(userRole);

        for (String required : requiredRoles) {
            if (userLevel >= getRoleLevel(required)) {
                return true;
            }
        }
        return false;
    }

    private int getRoleLevel(String role) {
        return switch (role) {
            case TeamMember.ROLE_OWNER -> 4;
            case TeamMember.ROLE_ADMIN -> 3;
            case TeamMember.ROLE_MEMBER -> 2;
            case TeamMember.ROLE_GUEST -> 1;
            default -> 0;
        };
    }
}
