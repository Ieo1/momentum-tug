package com.example.momentumtug.api;

public class UploadSessionRequest {
    private String sessionId;
    private int chunkIndex;
    private boolean isFinalChunk;
    private String csvData;

    public UploadSessionRequest(String sessionId, int chunkIndex, boolean isFinalChunk, String csvData) {
        this.sessionId = sessionId;
        this.chunkIndex = chunkIndex;
        this.isFinalChunk = isFinalChunk;
        this.csvData = csvData;
    }

    public String getSessionId() {
        return sessionId;
    }

    public void setSessionId(String sessionId) {
        this.sessionId = sessionId;
    }

    public int getChunkIndex() {
        return chunkIndex;
    }

    public void setChunkIndex(int chunkIndex) {
        this.chunkIndex = chunkIndex;
    }

    public boolean isFinalChunk() {
        return isFinalChunk;
    }

    public void setFinalChunk(boolean finalChunk) {
        isFinalChunk = finalChunk;
    }

    public String getCsvData() {
        return csvData;
    }

    public void setCsvData(String csvData) {
        this.csvData = csvData;
    }
}
