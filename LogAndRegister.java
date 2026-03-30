import java.rmi.Remote;
import java.rmi.RemoteException;

public interface LogAndRegister extends Remote {
	
	public WordlePlayer login(String username, String password, RankingUpdate callback) throws RemoteException;
	
	public boolean register(String username, String password) throws RemoteException;
}
