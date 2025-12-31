package com.akasha.event;

import lombok.Getter;
import org.springframework.context.ApplicationEvent;

@Getter
public class DocDeleteEvent extends ApplicationEvent {

    private final Long docId;

    public DocDeleteEvent(Object source, Long docId) {
        super(source);
        this.docId = docId;
    }
}
