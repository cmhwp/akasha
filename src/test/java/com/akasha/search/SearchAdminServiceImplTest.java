package com.akasha.search;

import com.akasha.entity.Document;
import com.akasha.entity.KnowledgeBase;
import com.akasha.entity.SysUser;
import com.akasha.entity.Team;
import com.akasha.mapper.DocumentMapper;
import com.akasha.mapper.KnowledgeBaseMapper;
import com.akasha.mapper.SysUserMapper;
import com.akasha.mapper.TeamMapper;
import com.akasha.search.entity.DocIndex;
import com.akasha.search.service.DocSearchService;
import com.akasha.security.UserPrincipal;
import com.akasha.service.MinioService;
import com.akasha.service.impl.SearchAdminServiceImpl;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@org.junit.jupiter.api.extension.ExtendWith(MockitoExtension.class)
class SearchAdminServiceImplTest {

    @Mock
    private DocSearchService searchService;
    @Mock
    private DocumentMapper documentMapper;
    @Mock
    private KnowledgeBaseMapper kbMapper;
    @Mock
    private TeamMapper teamMapper;
    @Mock
    private SysUserMapper userMapper;
    @Mock
    private MinioService minioService;

    @InjectMocks
    private SearchAdminServiceImpl searchAdminService;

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
    void reindexAll_bulkIndexesActiveDocs() throws Exception {
        Document d = new Document();
        d.setId(10L);
        d.setKbId(2L);
        d.setTitle("Hello");
        d.setCreatedBy(1L);
        d.setDraftContentKey("docs/10/draft.md");
        d.setDeleted(0);
        d.setStatus(0);

        KnowledgeBase kb = new KnowledgeBase();
        kb.setId(2L);
        kb.setTeamId(3L);
        kb.setName("KB");

        Team team = new Team();
        team.setId(3L);
        team.setName("Team");

        SysUser u = new SysUser();
        u.setId(1L);
        u.setUsername("admin");
        u.setNickname("管理员");

        when(documentMapper.selectList(any())).thenReturn(List.of(d));
        when(kbMapper.selectById(2L)).thenReturn(kb);
        when(teamMapper.selectById(3L)).thenReturn(team);
        when(userMapper.selectById(1L)).thenReturn(u);
        when(minioService.getContent(any())).thenReturn("# content");
        doNothing().when(searchService).createIndexIfNotExists();

        searchAdminService.reindexAll();

        ArgumentCaptor<List<DocIndex>> captor = ArgumentCaptor.forClass((Class) List.class);
        verify(searchService, times(1)).bulkIndex(captor.capture());
        List<?> payload = captor.getValue();
        assertThat(payload).hasSize(1);
        DocIndex idx = (DocIndex) payload.get(0);
        assertThat(idx.getId()).isEqualTo(10L);
        assertThat(idx.getKbId()).isEqualTo(2L);
        assertThat(idx.getTeamId()).isEqualTo(3L);
        assertThat(idx.getTitle()).isEqualTo("Hello");
    }
}
