package com.akasha.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;
import lombok.EqualsAndHashCode;

@Data
@EqualsAndHashCode(callSuper = true)
@TableName("knowledge_base")
public class KnowledgeBase extends BaseEntity {

    private Long teamId;

    private String name;

    private String description;

    private Integer visibility;

    private Long createdBy;

    public static final int VISIBILITY_PRIVATE = 0;
    public static final int VISIBILITY_TEAM = 1;
    public static final int VISIBILITY_PUBLIC = 2;

    public boolean isPrivate() {
        return visibility == null || visibility == VISIBILITY_PRIVATE;
    }

    public boolean isTeamVisible() {
        return visibility != null && visibility >= VISIBILITY_TEAM;
    }

    public boolean isPublic() {
        return visibility != null && visibility == VISIBILITY_PUBLIC;
    }
}
