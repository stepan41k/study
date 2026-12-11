package com.example.studyplanner.viewmodel;

public class UiState {
    public enum Status { IDLE, LOADING, SUCCESS, ERROR }

    private final Status status;
    private final String data;
    private final String errorMessage;

    private UiState(Status status, String data, String errorMessage) {
        this.status = status;
        this.data = data;
        this.errorMessage = errorMessage;
    }

    public static UiState idle() { return new UiState(Status.IDLE, null, null); }
    public static UiState loading() { return new UiState(Status.LOADING, null, null); }
    public static UiState success(String data) { return new UiState(Status.SUCCESS, data, null); }
    public static UiState error(String message) { return new UiState(Status.ERROR, null, message); }

    public Status getStatus() { return status; }
    public String getData() { return data; }
    public String getErrorMessage() { return errorMessage; }
}