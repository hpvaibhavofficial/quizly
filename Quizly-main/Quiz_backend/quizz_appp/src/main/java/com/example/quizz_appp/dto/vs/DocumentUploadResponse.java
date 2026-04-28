package com.example.quizz_appp.dto.vs;

public class DocumentUploadResponse {

    private String documentId;

    public DocumentUploadResponse() {
    }

    public DocumentUploadResponse(String documentId) {
        this.documentId = documentId;
    }

    public String getDocumentId() {
        return documentId;
    }

    public void setDocumentId(String documentId) {
        this.documentId = documentId;
    }
}
