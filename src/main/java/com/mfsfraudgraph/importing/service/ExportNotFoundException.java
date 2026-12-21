package com.mfsfraudgraph.importing.service;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.ResponseStatus;

/** Thrown when a case or a saved export does not exist. The browser gets HTTP 404. */
@ResponseStatus(HttpStatus.NOT_FOUND)
public class ExportNotFoundException extends RuntimeException {

    public ExportNotFoundException(String message) {
        super(message);
    }
}
