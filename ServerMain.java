import java.rmi.registry.LocateRegistry;
import java.rmi.registry.Registry;

public class ServerMain {
	
	static WordleServer server;
	
	public static void main(String[] args) throws Exception {
		
		server = new WordleServer();
		Registry registry = LocateRegistry.createRegistry(1999);
		registry.bind("WordleServer", server);
		
		server.start();
	}

}
