import java.io.Serializable;

public class ResultMessage implements Serializable {

    private static final long serialVersionUID = 1L;

    String result;
    long timestamp;

    public ResultMessage(String result, long timestamp) {
        this.result = result;
        this.timestamp = timestamp;
    }
}