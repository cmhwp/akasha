package com.akasha.event;

import lombok.Getter;
import org.springframework.context.ApplicationEvent;

@Getter
public class DocPublishEvent extends ApplicationEvent {

    private final Long docId;

    public DocPublishEvent(Object source, Long docId) {
        super(source);
        this.docId = docId;
    }
}
