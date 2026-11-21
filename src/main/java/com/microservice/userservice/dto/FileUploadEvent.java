package com.microservice.userservice.dto;

public record FileUploadEvent(String username, String filename, String contentType, long size) {}