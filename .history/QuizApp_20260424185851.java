import java.io.*;
import java.net.HttpURLConnection;
import java.net.URL;
import java.util.*;

import org.json.JSONArray;
import org.json.JSONObject;

public class QuizApp {

    static final String BASE_URL = "https://devapigw.vidalhealthtpa.com/srm-quiz-task";
    static final String regNo = "2024CS101_NEW1"; // use a fresh ID

    public static void main(String[] args) {

        Set<String> alreadySeen = new HashSet<>();
        Map<String, Integer> scoreMap = new HashMap<>();

        try {
            String line;

            for (int i = 0; i < 10; i++) {

                String fullUrl = BASE_URL + "/quiz/messages?regNo=" + regNo + "&poll=" + i;
                URL endpoint = new URL(fullUrl);

                HttpURLConnection connection = (HttpURLConnection) endpoint.openConnection();
                connection.setRequestMethod("GET");

                BufferedReader in = new BufferedReader(
                        new InputStreamReader(connection.getInputStream())
                );

                StringBuilder rawResponse = new StringBuilder();

                while ((line = in.readLine()) != null) {
                    rawResponse.append(line);
                }
                in.close();

                JSONObject root = new JSONObject(rawResponse.toString());
                JSONArray eventList = root.getJSONArray("events");

                for (int j = 0; j < eventList.length(); j++) {
                    JSONObject ev = eventList.getJSONObject(j);

                    String round = ev.getString("roundId");
                    String user = ev.getString("participant");
                    int sc = ev.getInt("score");

                    // FIX 1: correct dedup key
                    String uniqueKey = round + "_" + user;

                    if (alreadySeen.contains(uniqueKey)) {
                        continue;
                    }

                    alreadySeen.add(uniqueKey);

                    if (scoreMap.containsKey(user)) {
                        scoreMap.put(user, scoreMap.get(user) + sc);
                    } else {
                        scoreMap.put(user, sc);
                    }
                }

                Thread.sleep(5000);
            }

            // Build leaderboard
            List<Map<String, Object>> board = new ArrayList<>();

            for (String name : scoreMap.keySet()) {
                Map<String, Object> temp = new HashMap<>();
                temp.put("participant", name);
                temp.put("totalScore", scoreMap.get(name));
                board.add(temp);
            }

            // Sort descending
            board.sort((a, b) ->
                    (int) b.get("totalScore") - (int) a.get("totalScore"));

            // Total score
            int grandTotal = 0;
            for (int val : scoreMap.values()) {
                grandTotal += val;
            }

            System.out.println("Leaderboard: " + board);
            System.out.println("Total Score: " + grandTotal);

            // FIX 2: Proper JSON array for submission
            JSONArray arr = new JSONArray();

            for (Map<String, Object> m : board) {
                JSONObject obj = new JSONObject();
                obj.put("participant", m.get("participant"));
                obj.put("totalScore", m.get("totalScore"));
                arr.put(obj);
            }

            JSONObject sendObj = new JSONObject();
            sendObj.put("regNo", regNo);
            sendObj.put("leaderboard", arr);

            URL postURL = new URL(BASE_URL + "/quiz/submit");
            HttpURLConnection postConnection = (HttpURLConnection) postURL.openConnection();

            postConnection.setRequestMethod("POST");
            postConnection.setRequestProperty("Content-Type", "application/json");
            postConnection.setDoOutput(true);

            OutputStream out = postConnection.getOutputStream();
            out.write(sendObj.toString().getBytes());
            out.flush();
            out.close();

            BufferedReader respReader = new BufferedReader(
                    new InputStreamReader(postConnection.getInputStream())
            );

            StringBuilder finalResp = new StringBuilder();

            while ((line = respReader.readLine()) != null) {
                finalResp.append(line);
            }

            respReader.close();

            System.out.println("Submit Response: " + finalResp.toString());

        } catch (Exception ex) {
            ex.printStackTrace();
        }
    }
}