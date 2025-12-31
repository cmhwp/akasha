package com.akasha.common.result;

import lombok.Getter;

@Getter
public enum ResultCode {

    SUCCESS(200, "操作成功"),
    FAILED(500, "操作失败"),

    // 认证相关 1001-1099
    UNAUTHORIZED(1001, "未登录或token已过期"),
    FORBIDDEN(1002, "没有权限访问"),
    USERNAME_PASSWORD_ERROR(1003, "用户名或密码错误"),
    USER_NOT_FOUND(1004, "用户不存在"),
    USER_DISABLED(1005, "用户已被禁用"),
    USERNAME_EXISTS(1006, "用户名已存在"),
    EMAIL_EXISTS(1007, "邮箱已被注册"),
    PASSWORD_ERROR(1008, "密码错误"),
    NOT_ADMIN(1009, "需要管理员权限"),

    // 参数相关 1100-1199
    PARAM_ERROR(1100, "参数错误"),
    PARAM_NOT_VALID(1101, "参数校验失败"),

    // 资源相关 1200-1299
    RESOURCE_NOT_FOUND(1200, "资源不存在"),
    RESOURCE_CONFLICT(1201, "资源冲突"),

    // 文档相关 1300-1399
    DOC_NOT_FOUND(1300, "文档不存在"),
    DOC_VERSION_CONFLICT(1301, "文档版本冲突，请刷新后重试"),
    DOC_PERMISSION_DENIED(1302, "没有文档访问权限"),

    // 团队相关 1400-1499
    TEAM_NOT_FOUND(1400, "团队不存在"),
    NOT_TEAM_MEMBER(1401, "您不是该团队成员"),
    TEAM_PERMISSION_DENIED(1402, "没有团队操作权限"),

    // 知识库相关 1500-1599
    KB_NOT_FOUND(1500, "知识库不存在"),
    KB_PERMISSION_DENIED(1501, "没有知识库访问权限"),

    // AI相关 1600-1699
    AI_ERROR(1600, "AI 错误"),
    AI_EMPTY(1601, "AI 返回为空"),
    AI_FORMAT_ERROR(1602, "AI 返回格式异常");
    private final int code;
    private final String message;

    ResultCode(int code, String message) {
        this.code = code;
        this.message = message;
    }
}
