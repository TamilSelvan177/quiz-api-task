import java.io.*;
import java.net.HttpURLConnection;
import java.net.URL;
import java.util.*;

import org.json.JSONArray;
import org.json.JSONObject;

public class QuizApp {

    static final String BASE_URL = "https://devapigw.vidalhealthtpa.com/srm-quiz-task";
    static final String REG_NO = "2024CS101";

    public static void main(String[] args) throws Exception {

        Set<String> seen = new HashSet<>();
        Map<String, Integer> scores = new HashMap<>();

        // Step 1: Poll 10 times
        for (int poll = 0; poll < 10; poll++) {

            String urlStr = BASE_URL + "/quiz/messages?regNo=" + REG_NO + "&poll=" + poll;
            URL url = new URL(urlStr);

            HttpURLConnection conn = (HttpURLConnection) url.openConnection();
            conn.setRequestMethod("GET");

            BufferedReader reader = new BufferedReader(
                    new InputStreamReader(conn.getInputStream())
            );

            StringBuilder response = new StringBuilder();
            String line;

            while ((line = reader.readLine()) != null) {
                response.append(line);
            }

            reader.close();

            JSONObject json = new JSONObject(response.toString());
            JSONArray events = json.getJSONArray("events");

            // Step 2: Process events
            for (int i = 0; i < events.length(); i++) {
                JSONObject event = events.getJSONObject(i);

                String roundId = event.getString("roundId");
                String participant = event.getString("participant");
                int score = event.getInt("score");

                String key = roundId + "_" + participant;

                // Deduplication
                if (seen.contains(key)) continue;

                seen.add(key);

                // Aggregate
                scores.put(participant,
                        scores.getOrDefault(participant, 0) + score);
            }

            // Step 3: 5 sec delay
            Thread.sleep(5000);
        }

        // Step 4: Create leaderboard
        List<Map<String, Object>> leaderboard = new ArrayList<>();

        for (String participant : scores.keySet()) {
            Map<String, Object> entry = new HashMap<>();
            entry.put("participant", participant);
            entry.put("totalScore", scores.get(participant));
            leaderboard.add(entry);
        }

        // Step 5: Sort descending
        leaderboard.sort((a, b) ->
                (int)b.get("totalScore") - (int)a.get("totalScore"));

        // Step 6: Total score
        int totalScore = scores.values().stream().mapToInt(Integer::intValue).sum();

        System.out.println("Leaderboard: " + leaderboard);
        System.out.println("Total Score: " + totalScore);

        // Step 7: Submit
        JSONObject payload = new JSONObject();
        payload.put("regNo", REG_NO);
        payload.put("leaderboard", leaderboard);

        URL submitUrl = new URL(BASE_URL + "/quiz/submit");
        HttpURLConnection postConn = (HttpURLConnection) submitUrl.openConnection();

        postConn.setRequestMethod("POST");
        postConn.setRequestProperty("Content-Type", "application/json");
        postConn.setDoOutput(true);

        OutputStream os = postConn.getOutputStream();
        os.write(payload.toString().getBytes());
        os.flush();
        os.close();

        String line; 

        BufferedReader br = new BufferedReader(
                new InputStreamReader(postConn.getInputStream())
        );

        StringBuilder submitResponse = new StringBuilder();
        while ((line = br.readLine()) != null) {
            submitResponse.append(line);
        }

        br.close();

        System.out.println("Submit Response: " + submitResponse.toString());
    }
}