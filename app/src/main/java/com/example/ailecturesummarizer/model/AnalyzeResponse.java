package com.example.ailecturesummarizer.model;

import java.util.List;

public class AnalyzeResponse {
    public boolean success;
    public String video_id;
    public String summary;
    public List<TimestampItem> timestamps;
    public String summary_error;
    public String timestamps_error;

    public static class TimestampItem {
        public String time;
        public String topic;
    }
}