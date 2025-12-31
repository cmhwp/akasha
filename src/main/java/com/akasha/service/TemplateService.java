package com.akasha.service;

import com.akasha.dto.CreateTemplateDTO;
import com.akasha.dto.UpdateTemplateDTO;
import com.akasha.vo.DocumentVO;
import com.akasha.vo.TemplateContentVO;
import com.akasha.vo.TemplateVO;

import java.util.List;

public interface TemplateService {

    List<TemplateVO> getTemplates(String category);

    TemplateContentVO getTemplateContent(Long templateId);

    TemplateVO createTemplate(CreateTemplateDTO dto);

    TemplateVO updateTemplate(Long templateId, UpdateTemplateDTO dto);

    DocumentVO createDocFromTemplate(Long templateId, Long kbId, Long parentCatalogId, String title);

    void deleteTemplate(Long templateId);

    void approveTemplate(Long templateId);

    void rejectTemplate(Long templateId, String reason);
}
