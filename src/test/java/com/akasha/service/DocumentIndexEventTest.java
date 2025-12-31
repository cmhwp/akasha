package com.akasha.service;

import com.akasha.dto.CreateDocDTO;
import com.akasha.dto.SaveDraftDTO;
import com.akasha.entity.Document;
import com.akasha.entity.KnowledgeBase;
import com.akasha.entity.SysUser;
import com.akasha.entity.TeamMember;
import com.akasha.event.DocUpdateEvent;
import com.akasha.mapper.*;
import com.akasha.security.UserPrincipal;
import com.akasha.service.impl.DocumentServiceImpl;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.context.ApplicationEvent;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;

import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@org.junit.jupiter.api.extension.ExtendWith(MockitoExtension.class)
class DocumentIndexEventTest {

    @Mock private DocumentMapper documentMapper;
    @Mock private AttachmentMapper attachmentMapper;
    @Mock private CatalogMapper catalogMapper;
    @Mock private DocPermissionMapper docPermissionMapper;
    @Mock private DocCommentMapper commentMapper;
    @Mock private KnowledgeBaseMapper kbMapper;
    @Mock private TeamMemberMapper teamMemberMapper;
    @Mock private SysUserMapper userMapper;
    @Mock private MinioService minioService;
    @Mock private ApplicationEventPublisher eventPublisher;
    @Mock private AuditLogService auditLogService;

    @InjectMocks
    private DocumentServiceImpl documentService;

    @BeforeEach
    void setUpSecurityContext() {
        SysUser admin = new SysUser();
        admin.setId(1L);
        admin.setUsername("admin");
        admin.setPassword("x");
        admin.setIsAdmin(1);
        admin.setStatus(1);
        UserPrincipal principal = new UserPrincipal(admin);
        SecurityContextHolder.getContext().setAuthentication(
                new UsernamePasswordAuthenticationToken(principal, null, principal.getAuthorities())
        );
    }

    @AfterEach
    void clearSecurityContext() {
        SecurityContextHolder.clearContext();
    }

    @Test
    void createDocument_publishesDocUpdateEventForIndexing() {
        KnowledgeBase kb = new KnowledgeBase();
        kb.setId(2L);
        kb.setTeamId(3L);
        kb.setDeleted(0);
        kb.setVisibility(KnowledgeBase.VISIBILITY_TEAM);
        when(kbMapper.selectOne(any())).thenReturn(kb);

        TeamMember m = new TeamMember();
        m.setTeamId(3L);
        m.setUserId(1L);
        m.setRole(TeamMember.ROLE_ADMIN);
        when(teamMemberMapper.selectOne(any())).thenReturn(m);

        doAnswer(inv -> {
            Document d = inv.getArgument(0);
            d.setId(100L);
            return 1;
        }).when(documentMapper).insert(any(Document.class));

        when(minioService.uploadContent(any(), any())).thenReturn("docs/" + UUID.randomUUID() + "/draft.md");

        CreateDocDTO dto = new CreateDocDTO();
        dto.setKbId(2L);
        dto.setTitle("T");
        dto.setContent("hello");

        documentService.createDocument(dto);

        ArgumentCaptor<ApplicationEvent> captor = ArgumentCaptor.forClass(ApplicationEvent.class);
        verify(eventPublisher, atLeastOnce()).publishEvent(captor.capture());
        assertThat(captor.getAllValues().stream().anyMatch(e -> e instanceof DocUpdateEvent)).isTrue();
    }

    @Test
    void saveDraft_publishesDocUpdateEventForIndexing() {
        Document doc = new Document();
        doc.setId(200L);
        doc.setKbId(2L);
        doc.setTitle("T");
        doc.setVersion(1);
        doc.setCreatedBy(1L); // shortcut: creator always has edit
        doc.setDeleted(0);
        when(documentMapper.selectOne(any())).thenReturn(doc);

        KnowledgeBase kb = new KnowledgeBase();
        kb.setId(2L);
        kb.setTeamId(3L);
        kb.setDeleted(0);
        kb.setVisibility(KnowledgeBase.VISIBILITY_TEAM);
        when(kbMapper.selectOne(any())).thenReturn(kb);

        TeamMember m = new TeamMember();
        m.setTeamId(3L);
        m.setUserId(1L);
        m.setRole(TeamMember.ROLE_ADMIN);
        when(teamMemberMapper.selectOne(any())).thenReturn(m);

        when(minioService.uploadContent(any(), any())).thenReturn("docs/x/draft.md");

        SaveDraftDTO dto = new SaveDraftDTO();
        dto.setVersion(1);
        // Keep null to avoid MyBatis-Plus LambdaUpdateWrapper cache init in unit tests.
        dto.setTitle(null);
        dto.setContent("content");

        documentService.saveDraft(200L, dto);

        verify(eventPublisher, atLeastOnce()).publishEvent(any(DocUpdateEvent.class));
    }
}
