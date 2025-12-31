package com.akasha.event;

import lombok.Getter;
import org.springframework.context.ApplicationEvent;

@Getter
public class DocUpdateEvent extends ApplicationEvent {

    private final Long docId;

    public DocUpdateEvent(Object source, Long docId) {
        super(source);
        this.docId = docId;
    }
}
