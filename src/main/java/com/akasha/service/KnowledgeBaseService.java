package com.akasha.service;

import com.akasha.dto.CreateKbDTO;
import com.akasha.dto.UpdateKbDTO;
import com.akasha.vo.KnowledgeBaseVO;

import java.util.List;

public interface KnowledgeBaseService {

    KnowledgeBaseVO createKb(CreateKbDTO dto);

    List<KnowledgeBaseVO> getKbsByTeamId(Long teamId);

    KnowledgeBaseVO getKbById(Long kbId);

    KnowledgeBaseVO updateKb(Long kbId, UpdateKbDTO dto);

    void deleteKb(Long kbId);
}
