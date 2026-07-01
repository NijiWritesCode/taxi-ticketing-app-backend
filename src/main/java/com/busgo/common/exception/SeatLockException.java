package com.busgo.common.exception;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.ResponseStatus;

@ResponseStatus(HttpStatus.CONFLICT)
public class SeatLockException extends RuntimeException {
    public SeatLockException(String message) {
        super(message);
    }
}
