import java.io.*;
import java.net.HttpURLConnection;
import java.net.URL;
import java.util.*;

import org.json.JSONArray;
import org.json.JSONObject;

public class QuizApp {

    static String BASE = "https://devapigw.vidalhealthtpa.com/srm-quiz-task";
    static String reg = "2024CS101_TEST1";

    static Map<String, Integer> totalScore = new HashMap<>();
    static Set<String> seen = new HashSet<>();

    public static void main(String[] args) {

        try {

            int poll = 0;

            while (poll < 10) {

                String res = getData(poll);

                if (res != null && res.length() > 0) {
                    handle(res);
                }

                poll++;

                try {
                    Thread.sleep(5000);
                } catch (Exception e) {
                    System.out.println("sleep issue...");
                }
            }

            List<Map<String, Object>> board = makeBoard();

            Collections.sort(board, (a, b) -> {
                int x = (int) b.get("totalScore");
                int y = (int) a.get("totalScore");
                return x - y;
            });

            System.out.println("Final Leaderboard:");
            System.out.println(board);

            send(board);

        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    static String getData(int poll) {

        try {
            URL u = new URL(BASE + "/quiz/messages?regNo=" + reg + "&poll=" + poll);

            HttpURLConnection c = (HttpURLConnection) u.openConnection();
            c.setRequestMethod("GET");

            BufferedReader br = new BufferedReader(
                    new InputStreamReader(c.getInputStream())
            );

            String out = "";
            String line;

            while ((line = br.readLine()) != null) {
                out += line;
            }

            return out;

        } catch (Exception e) {
            System.out.println("failed poll " + poll);
        }

        return null;
    }

    static void handle(String json) {

        JSONObject obj = new JSONObject(json);
        JSONArray arr = obj.getJSONArray("events");

        for (int i = 0; i < arr.length(); i++) {

            JSONObject e = arr.getJSONObject(i);

            String rId = e.optString("roundId");
            String name = e.optString("participant");
            int score = e.optInt("score");

            if (name == null || name.trim().equals("")) continue;

            String key = rId + "_" + name; // FIXED HERE

            if (seen.contains(key)) continue;

            seen.add(key);

            Integer old = totalScore.get(name);

            if (old == null) {
                totalScore.put(name, score);
            } else {
                totalScore.put(name, old + score);
            }
        }
    }

    static List<Map<String, Object>> makeBoard() {

        List<Map<String, Object>> list = new ArrayList<>();

        for (String k : totalScore.keySet()) {

            Map<String, Object> row = new HashMap<>();

            row.put("participant", k);
            row.put("totalScore", totalScore.get(k));

            list.add(row);
        }

        return list;
    }

    static void send(List<Map<String, Object>> board) {

        try {

            JSONObject payload = new JSONObject();
            payload.put("regNo", reg);
            payload.put("leaderboard", board);

            URL u = new URL(BASE + "/quiz/submit");
            HttpURLConnection c = (HttpURLConnection) u.openConnection();

            c.setRequestMethod("POST");
            c.setDoOutput(true);
            c.setRequestProperty("Content-Type", "application/json");

            OutputStream os = c.getOutputStream();
            os.write(payload.toString().getBytes());
            os.close();

            BufferedReader br = new BufferedReader(
                    new InputStreamReader(c.getInputStream())
            );

            String resp = "";
            String line;

            while ((line = br.readLine()) != null) {
                resp += line;
            }

            System.out.println("Submit Response:");
            System.out.println(resp);

        } catch (Exception e) {
            System.out.println("submit error");
        }
    }
}