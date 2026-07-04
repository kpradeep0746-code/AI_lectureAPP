package com.example.ailecturesummarizer.api;

import com.example.ailecturesummarizer.model.AnalyzeResponse;
import com.example.ailecturesummarizer.model.UrlRequest;
import com.example.ailecturesummarizer.model.TranscriptResponse;

import retrofit2.Call;
import retrofit2.http.Body;
import retrofit2.http.POST;

public interface ApiService {

    @POST("api/analyze")
    Call<AnalyzeResponse> analyzeVideo(@Body UrlRequest request);
    @POST("api/transcript")
    Call<TranscriptResponse> getTranscript(@Body UrlRequest request);
}