import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.util.*;

import org.json.JSONArray;
import org.json.JSONObject;

public class QuizApp {

    static String API_URL = "https://devapigw.vidalhealthtpa.com/srm-quiz-task";
    static String regNo = "2024CS101_TEST1";

    static Map<String, Integer> scoreStore = new HashMap<>();
    static Set<String> seenRounds = new HashSet<>();

    public static void main(String[] args) {

        try {

            int count = 0;

            while (count < 10) {

                String data = fetch(count);

                if (data == null || data.length() == 0) {
                    count++;
                    continue;
                }

                handle(data);

                count++;

                try {
                    Thread.sleep(5000);
                } catch (Exception e) {
                    System.out.println("sleep skipped");
                }
            }

            List<Map<String, Object>> board = new ArrayList<>();

            for (String name : scoreStore.keySet()) {

                Map<String, Object> row = new HashMap<>();

                row.put("participant", name);
                row.put("totalScore", scoreStore.get(name));

                board.add(row);
            }

            Collections.sort(board, new Comparator<Map<String, Object>>() {
                public int compare(Map<String, Object> a, Map<String, Object> b) {

                    int s1 = (int) b.get("totalScore");
                    int s2 = (int) a.get("totalScore");

                    if (s1 == s2) return 0;

                    return s1 > s2 ? 1 : -1;
                }
            });

            send(board);

        } catch (Exception e) {
            System.out.println("something failed");
            e.printStackTrace();
        }
    }

    static String fetch(int poll) {

        BufferedReader br = null;

        try {

            String url = API_URL + "/quiz/messages?regNo=" + regNo + "&poll=" + poll;

            HttpURLConnection conn = (HttpURLConnection) new URL(url).openConnection();
            conn.setRequestMethod("GET");

            br = new BufferedReader(new InputStreamReader(conn.getInputStream()));

            String out = "";
            String line;

            while ((line = br.readLine()) != null) {
                out += line;
            }

            return out;

        } catch (Exception e) {
            System.out.println("error in fetch " + poll);
        }

        return null;
    }

    static void handle(String jsonStr) {

        JSONObject obj = new JSONObject(jsonStr);
        JSONArray arr = obj.getJSONArray("events");

        for (int i = 0; i < arr.length(); i++) {

            JSONObject ev = arr.getJSONObject(i);

            String r = ev.optString("roundId");
            String p = ev.optString("participant");
            int s = ev.optInt("score");

            if (p == null || p.trim().length() == 0) {
                continue;
            }

            String key = r + "_" + p;

            if (seenRounds.contains(key)) {
                continue;
            }

            seenRounds.add(key);

            Integer old = scoreStore.get(p);

            if (old == null) {
                scoreStore.put(p, s);
            } else {
                scoreStore.put(p, old + s);
            }
        }
    }

    static void send(List<Map<String, Object>> board) {

        try {

            JSONObject payload = new JSONObject();
            payload.put("regNo", regNo);
            payload.put("leaderboard", board);

            URL u = new URL(API_URL + "/quiz/submit");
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
            String l;

            while ((l = br.readLine()) != null) {
                resp += l;
            }

            System.out.println(resp);

        } catch (Exception e) {
            System.out.println("submit failed");
        }
    }
}