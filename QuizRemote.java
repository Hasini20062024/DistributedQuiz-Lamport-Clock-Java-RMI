
import java.rmi.Remote;
import java.rmi.RemoteException;

public interface QuizRemote extends Remote {

    QuizMessage getQuestion(
        String clientId,
        int questionNumber,
        long clientClock
    ) throws RemoteException;

    long submitAnswer(
        String clientId,
        int questionNumber,
        String answer,
        long clientClock
    ) throws RemoteException;

    ResultMessage getResults(
        String clientId,
        long clientClock
    ) throws RemoteException;
}
