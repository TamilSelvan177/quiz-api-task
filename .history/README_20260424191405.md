## API Quizzes – Implementation Strategy

* I called the API 10 times using poll values from 0 to 9.
* Each response returns a list of events containing roundId, participant, and score.
* Since the same data can appear multiple times, I used a unique key based on roundId and participant to handle duplicates.
* A HashSet was used to keep track of already processed events.
* A HashMap was used to store and update the total score for each participant.
* After collecting all the data, I created the leaderboard.
* The leaderboard is sorted in descending order based on totalScore.
* Finally, the result is submitted to the API.

---

### Important Details

* Duplicate events are ignored to avoid incorrect totals.
* All 10 API calls are made with a 5-second delay as required.
* The output format matches the expected JSON structure.

---

### Output

* Leaderboard
* Total score
* Submission response

---

### Note

The values given in the problem statement are only examples.
The actual output depends on the data returned by the API.
