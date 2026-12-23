package com.hackjklu.hackjklu.service;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.io.IOException;
import java.net.HttpURLConnection;
import java.net.URI;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.Scanner;

/** Calls SerpAPI's Google Jobs search and turns the JSON into JobListing objects. */
@Service
public class JobSearchService {

    private final String serpApiKey;

    public JobSearchService(@Value("${serpapi.api-key}") String serpApiKey) {
        this.serpApiKey = serpApiKey;
    }

    public List<JobListing> searchJobs(String keyword) throws IOException {
        String apiUrl = "https://serpapi.com/search.json?engine=google_jobs&q="
                + URLEncoder.encode(keyword, StandardCharsets.UTF_8)
                + "&api_key=" + serpApiKey;

        HttpURLConnection connection = (HttpURLConnection) URI.create(apiUrl).toURL().openConnection();
        connection.setRequestMethod("GET");

        StringBuilder body = new StringBuilder();
        try (Scanner scanner = new Scanner(connection.getInputStream(), StandardCharsets.UTF_8)) {
            while (scanner.hasNext()) {
                body.append(scanner.nextLine());
            }
        }

        JsonObject json = JsonParser.parseString(body.toString()).getAsJsonObject();
        JsonArray jobs = json.getAsJsonArray("jobs_results");
        List<JobListing> listings = new ArrayList<>();
        if (jobs == null) {
            return listings; // SerpAPI found nothing for this query
        }
        for (JsonElement element : jobs) {
            JsonObject job = element.getAsJsonObject();
            String title = job.get("title").getAsString();
            String company = job.get("company_name").getAsString();
            String location = job.has("location") ? job.get("location").getAsString() : "Not specified";
            String link = job.has("job_id")
                    ? "https://www.google.com/search?q=" + URLEncoder.encode(title + " " + company, StandardCharsets.UTF_8)
                    : "#";
            listings.add(new JobListing(title, company, location, link));
        }
        return listings;
    }
}
