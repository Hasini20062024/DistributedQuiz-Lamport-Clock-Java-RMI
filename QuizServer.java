import java.rmi.*;
import java.rmi.registry.*;
import java.rmi.server.*;
import java.util.*;

public class QuizServer extends UnicastRemoteObject
        implements QuizRemote {

    private long clock = 0;

    private final String[] questions = {
        "Which language is used for Android development?",
        "Which data structure follows FIFO?",
        "What does CPU stand for?"
    };

    private final String[][] options = {
        {"A. Java", "B. Python", "C. C", "D. HTML"},
        {"A. Stack", "B. Queue", "C. Tree", "D. Graph"},
        {"A. Central Processing Unit",
         "B. Computer Personal Unit",
         "C. Central Program Utility",
         "D. Control Processing User"}
    };

    private final String[] correctAnswers = {"A", "B", "A"};

    private final Map<String, Integer> scores = new TreeMap<>();

    private final List<Submission> submissions = new ArrayList<>();

    private final List<String> eventLog = new ArrayList<>();

    private static class Submission {
        String clientId;
        int questionNumber;
        String answer;
        long clientTimestamp;
        long serverTimestamp;

        Submission(String id, int q, String a,
                   long ct, long st) {
            clientId = id;
            questionNumber = q;
            answer = a;
            clientTimestamp = ct;
            serverTimestamp = st;
        }
    }

    protected QuizServer() throws RemoteException {
        super(1100);
    }

    private void tick() {
        clock++;
    }

    private void receive(long receivedClock) {
        clock = Math.max(clock, receivedClock) + 1;
    }

    private void log(String description) {
        String entry = "[SERVER] " + description
                + " | Lamport Clock: " + clock;

        eventLog.add(entry);
        System.out.println(entry);
    }

    @Override
    public synchronized QuizMessage getQuestion(
            String clientId, int questionNumber,
            long clientClock) throws RemoteException {

        receive(clientClock);
        log("Question request received from " + clientId);

        scores.putIfAbsent(clientId, 0);

        if (questionNumber < 0 ||
                questionNumber >= questions.length) {
            tick();
            log("Invalid question request");
            return new QuizMessage(
                "No more questions", new String[0], clock
            );
        }

        tick();
        log("Question " + (questionNumber + 1)
                + " distributed to " + clientId);

        return new QuizMessage(
            questions[questionNumber],
            options[questionNumber],
            clock
        );
    }

    @Override
    public synchronized long submitAnswer(
            String clientId, int questionNumber,
            String answer, long clientClock)
            throws RemoteException {

        receive(clientClock);
        log("Answer received from " + clientId
                + " for Question " + (questionNumber + 1));

        if (questionNumber < 0 ||
                questionNumber >= questions.length) {
            tick();
            log("Answer acknowledgment sent to " + clientId);
            return clock;
        }

        for (Submission s : submissions) {
            if (s.clientId.equals(clientId)
                    && s.questionNumber == questionNumber) {
                log("Duplicate answer ignored from " + clientId);
                tick();
                log("Answer acknowledgment sent to " + clientId);
                return clock;
            }
        }

        for (Submission s : submissions) {
            if (s.questionNumber == questionNumber
                    && !s.clientId.equals(clientId)) {

                tick();
                log("CONCURRENT submissions detected: "
                        + s.clientId + " and " + clientId);
            }
        }

        submissions.add(new Submission(
            clientId,
            questionNumber,
            answer.trim().toUpperCase(),
            clientClock,
            clock
        ));

        if (answer.trim().equalsIgnoreCase(
                correctAnswers[questionNumber])) {
            scores.put(clientId,
                scores.getOrDefault(clientId, 0) + 1);
        }

        tick();
        log("Score updated for " + clientId
                + " = " + scores.get(clientId));

        tick();
        log("Answer acknowledgment sent to " + clientId);

        return clock;
    }

    @Override
    public synchronized ResultMessage getResults(
            String clientId, long clientClock)
            throws RemoteException {

        receive(clientClock);
        log("Result request received from " + clientId);

        List<Submission> ordered =
                new ArrayList<>(submissions);

        ordered.sort(
            Comparator
                .comparingLong((Submission s) -> s.serverTimestamp)
                .thenComparing(s -> s.clientId)
                .thenComparingInt(s -> s.questionNumber)
        );

        StringBuilder result = new StringBuilder();

        result.append("\n========== QUIZ RESULTS ==========\n");
        result.append("\nANSWER SUBMISSION EVENT ORDER:\n");

        for (Submission s : ordered) {
            result.append(
                "Client: " + s.clientId
                + " | Question: " + (s.questionNumber + 1)
                + " | Answer: " + s.answer
                + " | Client Clock: " + s.clientTimestamp
                + " | Server Clock: " + s.serverTimestamp
                + "\n"
            );
        }

        result.append("\nFINAL SCORES:\n");

        for (String id : scores.keySet()) {
            result.append(id + " : "
                    + scores.get(id) + " points\n");
        }

        result.append("\nEVENT LOG:\n");

        for (String event : eventLog) {
            result.append(event).append("\n");
        }

        tick();
        log("Results sent to " + clientId);

        return new ResultMessage(result.toString(), clock);
    }

    public static void main(String[] args) {

        try {
            if (args.length != 1) {
                System.out.println(
                    "Usage: java QuizServer <server-IP>");
                return;
            }

            System.setProperty(
                "java.rmi.server.hostname", args[0]);

            LocateRegistry.createRegistry(1099);

            QuizServer server = new QuizServer();

            Naming.rebind(
                "rmi://" + args[0] + ":1099/QuizService",
                server
            );

            System.out.println("Quiz Server Started!");
            System.out.println("Waiting for clients...");

        } catch (Exception e) {
            e.printStackTrace();
        }
    }
}