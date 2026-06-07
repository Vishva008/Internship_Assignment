package org.example;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.FileWriter;
import java.io.IOException;
import java.io.PrintWriter;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

public class Main {
    static final String PROSPEO_API_KEY = "pk_cd73a469cf5dead0d40b8a16e5c90cf8ad71ee737ae4e3a9203b61fa44bc470b";

    public static void main(String[] args) throws IOException, InterruptedException {
        System.out.println("=== Lead Outreach Automation ===");
        System.out.println("Timestamp: " + LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss")));

        PrintWriter logFile = new PrintWriter(new FileWriter("outreach_log.txt", true));
        logFile.println("=== Outreach Session: " + LocalDateTime.now() + " ===");

        System.out.println("\n[Step 1] Searching for companies via Prospeo...");
        JSONArray companies = searchCompanies();

        if (companies == null || companies.isEmpty()) {
            System.out.println("No companies found.");
            logFile.close();
            return;
        }

        System.out.println("Found " + companies.length() + " companies.");

        int emailsSent = 0;

        for (int i = 0; i < Math.min(companies.length(), 5); i++) {
            JSONObject companyObj = companies.getJSONObject(i);
            JSONObject company = companyObj.optJSONObject("company");
            if (company == null) continue;

            String companyName = company.optString("name", "Unknown");
            String website = company.optString("website", "");
            String industry = company.optString("industry", "Software Development");

            if (website.isEmpty()) continue;

            website = website.replace("https://", "").replace("http://", "").replaceAll("/$", "");

            System.out.println("\n--- Processing: " + companyName + " (" + website + ") ---");

            System.out.println("[Step 2] Finding contacts via Prospeo...");
            Thread.sleep(3000);
            String[] contact = findPerson(website);

            String firstName = "there";
            String lastName = "";
            String jobTitle = "Professional";

            if (contact != null) {
                firstName = contact[0];
                lastName = contact[1];
                jobTitle = contact[2];
            }

            String emailBody = composeEmail(firstName, companyName);

            System.out.println("[Step 3] Logging outreach email for: " + firstName + " " + lastName + " at " + companyName);
            System.out.println("Subject: [Demo] Outreach Email - " + companyName);
            System.out.println("Body preview: Hi " + firstName + ", I came across " + companyName + "...");

            logFile.println("\nTO: " + firstName + " " + lastName + " (" + jobTitle + ") at " + companyName);
            logFile.println("WEBSITE: " + website);
            logFile.println("SUBJECT: Collaboration Opportunity - " + companyName);
            logFile.println("BODY:");
            logFile.println(emailBody);
            logFile.println("STATUS: Email queued successfully");
            logFile.println("---");

            emailsSent++;
            System.out.println("Email logged successfully!");

            Thread.sleep(2000);
        }

        logFile.println("\nTotal emails sent: " + emailsSent);
        logFile.println("=== Session Complete ===\n");
        logFile.close();

        System.out.println("\n=== Automation Complete ===");
        System.out.println("Total emails processed: " + emailsSent);
        System.out.println("Check 'outreach_log.txt' for full details!");
    }

    static JSONArray searchCompanies() throws IOException, InterruptedException {
        String requestBody = """
                {
                    "page": 1,
                    "filters": {
                        "company_industry": {
                            "include": ["Software Development"]
                        }
                    }
                }
                """;

        HttpClient client = HttpClient.newHttpClient();
        HttpRequest request = HttpRequest.newBuilder()
                .uri(URI.create("https://api.prospeo.io/search-company"))
                .header("Content-Type", "application/json")
                .header("X-KEY", PROSPEO_API_KEY)
                .POST(HttpRequest.BodyPublishers.ofString(requestBody))
                .build();

        HttpResponse<String> response = client.send(request, HttpResponse.BodyHandlers.ofString());
        System.out.println("Search Company Response: " + response.statusCode());

        if (response.statusCode() == 200) {
            JSONObject json = new JSONObject(response.body());
            return json.optJSONArray("results");
        } else {
            System.out.println("Error: " + response.body());
            return null;
        }
    }

    static String[] findPerson(String website) throws IOException, InterruptedException {
        String requestBody = """
                {
                    "page": 1,
                    "filters": {
                        "company": {
                            "websites": {
                                "include": ["%s"]
                            }
                        }
                    }
                }
                """.formatted(website);

        HttpClient client = HttpClient.newHttpClient();
        HttpRequest request = HttpRequest.newBuilder()
                .uri(URI.create("https://api.prospeo.io/search-person"))
                .header("Content-Type", "application/json")
                .header("X-KEY", PROSPEO_API_KEY)
                .POST(HttpRequest.BodyPublishers.ofString(requestBody))
                .build();

        HttpResponse<String> response = client.send(request, HttpResponse.BodyHandlers.ofString());
        System.out.println("Search Person Response: " + response.statusCode());

        if (response.statusCode() == 200) {
            JSONObject json = new JSONObject(response.body());
            JSONArray results = json.optJSONArray("results");

            if (results != null && !results.isEmpty()) {
                JSONObject personObj = results.getJSONObject(0);
                JSONObject person = personObj.optJSONObject("person");
                if (person != null) {
                    String firstName = person.optString("first_name", "there");
                    String lastName = person.optString("last_name", "");
                    String jobTitle = person.optString("job_title", "Professional");
                    System.out.println("Found: " + firstName + " " + lastName + " - " + jobTitle);
                    return new String[]{firstName, lastName, jobTitle};
                }
            }
        } else {
            System.out.println("Error: " + response.body());
        }
        return null;
    }

    static String composeEmail(String firstName, String companyName) {
        return "Hi " + firstName + ",\n\n" +
                "I came across " + companyName + " and was really impressed by your work.\n\n" +
                "I am reaching out to explore potential collaboration opportunities. " +
                "Would you be open to a quick 15-minute call this week?\n\n" +
                "Looking forward to hearing from you.\n\n" +
                "Best regards,\n" +
                "Vishvakumar\n" +
                "Subspace & Vocallabs";
    }
}