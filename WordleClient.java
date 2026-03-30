import java.io.*;
import java.net.*;
import java.nio.*;
import java.nio.channels.*;
import java.rmi.NotBoundException;
import java.rmi.RemoteException;
import java.rmi.registry.LocateRegistry;
import java.rmi.registry.Registry;
import java.time.LocalDateTime;
import java.util.*;

public class WordleClient implements RankingUpdate, Serializable{
    private SocketChannel channel;
    private List<RankingPosition> podium = new ArrayList<RankingPosition>();
    private boolean podiumUpdated;
    private LogAndRegister server;
    private ServerConfig serverSettings;
    private Registry registry;
    private MulticastSocket multicastSocket;
    private ArrayList<String> notifications = new ArrayList<String>();
    private WordlePlayer player = null;
    
    /**
     * Acquisisce le impostazioni dal file server_config.json
     * localizza il registro con il quale farà le RMI callback
     * 
     * @throws 	RemoteException		In caso di problemi con la configurazione dei registri RMI
     * @throws	NotBoundException	In caso di accesso a oggetto remoto non registrato
     */
    public WordleClient() {
    	this.serverSettings = new ServerConfig("server_config.json");
    	try {
			registry = LocateRegistry.getRegistry(serverSettings.getIp(), 1999);
			server = (LogAndRegister) registry.lookup("WordleServer");
		} catch (RemoteException e) {
			e.printStackTrace();
		} catch (NotBoundException e) {
			e.printStackTrace();
		}
		
		podiumUpdated = false;
		
    }
    
    /**
     * Avvia il client
     */
    public void start() {
    	Scanner scanner = new Scanner(System.in);
		boolean logged = false;
		WordlePlayer player = new WordlePlayer("Anonymous", "");
	
        while (!logged) {
            System.out.println("1. Accedi.");
            System.out.println("2. Registrati.");
            System.out.println("3. Chiudi il programma.");
            
            int choice = scanner.nextInt();
            scanner.nextLine();
            
            switch (choice) {
                case 1:
                	System.out.println("Inserisci il tuo nome utente: ");
                	String username = scanner.next();

                    System.out.println("Inserisci la tua password: ");
                    String password = scanner.next();
                    player = login(username, password);
                    if(player == null) {
                    	System.out.println("Credenziali errate! Riprova.");
                    	player = new WordlePlayer("Anonymous", "");
                    	break;
                    }
                    setPlayer(player);
                    System.out.println("Accesso effettuato!");
                    logged = true;
                    joinMulticastGroup();
                    if(!connectToServer()) {
                    	logged = false;
                    	break;
                    }
                    while(logged) {
                    	if(podiumUpdated) {
                    		System.out.println("PODIO AGGIORNATO:");
                    		int pos = 1;
                    		for(RankingPosition r : podium) {
                    			System.out.println(pos + ") " + r.getPlayerName());
                    			pos++;
                    		}
                    		podiumUpdated = false;
                    	}
	                    System.out.println("1. Inizia una partita.");
	                    System.out.println("2. Statistiche.");
	                    System.out.println("3. Notifiche.");
	                    System.out.println("4. Mostra classifica.");
	                    System.out.println("5. Esci.");
	
	                    choice = scanner.nextInt();
	                    
	                    switch (choice) {
	                        case 1:
	                        	int error = playWordle();
	                        	if(error == -2) {
	                        		System.out.println("Errore durante l'avvio della partita!");
	                        		break;
	                        	}else if(error == -1) {
	                        		System.out.println("Hai già tentato la parola di oggi!");
	                        		break;
	                        	}
	                        	boolean check = false;
	                        	String[] word = new String[12];
	                        	int i = 0;
	                        	while(!check && i < 12) {
	                        		System.out.println("Tentativi rimasti: " + (12-i));
	                        		System.out.println("Scrivi il tuo tentativo");
	                            	String guess = scanner.next();
	                            	word[i] = sendWord(guess);
	                            	if(word[i].equals("++++++++++"))
	                            	{
	                            		System.out.println("++++++++++");
	                            		System.out.println("Corretto!");
	                            		System.out.println("La parola era: " + guess);
	                            		player.setLastSecretWord(guess);
	                            		check = true;
	                            		player.addGame(true, i+1);
	                            		
	                            	}
	                            	else if(word[i].equals("WORD_NOT_PRESENT")) {
	                            		System.out.println("La parola non è presente nel vocabolario.");
	                            		System.out.println("Riprova!");
	                            	}
	                            	else {
	                            		System.out.println(word[i]);
	                            		
	                            		i++;
	                            	}
	                        	}
	                        	if(!check) {
	                        		System.out.println("Peccato non ce l hai fatta!"); 
	                        		player.addGame(false, i+1);
	                        	}
	                        	setPlayer(player);
	                        	String translated = readResponse();
	                        	System.out.println("La parola tradotta è: " + translated);
	                        	System.out.println("Vuoi condividere il risultato?");
	                            System.out.println("1. Si    2. No");
	                            choice = scanner.nextInt();
	                            switch (choice) {
	                            case 1:
	                            	share(player.getUsername(), i+1, check);
	                            	System.out.println("Risultato inviato!");
	                            	break;
	                            case 2:
	                            	break;
	                            default:
	                            	System.out.println("Scelta non valida");
	                            }
	                            break;
	                        case 2:
	                        	sendMeStatistics();
	                        	break;
	                        case 3:
	                        	showMeSharing();
	                        	break;
	                        case 4:
	                        	showMeRanking();
	                        	break;
	                        case 5:
	                        	logged = false;
	                        	player = new WordlePlayer("Anonymous", "");
	                        	System.out.println("Logout effettuato!");
	                            break;
	                        default:
	                            System.out.println("Scelta non valida. Scegli un'opzione valida.");
	                            break;
	                    }         
                    }
                    break;
                case 2:
                	System.out.println("Inserisci un nome utente: ");
                    username = scanner.next();

                    System.out.print("Inserisci una password: ");
                    password = scanner.next();
                    
                    if(!register(username, password)) {
                    	System.out.println("Nome utente già esistente");
                    }else {
                    	System.out.println("Registrazione effettuata!");
                    }
                    
                    break;
                case 3:
                    System.out.println("Ciao!");
                    scanner.close();
                    closeConnection();
                    System.exit(0);
                default:
                    System.out.println("Scelta non valida. Scegli un'opzione valida.");
                    break;
            }
		}
    }
	/**
     * Connette il client al server e invia il nome utente con il quale si sta connettendo
	 * @return	true			se la connessione va a buon fine
     * 			false			se viene sollevata un eccezione
     * @throws 	IOException		se si verifica un errore durante la comunicazione con il server.
     */
    public boolean connectToServer() {
    	try {
	        InetAddress addr = InetAddress.getByName(serverSettings.getIp());
	        channel = SocketChannel.open(new InetSocketAddress(addr, serverSettings.getPort()));
	        sendMessage(player.getUsername());
	        return true;
    	} catch (IOException e) {
    		System.out.println("Impossibile connettersi al server");
    		return false;
		}
    	
    }
    /**
     * Chiude la connessione col server
     * 
     * @throws IOException se si verifica un errore durante la chiusura
     */
    public void closeConnection() {
    	try {
			channel.close();
			multicastSocket.close();
		} catch (IOException e) {
			e.printStackTrace();
		}
    }
    /**
     * Invia le guess al server e controlla la risposta fornita dal server
     * 
     * @return 	indizi				se la parola è presente nel vocabolario del server
     * 		   	WORD_NOT_PRESENT 	se la parola non è presente nel vocabolario
     * 			null 				se qualcosa non torna (aggiungi Exception dedicata)
     */
    public String sendWord(String word) {
    	String message = new String("GUESS:") + word;
        sendMessage(message);
        String response = readResponse();
        response.trim();
        String[] wordCheck = response.split(":");
        wordCheck[0] = wordCheck[0].trim();
        if(wordCheck[0].equals("WORD_PRESENT")) 
        	return wordCheck[1].trim();      
        else if(wordCheck[0].equals("WORD_NOT_PRESENT")) 
        	return wordCheck[0];
        return null;
    }
    
    /**
     * Registra un nuovo utente sul server tramite RMI.
     *
     * @param	username		l'username dell'utente da registrare
     * @param	password		la password dell'utente da registrare
     * @return 	true 			se la registrazione è avvenuta con successo
     * 			false 			altrimenti
     * @throw	RemoteExcepton	In caso di errori durante le operazioni RMI
     */
    public boolean register(String username, String password) {
    	try {
            boolean success = server.register(username, password);
            return success;
        } catch (RemoteException e) {
            System.out.println("Errore nell'utilizzo della funzione RMI: " + e.getMessage());
        }
    	return false;
    }
    /**
     * Permette l'accesso a un nuovo utente sul server tramite RMI.
     *
     * @param	username		l'username dell'utente che vuole accedere
     * @param	password		la password dell'utente
     * @return 	WordlePlayer 	se l'accesso è avvenuto con successo
     * 			null 			altrimenti
     * @throw	RemoteExcepton	In caso di errori durante le operazioni RMI
     */
    public WordlePlayer login(String username, String password) {
    	try {
            WordlePlayer success = server.login(username, password, this);
            return success;
        } catch (Exception e) {
        	System.out.println("Errore nell'utilizzo della funzione RMI: " + e.getMessage());
        }
    	return null;
    }
    /**
     * Legge e salva le notifiche inviate dal server
     * 
     * @throws IOException se si verifica un errore durante la comunicazione con il server.
     */
    public void receiveNotification() {
    	byte[] buffer = new byte[1024];
        while(true) {
            DatagramPacket packet = new DatagramPacket(buffer, buffer.length);
            try {
                multicastSocket.receive(packet);
                String notification = new String(packet.getData(), 0, packet.getLength());
                notifications.add(notification);
                
            } catch (IOException e) {
                System.out.println("Errore durante il ricevimento delle notifiche");
                e.printStackTrace();
            }
        }
    }
    /**
     * Stampa le notifiche ricevute
     */
    public void showMeSharing() {
    	for(String notification : notifications) {
    		String[] message = notification.split(":");
    		String[] partita = message[1].split("/");
    		System.out.println("Utente : " + message[0]);
    		for (String tentativo : partita) {
    		    System.out.println(tentativo);
    		}
    	}
    	notifications = new ArrayList<String>();
    }
    
    /**
     * Mostra la classifica dei punteggi dei giocatori.
     * 
     * @throws IOException se si verifica un errore durante la comunicazione con il server.
     */
    public void showMeRanking(){
		String message = "GET_RANKING";
		sendMessage(message);
		String response = readResponse();
		if(!response.equals("CLASSIFICA VUOTA")) { 
	        String[] line = response.split("-");
	        String[] position;
			String[] values;
			System.out.println("_________________________________");
			System.out.println("Rank\tUtente\t\tPunteggio");
			System.out.println("---------------------------------");
	        for(String l : line) {
	        	position = l.split(":");
	    		values = position[1].split("/");
	    		System.out.println(position[0] + ")\t" + values[0] + "\t\t" + values[1]);
	        }
	        System.out.println("_________________________________");
		} else System.out.println(response);
    } 
    /**
     * Accede al gruppo Multicast e crea un Thread addibito ad ascoltare messaggi
     * inviati tramite broadcast
     * 
     * @throws IOException se si verifica un errore durante la comunicazione con il server.
     */
    public void joinMulticastGroup() {
    	try {
	        multicastSocket = new MulticastSocket(serverSettings.getMulticastPort());
	        multicastSocket.joinGroup(InetAddress.getByName(serverSettings.getMulticastIp()));
    	}catch(IOException e) {
    		e.printStackTrace();
    	}
        new Thread(new Runnable() {
            @Override
            public void run() {
            	receiveNotification();
            }
        }).start();
        
    }
    /**
     * Chiede al server di inoltrare il risultato della partita al gruppo multicast
     * 
     * @param 	username		nome utente
     * @param	tentativi		numero tentativi utilizzati
     * @param	vittoria		booleano relativo al risultato della partita
     * @throws 	IOException 	se si verifica un errore durante la comunicazione con il server.
     */
    public void share(String username, Integer tentativi, Boolean vittoria) {
    	try {
	    	String message = new String();
	    	String result = new String();
	    	LocalDateTime now = LocalDateTime.now();
	        int today = now.getDayOfMonth();
	        int thisMonth = now.getMonthValue();
	    	if(!vittoria) {
	    		result = new String("Parola del giorno " + today + "-" + thisMonth + " non trovata");
	    	}else
	    		result = new String("Parola del giorno " + today + "-" + thisMonth + "\ttrovata in " + tentativi + " tentativi");
	    	
	    	message = username.concat(":").concat(result);
	    	byte[] buffer = message.getBytes();
	    	InetAddress serverAddress = InetAddress.getByName(serverSettings.getIp());
	    	int port = serverSettings.getPort();
	    	DatagramSocket dgSocket = new DatagramSocket();
	    	DatagramPacket packet = new DatagramPacket(buffer, buffer.length, serverAddress, port);
	    	dgSocket.send(packet);
	    	dgSocket.close();
	    	
		} catch (IOException e) {
			e.printStackTrace();
		}

    }
    /**
     * Chiede al server di iniziare la partita quotidiana di wordle
     * 
     * @return 	0	se il server risponde OK
     * 			-1	se il server avvisa che hai già effettuato il tentativo
     * 			-2 	altrimenti
     * @throws IOException se si verifica un errore durante la comunicazione con il server.
     */
    public int playWordle() {
    	String message = "START_GAME";
    	sendMessage(message);
    	String response = readResponse();
	    if(response.equals("OK")) return 0;
	    else if(response.equals("TRY_USED")) return -1;
	    return -2;
    }
    
    /**
     * Notifica il client di aggiornamenti nel podio
     * 
     * @throws 	RemoteException		In caso di problemi con la callback
     */
	@Override
    public void notifyRankingUpdate(List<RankingPosition> newPodium) throws RemoteException {
        podium = newPodium;
        podiumUpdated = true;
    }
	
	/**
     * Aggiorna i dati del giocatore
     * 
     * @param 	player	giocatore aggiornato
     */
	public void setPlayer(WordlePlayer player) {
		this.player = player;
	}
	/**
     * Inoltra un messaggio al server
     * 
     * @param message	il messaggio da inoltrare al server
     * @throws IOException se si verifica un errore durante la comunicazione con il server.
     */
	private void sendMessage(String message) {
		byte[] messageBytes = message.getBytes();
		ByteBuffer buffer = ByteBuffer.allocate(messageBytes.length);
		buffer.put(messageBytes);
		buffer.flip();
        try {
        	while (buffer.hasRemaining()) {
        	    channel.write(buffer);
        	}
		} catch (IOException e) {
			e.printStackTrace();
		}
        buffer.clear();
	}
	/**
     * Si occupa della ricezione di messaggi dal server
     * 
     * @return String		la risposta letta
     * @throws IOException 	se si verifica un errore durante la comunicazione con il server.
     */
	private String readResponse() {
        ByteBuffer buffer = ByteBuffer.allocate(2048);
        try {
        	int bytesRead = channel.read(buffer);
            if (bytesRead == -1) {
            	throw new IOException("Connessione interrotta col server.");
            }
		} catch (IOException e) {
			e.printStackTrace();
		}
        buffer.flip();

        byte[] data = new byte[buffer.remaining()];
        buffer.get(data);
        String response = new String(data).trim();
        buffer.clear();
        return response;
    }
	/**
     * Riceve le statistiche dal server e le stampa
     */
    public void sendMeStatistics()  {
        String message = "STATS";
        sendMessage(message);
        String response = readResponse();
        String[] line = response.split(";");
        System.out.println("Username: " + line[0] +
				"	Score: " + line[1]);
        System.out.println(
				"Played games: " + line[2] +
				"	Games won: " + line[3] + 
				"	Win %:" + line[4]);
        System.out.println(
				"Longest streak : " + line[5] + 
				"	Actual streak : " + line[6]);
        System.out.println("Guess distribution :");
		for(int i = 7; i < 19; i++) {
			System.out.println("Tentativi " + (i - 6) + ": " + line[i]);
		}
    }
}
