import java.io.Serializable;

public class QuizMessage implements Serializable {

    private static final long serialVersionUID = 1L;

    String question;
    String[] options;
    long timestamp;

    public QuizMessage(String question, String[] options, long timestamp) {
        this.question = question;
        this.options = options;
        this.timestamp = timestamp;
    }
}