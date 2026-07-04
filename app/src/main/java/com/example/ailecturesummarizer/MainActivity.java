package com.example.ailecturesummarizer;

import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Context;
import android.content.Intent;
import android.graphics.Color;
import android.os.Bundle;
import android.text.TextUtils;
import android.view.View;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;
import com.pierfrancescosoffritti.androidyoutubeplayer.core.player.YouTubePlayer;
import com.pierfrancescosoffritti.androidyoutubeplayer.core.player.listeners.AbstractYouTubePlayerListener;
import com.pierfrancescosoffritti.androidyoutubeplayer.core.player.views.YouTubePlayerView;

import androidx.appcompat.app.AppCompatActivity;

import com.example.ailecturesummarizer.api.RetrofitClient;
import com.example.ailecturesummarizer.model.AnalyzeResponse;
import com.example.ailecturesummarizer.model.TranscriptResponse;
import com.example.ailecturesummarizer.model.UrlRequest;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.chip.Chip;
import com.google.android.material.chip.ChipGroup;
import com.google.android.material.textfield.TextInputEditText;


import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

public class MainActivity extends AppCompatActivity {

    TextInputEditText editYoutubeUrl;
    MaterialButton btnProceed;

    View videoCard;
    YouTubePlayerView youtubePlayerView;
    YouTubePlayer activeYouTubePlayer;
    boolean playerReady = false;
    String pendingVideoId = "";
    boolean playerInitialized = false;
    TextView txtVideoTitle, txtChannel, txtDuration;

    ChipGroup chipGroup;
    Chip chipTranscript, chipSummary, chipTimestamps;

    LinearLayout resultContainer;

    Button btnCopy, btnShare, btnPdf;

    String currentUrl = "";
    String currentMode = "";
    String currentResult = "";

    String transcriptText = "";
    String summaryText = "";
    String timestampsText = "";

    boolean transcriptLoaded = false;
    boolean analyzeLoaded = false;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        editYoutubeUrl = findViewById(R.id.editYoutubeUrl);
        btnProceed = findViewById(R.id.btnProceed);

        videoCard = findViewById(R.id.videoCard);
        youtubePlayerView = findViewById(R.id.youtubePlayerView);
        getLifecycle().addObserver(youtubePlayerView);

        youtubePlayerView = findViewById(R.id.youtubePlayerView);
        getLifecycle().addObserver(youtubePlayerView);
        txtVideoTitle = findViewById(R.id.txtVideoTitle);
        txtChannel = findViewById(R.id.txtChannel);
        txtDuration = findViewById(R.id.txtDuration);

        chipGroup = findViewById(R.id.chipGroup);
        chipTranscript = findViewById(R.id.chipTranscript);
        chipSummary = findViewById(R.id.chipSummary);
        chipTimestamps = findViewById(R.id.chipTimestamps);

        resultContainer = findViewById(R.id.resultContainer);

        btnCopy = findViewById(R.id.btnCopy);
        btnShare = findViewById(R.id.btnShare);
        btnPdf = findViewById(R.id.btnPdf);

        videoCard.setVisibility(View.GONE);
        chipGroup.setVisibility(View.GONE);

        btnProceed.setOnClickListener(v -> {
            String url = editYoutubeUrl.getText().toString().trim();

            if (TextUtils.isEmpty(url)) {
                Toast.makeText(this, "Please enter YouTube URL", Toast.LENGTH_SHORT).show();
                return;
            }

            String videoId = extractVideoId(url);

            if (videoId == null) {
                Toast.makeText(this, "Invalid YouTube URL", Toast.LENGTH_SHORT).show();
                return;
            }

            currentUrl = url;
            transcriptText = "";
            summaryText = "";
            timestampsText = "";
            transcriptLoaded = false;
            analyzeLoaded = false;
            currentMode = "";

            showVideoPreview(videoId);
        });

        chipTranscript.setOnClickListener(v -> {
            if (currentUrl.isEmpty()) {
                Toast.makeText(this, "Please enter URL first", Toast.LENGTH_SHORT).show();
                return;
            }

            currentMode = "transcript";
            chipTranscript.setChecked(true);

            if (transcriptLoaded) {
                loadResult();
            } else {
                loadText("Loading transcript...");
                fetchTranscript(currentUrl);
            }
        });

        chipSummary.setOnClickListener(v -> {
            if (currentUrl.isEmpty()) {
                Toast.makeText(this, "Please enter URL first", Toast.LENGTH_SHORT).show();
                return;
            }

            currentMode = "summary";
            chipSummary.setChecked(true);

            if (analyzeLoaded) {
                loadResult();
            } else {
                loadText("Generating summary...");
                fetchAnalyzeResult(currentUrl);
            }
        });

        chipTimestamps.setOnClickListener(v -> {
            if (currentUrl.isEmpty()) {
                Toast.makeText(this, "Please enter URL first", Toast.LENGTH_SHORT).show();
                return;
            }

            currentMode = "timestamps";
            chipTimestamps.setChecked(true);

            if (analyzeLoaded) {
                loadResult();
            } else {
                loadText("Generating timestamps...");
                fetchAnalyzeResult(currentUrl);
            }
        });

        btnCopy.setOnClickListener(v -> {
            ClipboardManager clipboard = (ClipboardManager) getSystemService(Context.CLIPBOARD_SERVICE);
            ClipData clip = ClipData.newPlainText("result", currentResult);
            clipboard.setPrimaryClip(clip);
            Toast.makeText(this, "Copied!", Toast.LENGTH_SHORT).show();
        });

        btnShare.setOnClickListener(v -> {
            Intent intent = new Intent(Intent.ACTION_SEND);
            intent.setType("text/plain");
            intent.putExtra(Intent.EXTRA_TEXT, currentResult);
            startActivity(Intent.createChooser(intent, "Share Result"));
        });

        btnPdf.setOnClickListener(v ->
                Toast.makeText(this, "PDF feature coming soon", Toast.LENGTH_SHORT).show()
        );
    }

    private void showVideoPreview(String videoId) {
        videoCard.setVisibility(View.VISIBLE);
        chipGroup.setVisibility(View.VISIBLE);

        chipGroup.clearCheck();

        txtVideoTitle.setText("YouTube Lecture");
        txtChannel.setText("Select an option below");
        txtDuration.setText("");

        pendingVideoId = videoId;

        if (!playerInitialized) {
            playerInitialized = true;

            youtubePlayerView.initialize(new AbstractYouTubePlayerListener() {
                @Override
                public void onReady(YouTubePlayer youTubePlayer) {
                    activeYouTubePlayer = youTubePlayer;
                    playerReady = true;
                    activeYouTubePlayer.cueVideo(pendingVideoId, 0);
                }
            });

        } else {
            if (playerReady && activeYouTubePlayer != null) {
                activeYouTubePlayer.cueVideo(videoId, 0);
            }
        }

        loadText("Select Transcript, Summary, or Timestamps");
    }

    private void fetchAnalyzeResult(String url) {
        RetrofitClient.getApiService()
                .analyzeVideo(new UrlRequest(url))
                .enqueue(new Callback<AnalyzeResponse>() {
                    @Override
                    public void onResponse(Call<AnalyzeResponse> call, Response<AnalyzeResponse> response) {

                        if (!response.isSuccessful() || response.body() == null) {
                            loadText("Server error");
                            return;
                        }

                        AnalyzeResponse data = response.body();

                        if (!data.success) {
                            loadText("Failed:\n" +
                                    "Summary: " + data.summary_error + "\n" +
                                    "Timestamps: " + data.timestamps_error);
                            return;
                        }

                        txtChannel.setText("Video ID: " + data.video_id);

                        summaryText = data.summary != null ? data.summary : "No summary";

                        StringBuilder sb = new StringBuilder();
                        if (data.timestamps != null) {
                            for (AnalyzeResponse.TimestampItem item : data.timestamps) {
                                sb.append(item.time)
                                        .append(" - ")
                                        .append(item.topic)
                                        .append("\n");
                            }
                        }

                        timestampsText = sb.length() > 0 ? sb.toString() : "No timestamps";
                        analyzeLoaded = true;

                        loadResult();
                    }

                    @Override
                    public void onFailure(Call<AnalyzeResponse> call, Throwable t) {
                        loadText("Connection failed:\n" + t.getMessage());
                    }
                });
    }
    private void openInYouTube(String videoId) {
        Intent intent = new Intent(Intent.ACTION_VIEW);
        intent.setData(android.net.Uri.parse("https://www.youtube.com/watch?v=" + videoId));
        startActivity(intent);
    }

    private void fetchTranscript(String url) {
        RetrofitClient.getApiService()
                .getTranscript(new UrlRequest(url))
                .enqueue(new Callback<TranscriptResponse>() {
                    @Override
                    public void onResponse(Call<TranscriptResponse> call, Response<TranscriptResponse> response) {

                        if (response.isSuccessful() && response.body() != null && response.body().success) {
                            transcriptText = response.body().transcript;
                        } else {
                            transcriptText = "Transcript not available";
                        }

                        transcriptLoaded = true;
                        loadResult();
                    }

                    @Override
                    public void onFailure(Call<TranscriptResponse> call, Throwable t) {
                        transcriptText = "Transcript failed:\n" + t.getMessage();
                        transcriptLoaded = true;
                        loadResult();
                    }
                });
    }

    private void loadResult() {
        if (currentMode.equals("transcript")) {
            currentResult = transcriptText;
        } else if (currentMode.equals("summary")) {
            currentResult = summaryText;
        } else if (currentMode.equals("timestamps")) {
            currentResult = timestampsText;
        } else {
            currentResult = "Select Transcript, Summary, or Timestamps";
        }

        loadText(currentResult);
    }

    private void loadText(String text) {
        currentResult = text;
        resultContainer.removeAllViews();

        TextView textView = new TextView(this);
        textView.setTextSize(16f);
        textView.setTextColor(Color.BLACK);
        textView.setText(text);

        resultContainer.addView(textView);
    }

    private String extractVideoId(String url) {
        try {
            if (url.contains("v=")) {
                return url.split("v=")[1].split("&")[0];
            } else if (url.contains("youtu.be/")) {
                return url.split("youtu.be/")[1].split("\\?")[0];
            }
        } catch (Exception e) {
            return null;
        }
        return null;
    }
}