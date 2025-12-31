package com.akasha.service;

import com.akasha.dto.CreateDocDTO;
import com.akasha.dto.SaveDraftDTO;
import com.akasha.vo.AttachmentVO;
import com.akasha.vo.DocumentContentVO;
import com.akasha.vo.DocumentVO;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;

public interface DocumentService {

    DocumentVO createDocument(CreateDocDTO dto);

    DocumentVO getDocumentById(Long docId);

    DocumentContentVO getDraftContent(Long docId);

    DocumentContentVO getPublishedContent(Long docId);

    DocumentVO saveDraft(Long docId, SaveDraftDTO dto);

    DocumentVO publishDocument(Long docId);

    void deleteDocument(Long docId);

    List<DocumentVO> listDeletedDocuments(Long kbId);

    void restoreDocument(Long docId);

    void purgeDocument(Long docId);

    List<AttachmentVO> getAttachments(Long docId);

    AttachmentVO uploadAttachment(Long docId, MultipartFile file);

    void deleteAttachment(Long attachmentId);
}
